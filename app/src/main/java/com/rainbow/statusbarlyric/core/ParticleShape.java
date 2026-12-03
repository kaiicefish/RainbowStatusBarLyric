package com.rainbow.statusbarlyric.core;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * 内置粒子形状绘制：圆形、五角星、三角形。
 * <p>
 * 提供给 {@link DissolveEffect} 与 {@code RainbowOverlayView} 两个粒子渲染入口复用，
 * 避免在两边各写一份五角星/三角形的顶点计算。传入同一份 {@link Paint}，
 * 颜色/透明度沿用调用方已经 set 好的值，这里只负责把形状描出来。
 */
public final class ParticleShape {

    public static final int CIRCLE = 0;
    public static final int STAR = 1;
    public static final int TRIANGLE = 2;
    public static final int SAKURA = 3;
    public static final int THIN = 4;
    public static final int CROSS = 5;
    public static final int SNOWFLAKE = 6;
    /** 随机模式：每个粒子从 CIRCLE..SNOWFLAKE 里随机挑一个。渲染前需先经 {@link #pick(int)} 解析成具体形状。 */
    public static final int RANDOM = 7;
    /** 音符（♪） */
    public static final int NOTE = 8;
    /** 像素方块 */
    public static final int PIXEL = 9;
    /** 数字雨字符 */
    public static final int TEXT = 10;
    /** 霓虹灯管（短线） */
    public static final int NEON = 11;
    /** 内置具体形状个数（CIRCLE..SNOWFLAKE）。 */
    public static final int BUILTIN_COUNT = 7;

    /** 用粒子的 seed 从内置形状里确定性随机选一个（0..BUILTIN_COUNT-1）。 */
    public static int pick(int seed) {
        int v = seed == Integer.MIN_VALUE ? 0 : Math.abs(seed);
        return v % BUILTIN_COUNT;
    }

    private static final Path path = new Path();

    /** 樱花单片花瓣（单位坐标，指向 +x，尖端带 V 缺口），供 drawSakura 复用。 */
    private static final Path petal = new Path();

    static {
        petal.moveTo(0f, 0f);
        petal.cubicTo(0.35f, -0.62f, 0.80f, -0.55f, 0.96f, -0.24f); // 上缘到上瓣尖
        petal.lineTo(0.86f, 0f);                                     // V 缺口凹入
        petal.lineTo(0.96f, 0.24f);                                  // 下瓣尖
        petal.cubicTo(0.80f, 0.55f, 0.35f, 0.62f, 0f, 0f);           // 下缘回基部
        petal.close();
    }

    private ParticleShape() {
    }

    /**
     * 按形状画一个以 (cx, cy) 为中心、外接半径 r 的粒子。
     *
     * @param shape  {@link #CIRCLE} / {@link #STAR} / {@link #TRIANGLE}
     * @param rotDeg 顶点整体旋转角度（度），用于让每个粒子朝向略有差异；圆会自动忽略
     */
    public static void draw(Canvas canvas, float cx, float cy, float r,
                            int shape, float rotDeg, Paint paint) {
        if (canvas == null || paint == null || r <= 0f) {
            return;
        }
        switch (shape) {
            case STAR:
                drawStar(canvas, cx, cy, r, rotDeg, paint);
                break;
            case TRIANGLE:
                drawTriangle(canvas, cx, cy, r, rotDeg, paint);
                break;
            case SAKURA:
                drawSakura(canvas, cx, cy, r, rotDeg, paint);
                break;
            case THIN:
                drawThin(canvas, cx, cy, r, rotDeg, paint);
                break;
            case CROSS:
                drawCross(canvas, cx, cy, r, rotDeg, paint);
                break;
            case SNOWFLAKE:
                drawSnowflake(canvas, cx, cy, r, rotDeg, paint);
                break;
            case NOTE:
                drawNote(canvas, cx, cy, r, rotDeg, paint);
                break;
            case PIXEL:
                drawPixel(canvas, cx, cy, r, rotDeg, paint);
                break;
            case TEXT:
                drawTextChar(canvas, cx, cy, r, rotDeg, paint);
                break;
            case NEON:
                drawNeon(canvas, cx, cy, r, rotDeg, paint);
                break;
            default:
                canvas.drawCircle(cx, cy, r, paint);
                break;
        }
    }

    /** 音符：用文字 ♪ 画，大小随半径 */
    private static void drawNote(Canvas canvas, float cx, float cy, float r,
                                 float rotDeg, Paint paint) {
        Paint.Align oldAlign = paint.getTextAlign();
        float oldSize = paint.getTextSize();
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(Math.max(7f, r * 2.4f));
        canvas.drawText("♪", cx, cy + r * 0.8f, paint);
        paint.setTextSize(oldSize);
        paint.setTextAlign(oldAlign);
    }

    /** 数字雨字符：用 rotDeg 决定显示哪个字符 */
    private static void drawTextChar(Canvas canvas, float cx, float cy, float r,
                                     float rotDeg, Paint paint) {
        String chars = "0123456789日月木火水";
        int idx = ((int) Math.abs(rotDeg) / 36 + Math.abs((int) rotDeg)) % chars.length();
        Paint.Align oldAlign = paint.getTextAlign();
        float oldSize = paint.getTextSize();
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(Math.max(8f, r * 3f));
        canvas.drawText(String.valueOf(chars.charAt(idx)), cx, cy + r * 0.9f, paint);
        paint.setTextSize(oldSize);
        paint.setTextAlign(oldAlign);
    }

    /** 霓虹灯管：一条带圆头的短线 */
    private static void drawNeon(Canvas canvas, float cx, float cy, float r,
                                 float rotDeg, Paint paint) {
        int save = canvas.save();
        canvas.rotate(rotDeg, cx, cy);
        Paint.Style oldStyle = paint.getStyle();
        paint.setStyle(Paint.Style.STROKE);
        float oldW = paint.getStrokeWidth();
        paint.setStrokeWidth(Math.max(1.2f, r * 0.8f));
        canvas.drawLine(cx - r, cy, cx + r, cy, paint);
        paint.setStrokeWidth(oldW);
        paint.setStyle(oldStyle);
        canvas.restoreToCount(save);
    }

    /** 像素方块 */
    private static void drawPixel(Canvas canvas, float cx, float cy, float r,
                                  float rotDeg, Paint paint) {
        float half = Math.max(1.2f, r * 0.85f);
        int save = canvas.save();
        canvas.rotate(rotDeg, cx, cy);
        canvas.drawRect(cx - half, cy - half, cx + half, cy + half, paint);
        canvas.restoreToCount(save);
    }

    /** 五角星：10 个顶点，外圈/内圈交替；内圈半径取外接半径的 0.5 倍 */
    private static void drawStar(Canvas canvas, float cx, float cy, float r,
                                 float rotDeg, Paint paint) {
        float inner = r * 0.5f;
        double rot = Math.toRadians(rotDeg);
        path.reset();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + rot + i * Math.PI / 5;
            float rad = (i % 2 == 0) ? r : inner;
            float x = cx + (float) (rad * Math.cos(angle));
            float y = cy + (float) (rad * Math.sin(angle));
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
        canvas.drawPath(path, paint);
    }

    /** 等边三角形：3 个顶点，默认尖角朝上 */
    private static void drawTriangle(Canvas canvas, float cx, float cy, float r,
                                     float rotDeg, Paint paint) {
        double rot = Math.toRadians(rotDeg);
        path.reset();
        for (int i = 0; i < 3; i++) {
            double angle = -Math.PI / 2 + rot + i * 2 * Math.PI / 3;
            float x = cx + (float) (r * Math.cos(angle));
            float y = cy + (float) (r * Math.sin(angle));
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
        canvas.drawPath(path, paint);
    }

    /** 樱花：5 片带 V 缺口的花瓣绕心 + 花心小圆。 */
    private static void drawSakura(Canvas canvas, float cx, float cy, float r,
                                   float rotDeg, Paint paint) {
        int save = canvas.save();
        canvas.translate(cx, cy);
        for (int i = 0; i < 5; i++) {
            canvas.save();
            canvas.rotate(rotDeg + i * 72f);
            canvas.translate(r * 0.16f, 0f);   // 花瓣基部离中心一点
            canvas.scale(r, r);
            canvas.drawPath(petal, paint);
            canvas.restore();
        }
        canvas.drawCircle(0f, 0f, r * 0.15f, paint);
        canvas.restoreToCount(save);
    }

    /** 非常细的长条：细而长的矩形条，随 rotDeg 转出不同朝向。 */
    private static void drawThin(Canvas canvas, float cx, float cy, float r,
                                 float rotDeg, Paint paint) {
        float halfLen = r * 1.5f;                  // 更长的条
        float halfW = Math.max(0.5f, r * 0.07f);   // 非常细
        int save = canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(rotDeg);
        canvas.drawRect(-halfLen, -halfW, halfLen, halfW, paint);
        canvas.restoreToCount(save);
    }

    /** 十字（+）：两根细长条垂直交叉，即两个细长条放一起。 */
    private static void drawCross(Canvas canvas, float cx, float cy, float r,
                                  float rotDeg, Paint paint) {
        float halfLen = r * 1.35f;
        float halfW = Math.max(0.5f, r * 0.09f);
        int save = canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(rotDeg);
        canvas.drawRect(-halfLen, -halfW, halfLen, halfW, paint);  // 横向条
        canvas.drawRect(-halfW, -halfLen, halfW, halfLen, paint);  // 纵向条
        canvas.restoreToCount(save);
    }

    /** 雪花：6 根细臂 + 端部圆头小球 + 中心点。精简版，绘制操作少、省 GPU，仅 ~13 次/粒子。 */
    private static void drawSnowflake(Canvas canvas, float cx, float cy, float r,
                                      float rotDeg, Paint paint) {
        float armLen = r * 1.3f;
        float halfW = Math.max(0.5f, r * 0.09f);
        int save = canvas.save();
        canvas.translate(cx, cy);
        for (int i = 0; i < 6; i++) {
            canvas.save();
            canvas.rotate(rotDeg + i * 60f);
            canvas.drawRect(0f, -halfW, armLen, halfW, paint);   // 主臂
            canvas.drawCircle(armLen, 0f, halfW * 1.6f, paint);  // 端部圆头
            canvas.restore();
        }
        canvas.drawCircle(0f, 0f, r * 0.15f, paint);
        canvas.restoreToCount(save);
    }
}
