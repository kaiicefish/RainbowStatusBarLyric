package com.rainbow.statusbarlyric.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.rainbow.statusbarlyric.core.AlbumPalette;
import com.rainbow.statusbarlyric.core.Config;
import com.rainbow.statusbarlyric.core.DissolveEffect;
import com.rainbow.statusbarlyric.core.FlowShader;
import com.rainbow.statusbarlyric.core.LyricProgress;
import com.rainbow.statusbarlyric.core.PlaybackGate;
import com.rainbow.statusbarlyric.core.ParticleShape;
import com.rainbow.statusbarlyric.core.PlaybackPosition;
import com.rainbow.statusbarlyric.core.SuperLyricBridge;
import com.rainbow.statusbarlyric.core.SpriteStore;
import com.rainbow.statusbarlyric.core.WarpEffect;
import com.rainbow.statusbarlyric.core.XLog;

import java.util.ArrayList;
import java.util.List;

/**
 * 模块自己的歌词悬浮窗内容。
 *
 * <p>粒子有两种可选项：默认持续向外冒；也可开启“唱完炸开”，收到逐字时间时
 * 逐字炸，只有整行文本时就在该行结束时/换下一行时整行炸。
 */
public final class RainbowOverlayView extends View {

    private static final float MIN_TEXT_SP = 10f;
    private static final float PAD_DP = 14f;
    private static final long MAX_LINE_DURATION_MS = 15 * 60 * 1000L;

    private Config config;
    private SuperLyricBridge.LyricPacket packet;
    private String lyric = "";
    private String drawText = "";
    /** 当前句翻译（单一颜色、小字号） */
    private String translationText = "";
    /** 上一句/下一句翻译（副歌词可选显示） */
    private String translationPrev = "";
    private String translationNext = "";
    /** 熄屏后清空：在收到新歌词前不再重绘 */
    private boolean blanked;
    private float drawX;
    private float baselineY;
    /** 本行开始显示的时间（elapsedRealtime），用于无时间信息时的渐染兜底 */
    private long lineSetAtElapsed;
    /** 只在播放时前进的着色时钟（暂停冻结） */
    private long playClockMs;
    private long playClockLastElapsed;
    private float textWidth;
    private float textHeight;
    /** 主歌词字体的上伸/下伸（正的像素值），用于让上下句间距严格相等 */
    private float textAscent;
    private float textDescent;
    /** 主歌词/副歌词实际字形边界（相对各自基线），用于算严格相等的上下间距 */
    private float mainGlyphTop;
    private float mainGlyphBottom;
    private float subGlyphTop;
    private float subGlyphBottom;
    private float subGlyphPx;

    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint translationPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint maskPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private LinearGradient gradient;
    private int[] gradientColors;

    private Bitmap frameBitmap;
    private Canvas frameCanvas;
    private Bitmap burstMask;
    private Canvas burstMaskCanvas;
    private Bitmap particleSprite;
    /** 副歌词（上一句/下一句）：与主歌词同色、更小字号、淡入 */
    private String prevLine = "";
    private String nextLine = "";
    private long prevChangedAt;
    private long nextChangedAt;
    /** 换句滚动淡入动画的起始时刻 */
    private long lineAnimStart;
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** 边缘渐隐用的擦除画笔 */
    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** 暂停/停止清词时：已有粒子继续动画，等排空后再隐藏（避免瞬间消失）。 */
    private boolean pendingHide;
    private Runnable idleListener;

    /** 特效离屏位图的分辨率缩放：0.5 = 半分辨率，内存省 ~4 倍；坐标同步缩放保证效果不变。 */
    private static final float FX_SCALE = 0.5f;

    // ---- 粒子物理更新并行化：线程池按「总核心数」建，实际每帧用配置的粒子核心数（1..总核心数）----
    private static final int MAX_POOL_THREADS;
    private static final int PARALLEL_MIN = 128;

    static {
        MAX_POOL_THREADS = Math.max(1, Runtime.getRuntime().availableProcessors());
    }

    private final java.util.concurrent.ExecutorService particlePool =
            java.util.concurrent.Executors.newFixedThreadPool(MAX_POOL_THREADS, r -> {
                Thread t = new Thread(r, "rainbow-particles");
                t.setDaemon(true);
                return t;
            });

    private final List<Slot> slots = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private long lastParticleNanos;
    private long lastRadialEmitNanos;

    // —— 逐字跟唱（方案二）时间轴 ——
    /** 行开始的时刻（elapsedRealtime ms）。收到歌词行时定零点。 */
    private long lineBaseMs = -1L;
    /** 当前行内已推进的毫秒（用来跟字窗比）。 */
    private long lineElapsedMs;
    /** 当前激活的字下标；-1 表示还没进入任何字。 */
    private int syncActiveIndex = -1;

    /** 跨线程：物理更新在工作线程并行执行，触摸状态需 volatile 保证可见性。 */
    private volatile boolean touchActive;
    private volatile float touchX;
    private volatile float touchY;

    public RainbowOverlayView(Context context) {
        super(context);
        init();
    }

    public RainbowOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RainbowOverlayView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        // 每帧都会重绘整屏内容：不要再套一层 LAYER_TYPE_HARDWARE（那会每帧重传整屏纹理，
        // 反而掉帧），直接用窗口的硬件加速画布。
        maskPaint.setAntiAlias(true);
        maskPaint.setColor(Color.WHITE);
        particlePaint.setStyle(Paint.Style.STROKE);
        particlePaint.setStrokeCap(Paint.Cap.ROUND);
        particlePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setConfig(Config cfg) {
        this.config = cfg;
        updateTiltSensor();
        // 专辑主色主题：开启时轮询当前播放的封面主色
        try {
            if (cfg != null && cfg.albumThemeEnabled()) {
                AlbumPalette.setMode(cfg.albumMode());
                AlbumPalette.start(getContext());
            } else {
                AlbumPalette.stop();
            }
        } catch (Throwable ignored) {
        }
        particleSprite = cfg != null && cfg.particleSpriteEnabled()
                ? SpriteStore.load(getContext(), cfg.particleSpritePath()) : null;
        boolean anyParticle = cfg != null
                && (cfg.dissolveEnabled() || cfg.burstEnabled()
                || cfg.burstSyncEnabled() || cfg.radialEnabled());
        if (!anyParticle) {
            DissolveEffect.clear(this);
        }
        gradient = null;
        gradientColors = null;
        layoutText();
        if (isBurstMode() && !lyric.isEmpty()) {
            refreshBurstMask();
            schedulePacket();
        } else if (!isBurstMode() && (cfg == null || !cfg.lineDissolveEnabled())) {
            particles.clear();
            lastParticleNanos = 0L;
            slots.clear();
            releaseBurstMask();
        }
        invalidate();
    }

    public void setLyric(String value) {
        String next = value == null ? "" : value.trim().replace('\n', ' ');
        if (next.isEmpty()) {
            clearLyric();
        } else {
            setLyricPacket(new SuperLyricBridge.LyricPacket(next, null, null, null));
        }
    }

    public void setLyricPacket(SuperLyricBridge.LyricPacket nextPacket) {
        if (nextPacket == null) {
            clearLyric();
            return;
        }
        String next = nextPacket.text == null ? ""
                : nextPacket.text.trim().replace('\n', ' ');
        // 副歌词：上一句/下一句（变了才重置淡入计时）
        String prevSub = nextPacket.prevText == null ? "" : nextPacket.prevText.trim();
        String nextSub = nextPacket.nextText == null ? "" : nextPacket.nextText.trim();
        if (!prevSub.equals(prevLine)) {
            prevLine = prevSub;
            prevChangedAt = SystemClock.uptimeMillis();
        }
        if (!nextSub.equals(nextLine)) {
            nextLine = nextSub;
            nextChangedAt = SystemClock.uptimeMillis();
        }
        String nextTranslation = nextPacket.translation == null ? ""
                : nextPacket.translation.trim().replace('\n', ' ');
        boolean sameText = next.equals(lyric);
        if (sameText && translationText.equals(nextTranslation)) {
            return;
        }
        translationText = nextTranslation;
        translationPrev = nextPacket.prevTranslation == null ? ""
                : nextPacket.prevTranslation.trim().replace('\n', ' ');
        translationNext = nextPacket.nextTranslation == null ? ""
                : nextPacket.nextTranslation.trim().replace('\n', ' ');
        blanked = false;
        if (sameText) {
            invalidate();
            return;
        }
        // 换句溶解：旧句的笔画变成细粒子慢慢飘散
        if (config != null && config.lineDissolveEnabled() && !drawText.isEmpty()) {
            spawnLineDissolve();
        }

        boolean burstMode = isBurstMode();
        boolean wholeBurst = config != null && config.burstSyncEnabled();
        // 换句时旧句处理：
        //  - 整句唱完一起炸（wholeBurst）：强制把旧句所有字一次性炸成粒子。
        //  - 否则：只把逐字慢炸还没炸的剩余字炸掉（burstAllSlots），避免遗留。
        if (burstMode && !lyric.isEmpty()) {
            if (wholeBurst) {
                burstWholeLine();
            } else {
                burstAllSlots();
            }
        }
        packet = nextPacket;
        lyric = next;
        // 换句：启动副歌词滚动淡入
        lineAnimStart = SystemClock.uptimeMillis();
        // 记录本行开始显示的时刻：没有逐字/行时长信息时兜底做"按显示时长渐染"
        lineSetAtElapsed = playClockMs;
        // 来了新歌词：取消“暂停清词后等粒子排空再隐藏”的待办状态
        pendingHide = false;
        slots.clear();
        releaseBurstMask();
        layoutText();
        // 歌词重新出现时确保陀螺仪监听还在（隐藏/清词后可能被释放）
        updateTiltSensor();
        if (burstMode && !lyric.isEmpty()) {
            refreshBurstMask();
            schedulePacket();
        }
        invalidate();
    }


    /** 换句时把旧句笔画散成细粒子，向上慢慢飘散。 */
    private void spawnLineDissolve() {
        // 停止/暂停时立刻阻止新粒子按进度炸出
        if (!PlaybackGate.isPlaying()) {
            return;
        }
        Config cfg = config;
        if (cfg == null || drawText.isEmpty()) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int count = Math.min(180, 24 + drawText.length() * 5);
        float top = baselineY + mainGlyphTop;
        float bottom = baselineY + mainGlyphBottom;
        if (bottom - top < dp(4f)) {
            bottom = top + dp(12f);
        }
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            p.x = drawX + (float) Math.random() * Math.max(1f, textWidth);
            p.y = top + (float) Math.random() * (bottom - top);
            p.prevX = p.x;
            p.prevY = p.y;
            p.vx = (float) ((Math.random() - 0.5) * 26f);
            p.vy = -(18f + (float) Math.random() * 42f);
            p.size = (0.8f + (float) Math.random() * 1.6f) * density;
            p.maxLife = 0.55f + (float) Math.random() * 0.75f;
            p.life = p.maxLife;
            p.seed = (float) Math.random() * 1000f;
            p.color = colorAt(Math.max(0f, Math.min(getWidth(), p.x)), cfg);
            p.drag = 0.9f;
            p.gravity = 0f;
            p.firework = false;
            p.sizeScale = 1f;
            particles.add(p);
        }
        invalidate();
    }

    private void clearLyric() {
        boolean wholeBurst = config != null && config.burstSyncEnabled();
        if (isBurstMode() && !lyric.isEmpty()) {
            if (wholeBurst) {
                burstWholeLine();
            } else {
                burstAllSlots();
            }
        }
        lyric = "";
        packet = null;
        translationText = "";
        translationPrev = "";
        translationNext = "";
        prevLine = "";
        nextLine = "";
        slots.clear();
        releaseBurstMask();
        // 暂停/停止：等已有粒子自然排空后再关闭（由 idleListener 触发隐藏）
        pendingHide = true;
        layoutText();
        invalidate();
    }

    /** 熄屏/强制关闭：不炸开，直接清掉字幕与所有粒子。 */
    public void clearImmediately() {
        particles.clear();
        DissolveEffect.clear(this);
        lyric = "";
        packet = null;
        translationText = "";
        translationPrev = "";
        translationNext = "";
        drawText = "";
        textWidth = 0f;
        prevLine = "";
        nextLine = "";
        slots.clear();
        pendingHide = false;
        blanked = true;
        releaseBurstMask();
        invalidate();
    }

    /** 设置"粒子排空后"的隐藏回调（宿主调用 hide）。 */
    public void setIdleListener(Runnable r) {
        idleListener = r;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        releaseFrame();
        releaseBurstMask();
        layoutText();
        if (isBurstMode() && !lyric.isEmpty()) {
            refreshBurstMask();
            schedulePacket();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        releaseTiltSensor();
        releaseFrame();
        releaseBurstMask();
        slots.clear();
        DissolveEffect.clear(this);
        super.onDetachedFromWindow();
    }

    // ------------------------------------------------------------------
    // 歌词随手机摆动（陀螺仪视差）：摆动时小幅偏移，静止后缓慢回中
    // ------------------------------------------------------------------

    private android.hardware.SensorManager sensorManager;
    private android.hardware.Sensor gyroSensor;
    private android.hardware.SensorEventListener gyroListener;
    private volatile float gyroRateX;
    private volatile float gyroRateY;
    private float tiltOffX;
    private float tiltOffY;
    private long tiltLastNanos;
    private float tiltPrevX;
    private float tiltPrevY;
    private float tiltFollowX;
    private float tiltFollowY;
    private float tiltAppliedX;
    private float tiltAppliedY;
    private long tiltFollowNanos;
    /** 星座整体漂移（连在一起的粒子一起动，连线长度不变） */
    private float constDriftX;
    private float constDriftY;
    private final boolean[] groupSeen = new boolean[256];
    private final float[] groupDx = new float[256];
    private final float[] groupDy = new float[256];
    private final float[] groupLastX = new float[256];
    private final float[] groupLastY = new float[256];
    private int nextGroup = 1;
    private final float[] constNodeX = new float[32];
    private final float[] constNodeY = new float[32];
    // 星座连线拓扑（MST 一次构建后锁定）
    private static final int CE_MAX = 96;
    private final int[] ceA = new int[CE_MAX];
    private final int[] ceB = new int[CE_MAX];
    private final float[] ceGain = new float[CE_MAX];
    private final long[] ceStart = new long[CE_MAX];
    private final int[] ceHop = new int[CE_MAX];
    private final float[] ceAX = new float[CE_MAX];
    private final float[] ceAY = new float[CE_MAX];
    private final float[] ceBX = new float[CE_MAX];
    private final float[] ceBY = new float[CE_MAX];
    private int ceCount;
    private int constSeq;
    private int constSetSeq;
    private boolean ceBuilt;
    private boolean ceFading;
    private long ceFadeAt;
    private final float[] lastStarX = new float[32];
    private final float[] lastStarY = new float[32];
    private float swarmX;
    private float swarmY;
    private float swarmVx;
    private float swarmVy;
    private final boolean[] groupBuilt = new boolean[256];

    private void updateTiltSensor() {
        boolean need = config != null && config.tiltLyricEnabled();
        if (need && gyroListener == null) {
            try {
                sensorManager = (android.hardware.SensorManager)
                        getContext().getSystemService(android.content.Context.SENSOR_SERVICE);
                gyroSensor = sensorManager == null ? null
                        : sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_GYROSCOPE);
                if (gyroSensor == null) {
                    XLog.e("tilt: no gyroscope on this device");
                    return;
                }
                gyroListener = new android.hardware.SensorEventListener() {
                    @Override
                    public void onSensorChanged(android.hardware.SensorEvent event) {
                        // 低通滤波：减小瞬时抖动，让倾斜更顺滑
                        gyroRateX += (event.values[0] - gyroRateX) * 0.18f;
                        gyroRateY += (event.values[1] - gyroRateY) * 0.18f;
                        // 暂停时不会自动重绘，靠传感器事件驱动一帧，保证倾斜仍然生效
                        postInvalidateOnAnimation();
                    }

                    @Override
                    public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) {
                    }
                };
                sensorManager.registerListener(gyroListener, gyroSensor,
                        android.hardware.SensorManager.SENSOR_DELAY_GAME);
                XLog.i("tilt sensor registered");
            } catch (Throwable t) {
                XLog.e("tilt sensor failed: " + t);
                gyroListener = null;
            }
        } else if (!need && gyroListener != null) {
            releaseTiltSensor();
        }
    }

    /** 当前显示旋转（横屏陀螺仪适配用）。 */
    private int tiltDisplayRotation() {
        try {
            android.view.Display display = getDisplay();
            if (display != null) {
                return display.getRotation();
            }
        } catch (Throwable ignored) {
        }
        return android.view.Surface.ROTATION_0;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // 悬浮窗隐藏后重新挂载时恢复陀螺仪监听，避免"用一会/切歌后失效"
        updateTiltSensor();
    }

    private void releaseTiltSensor() {        if (gyroListener != null && sensorManager != null) {
            try {
                sensorManager.unregisterListener(gyroListener);
            } catch (Throwable ignored) {
            }
        }
        gyroListener = null;
        gyroSensor = null;
        gyroRateX = 0f;
        gyroRateY = 0f;
        tiltOffX = 0f;
        tiltOffY = 0f;
        tiltLastNanos = 0L;
    }

    /** 每帧：把陀螺仪角速度积分成小幅偏移，再按时间缓慢衰减回 0。 */
    private void updatePlayClock() {
        long now = SystemClock.elapsedRealtime();
        if (playClockLastElapsed == 0L) {
            playClockLastElapsed = now;
            return;
        }
        long delta = now - playClockLastElapsed;
        playClockLastElapsed = now;
        if (delta > 0L && delta < 2000L && PlaybackGate.isPlaying()) {
            playClockMs += delta;
        }
    }

    private void updateTiltOffset() {
        if (config == null || !config.tiltLyricEnabled() || gyroListener == null) {
            tiltOffX = 0f;
            tiltOffY = 0f;
            return;
        }
        long now = System.nanoTime();
        if (tiltLastNanos == 0L) {
            tiltLastNanos = now;
            return;
        }
        float dt = Math.min(0.05f, (now - tiltLastNanos) / 1_000_000_000f);
        tiltLastNanos = now;
        if (dt <= 0f) {
            return;
        }
        float amount = config.tiltAmountPct() / 100f;
        if (amount <= 0f) {
            tiltOffX = 0f;
            tiltOffY = 0f;
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float gain = 46f * density * amount;
        // 设备坐标下的偏移增量：绕 Y 轴转动 → 左右，绕 X 轴转动 → 上下
        float bx = gyroRateY * gain * dt;
        float by = -gyroRateX * gain * dt;
        // 横屏/竖屏适配：把设备坐标增量旋转到当前屏幕坐标
        // 竖屏（已验证）：dx = 绕 Y 轴, dy = -绕 X 轴
        // 实测：横屏/倒置时垂直方向与竖屏相反，这里对 dy 取反保持一致
        float dx;
        float dy;
        switch (tiltDisplayRotation()) {
            case android.view.Surface.ROTATION_90:
                dx = -by;
                dy = bx;
                break;
            case android.view.Surface.ROTATION_180:
                dx = -bx;
                dy = by;
                break;
            case android.view.Surface.ROTATION_270:
                dx = by;
                dy = -bx;
                break;
            default:
                dx = bx;
                dy = by;
                break;
        }
        // 自定义方向反转
        if (config.tiltInvertX()) {
            dx = -dx;
        }
        if (config.tiltInvertY()) {
            dy = -dy;
        }
        // 输出平滑：位移按比例渐进，减小"一顿一顿"的跟随感
        tiltOffX += dx * 0.72f;
        tiltOffY += dy * 0.72f;
        // 缓慢回原位置（衰减时间常数可配置，越小回得越快）
        float tau = Math.max(0.08f, config.tiltReturnMs() / 1000f);
        float decay = (float) Math.exp(-dt / tau);
        tiltOffX *= decay;
        tiltOffY *= decay;
        float maxX = 26f * density * amount;
        float maxY = 18f * density * amount;
        if (tiltOffX > maxX) {
            tiltOffX = maxX;
        } else if (tiltOffX < -maxX) {
            tiltOffX = -maxX;
        }
        if (tiltOffY > maxY) {
            tiltOffY = maxY;
        } else if (tiltOffY < -maxY) {
            tiltOffY = -maxY;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Config cfg = config;
        if (cfg == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        updatePlayClock();
        if (lyric.isEmpty()) {
            if (cfg.dissolveEnabled() && DissolveEffect.isActive(this)) {
                DissolveEffect.draw(this, canvas, cfg);
                postInvalidateOnAnimation();
            }
            if (isBurstMode() || !particles.isEmpty()) {
                drawParticles(canvas, cfg);
                if (!particles.isEmpty()) {
                    postInvalidateOnAnimation();
                }
            }
            if (!DissolveEffect.isActive(this) && particles.isEmpty()) {
                DissolveEffect.clear(this);
            }
            return;
        }

        preparePaint(cfg);
        updateTiltOffset();
        // 吸附/绕字类效果：粒子弹性跟随字幕（有滞后，不是焊死在字上）
        long followNow = System.nanoTime();
        float followDt = tiltFollowNanos == 0L ? 0.016f
                : Math.min(0.05f, (followNow - tiltFollowNanos) / 1_000_000_000f);
        tiltFollowNanos = followNow;
        float ease = 1f - (float) Math.exp(-followDt / 0.55f);
        tiltFollowX += (tiltOffX - tiltFollowX) * ease;
        tiltFollowY += (tiltOffY - tiltFollowY) * ease;
        float tiltDx = tiltFollowX - tiltAppliedX;
        float tiltDy = tiltFollowY - tiltAppliedY;
        tiltAppliedX = tiltFollowX;
        tiltAppliedY = tiltFollowY;
        if ((tiltDx != 0f || tiltDy != 0f) && !particles.isEmpty()) {
            for (int i = 0; i < particles.size(); i++) {
                Particle pp = particles.get(i);
                int a = pp.algo;
                boolean anchored = a == Config.BURST_ALGO_CONSTELLATION
                        || a == Config.BURST_ALGO_BLACKHOLE
                        || a == Config.BURST_ALGO_SLINGSHOT
                        || a == Config.BURST_ALGO_RIPPLE;
                if (!anchored) {
                    continue;
                }
                pp.x += tiltDx;
                pp.y += tiltDy;
                pp.prevX += tiltDx;
                pp.prevY += tiltDy;
                pp.tx += tiltDx;
                pp.ty += tiltDy;
                pp.cx += tiltDx;
                pp.cy += tiltDy;
            }
        }
        // 蜂群领队：走一条缓慢的利萨如轨迹
        float swT = SystemClock.uptimeMillis() / 1000f;
        float swX = getWidth() * 0.5f + (float) Math.sin(swT * 0.6f) * getWidth() * 0.22f;
        float swY = baselineY + (float) Math.cos(swT * 0.45f) * dp(36f);
        swarmVx = (swX - swarmX) * 4f;
        swarmVy = (swY - swarmY) * 4f;
        swarmX = swX;
        swarmY = swY;
        boolean burst = isBurstMode();
        boolean dissolve = cfg.dissolveEnabled();
        boolean radial = cfg.radialEnabled() && !burst;
        boolean warp = cfg.warpEnabled();   // 水波已禁用（warpEnabled 对 RIPPLE 返回 false），仅热浪/抖动生效
        Canvas target = dissolve || radial || warp ? ensureFrameCanvas() : null;
        if (target != null) {
            frameBitmap.eraseColor(Color.TRANSPARENT);
            drawLyric(target);
            canvas.drawBitmap(frameBitmap, 0f, 0f, null);
            if (warp) {
                WarpEffect.composite(canvas, frameBitmap, 0, cfg);
            }
            if (dissolve) {
                if (touchActive && cfg.touchReactEnabled()) {
                    DissolveEffect.repel(this, touchX, touchY, dp(44f), dp(3400f));
                }
                // 只采样歌词行区域：getPixels 读一行而非整屏，大幅降 CPU；
                // 粒子渲染边界仍是整屏 frameBitmap，粒子会自然飞出屏幕，不在行边界消失。
                float pad = dp(PAD_DP);
                int lx = Math.max(0, (int) (drawX - pad));
                int ly = Math.max(0, (int) (baselineY - textHeight - pad));
                int lw = (int) Math.max(1f, textWidth + pad * 2f);
                int lh = (int) Math.max(1f, textHeight + pad * 2f);
                if (lx + lw > frameBitmap.getWidth()) {
                    lw = frameBitmap.getWidth() - lx;
                }
                if (ly + lh > frameBitmap.getHeight()) {
                    lh = frameBitmap.getHeight() - ly;
                }
                android.graphics.Rect rowRect = new android.graphics.Rect(lx, ly, lx + lw, ly + lh);
                DissolveEffect.emitRegion(this, frameBitmap, rowRect, 0, cfg);
                DissolveEffect.draw(this, canvas, cfg);
            }
            if (radial) {
                spawnContinuousRadial(frameBitmap, cfg);
                drawParticles(canvas, cfg);
            }
        } else {
            int tiltSave = 0;
            if (tiltOffX != 0f || tiltOffY != 0f) {
                tiltSave = canvas.save();
                canvas.translate(tiltOffX, tiltOffY);
            }
            if (cfg.subLyricEnabled()) {
                // 网易云式滚动歌词：主歌词缩小上移、下一句放大上移
                drawRollingLyrics(canvas, cfg);
            } else {
                drawLyric(canvas);
            }
            if (tiltSave != 0) {
                canvas.restoreToCount(tiltSave);
            }
        }
        boolean rolling = cfg.subLyricEnabled() && target == null;
        if (!blanked && !rolling) {
            drawTranslation(canvas);
        }
        if (burst || !particles.isEmpty()) {
            // 逐字慢炸由 schedulePacket 的 postDelayed 触发 burstGlyph；这里只管维持粒子动画。
            drawParticles(canvas, cfg);
        }

        boolean karaoke = !lyric.isEmpty();
        // 暂停时不再逐帧重绘（粒子/溶解仍允许播完），着色随之停住
        boolean playing = PlaybackGate.isPlaying();
        boolean active = DissolveEffect.isActive(this)
                || !particles.isEmpty()
                || (!blanked && playing && (cfg.needsAnimation() || karaoke));
        if (active && isAttachedToWindow()) {
            postInvalidateOnAnimation();
        }
        // 帧率统计（已移除：日志会写进 LSPosed 日志文件）
    }

    private boolean isBurstMode() {
        // 逐字炸 / 整段全炸 任一开启即视为「有爆炸粒子」：布局、渲染、粒子循环一致。
        // 具体「逐字调度」还是「整句全炸」由各自开关在触发点分别判断，这里不二选一。
        return config != null && (config.burstEnabled() || config.burstSyncEnabled());
    }

    /** 翻译字幕：主歌词下方、单一颜色、字号比主歌词小。 */
    private void drawTranslation(Canvas canvas) {
        if (blanked || translationText.isEmpty() || textWidth <= 0f) {
            return;
        }
        Config cfg = config;
        float mainSize = textPaint.getTextSize();
        float pct = cfg == null ? 0.62f : cfg.transSizePct() / 100f;
        float size = Math.max(dp(8f), mainSize * pct);
        translationPaint.setTextSize(size);
        int color = 0xFFFFFFFF;
        try {
            int[] colors = activeColors(cfg);
            if (colors != null && colors.length > 0) {
                color = colors[0];
            }
        } catch (Throwable ignored) {
        }
        translationPaint.setTextAlign(Paint.Align.CENTER);
        if (gradient != null) {
            // 跟随主歌词配色，但整句直接上色，不走进度
            translationPaint.setShader(gradient);
            translationPaint.setAlpha(200);
        } else {
            translationPaint.setShader(null);
            translationPaint.setColor((color & 0x00FFFFFF) | (0xC8 << 24));
        }
        float cx = drawX + textWidth / 2f + (cfg == null ? 0f : cfg.transOffsetXDp() * dp(1f));
        float ty = baselineY + size * 1.55f + (cfg == null ? 0f : cfg.transOffsetYDp() * dp(1f));
        int save = 0;
        if (tiltOffX != 0f || tiltOffY != 0f) {
            save = canvas.save();
            canvas.translate(tiltOffX, tiltOffY);
        }
        canvas.drawText(translationText, cx, ty, translationPaint);
        if (save != 0) {
            canvas.restoreToCount(save);
        }
    }

    private void drawLyric(Canvas canvas) {
        if (drawText.isEmpty()) {
            return;
        }
        if (isBurstMode()) {
            for (int i = 0; i < slots.size(); i++) {
                Slot slot = slots.get(i);
                if (slot.exploded || slot.text.length() == 0) {
                    continue;
                }
                drawSlotText(canvas, slot, slotProgress(i, slot));
            }
        } else {
            drawLineKaraoke(canvas);
        }
    }

    /** 单个字槽：未唱白字，已唱按进度用渐变（彩色）裁剪填充。 */
    private void drawSlotText(Canvas canvas, Slot slot, float prog) {
        int alpha = textPaint.getAlpha();
        float frac = Math.max(0f, Math.min(1f, prog));
        // 白字（未唱）与渐变字（已唱）分区裁剪，避免叠加出白色描边
        textPaint.setShader(null);
        if (frac < 1f) {
            int save = canvas.save();
            if (frac > 0f) {
                canvas.clipRect(slot.x + slot.width * frac, slot.y - textHeight - 8f,
                        slot.x + slot.width + 2f, slot.y + 8f);
            }
            textPaint.setColor((alpha << 24) | 0x00FFFFFF);
            canvas.drawText(slot.text, slot.x, slot.y, textPaint);
            canvas.restoreToCount(save);
        }
        if (frac > 0f && gradient != null) {
            int save = canvas.save();
            float right = slot.x + slot.width * frac;
            canvas.clipRect(slot.x - 2f, slot.y - textHeight - 8f,
                    right, slot.y + 8f);
            textPaint.setShader(gradient);
            canvas.drawText(slot.text, slot.x, slot.y, textPaint);
            canvas.restoreToCount(save);
        }
        textPaint.setShader(gradient);
        textPaint.setColor(0xFFFFFFFF);
    }

    /** 整行模式：白字（未唱）+ 渐变（已唱），两段分区裁剪避免白色描边。 */
    private void drawLineKaraoke(Canvas canvas) {
        int alpha = textPaint.getAlpha();
        float sung = 0f;
        if (!slots.isEmpty()) {
            for (int i = 0; i < slots.size(); i++) {
                sung += slots.get(i).width * slotProgress(i, slots.get(i));
            }
        } else {
            long pos = PlaybackPosition.get();
            float t;
            if (pos >= 0L && packet != null && packet.lineEnd > packet.lineStart) {
                t = (pos - packet.lineStart) / (float) (packet.lineEnd - packet.lineStart);
            } else {
                t = (playClockMs - lineSetAtElapsed) / 3000f;
            }
            sung = textWidth * Math.max(0f, Math.min(1f, t));
        }
        textPaint.setShader(null);
        if (sung < textWidth) {
            int save = canvas.save();
            if (sung > 0f) {
                canvas.clipRect(drawX + sung, baselineY - textHeight - 8f,
                        drawX + textWidth + 2f, baselineY + 8f);
            }
            textPaint.setColor((alpha << 24) | 0x00FFFFFF);
            canvas.drawText(drawText, drawX, baselineY, textPaint);
            canvas.restoreToCount(save);
        }
        if (sung > 0f && gradient != null) {
            int save = canvas.save();
            canvas.clipRect(drawX - 2f, baselineY - textHeight - 8f,
                    drawX + sung, baselineY + 8f);
            textPaint.setShader(gradient);
            canvas.drawText(drawText, drawX, baselineY, textPaint);
            canvas.restoreToCount(save);
        }
        textPaint.setShader(gradient);
        textPaint.setColor(0xFFFFFFFF);
    }

    /** 某字槽当前进度 0..1；始终返回 0..1，保证"白底→渐染"不会中途变成全彩。 */
    private float slotProgress(int index, Slot slot) {
        long pos = PlaybackPosition.get();
        // 1) 该字的绝对起止时间（SuperLyric 逐字信息）
        if (pos >= 0L && slot.endMs > slot.startMs) {
            float t = (pos - slot.startMs) / (float) (slot.endMs - slot.startMs);
            return Math.max(0f, Math.min(1f, t));
        }
        // 2) 整行起止时间：按字数均分（整行进度铺到每个字）
        if (pos >= 0L && packet != null && packet.lineEnd > packet.lineStart) {
            float t = (pos - packet.lineStart) / (float) (packet.lineEnd - packet.lineStart);
            return perCharFill(index, slots.size(), t);
        }
        // 3) 完全没有时间信息：按“这一行显示了多久”估算（默认 3 秒唱完）
        float t = (playClockMs - lineSetAtElapsed) / 3000f;
        return perCharFill(index, slots.size(), t);
    }

    private static float perCharFill(int index, int count, float lineT) {
        float t = Math.max(0f, Math.min(1f, lineT));
        int n = Math.max(1, count);
        float per = 1f / n;
        float local = (t - index * per) / per;
        return Math.max(0f, Math.min(1f, local));
    }

    /** 来自输入旁听的真实手指坐标；悬浮窗本身保持不可触摸，不影响下层点击。 */
    public void setExternalTouch(float x, float y, int action) {
        if (action == MotionEvent.ACTION_UP
                || action == MotionEvent.ACTION_CANCEL) {
            touchActive = false;
        } else {
            touchActive = true;
            touchX = x;
            touchY = y;
        }
        invalidate();
    }

    private void preparePaint(Config cfg) {
        // 专辑主色主题：歌词和粒子都用同一套调色板
        int[] colors = activeColors(cfg);
        if (colors == null || colors.length == 0) {
            colors = cfg.colors();
        }
        if (gradient == null || !same(gradientColors, colors)) {
            gradientColors = colors;
            gradient = FlowShader.create(colors);
        }
        textPaint.setShader(gradient);
        if (cfg.breathing()) {
            float min = cfg.breathMin();
            float t = System.nanoTime() / 1_000_000_000f;
            double phase = (t / Math.max(0.4f, cfg.breathPeriodMs() / 1000f)) % 1.0;
            float value = min + (1f - min)
                    * (0.5f - 0.5f * (float) Math.cos(2 * Math.PI * phase));
            textPaint.setAlpha((int) (255 * value));
        } else {
            textPaint.setAlpha(255);
        }
        FlowShader.advance(gradient, matrix, cfg.flowSpeed());
    }

    private boolean same(int[] a, int[] b) {
        if (a == null || b == null || a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) {
                return false;
            }
        }
        return true;
    }

    private Canvas ensureFrameCanvas() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return null;
        }
        if (frameBitmap == null || frameBitmap.getWidth() != w
                || frameBitmap.getHeight() != h) {
            releaseFrame();
            try {
                frameBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                frameCanvas = new Canvas(frameBitmap);
            } catch (Throwable t) {
                XLog.e("overlay frame alloc failed: " + t);
                releaseFrame();
                return null;
            }
        }
        return frameCanvas;
    }

    private void releaseFrame() {
        if (frameBitmap != null) {
            frameBitmap.recycle();
            frameBitmap = null;
        }
        frameCanvas = null;
    }

    private void layoutText() {
        float available = Math.max(1f, getWidth() - dp(PAD_DP) * 2f);
        if (lyric.isEmpty()) {
            drawText = "";
            slots.clear();
            return;
        }

        Config cfg = config;
        float density = getResources().getDisplayMetrics().density;
        float scaled = getResources().getDisplayMetrics().scaledDensity;
        float pxPerSp = cfg != null && cfg.followSystemFont() ? scaled : density;
        float targetPx = (cfg != null ? cfg.fontSizeSp() : 22f) * pxPerSp;
        float minPx = MIN_TEXT_SP * density;
        textPaint.setTextSize(targetPx);
        String shown;
        // 常见情况：整句放得下，直接跳过 ellipsize 和缩字号的循环测量
        if (textPaint.measureText(lyric) <= available) {
            shown = lyric;
        } else {
            shown = TextUtils.ellipsize(
                    lyric, textPaint, available, TextUtils.TruncateAt.END).toString();
            while (textPaint.measureText(shown) > available && targetPx > minPx) {
                targetPx -= pxPerSp;
                textPaint.setTextSize(targetPx);
                shown = TextUtils.ellipsize(
                        lyric, textPaint, available, TextUtils.TruncateAt.END).toString();
            }
        }
        drawText = shown;

        Paint.FontMetrics metrics = textPaint.getFontMetrics();
        textHeight = metrics.descent - metrics.ascent;
        textAscent = -metrics.ascent;
        textDescent = metrics.descent;
        // 用真实字形边界算上下句间距（字体上伸/下伸含行距留白，会让上下间距看起来不等）
        android.graphics.Rect gb = new android.graphics.Rect();
        textPaint.getTextBounds(drawText, 0, drawText.length(), gb);
        mainGlyphTop = gb.top;
        mainGlyphBottom = gb.bottom;
        float subPx0 = Math.max(dp(10f), textPaint.getTextSize() * 0.62f);
        // 副歌词字形边界只跟字号有关：缓存起来，换句时不再重复测量
        if (subGlyphPx != subPx0) {
            subGlyphPx = subPx0;
            subPaint.setTextSize(subPx0);
            subPaint.getTextBounds("国Ag", 0, 3, gb);
            subGlyphTop = gb.top;
            subGlyphBottom = gb.bottom;
        }
        // 歌词位置恒按 overlayY 百分比定位（全屏画布），与粒子开关无关：
        // 保证开/关「逐字炸」「整段全炸」等任何粒子开关，歌词位置都一致、不上下移。
        baselineY = getHeight() * (cfg != null ? cfg.overlayY() : 50) / 100f;
        // 下限用字体上伸（-ascent）：overlay_y=0 时歌词顶边正好落在屏幕 y=0（状态栏顶部），
        // 而不是被抬到一整行文本高。上伸为负值，取绝对值作为最小基线。
        float minBase = -metrics.ascent;
        if (baselineY < minBase) {
            baselineY = minBase;
        }
        if (baselineY > getHeight() - 4f) {
            baselineY = getHeight() - 4f;
        }

        textWidth = textPaint.measureText(drawText);
        float pad = dp(PAD_DP);
        int x = cfg == null ? 50 : cfg.overlayX();
        drawX = pad + (available - textWidth) * x / 100f;
        if (drawX < pad) {
            drawX = pad;
        }
        // 字槽只有"炸裂"需要；副歌词染色用整行进度，避免换句时逐字测量造成卡顿
        if (isBurstMode()) {
            rebuildSlots();
        }
    }

    private void rebuildSlots() {
        slots.clear();
        if (drawText.isEmpty()) {
            return;
        }
        float available = Math.max(1f, getWidth() - dp(PAD_DP) * 2f);
        SuperLyricBridge.LyricPacket p = packet;
        boolean built = false;
        boolean hasWhitespace = false;
        for (int i = 0; i < lyric.length(); i++) {
            if (Character.isWhitespace(lyric.charAt(i))) {
                hasWhitespace = true;
                break;
            }
        }
        if (p != null && p.words != null && p.words.length > 0
                && p.words.length == p.wordStarts.length
                && p.words.length == p.wordEnds.length
                && drawText.equals(lyric) && !hasWhitespace) {
            StringBuilder joined = new StringBuilder();
            float[] widths = new float[p.words.length];
            float total = 0f;
            for (int i = 0; i < p.words.length; i++) {
                String word = p.words[i] == null ? "" : p.words[i];
                joined.append(word);
                widths[i] = textPaint.measureText(word);
                total += widths[i];
            }
            String plainLyric = lyric.replaceAll("\\s+", "");
            if (joined.toString().equals(plainLyric) && total <= available) {
                float pad = dp(PAD_DP);
                int x = config == null ? 50 : config.overlayX();
                float startX = pad + (available - total) * x / 100f;
                if (startX < pad) {
                    startX = pad;
                }
                float cursor = startX;
                boolean hasTimes = p.wordStarts != null && p.wordEnds != null
                        && p.wordStarts.length >= p.words.length
                        && p.wordEnds.length >= p.words.length;
                for (int i = 0; i < p.words.length; i++) {
                    Slot slot = new Slot();
                    slot.text = p.words[i] == null ? "" : p.words[i];
                    slot.x = cursor;
                    slot.y = baselineY;
                    slot.width = widths[i];
                    if (hasTimes) {
                        // 逐字起止（歌曲绝对毫秒），用于白→彩色渐染与粒子逐字
                        slot.startMs = p.wordStarts[i];
                        slot.endMs = p.wordEnds[i];
                    }
                    slots.add(slot);
                    cursor += widths[i];
                }
                built = true;
            }
        }
        if (!built && drawText.equals(lyric)) {
            List<String> units = splitLyricUnits(lyric);
            if (units.size() > 1) {
                int[] starts = new int[units.size()];
                int[] ends = new int[units.size()];
                int searchFrom = 0;
                boolean foundAll = true;
                for (int i = 0; i < units.size(); i++) {
                    int start = lyric.indexOf(units.get(i), searchFrom);
                    if (start < 0) {
                        foundAll = false;
                        break;
                    }
                    starts[i] = start;
                    ends[i] = start + units.get(i).length();
                    searchFrom = ends[i];
                }
                if (foundAll) {
                    for (int i = 0; i < units.size(); i++) {
                        Slot slot = new Slot();
                        slot.text = units.get(i);
                        slot.x = drawX + textPaint.measureText(lyric, 0, starts[i]);
                        slot.y = baselineY;
                        slot.width = textPaint.measureText(lyric,
                                starts[i], ends[i]);
                        slots.add(slot);
                    }
                    built = true;
                }
            }
        }

        if (!built) {
            Slot whole = new Slot();
            whole.text = drawText;
            whole.x = drawX;
            whole.y = baselineY;
            whole.width = textPaint.measureText(drawText);
            slots.add(whole);
        }
    }

    private static List<String> splitLyricUnits(String text) {
        List<String> out = new ArrayList<>();
        StringBuilder latin = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                flush(latin, out);
                latin = null;
                continue;
            }
            boolean cjk = c >= 0x4E00 && c <= 0x9FFF
                    || c >= 0x3400 && c <= 0x4DBF
                    || c >= 0x3040 && c <= 0x30FF
                    || c >= 0xAC00 && c <= 0xD7AF;
            boolean alnum = Character.isLetterOrDigit(c);
            if (cjk) {
                flush(latin, out);
                latin = null;
                out.add(String.valueOf(c));
            } else if (alnum) {
                if (latin == null) {
                    latin = new StringBuilder();
                }
                latin.append(c);
            } else {
                flush(latin, out);
                latin = null;
                out.add(String.valueOf(c));
            }
        }
        flush(latin, out);
        return out;
    }

    private static void flush(StringBuilder sb, List<String> out) {
        if (sb != null && sb.length() > 0) {
            out.add(sb.toString());
            sb.setLength(0);
        }
    }

    private void schedulePacket() {
        if (slots.isEmpty() || packet == null) {
            return;
        }
        // 逐字慢炸：只有「逐字炸」开关开启才按时间一个一个字 postDelayed 炸。
        // 「整句唱完一起炸」单独开启时，由换句的 burstWholeLine 负责整句全炸，
        // 这里不做逐字调度，避免两套粒子在同句叠加失控。
        if (config == null || !config.burstEnabled()) {
            return;
        }
        // 当前实际播放位置（歌曲绝对毫秒）；拿不到返回 -1，则退回“从收到这一行开始算”
        long pos = PlaybackPosition.get();
        if (packet.words != null && packet.wordStarts.length == slots.size()
                && packet.wordEnds.length == slots.size()) {
            long base = packet.wordStarts[0] > 0L ? packet.wordStarts[0] : 0L;
            // 位置与这一行起点偏差过大视为不可靠，退回相对排期
            boolean posOk = pos >= 0L && Math.abs(pos - base) < 30_000L;
            for (int i = 0; i < slots.size(); i++) {
                // 这个字唱完才炸
                long end = packet.wordEnds[i];
                if (end > base) {
                    long delay = posOk ? (end - pos) : (end - base);
                    scheduleSlot(slots.get(i), Math.max(0L, delay));
                }
            }
            return;
        }
        // 没有逐字时间信息：按原来的方式——用整行时长均分到每个字（拿不到行时长则固定间隔）
        Config cfg = config;
        long advance = cfg != null ? cfg.burstAdvanceMs() : 0L;
        long lineDuration = packet.lineEnd > packet.lineStart
                ? packet.lineEnd - packet.lineStart : 0L;
        if (lineDuration > 60_000L) {
            lineDuration = 0L;
        }
        long elapsed = 0L;
        if (pos >= 0L && packet.lineStart > 0L
                && Math.abs(pos - packet.lineStart) < 30_000L) {
            elapsed = Math.max(0L, pos - packet.lineStart);
        }
        if (lineDuration > 0L && slots.size() > 1) {
            long per = lineDuration / slots.size();
            for (int i = 0; i < slots.size(); i++) {
                long delay = Math.max(0L, per * (i + 1) - advance - elapsed);
                scheduleSlot(slots.get(i), delay);
            }
        } else {
            long step = cfg != null ? cfg.burstIntervalMs() : 330L;
            for (int i = 0; i < slots.size(); i++) {
                long delay = Math.max(0L, step * (i + 1) - advance);
                scheduleSlot(slots.get(i), delay);
            }
        }
    }

    private void scheduleSlot(final Slot slot, long delayMs) {
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (slots.contains(slot) && !slot.exploded && isAttachedToWindow()) {
                    burstGlyph(slot);
                }
            }
        }, delayMs);
    }

    // ------------------------------------------------------------------
    // 方案二：逐字跟唱时间轴
    // ------------------------------------------------------------------

    private void burstGlyph(Slot slot) {
        if (slot == null || slot.exploded || slot.burstDone) {
            return;
        }
        slot.burstDone = true;
        if (config != null) {
            float density = Math.max(0.5f, config.burstDensity());
            int base = slot.width > dp(30f)
                    ? Math.min(500, config.maxParticles()) : 140;
            int budget = (int) Math.min((float) config.maxParticles(),
                    Math.max(1f, base * density / 10f));
            spawnBurst(slot.x, slot.x + slot.width, config, budget);
        }
        invalidate();
    }

    private void burstAllSlots() {
        // 停止/暂停时立刻阻止新粒子按进度炸出
        if (!PlaybackGate.isPlaying()) {
            return;
        }
        List<Slot> copy = new ArrayList<>(slots);
        for (int i = 0; i < copy.size(); i++) {
            Slot slot = copy.get(i);
            if (!slot.exploded && !slot.burstDone) {
                burstGlyph(slot);
            }
        }
    }

    /** 整句唱完一起炸：无视已炸标记，把整句所有字一次性强行炸成粒子。 */
    private void burstWholeLine() {
        // 停止/暂停时立刻阻止新粒子按进度炸出
        if (!PlaybackGate.isPlaying()) {
            return;
        }
        if (config == null || slots.isEmpty()) {
            return;
        }
        List<Slot> copy = new ArrayList<>(slots);
        float density = Math.max(0.5f, config.burstDensity());
        for (int i = 0; i < copy.size(); i++) {
            Slot slot = copy.get(i);
            if (slot == null || slot.text.length() == 0) {
                continue;
            }
            int base = slot.width > dp(30f)
                    ? Math.min(500, config.maxParticles()) : 140;
            int budget = (int) Math.min((float) config.maxParticles(),
                    Math.max(1f, base * density / 10f));
            spawnBurst(slot.x, slot.x + slot.width, config, budget);
            slot.burstDone = true;
        }
        invalidate();
    }

    private void refreshBurstMask() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || !isBurstMode()) {
            return;
        }
        int bw = Math.max(1, Math.round(w * FX_SCALE));
        int bh = Math.max(1, Math.round(h * FX_SCALE));
        if (burstMask == null || burstMask.getWidth() != bw
                || burstMask.getHeight() != bh) {
            releaseBurstMask();
            try {
                burstMask = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                burstMaskCanvas = new Canvas(burstMask);
                // 画布缩放：歌词按全屏坐标绘制，落进半分辨率位图
                burstMaskCanvas.scale(FX_SCALE, FX_SCALE);
            } catch (Throwable t) {
                XLog.e("burst mask alloc failed: " + t);
                releaseBurstMask();
                return;
            }
        }
        burstMask.eraseColor(Color.TRANSPARENT);
        maskPaint.setTextSize(textPaint.getTextSize());
        maskPaint.setTypeface(textPaint.getTypeface());
        maskPaint.setFakeBoldText(textPaint.isFakeBoldText());
        maskPaint.setTextScaleX(textPaint.getTextScaleX());
        maskPaint.setLetterSpacing(textPaint.getLetterSpacing());
        maskPaint.setColor(Color.WHITE);
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (!slot.exploded && slot.text.length() > 0) {
                burstMaskCanvas.drawText(slot.text, slot.x, slot.y, maskPaint);
            }
        }
    }

    private void releaseBurstMask() {
        if (burstMask != null) {
            burstMask.recycle();
            burstMask = null;
        }
        burstMaskCanvas = null;
    }

    /** 一次爆裂：单算法或按组合配置分发给多个算法各生成一批粒子。 */
    private void spawnBurst(float left, float right, Config cfg, int budget) {
        // 停止/暂停时立刻阻止新粒子按进度炸出
        if (!PlaybackGate.isPlaying()) {
            return;
        }
        if (cfg == null || cfg.burstDensity() <= 0f) {
            return;
        }
        refreshBurstMask();
        if (burstMask == null) {
            return;
        }
        float centerX = (left + right) / 2f + tiltOffX;
        float centerY = baselineY + tiltOffY;
        int[] algos = cfg.comboAlgorithms();
        int single = algos.length == 1 ? algos[0] : cfg.burstAlgorithm();
        if (algos.length <= 1) {
            spawnBurstOne(single, centerX, centerY, left, right, cfg, budget);
            return;
        }
        int k = algos.length;
        if (cfg.comboMode() == 1) {
            // 各自足量：每种效果都按完整密度生成（粒子数显著增加）
            for (int i = 0; i < k; i++) {
                spawnBurstOne(algos[i], centerX, centerY, left, right, cfg,
                        Math.max(1, budget));
            }
        } else {
            // 平分粒子：每种效果的密度 = 密度设置 ÷ 已选效果数
            // （budget 已按密度换算成粒子数，等分即等价于按密度档位均摊）
            int per = Math.max(1, Math.round(budget / (float) k));
            for (int i = 0; i < k; i++) {
                spawnBurstOne(algos[i], centerX, centerY, left, right, cfg, per);
            }
        }
    }

    private void spawnBurstOne(int algorithm, float centerX, float centerY,
                               float left, float right, Config cfg, int budget) {
        // 边界转换到半分辨率遮罩坐标
        int x0 = Math.max(0, Math.round(((int) left - 4) * FX_SCALE));
        int x1 = Math.min(burstMask.getWidth() - 1, Math.round(((int) right + 4) * FX_SCALE));
        int y0 = Math.max(0, Math.round((baselineY - (int) textPaint.getTextSize() - 4) * FX_SCALE));
        int y1 = Math.min(burstMask.getHeight() - 1, Math.round((baselineY + 4) * FX_SCALE));
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        float density = Math.max(0.5f, cfg.burstDensity());
        if (algorithm == Config.BURST_ALGO_CONSTELLATION) {
            // 星座不参与平分：始终生成完整数量的星点，否则星点太少连不成线
            budget = Math.max(2, cfg.constNodes());
        }
        int step = Math.max(1, Math.round((11f - density) * FX_SCALE));
        float lifeBase = cfg.burstLifeS();
        float speedBase = cfg.burstSpeed();
        float fontPx = textPaint.getTextSize();
        int spawned = 0;
        int constGroup = 0;
        for (int y = y0; y <= y1; y += step) {
            for (int x = x0; x <= x1; x += step) {
                if (particles.size() >= cfg.maxParticles()) {
                    return;
                }
                if (spawned >= budget) {
                    return;
                }
                int px;
                try {
                    px = burstMask.getPixel(x, y);
                } catch (Throwable t) {
                    return;
                }
                if ((px >>> 24) < 90) {
                    continue;
                }
                // 遮罩坐标 -> 整屏坐标
                float sx = x / FX_SCALE + tiltOffX;
                float sy = y / FX_SCALE + tiltOffY;
                Particle p = new Particle();
                p.x = sx;
                p.y = sy;
                p.prevX = sx;
                p.prevY = sy;
                p.firework = true;
                p.seed = (float) Math.random() * 1000f;
                p.color = colorAt(sx, cfg);

                float speedScale = (float) Math.pow(Math.random(), 0.62);
                float speed = speedBase * (0.5f + 1.15f * speedScale);
                float jitter = (float) (Math.random() + Math.random() - 1.0);
                float retention = Math.max(0.05f, Math.min(0.999f,
                        0.998f - 0.001f * cfg.burstDrag()));
        p.drag = Math.max(0.05f, Math.min(0.999f,
                        retention + 0.018f * (float) Math.random()));
                p.gravity = cfg.burstGravity() * (0.5f + (float) Math.random());
                p.size = cfg.burstSize() * (0.55f + 0.9f * (float) Math.random());
                p.sizeScale = 0.85f + 0.3f * (float) Math.random();  // ±15% 随机大小
                p.rot = (float) (Math.random() * Math.PI * 2.0);
                p.maxLife = Math.max(0.25f,
                        lifeBase * (0.55f + 0.85f * (float) Math.random()));
                p.life = p.maxLife;

                p.algo = algorithm;
                p.cx = centerX;
                p.cy = centerY;
                float angle;
                if (algorithm == Config.BURST_ALGO_GLYPH) {
                    float dx = sx - centerX;
                    float dy = sy - centerY;
                    float dist = (float) Math.sqrt(dx * dx + dy * dy);
                    if (dist < 0.5f) {
                        angle = (float) (Math.random() * Math.PI * 2.0);
                    } else {
                        angle = (float) Math.atan2(dy / dist, dx / dist)
                                + jitter * 0.65f;
                    }
                    p.vx = (float) (Math.cos(angle) * speed);
                    p.vy = (float) (Math.sin(angle) * speed * 0.92f);
                } else if (algorithm == Config.BURST_ALGO_HEART) {
                    float t = (float) (Math.random() * Math.PI * 2.0);
                    float hx = 16f * (float) Math.pow(Math.sin(t), 3.0);
                    float hy = 13f * (float) Math.cos(t)
                            - 5f * (float) Math.cos(2f * t)
                            - 2f * (float) Math.cos(3f * t)
                            - (float) Math.cos(4f * t);
                    float scale = Math.max(0.5f, fontPx / 18f);
                    p.x = centerX + hx * scale;
                    p.y = centerY - hy * scale;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    angle = (float) Math.atan2(-hy, hx) + jitter * 0.55f;
                    p.vx = (float) (Math.cos(angle) * speed);
                    p.vy = (float) (Math.sin(angle) * speed * 0.92f);
                } else if (algorithm == Config.BURST_ALGO_RING) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    float radius = Math.max(0.3f, fontPx) * 0.28f;
                    p.x = centerX + (float) Math.cos(angle) * radius;
                    p.y = centerY + (float) Math.sin(angle) * radius;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = (float) (Math.cos(angle) * speed);
                    p.vy = (float) (Math.sin(angle) * speed * 0.92f);
                } else if (algorithm == Config.BURST_ALGO_SPIRAL) {
                    float f = (float) Math.random();
                    float turns = 2.6f;
                    float theta = f * turns * (float) Math.PI * 2.0f;
                    float radius = Math.max(0.15f, fontPx * 0.5f * f);
                    p.x = centerX + (float) Math.cos(theta) * radius;
                    p.y = centerY + (float) Math.sin(theta) * radius;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    float tangentX = (float) -Math.sin(theta);
                    float tangentY = (float) Math.cos(theta);
                    float radialX = (float) Math.cos(theta);
                    float radialY = (float) Math.sin(theta);
                    p.vx = tangentX * speed * 1.15f + radialX * speed * 0.22f;
                    p.vy = tangentY * speed * 1.15f + radialY * speed * 0.22f;
                } else if (algorithm == Config.BURST_ALGO_DOUBLE) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (Math.cos(angle) * speed);
                    p.vy = (float) (Math.sin(angle) * speed * 0.92f);
                    p.phase = 0.42f + (float) Math.random() * 0.16f;
                } else if (algorithm == Config.BURST_ALGO_NOTES) {
                    p.forcedShape = ParticleShape.NOTE;
                    angle = (float) (-Math.PI / 2.0
                            + (Math.random() - 0.5) * 1.3f);
                    p.vx = (float) (Math.cos(angle) * speed * 0.7f);
                    p.vy = (float) (Math.sin(angle) * speed * 0.7f);
                    p.gravity = -22f;
                    p.maxLife = Math.max(0.4f, lifeBase * (0.9f + (float) Math.random()));
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_CONSTELLATION) {
                    // 固定规则：单星座 3~12 个点（随粒子密度缩放）
                    float dens = Math.max(0.1f, cfg.burstDensity());
                    int pts = Math.round(12f * dens / 10f);
                    budget = Math.max(3, Math.min(12, pts));
                    float spread = Math.max(110f, fontPx * 4.4f
                            * (cfg.constSpreadPct() / 100f));
                    p.tx = centerX + ((float) Math.random() - 0.5f) * 2f * spread;
                    p.ty = centerY + ((float) Math.random() - 0.5f) * spread * 2.0f
                            - fontPx * 0.4f;
                    angle = (float) Math.atan2(p.ty - p.y, p.tx - p.x);
                    p.vx = (float) (Math.cos(angle) * speed * 0.35f);
                    p.vy = (float) (Math.sin(angle) * speed * 0.35f);
                    p.gravity = 0f;
                    p.drag = 0.996f;
                    p.maxLife = Math.max(0.5f, lifeBase * (1.5f + (float) Math.random()));
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_FIREFLY) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (Math.cos(angle) * speed * 0.22f);
                    p.vy = (float) (Math.sin(angle) * speed * 0.22f);
                    p.gravity = 0f;
                    p.drag = 0.998f;
                    p.phase = (float) Math.random() * 1000f;
                    p.maxLife = Math.max(0.5f, lifeBase * (1.4f + (float) Math.random()));
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_SAKURA) {
                    p.forcedShape = ParticleShape.SAKURA;
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (Math.cos(angle) * speed * 0.35f);
                    p.vy = (float) (Math.sin(angle) * speed * 0.2f);
                    p.gravity = 26f;
                    p.drag = 0.997f;
                    p.phase = (float) (Math.random() * Math.PI * 2.0);
                    p.maxLife = Math.max(0.5f, lifeBase * (1.2f + (float) Math.random() * 0.8f));
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_BLACKHOLE) {
                    angle = (float) Math.atan2(centerY - p.y, centerX - p.x)
                            + (float) (Math.random() - 0.5f) * 0.5f;
                    p.vx = (float) (Math.cos(angle) * speed * 1.25f);
                    p.vy = (float) (Math.sin(angle) * speed * 1.25f);
                    p.gravity = 0f;
                    p.drag = 0.999f;
                } else if (algorithm == Config.BURST_ALGO_SLINGSHOT) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (-Math.sin(angle) * speed * 1.25f
                            + Math.cos(angle) * speed * 0.25f);
                    p.vy = (float) (Math.cos(angle) * speed * 1.25f
                            + Math.sin(angle) * speed * 0.25f);
                    p.gravity = 0f;
                    p.drag = 0.999f;
                } else if (algorithm == Config.BURST_ALGO_METEOR) {
                    p.x = centerX + ((float) Math.random() - 0.5f) * fontPx * 3f;
                    p.y = centerY - fontPx * (1.2f + (float) Math.random() * 1.8f);
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = ((float) Math.random() - 0.5f) * speed * 0.25f;
                    p.vy = speed * 1.15f;
                    p.gravity = 120f;
                    p.drag = 0.999f;
                } else if (algorithm == Config.BURST_ALGO_RIPPLE) {
                    float f = (float) Math.random();
                    float radius = Math.max(4f, fontPx * 0.2f) * (0.4f + f * 2.4f);
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.x = centerX + (float) Math.cos(angle) * radius;
                    p.y = centerY + (float) Math.sin(angle) * radius * 0.6f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = (float) (Math.cos(angle) * speed * 0.8f);
                    p.vy = (float) (Math.sin(angle) * speed * 0.5f);
                    p.gravity = 0f;
                    p.drag = 0.995f;
                } else if (algorithm == Config.BURST_ALGO_PIXEL) {
                    p.forcedShape = ParticleShape.PIXEL;
                    angle = (float) ((Math.floor(Math.random() * 8f)) * Math.PI / 4.0
                            + (Math.random() - 0.5) * 0.1f);
                    p.vx = (float) (Math.cos(angle) * speed * 1.05f);
                    p.vy = (float) (Math.sin(angle) * speed * 1.05f);
                    p.gravity = 0f;
                    p.drag = 0.992f;
                } else if (algorithm == Config.BURST_ALGO_INK) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (Math.cos(angle) * speed * 0.45f);
                    p.vy = (float) (Math.sin(angle) * speed * 0.45f);
                    p.size *= 1.9f;
                    p.gravity = 0f;
                    p.drag = 0.985f;
                    p.maxLife = Math.max(0.5f, lifeBase * (1.3f + (float) Math.random() * 0.8f));
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_LIGHTNING) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (Math.cos(angle) * speed * 1.8f);
                    p.vy = (float) (Math.sin(angle) * speed * 1.8f);
                    p.gravity = 0f;
                    p.drag = 0.997f;
                } else if (algorithm == Config.BURST_ALGO_PULSE) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (Math.cos(angle) * speed * 0.9f);
                    p.vy = (float) (Math.sin(angle) * speed * 0.9f);
                    p.gravity = 0f;
                    p.drag = 0.998f;
                    p.phase = (float) (Math.random() * Math.PI * 2.0);
                } else if (algorithm == Config.BURST_ALGO_KALEIDO) {
                    float baseAng = (float) (Math.random() * Math.PI * 2.0);
                    int sector = spawned % 6;
                    angle = baseAng + sector * (float) (Math.PI / 3.0);
                    float rad = Math.max(2f, fontPx * (0.3f + (float) Math.random() * 0.8f));
                    p.x = centerX + (float) Math.cos(angle) * rad;
                    p.y = centerY + (float) Math.sin(angle) * rad;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = (float) Math.cos(angle) * speed * 0.75f;
                    p.vy = (float) Math.sin(angle) * speed * 0.75f;
                    p.gravity = 0f;
                    p.drag = 0.995f;
                } else if (algorithm == Config.BURST_ALGO_GALAXY) {
                    int arm = spawned % 2;
                    float t = (float) Math.random();
                    float radius = Math.max(3f, fontPx * (0.3f + t * 1.5f));
                    float theta = arm * (float) Math.PI + t * 4.4f;
                    p.x = centerX + (float) Math.cos(theta) * radius;
                    p.y = centerY + (float) Math.sin(theta) * radius * 0.55f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    float v = speed * (0.55f - t * 0.3f);
                    p.vx = (float) -Math.sin(theta) * v;
                    p.vy = (float) Math.cos(theta) * v * 0.55f;
                    p.gravity = 0f;
                    p.drag = 0.999f;
                } else if (algorithm == Config.BURST_ALGO_TORNADO) {
                    float t = (float) Math.random();
                    float radius = Math.max(2f, fontPx * (0.55f - t * 0.45f));
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.x = centerX + (float) Math.cos(angle) * radius;
                    p.y = centerY + fontPx * 0.5f - t * fontPx * 1.5f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = (float) -Math.sin(angle) * speed * 0.9f;
                    p.vy = -speed * (0.25f + t * 0.55f);
                    p.gravity = -20f;
                    p.drag = 0.996f;
                } else if (algorithm == Config.BURST_ALGO_FLAME) {
                    angle = (float) (-Math.PI / 2.0 + (Math.random() - 0.5) * 0.9f);
                    p.vx = (float) Math.cos(angle) * speed * 0.35f;
                    p.vy = (float) Math.sin(angle) * speed * 0.55f;
                    p.gravity = -70f;
                    p.drag = 0.994f;
                    p.phase = (float) (Math.random() * Math.PI * 2.0);
                    p.maxLife = Math.max(0.4f, lifeBase * (0.7f + (float) Math.random() * 0.5f));
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_MAGNETIC) {
                    float theta = (float) (Math.random() * Math.PI * 2.0);
                    float r0 = fontPx * 2.2f;
                    float r = Math.max(4f, r0 * (float) Math.pow(Math.sin(theta), 2));
                    p.x = centerX + (float) Math.sin(theta) * r;
                    p.y = centerY + (float) Math.cos(theta) * r;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = (float) Math.cos(theta) * speed * 0.6f;
                    p.vy = (float) -Math.sin(theta) * speed * 0.6f;
                    p.gravity = 0f;
                    p.drag = 0.998f;
                } else if (algorithm == Config.BURST_ALGO_SPHERE3D) {
                    float u = (float) (Math.random() * 2.0 - 1.0);
                    float v = (float) (Math.random() * Math.PI * 2.0);
                    float rr = Math.max(8f, fontPx * 1.1f);
                    float s3x = (float) Math.sqrt(1f - u * u) * (float) Math.cos(v);
                    float s3z = (float) Math.sqrt(1f - u * u) * (float) Math.sin(v);
                    p.tx = s3x * rr;
                    p.ty = u * rr;
                    p.tz = s3z * rr;
                    p.ang = 0f;
                    p.x = centerX + p.tx;
                    p.y = centerY + p.ty * 0.85f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = 0f;
                    p.vy = 0f;
                    p.gravity = 0f;
                    p.drag = 1f;
                    p.maxLife = Math.max(0.5f, lifeBase * 1.4f);
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_SWARM) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    float rad = Math.max(2f, fontPx * (0.2f + (float) Math.random() * 0.6f));
                    p.x = centerX + (float) Math.cos(angle) * rad;
                    p.y = centerY + (float) Math.sin(angle) * rad;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = (float) Math.cos(angle) * speed * 0.5f;
                    p.vy = (float) Math.sin(angle) * speed * 0.5f;
                    p.gravity = 0f;
                    p.drag = 0.99f;
                    p.maxLife = Math.max(0.5f, lifeBase * 1.3f);
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_MATRIX) {
                    p.forcedShape = ParticleShape.TEXT;
                    p.x = centerX + ((float) Math.random() - 0.5f) * fontPx * 3f;
                    p.y = centerY - fontPx * (0.6f + (float) Math.random() * 1.4f);
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = 0f;
                    p.vy = speed * (0.25f + (float) Math.random() * 0.4f);
                    p.gravity = 30f;
                    p.drag = 1f;
                    p.maxLife = Math.max(0.6f, lifeBase * (1.2f + (float) Math.random()));
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_CONFETTI) {
                    p.forcedShape = ParticleShape.PIXEL;
                    p.x = centerX + ((float) Math.random() - 0.5f) * fontPx * 2f;
                    p.y = centerY - fontPx * 0.3f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    angle = (float) (-Math.PI / 2.0 + (Math.random() - 0.5) * 2.2f);
                    p.vx = (float) Math.cos(angle) * speed * (0.3f + (float) Math.random() * 0.5f);
                    p.vy = (float) Math.sin(angle) * speed * 0.5f;
                    p.gravity = 150f;
                    p.drag = 0.995f;
                    p.sizeScale = 1.2f;
                    p.maxLife = Math.max(0.8f, lifeBase * 1.5f);
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_SHOCKWAVE) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    float rad = Math.max(1f, fontPx * 0.12f);
                    p.x = centerX + (float) Math.cos(angle) * rad;
                    p.y = centerY + (float) Math.sin(angle) * rad * 0.7f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = (float) Math.cos(angle) * speed * 2.2f;
                    p.vy = (float) Math.sin(angle) * speed * 2.2f * 0.7f;
                    p.gravity = 0f;
                    p.drag = 0.985f;
                    p.maxLife = Math.max(0.4f, lifeBase * 0.6f);
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_LIGHTPAINT) {
                    p.phase = (float) (Math.random() * Math.PI * 2.0);
                    p.ang = (float) (0.6f + Math.random() * 1.2f);
                    p.x = centerX + (float) Math.sin(p.phase) * fontPx * 2.4f;
                    p.y = centerY + (float) Math.sin(p.phase * 1.7f) * fontPx * 1.2f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = 0f;
                    p.vy = 0f;
                    p.gravity = 0f;
                    p.drag = 1f;
                    p.maxLife = Math.max(0.8f, lifeBase * 1.6f);
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_QUANTUM) {
                    p.x = centerX + ((float) Math.random() - 0.5f) * fontPx * 2.4f;
                    p.y = centerY + ((float) Math.random() - 0.5f) * fontPx * 1.2f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = ((float) Math.random() - 0.5f) * speed * 0.2f;
                    p.vy = ((float) Math.random() - 0.5f) * speed * 0.2f;
                    p.gravity = 0f;
                    p.drag = 0.99f;
                    p.phase = (float) (Math.random() * Math.PI * 2.0);
                } else if (algorithm == Config.BURST_ALGO_NEON) {
                    p.forcedShape = ParticleShape.NEON;
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) Math.cos(angle) * speed * 1.4f;
                    p.vy = (float) Math.sin(angle) * speed * 1.4f;
                    p.gravity = 0f;
                    p.drag = 0.998f;
                    p.sizeScale = 1.6f;
                } else if (algorithm == Config.BURST_ALGO_DROPLET) {
                    p.x = centerX + ((float) Math.random() - 0.5f) * fontPx * 2.2f;
                    p.y = centerY - fontPx * 0.2f;
                    p.prevX = p.x;
                    p.prevY = p.y;
                    p.vx = ((float) Math.random() - 0.5f) * speed * 0.12f;
                    p.vy = speed * 0.1f;
                    p.gravity = 420f;
                    p.drag = 0.999f;
                    p.maxLife = Math.max(0.6f, lifeBase * 1.2f);
                    p.life = p.maxLife;
                } else if (algorithm == Config.BURST_ALGO_REWIND) {
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) Math.cos(angle) * speed;
                    p.vy = (float) Math.sin(angle) * speed * 0.9f;
                    p.baseVx = p.vx;
                    p.baseVy = p.vy;
                    p.gravity = 0f;
                    p.drag = 0.995f;
                    p.maxLife = Math.max(0.6f, lifeBase * 1.8f);
                    p.life = p.maxLife;
                } else {
                    // 默认球形烟花：方向均匀分布，速度带钟形随机。
                    angle = (float) (Math.random() * Math.PI * 2.0);
                    p.vx = (float) (Math.cos(angle) * speed);
                    p.vy = (float) (Math.sin(angle) * speed * 0.92f);
                }
                // 拖尾方向固定为出生时的运动方向（反方向），不随重力翻转
                float tsp = (float) Math.sqrt(p.vx * p.vx + p.vy * p.vy);
                if (tsp > 0.5f) {
                    p.trailDx = -p.vx / tsp;
                    p.trailDy = -p.vy / tsp;
                    p.trailSpeed = tsp;
                }
                particles.add(p);
                spawned++;
            }
        }
    }

    /** 当前生效的调色板：专辑主色主题开启且拿到统一色时用它（单色，不做渐变），否则用自定义配色。 */
    private int[] activeColors(Config cfg) {
        if (cfg != null && cfg.albumThemeEnabled()) {
            int c = AlbumPalette.color();
            if ((c >>> 24) != 0) {
                int solid = c | 0xFF000000;
                return new int[]{solid, solid};   // 同色两段 → 渲染为纯色
            }
        }
        return cfg != null ? cfg.colors() : null;
    }

    private int colorAt(float x, Config cfg) {
        int[] colors = activeColors(cfg);
        if (colors == null || colors.length == 0) {
            return 0xFFFF4D6D;
        }
        float offset = FlowShader.offset(cfg.flowSpeed());
        float phase = ((x - offset) % FlowShader.SPAN + FlowShader.SPAN) % FlowShader.SPAN;
        float k = phase / FlowShader.SPAN;
        int index = (int) (k * colors.length);
        if (index >= colors.length) {
            index = colors.length - 1;
        }
        return colors[index];
    }

    private void drawParticles(Canvas canvas, Config cfg) {
        if (particles.isEmpty()) {
            lastParticleNanos = 0L;
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (lastParticleNanos == 0L) {
            lastParticleNanos = now;
            return;
        }
        float dt = Math.min(0.1f, (now - lastParticleNanos) / 1000f);
        lastParticleNanos = now;
        float seconds = now / 1000f;
        // 阶段一：并行物理更新（就地更新，不压实）。最多用一半核心；粒子少时串行。
        int n = particles.size();
        int w = getWidth();
        int h = getHeight();
        // 整屏吹风向量（按风开关/风速/风向，每帧算一次，工作线程复用）
        final float windVx;
        final float windVy;
        if (cfg != null && cfg.windEnabled()) {
            double rad = Math.toRadians(cfg.windAngle());
            float spd = cfg.windSpeed() * 8f;   // 0..100 -> 0..800 px/s
            windVx = (float) (Math.cos(rad) * spd);
            windVy = (float) (Math.sin(rad) * spd);
        } else {
            windVx = 0f;
            windVy = 0f;
        }
        // 物理更新直接在当前（渲染）线程做：粒子数学很简单，1600 颗也只有零点几毫秒，
        // 而每帧 CountDownLatch 等 worker 线程在线程调度繁忙的机器上反而会卡住 UI 线程
        // （实测能把帧率拖到 30fps 左右），所以这里不再并行。
        for (int i = 0; i < n; i++) {
            updateParticle(particles.get(i), dt, seconds, w, h, cfg, windVx, windVy);
        }
        // 阶段二：绘制存活粒子 + 就地压实删除死亡粒子（渲染线程，读已更新好的粒子）
        // 粒子与歌词分离：绘制时把粒子层平移到自定义位置
        int saveSep = 0;
        if (cfg != null && cfg.particleSeparate() && baselineY > 0f) {
            saveSep = canvas.save();
            float dx = cfg.particleXPercent() / 100f * w - w / 2f;
            float dy = cfg.particleYPercent() / 100f * h - baselineY;
            canvas.translate(dx, dy);
        }
        int write = 0;
        for (int i = 0; i < particles.size(); i++) {
            Particle p = particles.get(i);
            if (p.life <= 0f) {
                continue; // 死亡，跳过并在末尾压缩删除
            }
            particles.set(write, p); // 就地压实：存活粒子依次前移到 write
            write++;
            // 可选 3D 旋转：绕粒子中心做横/纵轴缩放，模拟立体翻转
            int save3d = 0;
            if (cfg != null && cfg.particle3dEnabled()) {
                double t = seconds * 1.8 + (double) p.seed;
                float sx = Math.max(0.12f, (float) Math.abs(Math.cos(t)));
                float sy = Math.max(0.12f, (float) Math.abs(Math.cos(t * 0.63 + 1.3)));
                save3d = canvas.save();
                canvas.translate(p.x, p.y);
                canvas.scale(sx, sy);
                canvas.translate(-p.x, -p.y);
            }
            float k = p.life / p.maxLife;
            int shp = shapeFor(p);
            // 可选拖尾：在粒子身后画一条逐渐变淡的尾迹（粗细与粒子一致）
            if (cfg != null && cfg.particleTrail()) {
                drawTrail(canvas, p, cfg, k);
            }
            if (p.firework) {
                float flicker = 0.72f + 0.28f * sinTable(seconds * 13.0f + p.seed * 17.0f);
                int alpha = (int) (255f * Math.min(1f, fastSqrt(k)) * flicker);
                particlePaint.setColor(particleColor(p.color, cfg, alpha));
                float width = Math.max(0.7f, p.size * (0.55f + 0.45f * k)) * p.sizeScale;
                if (particleSprite != null) {
                    drawSprite(canvas, p, cfg.particleSpriteSize());
                } else if (shp != ParticleShape.CIRCLE) {
                    particlePaint.setStyle(Paint.Style.FILL);
                    particlePaint.setStrokeWidth(0f);
                    ParticleShape.draw(canvas, p.x, p.y, shapeRadius(shp, width),
                            shp, ((p.seed * 53f) % 360f) + spinDeg(p, seconds), particlePaint);
                } else {
                    particlePaint.setStyle(Paint.Style.STROKE);
                    particlePaint.setStrokeWidth(width);
                    canvas.drawLine(p.prevX, p.prevY, p.x, p.y, particlePaint);
                    particlePaint.setStyle(Paint.Style.FILL);
                    particlePaint.setStrokeWidth(0f);
                    ParticleShape.draw(canvas, p.x, p.y, Math.max(0.6f, width * 0.38f),
                            shp, ((p.seed * 53f) % 360f) + spinDeg(p, seconds), particlePaint);
                }
            } else {
                int alpha = (int) (255f * Math.min(1f, fastSqrt(k)));
                particlePaint.setColor(particleColor(p.color, cfg, alpha));
                float radius = Math.max(0.8f, p.size * (0.5f + 0.5f * k)) * p.sizeScale;
                if (particleSprite != null) {
                    drawSprite(canvas, p, cfg.particleSpriteSize());
                } else {
                    particlePaint.setStyle(Paint.Style.FILL);
                    particlePaint.setStrokeWidth(0f);
                    ParticleShape.draw(canvas, p.x, p.y, shapeRadius(shp, radius),
                            shp, ((p.seed * 53f) % 360f) + spinDeg(p, seconds), particlePaint);
                }
            }
            if (save3d != 0) {
                canvas.restoreToCount(save3d);
            }
        }
        // 压缩：删除 write 之后的死亡尾部
        if (write < particles.size()) {
            for (int i = particles.size() - 1; i >= write; i--) {
                particles.remove(i);
            }
        }
        // 星座连线：只在同一星座组内连最近的 N 个点
        if (cfg != null && particles.size() > 1) {
            float dn = getResources().getDisplayMetrics().density;
            float dmax = cfg.constLinkDistDp() * dn;
            float dmax2 = dmax * dmax;
            float dSoft = dmax * 0.65f;
            int count = 0;
            Particle[] pc = new Particle[150];
            for (int i = 0; i < particles.size() && count < pc.length; i++) {
                Particle q = particles.get(i);
                if (q.algo != Config.BURST_ALGO_CONSTELLATION || q.life <= 0f) {
                    continue;
                }
                if (!q.stage2 && (q.vx * q.vx + q.vy * q.vy) > 900f) {
                    continue;
                }
                pc[count++] = q;
            }
            if (count > 1) {
                int linkCount = cfg.constLinks();
                int alphaBase = (int) (255f * cfg.constOpacityPct() / 100f);
                float fadeS = Math.max(0.05f, cfg.constFadeMs() / 1000f);
                particlePaint.setStyle(Paint.Style.STROKE);
                particlePaint.setStrokeWidth(1.0f * dn);
                int edges = 0;
                int lastAlpha = 0;
                for (int i = 0; i < count; i++) {
                    Particle a = pc[i];
                    int[] nb = new int[]{-1, -1, -1};
                    float[] nd = new float[]{dmax2, dmax2, dmax2};
                    for (int j = 0; j < count; j++) {
                        if (i == j) {
                            continue;
                        }
                        Particle b = pc[j];
                        float ddx = a.x - b.x;
                        float ddy = a.y - b.y;
                        float dd = ddx * ddx + ddy * ddy;
                        for (int k = 0; k < 3; k++) {
                            if (dd < nd[k]) {
                                for (int m = 2; m > k; m--) {
                                    nd[m] = nd[m - 1];
                                    nb[m] = nb[m - 1];
                                }
                                nd[k] = dd;
                                nb[k] = j;
                                break;
                            }
                        }
                    }
                    for (int k = 0; k < linkCount; k++) {
                        int j = nb[k];
                        if (j <= i) {
                            continue;
                        }
                        float life = Math.min(a.life, pc[j].life);
                        float lifeFade = Math.min(1f, life / fadeS);
                        if (lifeFade <= 0.02f) {
                            continue;
                        }
                        float dist = (float) Math.sqrt(nd[k]);
                        float distFade = 1f;
                        if (dist > dSoft) {
                            distFade = Math.max(0f, 1f - (dist - dSoft)
                                    / Math.max(1f, dmax - dSoft));
                        }
                        int alpha = (int) (alphaBase * lifeFade * distFade);
                        if (alpha <= 4) {
                            continue;
                        }
                        particlePaint.setColor(particleColor(a.color, cfg, alpha));
                        canvas.drawLine(a.x, a.y, pc[j].x, pc[j].y, particlePaint);
                        edges++;
                        lastAlpha = alpha;
                    }
                }
                particlePaint.setStyle(Paint.Style.FILL);
            }
        }
        if (particles.isEmpty()) {
            lastParticleNanos = 0L;
            // 暂停/停止清词后，粒子自然消散完毕 → 通知宿主关闭
            if (pendingHide) {
                pendingHide = false;
                if (idleListener != null) {
                    // 不能在 onDraw 里同步 removeView，延后一帧再关闭
                    post(idleListener);
                }
            }
        }
        if (saveSep != 0) {
            canvas.restoreToCount(saveSep);
        }
    }

    /** 更新单个粒子物理（工作线程并行调用；只改自身字段，无共享写，线程安全）。 */
    private void updateParticle(Particle p, float dt, float seconds, int w, int h, Config cfg,
                                float windVx, float windVy) {
        p.life -= dt;
        float outMargin = Math.max(2f, p.size * 2f);
        // 粒子与歌词分离时，绘制有平移；越界按「渲染后的整屏坐标」判定，粒子才能跑满整屏
        float offX = 0f;
        float offY = 0f;
        if (cfg != null && cfg.particleSeparate() && baselineY > 0f) {
            offX = cfg.particleXPercent() / 100f * w - w / 2f;
            offY = cfg.particleYPercent() / 100f * h - baselineY;
        }
        boolean outOfBounds = p.x < -offX - outMargin || p.y < -offY - outMargin
                || p.x > (w - offX) + outMargin || p.y > (h - offY) + outMargin;
        if (p.life <= 0f || outOfBounds) {
            p.life = 0f;   // 标记死亡，渲染阶段跳过并压缩删除
            return;
        }
        if (touchActive && cfg != null && cfg.touchReactEnabled()) {
            repelFromTouch(p, dt);
        }
        if (p.firework) {
            int a = p.algo;
            if (a == Config.BURST_ALGO_DOUBLE) {
                if (!p.stage2 && p.life < p.maxLife * p.phase) {
                    p.stage2 = true;
                    float ang = (float) (Math.random() * Math.PI * 2.0);
                    float extra = Math.max(50f,
                            (float) Math.sqrt(p.vx * p.vx + p.vy * p.vy) * 0.9f);
                    p.vx += (float) Math.cos(ang) * extra;
                    p.vy += (float) Math.sin(ang) * extra;
                }
            } else if (a == Config.BURST_ALGO_BLACKHOLE) {
                float bdx = p.cx - p.x;
                float bdy = p.cy - p.y;
                float bd = (float) Math.sqrt(bdx * bdx + bdy * bdy);
                if (!p.stage2) {
                    float pull = 1500f * dt / (bd * 0.02f + 1f);
                    p.vx += bdx / (bd + 1f) * pull;
                    p.vy += bdy / (bd + 1f) * pull;
                    if (bd < Math.max(6f, p.size * 1.6f)) {
                        p.stage2 = true;
                        float sp2 = Math.max(140f,
                                (float) Math.sqrt(p.vx * p.vx + p.vy * p.vy) * 1.7f);
                        float ang = (float) (Math.random() * Math.PI * 2.0);
                        p.vx = (float) Math.cos(ang) * sp2;
                        p.vy = (float) Math.sin(ang) * sp2;
                    }
                }
            } else if (a == Config.BURST_ALGO_SLINGSHOT) {
                float sdx = p.cx - p.x;
                float sdy = p.cy - p.y;
                float sd = (float) Math.sqrt(sdx * sdx + sdy * sdy) + 1f;
                p.vx += sdx / sd * 320f * dt;
                p.vy += sdy / sd * 320f * dt;
            } else if (a == Config.BURST_ALGO_CONSTELLATION) {
                float cdx = p.tx - p.x;
                float cdy = p.ty - p.y;
                float cd2 = cdx * cdx + cdy * cdy;
                if (cd2 < 6f * 6f) {
                    p.x = p.tx;
                    p.y = p.ty;
                    p.vx = 0f;
                    p.vy = 0f;
                    p.stage2 = true;
                } else {
                    p.vx += cdx * 3.2f * dt;
                    p.vy += cdy * 3.2f * dt;
                    p.vx *= 0.99f;
                    p.vy *= 0.99f;
                }
            } else if (a == Config.BURST_ALGO_FIREFLY) {
                p.vx += (float) Math.sin(seconds * 1.3f + p.phase) * 30f * dt;
                p.vy += (float) Math.cos(seconds * 1.1f + p.phase) * 26f * dt;
            } else if (a == Config.BURST_ALGO_SAKURA) {
                p.vx += (float) Math.sin(seconds * 1.8f + p.phase) * 40f * dt;
            } else if (a == Config.BURST_ALGO_LIGHTNING) {
                if (!p.stage2 && p.life < p.maxLife * 0.62f) {
                    p.stage2 = true;
                    float sp2 = (float) Math.sqrt(p.vx * p.vx + p.vy * p.vy) * 1.05f;
                    float ang = (float) Math.atan2(p.vy, p.vx)
                            + (Math.random() < 0.5 ? -0.9f : 0.9f);
                    p.vx = (float) Math.cos(ang) * sp2;
                    p.vy = (float) Math.sin(ang) * sp2;
                }
            } else if (a == Config.BURST_ALGO_PULSE) {
                float pulse = 0.9f + 0.22f * (float) Math.abs(
                        Math.sin(seconds * 4.2f + p.phase));
                p.vx *= pulse;
                p.vy *= pulse;
            } else if (a == Config.BURST_ALGO_SPHERE3D) {
                p.ang += dt * 1.4f;
                float ca = (float) Math.cos(p.ang);
                float sa = (float) Math.sin(p.ang);
                float rx = p.tx * ca - p.tz * sa;
                float rz = p.tx * sa + p.tz * ca;
                float persp = 1f + rz / (Math.max(1f, textPaint.getTextSize()) * 4f);
                p.x = p.cx + rx * persp;
                p.y = p.cy + p.ty * 0.85f * persp;
                p.vx = 0f;
                p.vy = 0f;
            } else if (a == Config.BURST_ALGO_SWARM) {
                float ldx = swarmX - p.x;
                float ldy = swarmY - p.y;
                float ld = (float) Math.sqrt(ldx * ldx + ldy * ldy) + 1f;
                p.vx += ldx / ld * 140f * dt + swarmVx * 0.4f * dt;
                p.vy += ldy / ld * 140f * dt + swarmVy * 0.4f * dt;
                p.vx *= 0.995f;
                p.vy *= 0.995f;
            } else if (a == Config.BURST_ALGO_LIGHTPAINT) {
                p.phase += dt * p.ang;
                float fp = textPaint.getTextSize();
                p.x = p.cx + (float) Math.sin(p.phase) * fp * 2.4f;
                p.y = p.cy + (float) Math.sin(p.phase * 1.7f) * fp * 1.2f;
                p.vx = 0f;
                p.vy = 0f;
            } else if (a == Config.BURST_ALGO_QUANTUM) {
                if (Math.random() < dt * 3f) {
                    p.x += ((float) Math.random() - 0.5f) * 24f;
                    p.y += ((float) Math.random() - 0.5f) * 24f;
                }
            } else if (a == Config.BURST_ALGO_REWIND) {
                if (!p.stage2 && p.life < p.maxLife * 0.55f) {
                    p.stage2 = true;
                    p.vx = -p.baseVx * 1.3f;
                    p.vy = -p.baseVy * 1.3f;
                }
            }
            float damp = p.drag;
            p.vx *= damp;
            p.vy *= damp;
            p.vy += p.gravity * dt;
            p.prevX = p.x;
            p.prevY = p.y;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        } else {
            float wobble = sinTable(seconds * 2.1f + p.seed) * 5f;
            p.x += (p.vx + wobble) * dt;
            p.vy += 18f * dt;
            p.y += p.vy * dt;
            p.vx *= (1f - 0.55f * dt);
        }
        // 整屏吹风：以恒定风向量漂移所有粒子（风速/风向可调）
        if (windVx != 0f || windVy != 0f) {
            p.x += windVx * dt;
            p.y += windVy * dt;
        }
        // 流光拖尾：按「存在时间」等间隔记录位置历史（跟随真实运动轨迹）
        if (cfg != null && cfg.particleTrail()) {
            float interval = Math.max(20f, cfg.trailDurationMs() / 5f) / 1000f;
            p.thAcc += dt;
            if (p.thAcc >= interval) {
                p.thAcc = 0f;
                if (p.thn < 5) {
                    p.thx[p.thn] = p.x;
                    p.thy[p.thn] = p.y;
                    p.thn++;
                } else {
                    System.arraycopy(p.thx, 1, p.thx, 0, 4);
                    System.arraycopy(p.thy, 1, p.thy, 0, 4);
                    p.thx[4] = p.x;
                    p.thy[4] = p.y;
                }
            }
        }
    }

    /**
     * 网易云式滚动歌词：播放时三行静止；换句的瞬间做一次快速动画——
     * 旧主歌词上移缩小变成上一句，下一句放大上移变成主歌词。
     * 上下句与主歌词的间距用字体度量算成严格相等。
     */
    private void drawRollingLyrics(Canvas canvas, Config cfg) {
        if (drawText.isEmpty()) {
            return;
        }
        float mainPx = textPaint.getTextSize();
        if (mainPx <= 0f) {
            return;
        }
        final float subScale = 0.62f;
        float subPx = Math.max(dp(10f), mainPx * subScale);
        float gap = dp(cfg.subLyricGapDp());
        if (cfg.subTranslationEnabled()) {
            // 开启副歌词翻译时自动拉开主歌词与上下句的间距，避免翻译贴在一起
            gap += dp(cfg.subTransExtraGapDp());
            gap = Math.max(dp(2f), gap);   // 负值压缩时也不能压到重叠
        }
        // 副歌词固定 75% 透明度
        final int subAlpha = 191;
        // 间距：上句字形底边到主歌词字形顶边 = gap；主歌词字形底边到下句字形顶边 = gap
        float upperY = baselineY + mainGlyphTop - gap - subGlyphBottom;
        float lowerY = baselineY + mainGlyphBottom + gap - subGlyphTop;

        // 翻译字幕占用的垂直空间：主歌词翻译会挤开下一句，上一句翻译会抬高上一句
        float transPct = cfg.transSizePct() / 100f;
        float ofsYpx = cfg.transOffsetYDp() * dp(1f);
        float mainTs = Math.max(dp(8f), mainPx * transPct);
        float subTs = mainTs;   // 副歌词翻译与主歌词翻译同字号
        float mainExtra = translationText.isEmpty() ? 0f
                : Math.max(0f, mainTs * 1.85f + ofsYpx);
        float prevExtra = (cfg.subTranslationEnabled() && !translationPrev.isEmpty())
                ? Math.max(0f, subTs * 1.85f + ofsYpx) : 0f;
        float nextExtra = (cfg.subTranslationEnabled() && !translationNext.isEmpty())
                ? Math.max(0f, subTs * 1.85f + ofsYpx) : 0f;
        upperY -= prevExtra;
        lowerY += mainExtra;

        long now = SystemClock.uptimeMillis();
        // 换句动画：约 280ms，smoothstep 缓动（起止更顺滑）
        float raw = Math.min(1f, (now - lineAnimStart) / 280f);
        float t = raw * raw * (3f - 2f * raw);
        boolean anim = t < 1f;

        // 滚动列表式边缘渐隐：整块歌词画进图层，再把上下边缘用 DST_OUT 擦淡
        float blockTop = upperY - subPx * 2.2f;
        float blockBottom = lowerY + subPx * 1.2f + nextExtra;
        int fadeLayer = 0;
        if (cfg.edgeFadeEnabled()) {
            try {
                fadeLayer = canvas.saveLayer(0f, blockTop, getWidth(), blockBottom, null);
            } catch (Throwable ignored) {
                fadeLayer = 0;
            }
        }
        try {
            if (!anim) {
                // 静止：上一句（彩色）、主歌词（彩色+逐字染色）、下一句（白色）
                if (!prevLine.isEmpty()) {
                    drawRollingLine(canvas, prevLine, subPx, upperY, true, subAlpha, 1f, false,
                            cfg.subTranslationEnabled() ? translationPrev : "");
                }
                drawRollingLine(canvas, lyric, mainPx, baselineY, true, 255, sungProgress(), false,
                        translationText);
                if (!nextLine.isEmpty()) {
                    drawRollingLine(canvas, nextLine, subPx, lowerY, false, subAlpha, 0f, true,
                            cfg.subTranslationEnabled() ? translationNext : "");
                }
            } else {
                // 动画：旧主歌词（现在在 prevLine）从主位置缩到上句位置（彩色）
                if (!prevLine.isEmpty()) {
                    float y = baselineY + (upperY - baselineY) * t;
                    float size = mainPx + (subPx - mainPx) * t;
                    drawRollingLine(canvas, prevLine, size, y, true, subAlpha, 1f, false,
                            cfg.subTranslationEnabled() ? translationPrev : "");
                }
                // 新主歌词从下句位置放大上移到主位置（白色，不渐变；透明度 75%→100%）
                float y = lowerY + (baselineY - lowerY) * t;
                float size = subPx + (mainPx - subPx) * t;
                int mainA = (int) (subAlpha + (255 - subAlpha) * t);
                drawRollingLine(canvas, lyric, size, y, false, mainA, 0f, false, translationText);
                // 再下一句：后半段淡入到下方
                if (!nextLine.isEmpty() && t > 0.55f) {
                    int a = (int) (subAlpha * (t - 0.55f) / 0.45f);
                    if (a > 4) {
                        drawRollingLine(canvas, nextLine, subPx, lowerY, false, a, 0f, true,
                                cfg.subTranslationEnabled() ? translationNext : "");
                    }
                }
            }
        } finally {
            if (fadeLayer != 0) {
                float fadeH = Math.max(dp(10f), subPx * 2.2f);
                fadePaint.setXfermode(new android.graphics.PorterDuffXfermode(
                        android.graphics.PorterDuff.Mode.DST_OUT));
                fadePaint.setShader(new android.graphics.LinearGradient(
                        0f, blockTop, 0f, blockTop + fadeH,
                        0xFF000000, 0x00000000, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawRect(0f, blockTop, getWidth(), blockTop + fadeH, fadePaint);
                fadePaint.setShader(new android.graphics.LinearGradient(
                        0f, blockBottom - fadeH, 0f, blockBottom,
                        0x00000000, 0xFF000000, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawRect(0f, blockBottom - fadeH, getWidth(), blockBottom, fadePaint);
                fadePaint.setXfermode(null);
                fadePaint.setShader(null);
                canvas.restoreToCount(fadeLayer);
            }
        }
    }

    /** 这一句的播放进度 0..1（拿不到时间信息时按显示时长约 3 秒推进）。 */
    private float lineProgress() {
        long pos = PlaybackPosition.get();
        if (pos >= 0L && packet != null && packet.lineEnd > packet.lineStart) {
            float t = (pos - packet.lineStart) / (float) (packet.lineEnd - packet.lineStart);
            return Math.max(0f, Math.min(1f, t));
        }
        float t = (playClockMs - lineSetAtElapsed) / 3000f;
        return Math.max(0f, Math.min(1f, t));
    }

    /** 已唱宽度占整行的比例（逐字染色用）。没有字槽时退回整行进度。 */
    private float sungProgress() {
        if (slots.isEmpty()) {
            return lineProgress();
        }
        float total = 0f;
        float sung = 0f;
        for (int i = 0; i < slots.size(); i++) {
            Slot s = slots.get(i);
            total += s.width;
            sung += s.width * slotProgress(i, s);
        }
        return total > 0f ? Math.max(0f, Math.min(1f, sung / total)) : 0f;
    }

    /**
     * 画一行歌词（可缩放/淡出）。
     *
     * @param colored  true=彩色（白底 + 按 karaoke 比例填充渐变），false=纯白
     * @param alpha    0..255
     * @param karaoke  0..1 已唱比例（colored 时生效）
     */
    private void drawRollingLine(Canvas canvas, String text, float size, float y,
                                 boolean colored, int alpha, float karaoke, String translation) {
        drawRollingLine(canvas, text, size, y, colored, alpha, karaoke, false, translation);
    }

    private void drawRollingLine(Canvas canvas, String text, float size, float y,
                                 boolean colored, int alpha, float karaoke,
                                 boolean whiteTranslation, String translation) {
        if (text.isEmpty() || alpha <= 0) {
            return;
        }
        subPaint.setTextSize(size);
        int a = Math.min(255, Math.max(0, alpha));
        subPaint.setAlpha(a);
        float w = subPaint.measureText(text);
        float x = drawX + (textWidth - w) / 2f;
        float pad = dp(8f);
        if (x < pad) {
            x = pad;
        }
        if (x + w > getWidth() - pad) {
            x = getWidth() - pad - w;
        }
        float frac = colored ? Math.max(0f, Math.min(1f, karaoke)) : 0f;
        // 关键：白字和渐变字分区裁剪、互不重叠。
        // 之前先画满白字再叠渐变，字形抗锯齿边缘会透出白色，形成一圈细白描边。
        subPaint.setShader(null);
        if (!colored || frac < 1f) {
            int save = canvas.save();
            if (colored && frac > 0f) {
                // 只保留未唱部分（已唱区不画白字）
                canvas.clipRect(x + w * frac, y - size * 1.3f,
                        x + w + 4f, y + size * 0.5f);
            }
            subPaint.setColor((a << 24) | 0x00FFFFFF);
            canvas.drawText(text, x, y, subPaint);
            canvas.restoreToCount(save);
        }
        if (colored && frac > 0f && gradient != null) {
            int save = canvas.save();
            canvas.clipRect(x - 2f, y - size * 1.3f, x + w * frac, y + size * 0.5f);
            subPaint.setShader(gradient);
            subPaint.setAlpha(a);
            canvas.drawText(text, x, y, subPaint);
            canvas.restoreToCount(save);
        }
        subPaint.setShader(null);
        if (translation != null && !translation.isEmpty() && alpha > 8) {
            Config cfg = config;
            float pct = cfg == null ? 0.62f : cfg.transSizePct() / 100f;
            // 跟随主歌词翻译：统一用主歌词字号换算，副歌词变小时翻译不跟着缩
            float basePx = textPaint.getTextSize();
            float ts = Math.max(dp(8f), basePx * pct);
            translationPaint.setTextSize(ts);
            int color = 0xFFFFFFFF;
            try {
                int[] colors = activeColors(cfg);
                if (colors != null && colors.length > 0) {
                    color = colors[0];
                }
            } catch (Throwable ignored) {
            }
            int a2 = Math.min(255, Math.max(0, alpha));
            translationPaint.setTextAlign(Paint.Align.CENTER);
            if (whiteTranslation) {
                // 下一句（含它的翻译）固定白色
                translationPaint.setShader(null);
                translationPaint.setColor(0xFFFFFF | (a2 << 24));
            } else if (gradient != null) {
                translationPaint.setShader(gradient);
                translationPaint.setAlpha(a2);
            } else {
                translationPaint.setShader(null);
                translationPaint.setColor((color & 0x00FFFFFF) | (a2 << 24));
            }
            float cx = drawX + textWidth / 2f
                    + (cfg == null ? 0f : cfg.transOffsetXDp() * dp(1f));
            float ty = y + ts * 1.55f
                    + (cfg == null ? 0f : cfg.transOffsetYDp() * dp(1f));
            canvas.drawText(translation, cx, ty, translationPaint);
        }
    }

    /**
     * 流光拖尾：沿粒子真实运动轨迹画一条从粒子向后逐渐变淡的尾迹。
     * 轨迹来自位置历史（会随重力/风弯曲），长度受「拖尾长度」限制，粗细与粒子一致。
     */
    private void drawTrail(Canvas canvas, Particle p, Config cfg, float k) {
        int n = p.thn;
        if (n < 2) {
            android.util.Log.e("RBL", "RBL const: n<2 n=" + n);
            return;
        }
        float maxLen = cfg.trailLengthPx();
        if (maxLen < 1f) {
            return;
        }
        float radius = p.firework
                ? Math.max(0.7f, p.size * (0.55f + 0.45f * k)) * p.sizeScale
                : Math.max(0.8f, p.size * (0.5f + 0.5f * k)) * p.sizeScale;
        float strokeW = Math.max(1f, radius * 2f);
        int baseAlpha = (int) (255f * cfg.trailOpacityPct() / 100f
                * Math.min(1f, fastSqrt(k)));
        if (baseAlpha <= 0) {
            return;
        }
        int rgb = particleColor(p.color, cfg, 255) & 0x00FFFFFF;
        particlePaint.setStyle(Paint.Style.STROKE);
        particlePaint.setStrokeWidth(strokeW);
        particlePaint.setStrokeCap(Paint.Cap.ROUND);
        // 从粒子当前位置沿历史点往回画，越远越淡
        float px = p.x;
        float py = p.y;
        float traveled = 0f;
        for (int s = n - 1; s >= 0; s--) {
            float nx = p.thx[s];
            float ny = p.thy[s];
            float segLen = (float) Math.sqrt((nx - px) * (nx - px) + (ny - py) * (ny - py));
            if (segLen < 0.01f) {
                px = nx;
                py = ny;
                continue;
            }
            if (traveled + segLen > maxLen) {
                float t = (maxLen - traveled) / segLen;
                if (t <= 0f) {
                    break;
                }
                nx = px + (nx - px) * t;
                ny = py + (ny - py) * t;
                segLen = maxLen - traveled;
            }
            float t = (traveled + segLen) / maxLen;
            int a = (int) (baseAlpha * (1f - Math.min(1f, t)));
            particlePaint.setColor(rgb | (Math.min(255, Math.max(0, a)) << 24));
            canvas.drawLine(px, py, nx, ny, particlePaint);
            traveled += segLen;
            px = nx;
            py = ny;
            if (traveled >= maxLen) {
                break;
            }
        }
        particlePaint.setStrokeWidth(0f);
        particlePaint.setStyle(Paint.Style.FILL);
    }

    private void drawSprite(Canvas canvas, Particle p, float displayPx) {
        if (particleSprite == null) {
            return;
        }
        int w = particleSprite.getWidth();
        int h = particleSprite.getHeight();
        float maxSide = Math.max(1, Math.max(w, h));
        float halfW = displayPx * w / maxSide / 2f;
        float halfH = displayPx * h / maxSide / 2f;
        float k = Math.max(0f, Math.min(1f, p.life / p.maxLife));
        int save = canvas.save();
        try {
            canvas.translate(p.x, p.y);
            canvas.rotate(p.rot * 57.29578f);
            particlePaint.setAlpha(Math.max(0, Math.min(255, (int) (255 * k))));
            canvas.drawBitmap(particleSprite, null,
                    new android.graphics.RectF(-halfW, -halfH, halfW, halfH),
                    particlePaint);
        } finally {
            canvas.restoreToCount(save);
        }
    }

    private static final int SIN_TABLE_SIZE = 512;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final float[] SIN_TABLE = buildSinTable();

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

    /** 快速平方根：对 [0,1] 足够准（alpha 曲线用），避免大量 Math.sqrt 调用 */
    private static float fastSqrt(float x) {
        if (x <= 0f) {
            return 0f;
        }
        if (x >= 1f) {
            return 1f;
        }
        // 一次牛顿迭代，相对误差 <1%，视觉无差，成本远低于 Math.sqrt
        float guess = 0.5f + 0.5f * x;
        return (guess + x / guess) * 0.5f;
    }

    private int particleColor(int baseColor, Config cfg, int alpha) {
        // 专辑主色主题优先级最高：开启且已拿到主色时，自定义粒子颜色也不再生效
        boolean albumActive = cfg != null && cfg.albumThemeEnabled()
                && (AlbumPalette.color() >>> 24) != 0;
        int color = (!albumActive && cfg != null && cfg.spriteColorCustom())
                ? cfg.spriteColor() : baseColor;
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    /** 粒子形状（开启 PNG 贴图时贴图优先，否则用内置形状）。 */
    private int shape() {
        return config != null ? config.particleShape()
                : ParticleShape.CIRCLE;
    }

    /** 具体到某个粒子的形状：随机模式按 seed 解析成具体的一种。 */
    private int shapeFor(Particle p) {
        if (p.forcedShape >= 0) {
            return p.forcedShape;
        }
        int s = shape();
        return s == ParticleShape.RANDOM ? ParticleShape.pick((int) p.seed) : s;
    }

    /**
     * 形状粒子的外接半径。圆形用传入的原始 r；三角形/五角星等给一个
     * 保证看得清形状的最小可见半径（太小会坍缩成一个圆点/像素）。
     */
    private float shapeRadius(int s, float r) {
        if (s == ParticleShape.CIRCLE) {
            return Math.max(0.8f, r);
        }
        // 三角形/五角星等至少给 5px 外接半径，才能看清棱角
        return Math.max(5f, r);
    }

    /**
     * 粒子随机小幅旋转：若开启，角度随时间以 seed 为相位的正弦小幅摆动（±20°），
     * 每个粒子相位随机，看起来各自轻轻转。关闭则返回 0（不叠加）。
     */
    private float spinDeg(Particle p, float seconds) {
        if (config == null || !config.particleSpin()) {
            return 0f;
        }
        // seed 作为随机相位，速度为 seed 扰动的 2 个速率分量叠加
        float phase = p.seed * 1.7f;
        float ang = (float) (Math.sin(seconds * 2.0f + phase) * 20.0
                + Math.sin(seconds * 3.7f + phase * 2.0f) * 8.0);
        return ang;
    }

    private void spawnContinuousRadial(Bitmap src, Config cfg) {
        // 停止/暂停时立刻阻止新粒子按进度炸出
        if (!PlaybackGate.isPlaying()) {
            return;
        }
        long now = System.nanoTime();
        if (lastRadialEmitNanos != 0L
                && now - lastRadialEmitNanos < 80_000_000L) {
            return;
        }
        lastRadialEmitNanos = now;
        if (src == null || particles.size() >= cfg.maxParticles()) {
            return;
        }
        int step = 4;
        int spawned = 0;
        int limit = Math.min(40, cfg.maxParticles() - particles.size());
        for (int y = 0; y < src.getHeight() && spawned < limit; y += step) {
            for (int x = 0; x < src.getWidth() && spawned < limit; x += step) {
                int px;
                try {
                    px = src.getPixel(x, y);
                } catch (Throwable t) {
                    return;
                }
                if ((px >>> 24) < 90) {
                    continue;
                }
                Particle p = new Particle();
                p.x = x;
                p.y = y;
                float nx = (x - src.getWidth() / 2f) / Math.max(1f, src.getWidth() / 2f);
                float ny = (y - src.getHeight() / 2f) / Math.max(1f, src.getHeight() / 2f);
                float speed = cfg.radialSpeed();
                float rx = ((x * 7 + y * 13) % 23) / 23f - 0.5f;
                float ry = ((x * 11 + y * 3) % 23) / 23f - 0.5f;
                p.vx = nx * speed * 0.8f + rx * cfg.radialSpread();
                p.vy = ny * speed * 0.8f + ry * cfg.radialSpread();
                p.size = cfg.radialSize() * (0.8f + 0.4f * ((x % 7) / 7f));
                p.sizeScale = 0.85f + 0.3f * (float) Math.random();  // ±15% 随机大小
                p.maxLife = cfg.radialLifeS();
                p.life = p.maxLife;
                p.seed = (x * 0.37f + y * 0.71f);
                p.color = colorAt(x, cfg);
                // 拖尾方向固定为出生时的运动方向（反方向），不随重力翻转
                float tsp = (float) Math.sqrt(p.vx * p.vx + p.vy * p.vy);
                if (tsp > 0.5f) {
                    p.trailDx = -p.vx / tsp;
                    p.trailDy = -p.vy / tsp;
                    p.trailSpeed = tsp;
                }
                particles.add(p);
                spawned++;
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        Config cfg = config;
        if (cfg == null || !cfg.touchReactEnabled()) {
            return super.onTouchEvent(event);
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!hasNearbyParticle(event.getX(), event.getY())) {
                    // 没碰到粒子就不消费，让触摸穿透到下面的音乐软件。
                    touchActive = false;
                    return false;
                }
                touchActive = true;
                touchX = event.getX();
                touchY = event.getY();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (touchActive) {
                    touchX = event.getX();
                    touchY = event.getY();
                    invalidate();
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                touchActive = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private boolean hasNearbyParticle(float x, float y) {
        // 只有确实按到“一团”粒子（不是零星一粒）才消费触摸，避免误挡按钮。
        float radius = dp(90f);
        // 分离模式下按同样的偏移反向映射触摸点，保证命中分离后的粒子
        float tx = x;
        float ty = y;
        if (config != null && config.particleSeparate() && baselineY > 0f) {
            float offX = config.particleXPercent() / 100f * getWidth() - getWidth() / 2f;
            float offY = config.particleYPercent() / 100f * getHeight() - baselineY;
            tx -= offX;
            ty -= offY;
        }
        int count = DissolveEffect.countParticlesNear(this, tx, ty, radius);
        for (int i = 0; i < particles.size(); i++) {
            Particle p = particles.get(i);
            float dx = p.x - tx;
            float dy = p.y - ty;
            if (dx * dx + dy * dy <= radius * radius) {
                count++;
            }
        }
        return count >= 5;
    }

    /** 手指经过粒子附近时把它们沿反方向推开。 */
    private boolean repelFromTouch(Particle p, float dt) {
        float tx = touchX;
        float ty = touchY;
        // 粒子与歌词分离时，绘制把粒子层平移过；触摸坐标要按同样偏移反向映射，才能碰到分离后的粒子
        if (config != null && config.particleSeparate() && baselineY > 0f) {
            float offX = config.particleXPercent() / 100f * getWidth() - getWidth() / 2f;
            float offY = config.particleYPercent() / 100f * getHeight() - baselineY;
            tx -= offX;
            ty -= offY;
        }
        float dx = p.x - tx;
        float dy = p.y - ty;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        float radius = dp(44f);
        if (dist >= radius || dist < 0.1f) {
            return false;
        }
        float falloff = 1f - dist / radius;
        float nx = dx / dist;
        float ny = dy / dist;
        float force = dp(2600f) * falloff;
        float fx = nx * force * dt;
        float fy = ny * force * dt;
        p.vx += fx;
        p.vy += fy;
        // 星座：已连接的粒子跟着一起被推开
        if (p.algo == Config.BURST_ALGO_CONSTELLATION) {
            pushCluster(p.linkA, fx, fy, 2);
            pushCluster(p.linkB, fx, fy, 2);
        }
        return true;
    }

    /** 把触摸冲量传给已连接的星座邻居（最多扩散两层，避免环） */
    private void pushCluster(Particle q, float fx, float fy, int depth) {
        if (q == null || depth < 0 || q.life <= 0f) {
            return;
        }
        q.vx += fx * 0.5f;
        q.vy += fy * 0.5f;
        q.freeTime = 0.8f;
        q.stage2 = false;
        pushCluster(q.linkA, fx, fy, depth - 1);
        pushCluster(q.linkB, fx, fy, depth - 1);
    }

    /** 建立星座连接（每点最多两条） */
    private void addLink(Particle a, Particle b, float len) {
        if (a == null || b == null || a == b) {
            return;
        }
        if (a.linkA == b) {
            a.linkLenA = len;
            return;
        }
        if (a.linkB == b) {
            a.linkLenB = len;
            return;
        }
        if (a.linkA == null || a.linkA.life <= 0f) {
            a.linkA = b;
            a.linkLenA = len;
        } else if (a.linkB == null || a.linkB.life <= 0f) {
            a.linkB = b;
            a.linkLenB = len;
        }
    }


    /** 当前存活的星座组数。 */
    private int activeConstellationSets() {
        int[] ids = new int[64];
        int cnt = 0;
        for (int i = 0; i < particles.size(); i++) {
            Particle q = particles.get(i);
            if (q.algo != Config.BURST_ALGO_CONSTELLATION || q.life <= 0f
                    || q.constSet == 0) {
                continue;
            }
            boolean seen = false;
            for (int k = 0; k < cnt; k++) {
                if (ids[k] == q.constSet) {
                    seen = true;
                    break;
                }
            }
            if (!seen && cnt < ids.length) {
                ids[cnt++] = q.constSet;
            }
        }
        return cnt;
    }

    /** 星点沉降后构建一次 MST（Kruskal + 度数上限 3 + 长边剪枝），之后拓扑不再变化。 */
    private void ensureConstellation(Particle[] nodes, Config cfg) {
        if (ceBuilt || ceCount > 0) {
            return;
        }
        int n = 0;
        int[] id = new int[32];
        float[] xs = new float[32];
        float[] ys = new float[32];
        for (int i = 0; i < nodes.length && n < 32; i++) {
            if (nodes[i] != null) {
                id[n] = i;
                xs[n] = nodes[i].tx;
                ys[n] = nodes[i].ty;
                n++;
            }
        }
        if (n < 2) {
            return;
        }
        // 自适应连线长度：最近邻距离中位数 × 1.9
        float[] nn = new float[n];
        for (int i = 0; i < n; i++) {
            float best = Float.MAX_VALUE;
            for (int j = 0; j < n; j++) {
                if (i == j) {
                    continue;
                }
                float dx = xs[i] - xs[j];
                float dy = ys[i] - ys[j];
                best = Math.min(best, dx * dx + dy * dy);
            }
            nn[i] = (float) Math.sqrt(best);
        }
        float med = median(nn);
        float lmax = Math.max(60f, 2.8f * med);
        float lmax2 = lmax * lmax;
        // 候选边
        int m = 0;
        int[] ea = new int[512];
        int[] eb = new int[512];
        float[] ew = new float[512];
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                float dx = xs[i] - xs[j];
                float dy = ys[i] - ys[j];
                float d2 = dx * dx + dy * dy;
                if (d2 <= lmax2 && m < ea.length) {
                    ea[m] = i;
                    eb[m] = j;
                    ew[m] = d2;
                    m++;
                }
            }
        }
        android.util.Log.e("RBL", "RBL const: n=" + n + " m=" + m + " lmax=" + lmax);
        if (m == 0) {
            return;
        }
        // 插入排序（m 很小）
        for (int i = 1; i < m; i++) {
            int ka = ea[i];
            int kb = eb[i];
            float kw = ew[i];
            int j = i - 1;
            while (j >= 0 && ew[j] > kw) {
                ea[j + 1] = ea[j];
                eb[j + 1] = eb[j];
                ew[j + 1] = ew[j];
                j--;
            }
            ea[j + 1] = ka;
            eb[j + 1] = kb;
            ew[j + 1] = kw;
        }
        // Kruskal
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        int[] deg = new int[n];
        int[] outA = new int[Math.max(1, n - 1)];
        int[] outB = new int[Math.max(1, n - 1)];
        int ec = 0;
        for (int k = 0; k < m && ec < n - 1; k++) {
            int va = ea[k];
            int vb = eb[k];
            int ra = findRoot(parent, va);
            int rb = findRoot(parent, vb);
            if (ra == rb || deg[va] >= 3 || deg[vb] >= 3) {
                continue;
            }
            parent[ra] = rb;
            deg[va]++;
            deg[vb]++;
            outA[ec] = va;
            outB[ec] = vb;
            ec++;
        }
        if (ec == 0) {
            return;
        }
        // 从最亮（最大）星点做 BFS 分层，供错峰淡入
        int root = 0;
        float maxSize = -1f;
        for (int i = 0; i < n; i++) {
            if (nodes[id[i]] != null && nodes[id[i]].size > maxSize) {
                maxSize = nodes[id[i]].size;
                root = i;
            }
        }
        int[] hop = new int[n];
        for (int i = 0; i < n; i++) {
            hop[i] = -1;
        }
        hop[root] = 0;
        int[] queue = new int[n];
        int qh = 0;
        int qt = 0;
        queue[qt++] = root;
        while (qh < qt) {
            int v = queue[qh++];
            for (int k = 0; k < ec; k++) {
                int nxt = -1;
                if (outA[k] == v) {
                    nxt = outB[k];
                } else if (outB[k] == v) {
                    nxt = outA[k];
                }
                if (nxt >= 0 && hop[nxt] < 0) {
                    hop[nxt] = hop[v] + 1;
                    queue[qt++] = nxt;
                }
            }
        }
        android.util.Log.e("RBL", "const built ec=" + ec + " n=" + n + " root=" + root);
        long now = SystemClock.uptimeMillis();
        int store = Math.min(ec, CE_MAX);
        for (int k = 0; k < store; k++) {
            ceA[k] = id[outA[k]];
            ceB[k] = id[outB[k]];
            int h = Math.min(hop[outA[k]], hop[outB[k]]);
            ceHop[k] = Math.max(0, h);
            ceStart[k] = now + ceHop[k] * 55L;
            ceGain[k] = 0f;
        }
        ceCount = store;
        ceBuilt = true;
    }

    private static int findRoot(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private static float median(float[] a) {
        float[] b = new float[a.length];
        System.arraycopy(a, 0, b, 0, a.length);
        java.util.Arrays.sort(b);
        return b[b.length / 2];
    }

    /** 开始淡出：记录当前端点坐标，之后不再变动。 */
    private void startConstellationFade() {
        if (ceFading) {
            return;
        }
        for (int k = 0; k < ceCount; k++) {
            ceAX[k] = lastStarX[ceA[k]];
            ceAY[k] = lastStarY[ceA[k]];
            ceBX[k] = lastStarX[ceB[k]];
            ceBY[k] = lastStarY[ceB[k]];
        }
        ceFading = true;
        ceFadeAt = SystemClock.uptimeMillis();
    }

    private void drawConstellation(Canvas canvas, Particle[] nodes, Config cfg) {
        float gainStep = 1f / 180f;
        long now = SystemClock.uptimeMillis();
        int alphaBase = (int) (255f * cfg.constOpacityPct() / 100f);
        float fadeS = Math.max(0.05f, cfg.constFadeMs() / 1000f);
        float dn = getResources().getDisplayMetrics().density;
        // 是否有星点消失
        boolean lost = false;
        for (int k = 0; k < ceCount; k++) {
            if (nodes[ceA[k]] == null || nodes[ceB[k]] == null) {
                lost = true;
                break;
            }
        }
        if (lost) {
            startConstellationFade();
        }
        particlePaint.setStyle(Paint.Style.STROKE);
        particlePaint.setStrokeWidth(0.9f * dn);
        particlePaint.setStrokeCap(Paint.Cap.ROUND);
        if (ceFading) {
            if (now - ceFadeAt > 2000L) {
                ceFading = false;
                ceCount = 0;
                ceBuilt = false;
                particlePaint.setStyle(Paint.Style.FILL);
                return;
            }
            float f = Math.min(1f, (now - ceFadeAt) / 320f);
            int alpha = (int) (alphaBase * (1f - f));
            if (alpha > 4) {
                particlePaint.setColor(particleColor(0xFFFFFFFF, cfg, alpha));
                for (int k = 0; k < ceCount; k++) {
                    canvas.drawLine(ceAX[k], ceAY[k], ceBX[k], ceBY[k], particlePaint);
                }
            } else {
                ceFading = false;
                ceCount = 0;
                ceBuilt = false;
            }
            particlePaint.setStyle(Paint.Style.FILL);
            return;
        }
        for (int k = 0; k < ceCount; k++) {
            Particle a = nodes[ceA[k]];
            Particle b = nodes[ceB[k]];
            if (a == null || b == null || a.life <= 0f || b.life <= 0f) {
                continue;
            }
            float target = now < ceStart[k] ? 0f : Math.min(1f, ceGain[k] + gainStep * 16f);
            ceGain[k] = Math.max(ceGain[k], target);
            float life = Math.min(a.life, b.life);
            float lifeFade = Math.min(1f, life / fadeS);
            int alpha = (int) (alphaBase * ceGain[k] * lifeFade);
            if (alpha <= 4) {
                continue;
            }
            particlePaint.setColor(particleColor(a.color, cfg, alpha));
            canvas.drawLine(a.x, a.y, b.x, b.y, particlePaint);
        }
        particlePaint.setStyle(Paint.Style.FILL);
        particlePaint.setStrokeCap(Paint.Cap.BUTT);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static final class Slot {
        String text;
        float x;
        float y;
        float width;
        boolean exploded;
        boolean burstDone;
        /** 逐字跟唱：相对行起点的起止毫秒（用于时间轴判定） */
        long startMs;
        long endMs;
    }

    static final class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float size;
        float life;
        float maxLife;
        float seed;
        int color;
        boolean firework;
        float drag;
        float gravity;
        float prevX;
        float prevY;
        float rot;
        /** 每粒子随机大小倍数（生成时定一次，±15% 小幅随机） */
        float sizeScale = 1f;
        /** 拖尾方向（出生时速度的反方向）与出生速度：避免下落时尾迹翻转成"朝上" */
        float trailDx;
        float trailDy;
        float trailSpeed;
        /** 爆裂算法与派生行为 */
        int algo;
        /** 强制形状（-1 = 跟随设置） */
        int forcedShape = -1;
        /** 生成时的字中心，黑洞/弹弓等算法需要 */
        float cx;
        float cy;
        /** 星座算法目标点 */
        float tx;
        float ty;
        /** 二段行为是否已触发（二次爆、黑洞反转、闪电折向） */
        boolean stage2;
        /** 相位（心跳/萤火虫摆动） */
        float phase;
        /** 被触摸推开后的自由飞行时间（秒），期间星座粒子不吸附 */
        float freeTime;
        /** 星座连线：已经建立的连接（一旦连上就不再受距离限制） */
        /** 星座：星点标记与序号 */
        boolean starNode;
        int nodeIndex;
        int burstSeq;
        int constSet;
        /** 3D 球面：z 坐标与自转角 */
        float tz;
        float ang;
        /** 时间倒流：初始速度 */
        float baseVx;
        float baseVy;
        Particle linkA;
        Particle linkB;
        /** 连线建立时的长度，用于限制被推散后画太长的线 */
        float linkLenA;
        float linkLenB;
        /** 星座分组：>0 表示已连接成组 */
        int group;
        /** 组内有点消失后，禁止再次连线 */
        boolean noLink;
        /** 流光拖尾的位置历史（最近 5 个采样点，沿运动轨迹） */
        final float[] thx = new float[5];
        final float[] thy = new float[5];
        int thn;
        float thAcc;
    }
}
