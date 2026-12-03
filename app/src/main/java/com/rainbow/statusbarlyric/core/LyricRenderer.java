package com.rainbow.statusbarlyric.core;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 离屏渲染统一调度：扭曲 / 粒子都需要「先把整句歌词画到离屏位图、
 * 处理后再贴回真实画布」，共用同一套离屏，避免多层离屏叠加。
 * <p>
 * 一个宿主 View 对应一份 {@link State}（桌面歌词、状态栏歌词各一份）。
 * 流程（由 {@link PaintTinter} 在 {@link DrawHook} 回调里驱动）：
 * <pre>
 *   begin：返回离屏 canvas 让宿主正常绘制（不需要离屏就原样返回 real）
 *   end  ：宿主画完后，按配置扭曲合成，并持续补充粒子
 * </pre>
 * 粒子状态（{@link DissolveEffect}）按 View 独立保存，{@link State} 只存离屏位图。
 */
public final class LyricRenderer {

    private LyricRenderer() {
    }

    /** 每个宿主 View 的离屏状态 */
    static final class State {
        Bitmap bitmap;
        Canvas canvas;
        int pad;
    }

    private static final Map<View, State> STATES = new WeakHashMap<>();

    /** 是否需要离屏：总开关开、命中目标窗口、且任一离屏特效开启 */
    static boolean needed(View view, Config cfg) {
        if (cfg == null || !cfg.enabled() || view == null) {
            return false;
        }
        if (!OverlayTracker.isInOverlay(view)) {
            return false;
        }
        return cfg.warpEnabled() || cfg.dissolveEnabled();
    }

    private static State stateOf(View view) {
        State s = STATES.get(view);
        if (s == null) {
            s = new State();
            STATES.put(view, s);
        }
        return s;
    }

    static void remove(View view) {
        State s = STATES.remove(view);
        recycle(s);
        DissolveEffect.clear(view);
    }

    /** 开关关闭时由 PaintTinter 调用：停掉该 View 的离屏与残留粒子 */
    static void release(View view) {
        remove(view);
    }

    /** 全部离屏效果关闭 / 配置重置时，释放所有离屏位图与粒子 */
    static void releaseAll() {
        clear();
    }

    static void clear() {
        for (State s : STATES.values()) {
            recycle(s);
        }
        STATES.clear();
        DissolveEffect.clear();
    }

    private static void recycle(State s) {
        if (s == null) {
            return;
        }
        if (s.bitmap != null) {
            s.bitmap.recycle();
            s.bitmap = null;
        }
        s.canvas = null;
    }

    /**
     * draw 前：需要离屏就返回离屏画布，否则原样返回 real。
     */
    static Canvas begin(View view, Canvas real, boolean isRoot, Config cfg) {
        if (real == null || !isRoot || !needed(view, cfg)) {
            return real;
        }
        int vw = view.getWidth();
        int vh = view.getHeight();
        if (vw <= 0 || vh <= 0) {
            return real;
        }

        // 扭曲分块要读边缘外像素，四周留边
        int pad = 4;
        if (cfg.warpEnabled()) {
            pad = (int) Math.ceil(cfg.warpAmplitude() * 1.6) + 4;
            pad = Math.min(pad, 48);
        }

        int bw = vw + pad * 2;
        int bh = vh + pad * 2;

        State s = stateOf(view);
        boolean sizeChanged = s.bitmap == null
                || s.bitmap.getWidth() != bw || s.bitmap.getHeight() != bh;
        if (sizeChanged) {
            if (s.bitmap != null) {
                s.bitmap.recycle();
            }
            try {
                s.bitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                s.canvas = new Canvas(s.bitmap);
                // software 离屏 Canvas 不会自动走 RecordingCanvas 的 hook，
                // 必须显式挂一次 drawText，否则画到离屏上的文字挂不上渐变
                DrawHook.ensureCanvasHooked(s.canvas);
            } catch (Throwable t) {
                XLog.e("offscreen alloc failed " + bw + "x" + bh + ": " + t);
                s.bitmap = null;
                s.canvas = null;
                return real;
            }
        }

        s.pad = pad;
        s.bitmap.eraseColor(0);
        // 每帧从单位矩阵开始，避免上一帧的 translate 逐帧累积偏移
        s.canvas.setMatrix(null);
        s.canvas.translate(pad, pad);
        return s.canvas;
    }

    /**
     * 真正的合成，real 为真实画布（由 PaintTinter.onComposite 传入）。
     */
    static void composite(View view, Canvas real, Config cfg) {
        if (real == null) {
            return;
        }
        State s = STATES.get(view);
        if (s == null || s.bitmap == null) {
            return;
        }

        boolean warpEnabled = cfg.warpEnabled();
        boolean dissolveEnabled = cfg.dissolveEnabled();

        // 持续粒子：不从文字里挖洞，而是沿文字轮廓持续向外补粒子
        if (dissolveEnabled) {
            DissolveEffect.emit(view, s.bitmap, s.pad, cfg);
        }

        if (warpEnabled) {
            WarpEffect.composite(real, s.bitmap, s.pad, cfg);
        } else {
            real.drawBitmap(s.bitmap, -s.pad, -s.pad, null);
        }
        if (dissolveEnabled) {
            DissolveEffect.draw(view, real, cfg);
        }
    }
}
