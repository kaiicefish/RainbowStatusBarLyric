package com.rainbow.statusbarlyric.core;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 粒子效果：当前歌词显示期间持续向外、向上冒出彩色粒子。
 * <p>
 * 上一版在「自绘歌词换句检测」上触发粒子，网易云逐字进度重绘时经常误判，
 * 表现为歌词唱到一半也在乱飞。现在改成不判断换句 —— 只要歌词里有像素，
 * 就按密度持续采样当前帧文字并补充粒子，歌词一直显示就一直冒，粒子自然衰减。
 */
public final class DissolveEffect {

    /** 硬上限，防止用户把配置写成天文数字；每个 Pool 仍按配置动态收缩 */
    private static final int MAX_HARD = 12000;
    private static final int MIN_ALPHA = 36;
    private static final float GRAVITY = 14f;
    /** 每隔多久补一批粒子 */
    private static final long EMIT_INTERVAL_NS = 80_000_000L;
    /** 默认密度（step=2）时每批补多少颗，避免一口气把粒子池塞满 */
    private static final int EMIT_PER_TICK = 18;

    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static int[] pixelBuf = null;
    private static final Map<View, Pool> POOLS = new WeakHashMap<>();

    private DissolveEffect() {
    }

    /** sin 查表：避免每粒子每帧各自调 Math.sin（昂贵） */
    private static final float[] SIN_TABLE = buildSinTable();
    private static final int SIN_TABLE_SIZE = 512;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private static float[] buildSinTable() {
        float[] t = new float[SIN_TABLE_SIZE];
        for (int i = 0; i < SIN_TABLE_SIZE; i++) {
            t[i] = (float) Math.sin(i / (float) SIN_TABLE_SIZE * TWO_PI);
        }
        return t;
    }

    private static float sinTable(float rad) {
        float norm = rad % TWO_PI;
        if (norm < 0f) {
            norm += TWO_PI;
        }
        int idx = (int) (norm / TWO_PI * SIN_TABLE_SIZE) & (SIN_TABLE_SIZE - 1);
        return SIN_TABLE[idx];
    }

    /** 快速平方根：对 [0,1] 足够准（alpha 曲线用），远省 Math.sqrt */
    private static float fastSqrt(float x) {
        if (x <= 0f) {
            return 0f;
        }
        if (x >= 1f) {
            return 1f;
        }
        float guess = 0.5f + 0.5f * x;
        return (guess + x / guess) * 0.5f;
    }

    /** 每个歌词悬浮窗独立一份粒子池，桌面歌词和状态栏歌词互不串扰 */
    private static final class Pool {
        final float[] px = new float[MAX_HARD];
        final float[] py = new float[MAX_HARD];
        final float[] vx = new float[MAX_HARD];
        final float[] vy = new float[MAX_HARD];
        final int[] pcolor = new int[MAX_HARD];
        final float[] plife = new float[MAX_HARD];
        final float[] pmax = new float[MAX_HARD];
        final float[] pseed = new float[MAX_HARD];
        final float[] pbaseY = new float[MAX_HARD];
        /** 每粒子随机大小倍数（±15%） */
        final float[] psize = new float[MAX_HARD];
        int maxParticles = 900;
        int count;
        long lastNanos;
        long lastEmitNanos;
        long startNanos;
        /** 每批采样起点偏移，让粒子轮流覆盖每个字的所有像素 */
        int sampleBias;
        int vw;
        int vh;
    }

    private static Pool poolOf(View view) {
        Pool p = POOLS.get(view);
        if (p == null) {
            p = new Pool();
            POOLS.put(view, p);
        }
        return p;
    }

    /**
     * 区域采样版本的 emit：getPixels 只读取 sampleRect 区域（歌词行，通常远小于整屏），
     * 大幅降低 CPU 读写；但粒子绘制边界 vw/vh 仍用 src 整屏尺寸，
     * 粒子照样能飞出屏幕自然消失，不会在行边界突然消失。
     */
    public static synchronized void emitRegion(View view, Bitmap src, android.graphics.Rect sampleRect,
                                               int pad, Config cfg) {
        if (view == null || src == null || cfg == null || !cfg.dissolveEnabled()
                || sampleRect == null) {
            return;
        }
        int w = src.getWidth();          // 整屏宽（粒子渲染边界）
        int h = src.getHeight();         // 整屏高
        if (w <= 0 || h <= 0) {
            return;
        }
        int rw = sampleRect.width();
        int rh = sampleRect.height();
        if (rw <= 0 || rh <= 0) {
            return;
        }
        Pool p = poolOf(view);
        p.maxParticles = Math.max(100, Math.min(MAX_HARD, cfg.maxParticles()));
        p.vw = Math.max(1, w - pad * 2);   // 边界=整屏
        p.vh = Math.max(1, h - pad * 2);
        long now = System.nanoTime();
        if (p.lastEmitNanos != 0 && now - p.lastEmitNanos < EMIT_INTERVAL_NS) {
            return;
        }
        if (p.count >= p.maxParticles) {
            p.lastEmitNanos = now;
            return;
        }
        p.lastEmitNanos = now;
        if (p.lastNanos == 0) {
            p.lastNanos = now;
            p.startNanos = now;
        }

        int need = rw * rh;
        if (pixelBuf == null || pixelBuf.length < need) {
            try {
                pixelBuf = new int[need];
            } catch (Throwable t) {
                XLog.e("dissolve buffer alloc failed: " + t);
                return;
            }
        }
        try {
            src.getPixels(pixelBuf, 0, rw, sampleRect.left, sampleRect.top, rw, rh);
        } catch (Throwable t) {
            XLog.e("dissolve getPixels failed: " + t);
            return;
        }

        int step = Math.max(1, cfg.dissolveStep());
        int solid = 0;
        for (int y = 0; y < rh; y += step) {
            for (int x = 0; x < rw; x += step) {
                if ((pixelBuf[y * rw + x] >>> 24) >= MIN_ALPHA) {
                    solid++;
                }
            }
        }
        if (solid == 0) {
            return;
        }
        int free = p.maxParticles - p.count;
        int budget = Math.max(1, (int) Math.ceil(EMIT_PER_TICK * 2f / step));
        int spawnLimit = Math.min(free, budget);
        int stride = Math.max(1, (int) Math.ceil(solid / (double) spawnLimit));

        float life = Math.max(0.2f, cfg.dissolveLifeS());
        float rise = cfg.dissolveRise();
        float spread = cfg.dissolveSpread();
        float cx = (w - pad * 2) / 2f;                     // 整屏中心（粒子向外扩散基准）
        float halfW = Math.max(1f, cx);
        float baseX = sampleRect.left - pad;                // 采样偏移 → 全屏坐标
        float baseY = sampleRect.top - pad;

        int seen = 0;
        int bias = p.sampleBias;
        for (int y = 0; y < rh && p.count < p.maxParticles; y += step) {
            for (int x = 0; x < rw && p.count < p.maxParticles; x += step) {
                int argb = pixelBuf[y * rw + x];
                if ((argb >>> 24) < MIN_ALPHA) {
                    continue;
                }
                if ((seen++ + bias) % stride != 0) {
                    continue;
                }
                float posX = baseX + x;
                float posY = baseY + y;
                int idx = p.count++;
                p.px[idx] = posX;
                p.py[idx] = posY;

                float dir = (posX - cx) / halfW;
                float r1 = (x % 17) / 17f - 0.5f;
                // 360° 全向扩散：粒子随机 360 度方向迸出，布满整屏
                float ang = (float) (Math.random() * Math.PI * 2.0);
                float spd = spread * (0.5f + 0.9f * (0.5f + 0.5f * Math.abs(dir)));
                p.vx[idx] = (float) Math.cos(ang) * spd;
                p.vy[idx] = (float) Math.sin(ang) * spd - rise * 0.3f;
                p.pcolor[idx] = argb;
                p.pmax[idx] = life;
                p.plife[idx] = life;
                p.pseed[idx] = (x * 0.37f + y * 0.71f);
                p.psize[idx] = 0.85f + 0.3f * (float) Math.random();
                p.pbaseY[idx] = posY;
            }
        }
        p.sampleBias = (bias + 1) % stride;
    }

    /** 从当前歌词位图持续补粒子；不换句也会在文字出现期间一直冒 */
    public static synchronized void emit(View view, Bitmap src, int pad, Config cfg) {
        if (view == null || src == null || cfg == null || !cfg.dissolveEnabled()) {
            return;
        }
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Pool p = poolOf(view);
        p.maxParticles = Math.max(100, Math.min(MAX_HARD, cfg.maxParticles()));
        p.vw = Math.max(1, w - pad * 2);
        p.vh = Math.max(1, h - pad * 2);
        long now = System.nanoTime();
        if (p.lastEmitNanos != 0 && now - p.lastEmitNanos < EMIT_INTERVAL_NS) {
            return;
        }
        if (p.count >= p.maxParticles) {
            p.lastEmitNanos = now;
            return;
        }
        p.lastEmitNanos = now;
        if (p.lastNanos == 0) {
            p.lastNanos = now;
            p.startNanos = now;
        }

        int need = w * h;
        if (pixelBuf == null || pixelBuf.length < need) {
            try {
                pixelBuf = new int[need];
            } catch (Throwable t) {
                XLog.e("dissolve buffer alloc failed: " + t);
                return;
            }
        }
        try {
            src.getPixels(pixelBuf, 0, w, 0, 0, w, h);
        } catch (Throwable t) {
            XLog.e("dissolve getPixels failed: " + t);
            return;
        }

        int step = Math.max(1, cfg.dissolveStep());
        int solid = 0;
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                if ((pixelBuf[y * w + x] >>> 24) >= MIN_ALPHA) {
                    solid++;
                }
            }
        }
        if (solid == 0) {
            return;
        }
        int free = p.maxParticles - p.count;
        int budget = Math.max(1, (int) Math.ceil(EMIT_PER_TICK * 2f / step));
        int spawnLimit = Math.min(free, budget);
        int stride = Math.max(1, (int) Math.ceil(solid / (double) spawnLimit));

        float life = Math.max(0.2f, cfg.dissolveLifeS());
        float rise = cfg.dissolveRise();
        float spread = cfg.dissolveSpread();
        float cx = (w - pad * 2) / 2f;
        float cy = (h - pad * 2) / 2f;
        float halfW = Math.max(1f, cx);

        int seen = 0;
        int bias = p.sampleBias;
        for (int y = 0; y < h && p.count < p.maxParticles; y += step) {
            for (int x = 0; x < w && p.count < p.maxParticles; x += step) {
                int argb = pixelBuf[y * w + x];
                if ((argb >>> 24) < MIN_ALPHA) {
                    continue;
                }
                if ((seen++ + bias) % stride != 0) {
                    continue;
                }
                float posX = x - pad;
                float posY = y - pad;
                int idx = p.count++;
                p.px[idx] = posX;
                p.py[idx] = posY;

                float dir = (posX - cx) / halfW;
                float r1 = (x % 17) / 17f - 0.5f;
                // 360° 全向扩散：粒子随机 360 度方向迸出，布满整屏
                float ang = (float) (Math.random() * Math.PI * 2.0);
                float spd = spread * (0.5f + 0.9f * (0.5f + 0.5f * Math.abs(dir)));
                p.vx[idx] = (float) Math.cos(ang) * spd;
                p.vy[idx] = (float) Math.sin(ang) * spd - rise * 0.3f;
                p.pcolor[idx] = argb;
                p.pmax[idx] = life;
                p.plife[idx] = life;
                p.pseed[idx] = (x * 0.37f + y * 0.71f);
                p.psize[idx] = 0.85f + 0.3f * (float) Math.random();
                p.pbaseY[idx] = posY;
            }
        }
        p.sampleBias = (bias + 1) % stride;
    }

    /** 推进并绘制粒子；死亡粒子就地压实，释放空间给下一批 */
    public static synchronized void draw(View view, Canvas canvas, Config cfg) {
        if (view == null || canvas == null) {
            return;
        }
        Pool p = POOLS.get(view);
        if (p == null || p.count == 0) {
            return;
        }
        if (cfg == null || !cfg.dissolveEnabled()) {
            clear(view);
            return;
        }

        long now = System.nanoTime();
        if (p.lastNanos == 0) {
            p.lastNanos = now;
            return;
        }
        float dt = (now - p.lastNanos) / 1_000_000_000f;
        p.lastNanos = now;
        if (dt > 0.1f) {
            dt = 0.1f;
        }
        if (dt < 0f) {
            dt = 0f;
        }

        double phase = (now - p.startNanos) / 1e9;
        float size = cfg.dissolveSize();
        Bitmap sprite = cfg.particleSpriteEnabled()
                ? SpriteStore.load(view.getContext(), cfg.particleSpritePath()) : null;
        // 整屏吹风向量（每帧一次，作用于持续发射的粒子）
        double windRad = 0;
        float windSpd = 0f;
        if (cfg.windEnabled()) {
            windRad = Math.toRadians(cfg.windAngle());
            windSpd = cfg.windSpeed() * 8f;
        }
        // 粒子与歌词分离：把持续发射粒子的绘制平移到自定义位置（与爆裂一致）
        int saveSep = 0;
        if (cfg.particleSeparate()) {
            float dx = cfg.particleXPercent() / 100f * p.vw - p.vw / 2f;
            float dy = cfg.particleYPercent() / 100f * p.vh - p.vh / 2f;
            saveSep = canvas.save();
            canvas.translate(dx, dy);
        }
        int alive = 0;
        for (int i = 0; i < p.count; i++) {
            float life = p.plife[i] - dt;
            if (life <= 0f) {
                continue;
            }
            int idx = alive;
            if (idx != i) {
                p.px[idx] = p.px[i];
                p.py[idx] = p.py[i];
                p.vx[idx] = p.vx[i];
                p.vy[idx] = p.vy[i];
                p.pcolor[idx] = p.pcolor[i];
                p.pmax[idx] = p.pmax[i];
                p.pseed[idx] = p.pseed[i];
                p.psize[idx] = p.psize[i];
                p.pbaseY[idx] = p.pbaseY[i];
            }
            p.plife[idx] = life;

            float wobble = sinTable((float) phase * 2.2f + p.pseed[idx]) * 3.5f;
            p.px[idx] += (p.vx[idx] + wobble) * dt;
            p.vy[idx] += GRAVITY * dt;
            p.py[idx] += p.vy[idx] * dt;
            p.vx[idx] *= (1f - 0.6f * dt);
            // 整屏吹风：让持续发射的粒子也被风吹动
            if (windSpd > 0f) {
                p.px[idx] += (float) (Math.cos(windRad) * windSpd) * dt;
                p.py[idx] += (float) (Math.sin(windRad) * windSpd) * dt;
            }

            float k = life / p.pmax[idx];
            int alpha = (int) (255 * fastSqrt(k));
            // 已去掉「消散高度」：粒子一路飞到屏幕边缘，由下方边缘淡出 + 寿命控制消失
            int edge = 4;
            if (p.px[idx] < edge) {
                alpha = (int) (alpha * Math.max(0f, p.px[idx] / edge));
            } else if (p.px[idx] > p.vw - edge) {
                alpha = (int) (alpha * Math.max(0f, (p.vw - p.px[idx]) / edge));
            }
            if (p.py[idx] < edge) {
                alpha = (int) (alpha * Math.max(0f, p.py[idx] / edge));
            } else if (p.py[idx] > p.vh - edge) {
                alpha = (int) (alpha * Math.max(0f, (p.vh - p.py[idx]) / edge));
            }
            if (alpha <= 2) {
                alive++;
                continue;
            }
            int argb = p.pcolor[idx];
            // 自定义颜色：开启时用用户配置的颜色覆盖（与爆裂/普通粒子一致）
            int base = cfg.spriteColorCustom() ? cfg.spriteColor() : argb;
            PAINT.setColor((base & 0x00FFFFFF) | (Math.min(255, alpha) << 24));
            float r = size * (0.35f + 0.65f * k) * 0.5f * p.psize[idx];
            // 三角形/五角星给一个最小可见半径，否则几像素的形状看起来仍是圆点
            int selShape = cfg.particleShape();
            // 随机模式：每个粒子按 seed 解析成具体形状
            int shape = selShape == ParticleShape.RANDOM
                    ? ParticleShape.pick((int) p.pseed[idx]) : selShape;
            float drawR = shape == ParticleShape.CIRCLE
                    ? Math.max(0.8f, r)
                    : Math.max(5f, r);
            // 可选 3D 旋转：绕粒子中心做横/纵轴缩放，模拟立体翻转
            int save3d = 0;
            if (cfg.particle3dEnabled()) {
                double t = phase * 1.8 + (double) p.pseed[idx];
                float sx = Math.max(0.12f, (float) Math.abs(Math.cos(t)));
                float sy = Math.max(0.12f, (float) Math.abs(Math.cos(t * 0.63 + 1.3)));
                save3d = canvas.save();
                canvas.translate(p.px[idx], p.py[idx]);
                canvas.scale(sx, sy);
                canvas.translate(-p.px[idx], -p.py[idx]);
            }
            if (sprite != null && !sprite.isRecycled()) {
                float maxSide = Math.max(1, Math.max(sprite.getWidth(), sprite.getHeight()));
                float side = cfg.particleSpriteSize();
                float halfW = Math.max(2f, side / 2f * sprite.getWidth() / maxSide);
                float halfH = Math.max(2f, side / 2f * sprite.getHeight() / maxSide);
                int save = canvas.save();
                canvas.translate(p.px[idx], p.py[idx]);
                canvas.rotate((p.pseed[idx] * 61f) % 360f);
                canvas.drawBitmap(sprite, null,
                        new android.graphics.RectF(-halfW, -halfH, halfW, halfH), PAINT);
                canvas.restoreToCount(save);
            } else {
                float spin = cfg.particleSpin()
                        ? (float) (Math.sin(phase * 2.0f + p.pseed[idx] * 1.7f) * 20.0
                        + Math.sin(phase * 3.7f + p.pseed[idx] * 3.4f) * 8.0)
                        : 0f;
                ParticleShape.draw(canvas, p.px[idx], p.py[idx], drawR,
                        shape, ((p.pseed[idx] * 61f) % 360f) + spin, PAINT);
            }
            if (save3d != 0) {
                canvas.restoreToCount(save3d);
            }
            alive++;
        }
        if (saveSep != 0) {
            canvas.restoreToCount(saveSep);
        }
        p.count = alive;
        if (p.count == 0) {
            p.lastNanos = 0;
            p.startNanos = 0;
            POOLS.remove(view);
        }
    }

    /** 触摸点附近持续冒出的粒子沿反方向加速，实现“手指挤开粒子”。 */
    public static synchronized void repel(View view, float tx, float ty,
                                         float radius, float force) {
        Pool p = POOLS.get(view);
        if (p == null || p.count == 0) {
            return;
        }
        float frame = 0.016f;
        for (int i = 0; i < p.count; i++) {
            float dx = p.px[i] - tx;
            float dy = p.py[i] - ty;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (dist >= radius || dist < 0.1f) {
                continue;
            }
            float fall = 1f - dist / radius;
            float nx = dx / dist;
            float ny = dy / dist;
            p.vx[i] += nx * force * fall * frame;
            p.vy[i] += ny * force * fall * frame;
        }
    }

    /** 该 View 的粒子池里落在触摸半径内的粒子数。 */
    public static synchronized int countParticlesNear(View view, float tx, float ty,
                                                      float radius) {
        Pool p = POOLS.get(view);
        if (p == null || p.count == 0) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < p.count; i++) {
            float dx = p.px[i] - tx;
            float dy = p.py[i] - ty;
            if (dx * dx + dy * dy <= radius * radius) {
                count++;
            }
        }
        return count;
    }

    static synchronized void clear() {
        POOLS.clear();
        pixelBuf = null;
    }

    /** 某个 View 销毁时清掉它名下的粒子 */
    public static synchronized void clear(View view) {
        if (view != null) {
            POOLS.remove(view);
        }
    }

    /** 该 View 是否还有正在飘散的粒子；用于只在动画期间驱动下一帧 */
    public static synchronized boolean isActive(View view) {
        if (view == null) {
            return false;
        }
        Pool p = POOLS.get(view);
        return p != null && p.count > 0;
    }
}
