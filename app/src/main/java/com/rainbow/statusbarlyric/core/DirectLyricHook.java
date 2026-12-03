package com.rainbow.statusbarlyric.core;

import com.rainbow.statusbarlyric.xp.XpHook;

import com.rainbow.statusbarlyric.xp.Xp;

import android.content.Context;
import android.content.Intent;
import android.widget.TextView;

import com.rainbow.statusbarlyric.lyric.LyricDataReceiver;

import java.lang.reflect.Method;
import java.util.regex.Pattern;


/**
 * 直接抓网易云歌词文本，不依赖 SuperLyric。
 *
 * <p>SuperLyric 只在网易云全屏、歌词界面渲染时才发布歌词；小窗启动时网易云不渲染
 * 歌词界面，SuperLyric 抓不到，我们的悬浮窗就收不到任何文本。本类绕过 SuperLyric：
 * 在网易云进程里直接 hook 歌词控件的 {@code setText} / 歌词源方法，抓到一行候选文本
 * 就用 {@link LyricDataReceiver} 的广播喂给自绘悬浮窗，让它自己唤醒。
 *
 * <p>为避免把界面里的按钮、标题、数字误当成歌词，用启发式过滤：只放行长度适中、
 * 内容像歌词文本（含常见歌词字符、无URL/纯数字、非纯空白）的候选。
 */
public final class DirectLyricHook {

    private static volatile boolean hooked;
    private static volatile Context appContext;

    private static final Pattern LOOKS_LIKE_LYRIC = Pattern.compile(
            "[\\u4e00-\\u9fa5A-Za-z]");   // 至少含一个汉字或字母
    private static final Pattern SOUNDS_LIKE_UI = Pattern.compile(
            "(^|\\s)(https?://|www\\.|@|#|\\d{3,}|\\d{1,2}[:：]\\d{2})",
            Pattern.CASE_INSENSITIVE);

    private DirectLyricHook() {
    }

    public static void install(com.rainbow.statusbarlyric.xp.Pkg lpparam, Context ctx) {
        if (!hooked) {
            hooked = true;
            appContext = ctx;
        }
        hookTextViewSetText(lpparam.classLoader);
    }

    private static void hookTextViewSetText(ClassLoader cl) {
        Method target = null;
        for (Method method : TextView.class.getDeclaredMethods()) {
            if ("setText".equals(method.getName())
                    && method.getParameterTypes().length == 4) {
                target = method;
                break;
            }
        }
        if (target == null) {
            return;
        }
        target.setAccessible(true);
        try {
            Xp.hook(target, new XpHook() {
                @Override
                protected void after(XpHook.Param param) {
                    try {
                        if (!(param.thisObject instanceof TextView)) {
                            return;
                        }
                        // 只抓「真正的歌词悬浮窗」里的 setText：小窗界面其它文本框
                        // （标题、按钮等）全放过，避免把它们当歌词喂进去导致乱跳。
                        if (!OverlayTracker.isInOverlay((TextView) param.thisObject)) {
                            return;
                        }
                        Object arg = param.args[0];
                        if (!(arg instanceof CharSequence)) {
                            return;
                        }
                        CharSequence cs = (CharSequence) arg;
                        if (isEmptyOrStatus(cs)) {
                            return;
                        }
                        String text = cs.toString().trim();
                        if (!looksLikeLyric(text)) {
                            return;
                        }
                        forward(text);
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** 过滤掉空串、网易云的提示性文案（歌词加载中、暂无歌词……） */
    private static boolean isEmptyOrStatus(CharSequence cs) {
        if (cs == null || cs.length() == 0) {
            return true;
        }
        String t = cs.toString().trim();
        if (t.isEmpty()) {
            return true;
        }
        String[] block = {
                "努力获取歌词", "暂不支持滚动", "纯音乐", "暂无歌词",
                "无歌词", "歌词加载失败", "......", "加载中", "加载失败"
        };
        for (String s : block) {
            if (t.contains(s)) {
                return true;
            }
        }
        return false;
    }

    /** 启发式：像歌词文本（含汉字/字母、非纯空白、非 UI 噪音）且长度适中 */
    private static boolean looksLikeLyric(String text) {
        if (text.length() < 1 || text.length() > 200) {
            return false;
        }
        if (!LOOKS_LIKE_LYRIC.matcher(text).find()) {
            return false;
        }
        return !SOUNDS_LIKE_UI.matcher(text).find();
    }

    /** 把歌词文本广播给模块常驻服务，让自绘悬浮窗唤醒显示 */
    private static void forward(String text) {
        Context ctx = appContext;
        if (ctx == null) {
            return;
        }
        try {
            Intent intent = new Intent(LyricDataReceiver.ACTION);
            intent.setPackage("com.maple.starcurtain");
            intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND
                    | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            intent.putExtra(LyricDataReceiver.EXTRA_TEXT, text);
            ctx.sendBroadcast(intent);
            BroadcastBus.mirrorToSystemUi(ctx, intent);
        } catch (Throwable ignored) {
        }
    }
}
