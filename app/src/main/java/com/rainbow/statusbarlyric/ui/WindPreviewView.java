package com.rainbow.statusbarlyric.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/** 风向预览：在预览区画 3 个细箭头指向风的去向（angle，0=向右，顺时针）。 */
public final class WindPreviewView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int angle;

    public WindPreviewView(Context context) {
        super(context);
    }

    public WindPreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setAngle(int deg) {
        angle = deg;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float cy = h / 2f;
        float len = Math.min(w / 4f, h * 0.42f);
        double rad = Math.toRadians(angle);
        float dx = (float) Math.cos(rad);
        float dy = (float) Math.sin(rad);
        paint.setColor(0xFF4A9FC4);
        paint.setStrokeWidth(Math.max(2f, h * 0.045f));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float[] xs = {w * 0.2f, w * 0.5f, w * 0.8f};
        float headLen = Math.max(6f, len * 0.3f);
        float baseAng = (float) Math.toRadians(angle);
        float a1 = baseAng + (float) Math.PI * 0.82f;
        float a2 = baseAng - (float) Math.PI * 0.82f;
        Path arrow = new Path();
        for (float x : xs) {
            float x0 = x - dx * len / 2f;
            float y0 = cy - dy * len / 2f;
            float x1 = x + dx * len / 2f;
            float y1 = cy + dy * len / 2f;
            canvas.drawLine(x0, y0, x1, y1, paint);
            // 箭头头部两条短线
            canvas.drawLine(x1, y1, x1 + (float) Math.cos(a1) * headLen,
                    y1 + (float) Math.sin(a1) * headLen, paint);
            canvas.drawLine(x1, y1, x1 + (float) Math.cos(a2) * headLen,
                    y1 + (float) Math.sin(a2) * headLen, paint);
        }
    }
}
