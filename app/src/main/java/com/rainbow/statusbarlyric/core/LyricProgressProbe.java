package com.rainbow.statusbarlyric.core;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.TextView;

import com.rainbow.statusbarlyric.lyric.LyricDataReceiver;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 在网易云进程里抓「已唱到第几个字符」的逐字进度，并跨进程推给模块常驻服务。
 *
 * <p>网易云的歌词界面用 ForegroundColorSpan 逐字染色表示演唱进度：已唱字符被着色，
 * span 的 end ≈ 已唱到第几个字符。本类周期性扫描所有窗口里的 TextView，用颜色分组
 * 算法读逐字染色进度，经广播（LyricDataReceiver.ACTION + EXTRA_WORD_CHAR）喂给模块进程。
 * 不依赖 OverlayTracker，也不用「当前行」预校验（避免行丢失时完全失效）。
 *
 * <p>抓不到（歌词未逐字染色、跨进程推不到时由模块进程判定）则安静降级：模块进程
 * 自动退回时间窗均分。
 */
public final class LyricProgressProbe {

    private static final AtomicLong SEQ = new AtomicLong(0L);
    private static final AtomicLong LAST_BROADCAST = new AtomicLong(0L);
    private static volatile boolean started;

    private LyricProgressProbe() {
    }

    /** 网易云进程内安装：启动周期性扫描。 */
    public static void install(Context ctx) {
        if (started) {
            return;
        }
        started = true;
        // 一次性诊断：确认能否扫到窗口根
        try {
            XLog.d("progress probe: windowRoots=" + windowRoots().size() + " install");
        } catch (Throwable t) {
            XLog.d("progress probe: install windowRoots err " + t);
        }
        final Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    scanAndPush(ctx);
                } catch (Throwable ignored) {
                }
                h.postDelayed(this, 250L);
            }
        }, 250L);
    }

    /** 扫描所有窗口根里的 TextView，取逐字染色进度并广播。 */
    private static void scanAndPush(Context ctx) {
        int charIndex = -1;
        String line = "";
        try {
            List<View> roots = windowRoots();
            for (View root : roots) {
                if (root == null) {
                    continue;
                }
                Result r = scanViewRecursive(root);
                if (r != null && r.charIndex > charIndex) {
                    charIndex = r.charIndex;
                    line = r.text;
                }
            }
        } catch (Throwable ignored) {
        }
        if (charIndex < 0) {
            LogState.update(-1, line);
            return; // 没有逐字染色，降级
        }
        LogState.update(charIndex, line);
        // 限流：最多每 200ms 推一次
        long now = android.os.SystemClock.elapsedRealtime();
        long last = LAST_BROADCAST.get();
        if (now - last < 200L) {
            return;
        }
        LAST_BROADCAST.set(now);
        broadcast(ctx, line, charIndex);
    }

    private static final class Result {
        final int charIndex;
        final String text;

        Result(int charIndex, String text) {
            this.charIndex = charIndex;
            this.text = text;
        }
    }

    /** 递归扫描 View 树里的 TextView，返回带逐字染色进度的最佳 {@link Result}；无则 null。 */
    private static Result scanViewRecursive(View view) {
        if (view == null) {
            return null;
        }
        Result best = scanTextView(view);
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Result r = scanViewRecursive(group.getChildAt(i));
                if (r != null && (best == null || r.charIndex > best.charIndex)) {
                    best = r;
                }
            }
        }
        return best;
    }

    /** 读单个 TextView 的逐字染色进度；非逐字染色/长度不像歌词返回 null。 */
    private static Result scanTextView(View view) {
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            CharSequence text = tv.getText();
            if (text instanceof Spanned) {
                Spanned sp = (Spanned) text;
                String t = text.toString();
                int len = t.length();
                // 歌词行长度通常 2~60 字；太长/太短排除
                if (len < 2 || len > 80) {
                    return null;
                }
                Object[] spans = sp.getSpans(0, len, Object.class);
                if (spans == null || spans.length == 0) {
                    return null;
                }
                // 颜色分组：找覆盖 index 0 的 span 颜色作为「已唱色」base
                Integer baseColor = null;
                for (Object s : spans) {
                    Integer color = spanColor(s);
                    if (color == null || sp.getSpanStart(s) > 0) {
                        continue;
                    }
                    if (baseColor == null) {
                        baseColor = color;
                    }
                }
                if (baseColor == null) {
                    return null; // 第 0 字符无色，非逐字染色
                }
                // 合并从 0 连续的同色区间
                int covered = 0;
                boolean progressed = true;
                while (progressed) {
                    progressed = false;
                    for (Object s : spans) {
                        Integer color = spanColor(s);
                        if (color == null || !color.equals(baseColor)) {
                            continue;
                        }
                        int start = sp.getSpanStart(s);
                        int end = sp.getSpanEnd(s);
                        if (start <= covered && end > covered) {
                            covered = end;
                            progressed = true;
                        }
                    }
                }
                if (covered >= len) {
                    return null; // 整行已唱同色：非逐字进度
                }
                if (covered > 0) {
                    return new Result(covered, t);
                }
            }
        }
        return null;
    }

    /** 取 span 颜色：ForegroundColorSpan 或类名带 Karaoke/Highlight/Color 的自定义 CharacterStyle */
    private static Integer spanColor(Object span) {
        try {
            if (span instanceof ForegroundColorSpan) {
                return ((ForegroundColorSpan) span).getForegroundColor();
            }
            if (span instanceof android.text.style.CharacterStyle) {
                String name = span.getClass().getName();
                if (name.contains("Color") || name.contains("color")
                        || name.contains("Karaoke") || name.contains("karaoke")
                        || name.contains("Highlight")) {
                    if (name.contains("Color")) {
                        for (java.lang.reflect.Method m : span.getClass().getMethods()) {
                            if (("getColor".equals(m.getName())
                                    || "getForegroundColor".equals(m.getName()))
                                    && m.getParameterTypes().length == 0) {
                                Object v = m.invoke(span);
                                if (v instanceof Integer) {
                                    return (Integer) v;
                                }
                            }
                        }
                    }
                    return 0; // 哨兵 0：视为染色 span，参与分组
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** 从 WindowManagerGlobal 遍历所有 ViewRootImpl 的根 View（含 Activity + 悬浮窗）。 */
    private static List<View> windowRoots() {
        List<View> out = new java.util.ArrayList<>();
        try {
            Class<?> wmg = Class.forName("android.view.WindowManagerGlobal");
            Object wmgInstance = wmg.getMethod("getInstance").invoke(null);
            try {
                java.lang.reflect.Field rootsField = wmg.getDeclaredField("mRoots");
                rootsField.setAccessible(true);
                Object roots = rootsField.get(wmgInstance);
                if (roots instanceof List) {
                    for (Object vr : ((List<?>) roots)) {
                        View v = viewOfRoot(vr);
                        if (v != null) {
                            out.add(v);
                        }
                    }
                    return out;
                }
            } catch (Throwable ignored) {
            }
            try {
                java.lang.reflect.Field viewsField = wmg.getDeclaredField("mViews");
                viewsField.setAccessible(true);
                Object views = viewsField.get(wmgInstance);
                if (views instanceof List) {
                    for (Object o : ((List<?>) views)) {
                        if (o instanceof View) {
                            out.add((View) o);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static View viewOfRoot(Object viewRootImpl) {
        try {
            java.lang.reflect.Method m = viewRootImpl.getClass().getMethod("getView");
            Object v = m.invoke(viewRootImpl);
            return v instanceof View ? (View) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void broadcast(Context ctx, String line, int charIndex) {
        try {
            Intent intent = new Intent(LyricDataReceiver.ACTION);
            intent.setPackage(Config.PKG);
            intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND
                    | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            intent.putExtra(LyricDataReceiver.EXTRA_WORD_SEQ, SEQ.incrementAndGet());
            intent.putExtra(LyricDataReceiver.EXTRA_WORD_LINE, line);
            intent.putExtra(LyricDataReceiver.EXTRA_WORD_CHAR, charIndex);
            ctx.sendBroadcast(intent);
            BroadcastBus.mirrorToSystemUi(ctx, intent);
        } catch (Throwable ignored) {
        }
    }

    /** 仅状态变化时打印，避免每 250ms 刷屏。 */
    private static final class LogState {
        private static int lastChar = Integer.MIN_VALUE;
        private static String lastLine = "";

        static synchronized void update(int charIndex, String line) {
            if (charIndex != lastChar || !line.equals(lastLine)) {
                lastChar = charIndex;
                lastLine = line;
                XLog.d("progress probe: char=" + charIndex
                        + " line=" + (line.length() > 12 ? line.substring(0, 12) : line));
            }
        }
    }

    /** 当前歌词行文本的跨进程桥（网易云进程收到 SuperLyric 行时写入）。 */
    public static final class LyricProgressLineHolder {
        private static volatile String line = "";

        public static void set(String value) {
            line = value == null ? "" : value;
        }

        public static String get() {
            return line;
        }
    }
}
