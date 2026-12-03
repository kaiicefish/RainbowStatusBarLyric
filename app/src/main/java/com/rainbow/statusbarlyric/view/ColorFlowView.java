package com.rainbow.statusbarlyric.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * 颜色预览条：
 * <ul>
 *   <li>勾选「自定义粒子颜色」：显示所选单色 + hex 文字（静态）。</li>
 *   <li>未勾选：显示横向流动的彩虹（REPEAT 渐变随时间平移），无文字。</li>
 * </ul>
 * 圆角小长条，宽高由 XML 决定。
 */
public final class ColorFlowView extends View {

    private static final float CORNER_DP = 8f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Matrix matrix = new android.graphics.Matrix();
    private final RectF box = new RectF();

    private LinearGradient flowGradient;
    private float periodPx;          // 一个彩虹周期的像素宽度
    private boolean singleColorMode;
    private int singleColor = 0xFFFFFFFF;
    private String singleText = "";
    private boolean flowing;

    public ColorFlowView(Context context) {
        super(context);
        init();
    }

    public ColorFlowView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ColorFlowView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(10f * getResources().getDisplayMetrics().density);
        textPaint.setColor(0xFF000000);
        setWillNotDraw(false);
    }

    /** 勾选「自定义颜色」：单色 + hex 文字，停止流动 */
    public void setSingleColor(int argb, String text) {
        singleColorMode = true;
        flowing = false;
        singleColor = argb | 0xFF000000;
        singleText = text == null ? "" : text;
        invalidate();
    }

    /** 未勾选：横向流动彩虹，无文字 */
    public void setFlowColors(int[] colors) {
        singleColorMode = false;
        flowing = true;
        if (colors == null || colors.length < 2) {
            colors = new int[]{0xFFFF4D6D, 0xFFFF8A3D, 0xFFFFD84D,
                    0xFF5BE59A, 0xFF4CC9F0, 0xFF9D7BFF, 0xFFFF4D6D};
        }
        // 首尾同色，REPEAT 平移才无接缝
        int[] seamless;
        if (colors[0] == colors[colors.length - 1]) {
            seamless = colors;
        } else {
            seamless = new int[colors.length + 1];
            System.arraycopy(colors, 0, seamless, 0, colors.length);
            seamless[seamless.length - 1] = colors[0];
        }
        float density = getResources().getDisplayMetrics().density;
        periodPx = Math.max(1f, 96f * density);
        flowGradient = new LinearGradient(0f, 0f, periodPx, 0f,
                seamless, null, Shader.TileMode.REPEAT);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            return;
        }
        float corner = CORNER_DP * getResources().getDisplayMetrics().density;
        box.set(0f, 0f, w, h);
        if (singleColorMode) {
            paint.setShader(null);
            paint.setAlpha(255);
            paint.setColor(singleColor);
            canvas.drawRoundRect(box, corner, corner, paint);
            if (!singleText.isEmpty()) {
                canvas.drawText(singleText, w / 2f,
                        (h - (textPaint.ascent() + textPaint.descent())) / 2f, textPaint);
            }
            return;
        }
        // 流动彩虹（慢速流光）
        if (flowGradient == null) {
            return;
        }
        float t = System.nanoTime() / 1_000_000_000f;
        // 慢速流动：约 40dp/s，避免闪得太快
        float off = (t * 40f * getResources().getDisplayMetrics().density) % periodPx;
        matrix.setTranslate(off, 0f);
        flowGradient.setLocalMatrix(matrix);
        paint.setShader(flowGradient);
        // 呼吸：正弦明暗，周期 2.8s，最亮到 40% 亮度
        double phase = (t / 2.8) % 1.0;
        float breath = 0.4f + 0.6f * (0.5f - 0.5f * (float) Math.cos(2 * Math.PI * phase));
        paint.setAlpha((int) (255 * breath));
        canvas.drawRoundRect(box, corner, corner, paint);
        if (isShown() && isAttachedToWindow()) {
            postInvalidateOnAnimation();
        }
    }
}
