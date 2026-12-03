package com.rainbow.statusbarlyric.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.rainbow.statusbarlyric.core.FlowShader;

/**
 * 圆形 HSV 色相环选择器。
 * <p>
 * 结构：
 * <ul>
 *   <li>外圈：HSV 色相环（H 0~360 连续彩虹），拖动/点击改色相 H</li>
 *   <li>内部：一个方形色域，横向=饱和度 S（左 0 → 右 1），纵向=亮度 V（上 1 → 下 0）</li>
 * </ul>
 * 选中色通过 {@link OnColorChangedListener} 以 ARGB 交回，调用方可转成 hex 存配置。
 * <p>
 * 设为非圆形时保持方形布局（紧凑），不额外引入动画/手势库。
 */
public final class ColorPickerView extends View {

    public interface OnColorChangedListener {
        void onColorChanged(int argb);
    }

    private static final int RING_WIDTH_DP = 24;
    private static final int PAD_DP = 6;

    /** 拖动模式：DOWN 时锁定，MOVE 期间只更新锁定的分量 */
    private static final int MODE_NONE = 0;
    private static final int MODE_RING = 1;
    private static final int MODE_SQUARE = 2;
    private int dragMode = MODE_NONE;

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF ringRect = new RectF();
    private float ringRadius;
    private float innerSize;               // 内部方形边长（取整到可用 px 内接最大正方形）
    private float centerX;
    private float centerY;
    private float density;

    private float hue = 0f;                // 0~360
    private float sat = 1f;                // 0~1
    private float value = 1f;              // 0~1
    private int currentColor = Color.WHITE;

    /** 预览模式：非取色用途，按彩虹流光渐变 + 呼吸绘制（模拟歌词粒子默认配色） */
    private boolean previewMode;
    private int[] previewColors;
    /** 流体混沌纹理：小块位图逐像素用多层正弦场生成，拉伸到内部方形 */
    private Bitmap fluidBitmap;
    private int[] fluidPixels;
    private int fluidSize = 64;
    private int[] fluidPalette;
    private final android.graphics.Matrix fluidMatrix = new android.graphics.Matrix();
    private final Paint fluidPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private int previewFlowSpeed;
    private int previewBreathRange;
    private int previewBreathPeriodMs = 2600;
    private long lastAnimNanos;
    private final Paint previewPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Matrix previewMatrix = new android.graphics.Matrix();
    private LinearGradient previewGradient;
    /** 外圈环的“绕环流彩”：用 SweepGradient 铺一圈彩虹，整体绕中心旋转 */
    private SweepGradient ringSweep;
    /** 环的色板，尺寸确定后用它以环心为原点重建 SweepGradient */
    private int[] ringSweepColors;
    private final android.graphics.Matrix ringSweepMatrix = new android.graphics.Matrix();
    private final Paint ringSweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private OnColorChangedListener listener;

    public ColorPickerView(Context context) {
        super(context);
        init();
    }

    public ColorPickerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ColorPickerView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(RING_WIDTH_DP * density);
        selectorPaint.setStyle(Paint.Style.FILL);
        selRingPaint.setStyle(Paint.Style.STROKE);
        selRingPaint.setStrokeWidth(3f * density);
        selRingPaint.setColor(Color.WHITE);
        setWillNotDraw(false);
        // 必须可点击，否则父级 ScrollView 会在首次 DOWN 就拦截，色盘收不到手势
        setClickable(true);
        setFocusable(true);
    }

    public void setOnColorChangedListener(OnColorChangedListener l) {
        this.listener = l;
    }

    /** 从 ARGB/hex 设置当前颜色 */
    public void setColor(int argb) {
        float[] hsv = new float[3];
        Color.colorToHSV(argb, hsv);
        hue = Math.max(0f, Math.min(360f, hsv[0]));
        sat = Math.max(0f, Math.min(1f, hsv[1]));
        value = Math.max(0f, Math.min(1f, hsv[2]));
        currentColor = argb;
        invalidate();
    }

    /** 供外部读当前 ARGB */
    public int getColor() {
        return currentColor;
    }

    /** 切换为“取色器”模式：显示 HSV 色相环 + 方形色域 */
    public void setPickerMode() {
        previewMode = false;
        invalidate();
    }

    /**
     * 切换为“斜 45° 流彩”预览：整块区域用一条斜向（45°）的彩虹渐变，
     * REPEAT 出多条斜纹并沿斜向持续流动（近似歌词字幕的流光，但斜向排布）。
     *
     * @param colors    渐变颜色数组（>=2）
     * @param flowSpeed 流动速度 px/s（歌词粒子默认取当前配置）
     * @param breathRange 呼吸幅度 0~90（0 表示不呼吸，恒定最亮）
     * @param breathPeriodMs 呼吸周期 ms
     */
    public void setPreview(int[] colors, int flowSpeed, int breathRange, int breathPeriodMs) {
        previewMode = true;
        previewColors = colors;
        previewFlowSpeed = Math.max(0, flowSpeed);
        previewBreathRange = Math.max(0, Math.min(90, breathRange));
        previewBreathPeriodMs = Math.max(300, breathPeriodMs);
        if (colors == null || colors.length == 0) {
            colors = new int[]{0xFFFF4D6D, 0xFFFF8A3D, 0xFFFFD84D,
                    0xFF5BE59A, 0xFF4CC9F0, 0xFF9D7BFF};
        }
        int[] ring0 = seamlessColors(colors);
        // 流体调色板：歌词色平滑插值成 96 级，逐像素按流体场取色
        fluidPalette = interpolateColors(ring0, 96);
        fluidSize = 64;
        fluidBitmap = Bitmap.createBitmap(fluidSize, fluidSize, Bitmap.Config.ARGB_8888);
        fluidPixels = new int[fluidSize * fluidSize];
        // 外圈环色板：歌词色插值后整圈铺满（sweep 覆盖 0..360），颜色连续丰富
        int[] smooth = interpolateColors(ring0, 96);
        ringSweepColors = new int[smooth.length * 2 - 1];
        for (int i = 0; i < ringSweepColors.length; i++) {
            ringSweepColors[i] = smooth[i % (smooth.length - 1)];
        }
        rebuildRingSweep();
        lastAnimNanos = 0L;
        invalidate();
    }

    /** 以环心 (centerX, centerY) 为原点重建 SweepGradient —— 中心错位会只显示色环一角 */
    private void rebuildRingSweep() {
        if (ringSweepColors == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        ringSweep = new SweepGradient(centerX, centerY, ringSweepColors, null);
        invalidate();
    }

    /** 在关键色之间做 ARGB 线性插值，生成 smoothCount 个连续色（含首尾 seamless 端） */
    private static int[] interpolateColors(int[] colors, int smoothCount) {
        int n = colors.length;
        if (n <= 1 || smoothCount <= 1) {
            return colors == null ? new int[]{0xFFFFFFFF} : colors.clone();
        }
        int[] out = new int[smoothCount];
        // 关键色总区间：每两个相邻关键色之间平滑Count份
        for (int i = 0; i < smoothCount; i++) {
            float t = (float) i / (smoothCount - 1) * (n - 1);
            int idx = (int) t;
            if (idx >= n - 1) {
                out[i] = colors[n - 1];
                continue;
            }
            float f = t - idx;
            out[i] = lerpColor(colors[idx], colors[idx + 1], f);
        }
        return out;
    }

    private static int lerpColor(int a, int b, float f) {
        if (f <= 0f) {
            return a;
        }
        if (f >= 1f) {
            return b;
        }
        int ra = (a >> 16) & 0xFF;
        int ga = (a >> 8) & 0xFF;
        int ba = a & 0xFF;
        int aa = (a >> 24) & 0xFF;
        int rb = (b >> 16) & 0xFF;
        int gb = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        int ab = (b >> 24) & 0xFF;
        return ((int) (aa + (ab - aa) * f) << 24)
                | ((int) (ra + (rb - ra) * f) << 16)
                | ((int) (ga + (gb - ga) * f) << 8)
                | (int) (ba + (bb - ba) * f);
    }

    /** 首尾补齐，保证 REPEAT / Sweep 无接缝跳变 */
    private static int[] seamlessColors(int[] colors) {
        if (colors == null || colors.length == 0) {
            return new int[]{0xFFFF4D6D, 0xFF9D7BFF, 0xFFFF4D6D};
        }
        if (colors[0] == colors[colors.length - 1]) {
            return colors;
        }
        int[] out = new int[colors.length + 1];
        System.arraycopy(colors, 0, out, 0, colors.length);
        out[out.length - 1] = colors[0];
        return out;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float size = Math.min(w, h);
        float pad = PAD_DP * density;
        float ringW = RING_WIDTH_DP * density;
        centerX = w / 2f;
        centerY = h / 2f;
        // 环带外缘贴 view 边留 pad，环带中心半径在此内收半个环宽
        float outerEdge = size / 2f - pad;
        ringRadius = outerEdge - ringW / 2f;
        // 方形色域严格内接在环带内缘：方形外接半径 = 环带内缘半径 × 0.9，
        // 保证方形角绝不会碰到/进入环带，视觉与命中都不重叠。
        float ringInner = ringRadius - ringW / 2f;
        innerSize = (float) (ringInner * 0.9 * Math.sqrt(2));
        ringRect.set(centerX - ringRadius, centerY - ringRadius,
                centerX + ringRadius, centerY + ringRadius);
        if (previewMode) {
            rebuildRingSweep();
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (previewMode) {
            drawPreview(canvas);
            return;
        }
        // 外圈：色相环，用 360 段细弧拼出连续彩虹
        float strokeW = RING_WIDTH_DP * density;
        int segments = 120;
        for (int i = 0; i < segments; i++) {
            float start = i * 360f / segments;
            float end = (i + 1) * 360f / segments;
            ringPaint.setColor(Color.HSVToColor(new float[]{start, 1f, 1f}));
            ringPaint.setStrokeWidth(strokeW);
            canvas.drawArc(ringRect, start, end - start, false, ringPaint);
        }
        // 内部：饱和度(横向) × 亮度(纵向) 方形色域
        float x0 = centerX - innerSize / 2f;
        float y0 = centerY - innerSize / 2f;
        float x1 = centerX + innerSize / 2f;
        float y1 = centerY + innerSize / 2f;
        // 底色 = 当前色相全饱和高亮，再叠加黑白渐变做出饱和/亮度
        int base = Color.HSVToColor(new float[]{hue, 1f, 1f});
        innerPaint.setShader(new LinearGradient(x0, y0, x1, y0,
                Color.WHITE, base, Shader.TileMode.CLAMP));
        canvas.drawRect(x0, y0, x1, y1, innerPaint);
        // 纵向叠加亮度（上亮下暗的小心机：用黑色渐变降低下方亮度）
        Paint vPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        vPaint.setShader(new LinearGradient(x0, y0, x0, y1,
                0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
        canvas.drawRect(x0, y0, x1, y1, vPaint);
        canvas.drawRect(x0, y0, x1, y1, selRingPaint);

        // 选中标记：色相环上的小圆点
        float ringAngle = (float) Math.toRadians(hue);
        float selX = centerX + ringRadius * (float) Math.cos(ringAngle);
        float selY = centerY + ringRadius * (float) Math.sin(ringAngle);
        selRingPaint.setColor(Color.BLACK);
        canvas.drawCircle(selX, selY, 8f * density, selRingPaint);
        selRingPaint.setColor(Color.WHITE);
        canvas.drawCircle(selX, selY, 6f * density, selRingPaint);

        // 中心取色点
        float px = x0 + sat * innerSize;
        float py = y1 - value * innerSize;
        selRingPaint.setColor(0xCC000000);
        canvas.drawCircle(px, py, 9f * density, selRingPaint);
        selRingPaint.setColor(Color.WHITE);
        canvas.drawCircle(px, py, 6f * density, selRingPaint);
    }

    /** 预览模式绘制：只画外圈环绕流彩光环（不再画内部正方形） */
    private void drawPreview(Canvas canvas) {
        if (ringSweep == null) {
            return;
        }
        float seconds = System.nanoTime() / 1_000_000_000f;
        float ringW = RING_WIDTH_DP * density;

        // 呼吸值统一算一次：外圈环与内部共用，保持同步
        float min = 1f - previewBreathRange / 100f;
        double phase = (seconds / (previewBreathPeriodMs / 1000f)) % 1.0;
        float breath = min + (1f - min)
                * (0.5f - 0.5f * (float) Math.cos(2 * Math.PI * phase));
        int breathAlpha = (int) (255 * breath);

        // 1) 外圈环：SweepGradient 绕中心旋转 → 彩虹沿环周持续流动
        if (ringSweep != null) {
            // 围绕中心每 previewFlowSpeed 换算成旋转角速度：流速(px/s)折 1°/px → 60px/s ≈ 1 圈/6s
            float angle = (seconds * previewFlowSpeed / 6f) % 360f;
            ringSweepMatrix.setRotate(angle, centerX, centerY);
            ringSweep.setLocalMatrix(ringSweepMatrix);
            ringSweepPaint.setShader(ringSweep);
            ringSweepPaint.setStyle(Paint.Style.STROKE);
            ringSweepPaint.setStrokeWidth(ringW);
            ringSweepPaint.setAlpha(breathAlpha);
            canvas.drawArc(ringRect, 0f, 360f, false, ringSweepPaint);
        }
        // 预览模式不再绘制内部正方形（流体/取色方形都不画），只留环绕流彩光环。

        // 持续驱动下一帧（流动/呼吸动画）——仅在确实可见时驱动，避免不可见时白耗 CPU
        if (isShown() && isAttachedToWindow()) {
            postInvalidateOnAnimation();
        }
    }

    /** 用多层叠加正弦波生成“流体/流水混沌”纹理，写入 fluidBitmap */
    private void updateFluid(float seconds) {
        if (fluidPixels == null || fluidPalette == null) {
            return;
        }
        int size = fluidSize;
        float t = seconds * (0.6f + previewFlowSpeed / 200f);
        int pal = fluidPalette.length;
        for (int y = 0; y < size; y++) {
            float ny = y / (float) size;
            int rowBase = y * size;
            for (int x = 0; x < size; x++) {
                float nx = x / (float) size;
                // 多层不同方向/频率的正弦波叠加 → 混沌流动
                float dx = nx - 0.5f;
                float dy = ny - 0.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float v = 0f;
                v += (float) Math.sin(nx * 5.1f + t * 0.9f);
                v += (float) Math.sin(ny * 4.3f - t * 0.7f);
                v += (float) Math.sin((nx + ny) * 7.0f + t * 1.2f);
                v += 0.6f * (float) Math.sin(dist * 12.0f - t * 1.6f);
                v += 0.4f * (float) Math.sin(nx * 2.0f - ny * 3.0f + t * 0.5f);
                // 水流动方向感：x 随时间推移 + 上面扭曲
                v += 0.5f * (float) Math.sin(nx * 9.0f - t * 2.0f);
                // 归一化并做对比度拉伸：v 实际多落在中部，直接 /9 会让颜色挤在调色板中段（绿色）。
                // 除以更小范围把分布拉开，再用对比度因子把 0.5 附近增强，使全色域都被取到。
                float k = (v / 3.2f) * 0.5f + 0.5f;
                k = (k - 0.5f) * 1.7f + 0.5f;  // 对比度放大
                if (k < 0f) {
                    k = 0f;
                } else if (k > 1f) {
                    k = 1f;
                }
                int idx = (int) (k * (pal - 1));
                if (idx >= pal) {
                    idx = pal - 1;
                }
                // 明暗层次：波峰提亮、波谷压暗 → 更接近"翻涌流水"的明暗对比
                int col = fluidPalette[idx];
                float boost = 0.72f + 0.55f * k;
                int r = (int) (((col >> 16) & 0xFF) * boost);
                int g = (int) (((col >> 8) & 0xFF) * boost);
                int b = (int) ((col & 0xFF) * boost);
                if (r > 255) {
                    r = 255;
                }
                if (g > 255) {
                    g = 255;
                }
                if (b > 255) {
                    b = 255;
                }
                fluidPixels[rowBase + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        fluidBitmap.setPixels(fluidPixels, 0, size, 0, 0, size, size);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        float dx = x - centerX;
        float dy = y - centerY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        float ringW = RING_WIDTH_DP * density;
        float ringInner = ringRadius - ringW / 2f;   // 环带内缘半径
        float ringOuter = ringRadius + ringW / 2f;   // 环带外缘半径
        // 方形色域的矩形范围
        float x0 = centerX - innerSize / 2f;
        float y0 = centerY - innerSize / 2f;
        float x1 = centerX + innerSize / 2f;
        float y1 = centerY + innerSize / 2f;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                // 禁止父级 ScrollView 抢走手势，否则拖动色盘会连页面一起滚。
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                // 锁定拖动区域：环带优先，其次方形色域，避免拖环时误改方形
                if (dist >= ringInner - 2f * density && dist <= ringOuter + 2f * density) {
                    dragMode = MODE_RING;
                } else if (x >= x0 && x <= x1 && y >= y0 && y <= y1) {
                    dragMode = MODE_SQUARE;
                } else {
                    dragMode = MODE_NONE;
                }
                updateFromTouch(dx, dy, x, y, x0, y0, x1, y1, dist);
                return dragMode != MODE_NONE;
            }
            case MotionEvent.ACTION_MOVE: {
                if (dragMode == MODE_NONE) {
                    return false; // 落在空白区：不拦截，交给父级（如页面滚动）
                }
                // 只更新 DOWN 时锁定的分量：拖环绝不改饱和度/亮度
                updateFromTouch(dx, dy, x, y, x0, y0, x1, y1, dist);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                dragMode = MODE_NONE;
                return true;
            }
            default:
                return super.onTouchEvent(event);
        }
    }

    /** 按锁定模式更新颜色分量并回调 */
    private void updateFromTouch(float dx, float dy, float x, float y,
                                 float x0, float y0, float x1, float y1, float dist) {
        if (dragMode == MODE_RING) {
            double angle = Math.atan2(dy, dx);
            hue = (float) Math.toDegrees(angle);
            if (hue < 0f) {
                hue += 360f;
            }
        } else if (dragMode == MODE_SQUARE) {
            // clamp 到 [0,1]：手指可以滑出方形边缘，但颜色仍停在边界
            sat = Math.max(0f, Math.min(1f, (x - x0) / innerSize));
            value = Math.max(0f, Math.min(1f, (y1 - y) / innerSize));
        } else {
            return; // 没锁定在环或方形上就不改任何分量
        }
        currentColor = Color.HSVToColor(new float[]{hue, sat, value});
        if (listener != null) {
            listener.onColorChanged(currentColor);
        }
        invalidate();
    }
}
