package com.rainbow.statusbarlyric.core;

import com.rainbow.statusbarlyric.xp.XpHook;

import com.rainbow.statusbarlyric.xp.Xp;

import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;


/**
 * 隐藏网易云原版桌面/状态栏歌词。
 *
 * <p>只在 FloatLyricView 的 onDraw 上置空。网易云内部的状态机、换句回调
 * 都照常运行，只是最终不再把原歌词画出来；关闭模块后原歌词会恢复。
 */
public final class NeteaseLyricSuppressor {

    private static final String FLOAT_VIEW =
            "com.netease.cloudmusic.module.lyric.floatlyric.FloatLyricView";
    private static final String STATUS_CONTAINER =
            "com.netease.cloudmusic.module.lyric.statuslyric.StatusLyricContainer";
    /** 网易云自绘歌词根节点：这些根节点下的整棵树都交给模块自己的悬浮窗。 */
    private static final Map<View, Boolean> HIDDEN_ROOTS =
            Collections.synchronizedMap(new WeakHashMap<View, Boolean>());

    private static volatile boolean hooked;
    /** 配置里自绘歌词启用时，即使窗口在独立服务进程，也要隐藏网易云原歌词。 */
    private static volatile boolean suppressByConfig;

    /** 配置热更新时同步「是否隐藏网易云原歌词」，运行中可实时切换。 */
    public static void setSuppressByConfig(boolean suppress) {
        suppressByConfig = suppress;
    }

    private NeteaseLyricSuppressor() {
    }

    public static void install(com.rainbow.statusbarlyric.xp.Pkg lpparam,
                               boolean suppressByConfig) {
        if (hooked) {
            return;
        }
        NeteaseLyricSuppressor.suppressByConfig = suppressByConfig;
        try {
    
        Xp.findAndHookMethod(FLOAT_VIEW, lpparam.classLoader,
                    "onDraw", Canvas.class, new XpHook() {
                        @Override
                        protected void before(XpHook.Param param) {
                            if (suppressByConfig) {
                                param.setResult(null);
                            }
                        }
                    });
            hooked = true;
            XLog.i("netease float lyric draw suppressed");
        } catch (Throwable t) {
            XLog.e("netease lyric suppressor failed: " + t);
        }
        installStatusLyricHooks(lpparam);
        trackNeteaseOverlayRoots(lpparam);
        hookBaseViewDraw(lpparam);
    }

    private static void installStatusLyricHooks(com.rainbow.statusbarlyric.xp.Pkg lpparam) {
        try {
            Xp.findAndHookMethod(STATUS_CONTAINER, lpparam.classLoader,
                    "setLyricVisible", boolean.class, new XpHook() {
                        @Override
                        protected void before(XpHook.Param param) {
                            if (suppressByConfig
                                    && Boolean.TRUE.equals(param.args[0])) {
                                // 原歌词直接不显示，状态机继续照常推进。
                                param.args[0] = false;
                            }
                        }
                    });
            Xp.findAndHookMethod(STATUS_CONTAINER, lpparam.classLoader,
                    "j", String.class, new XpHook() {
                        @Override
                        protected void before(XpHook.Param param) {
                            if (suppressByConfig) {
                                param.args[0] = "";
                            }
                        }
                    });
            XLog.i("netease status lyric suppressed");
        } catch (Throwable t) {
            XLog.e("netease status lyric suppressor failed: " + t);
        }
    }

    private static void trackNeteaseOverlayRoots(com.rainbow.statusbarlyric.xp.Pkg lpparam) {
        String[] classes = {
                "android.view.WindowManagerImpl",
                "android.view.WindowManagerGlobal",
        };
        int hooked = 0;
        for (String className : classes) {
            Class<?> clazz;
            try {
                clazz = Xp.findClass(className, lpparam.classLoader);
            } catch (Throwable t) {
                continue;
            }
            for (Method method : clazz.getDeclaredMethods()) {
                if (!"addView".equals(method.getName())) {
                    continue;
                }
                boolean hasView = false;
                boolean hasParams = false;
                for (Class<?> type : method.getParameterTypes()) {
                    if (type == View.class) {
                        hasView = true;
                    }
                    if (type == ViewGroup.LayoutParams.class) {
                        hasParams = true;
                    }
                }
                if (!hasView || !hasParams) {
                    continue;
                }
                method.setAccessible(true);
                try {
                    Xp.hook(method, new XpHook() {
                        @Override
                        protected void after(XpHook.Param param) {
                            try {
                                Object root = param.args[0];
                                if (root instanceof View
                                        && isNeteaseLyricRoot(((View) root).getClass().getName())) {
                                    HIDDEN_ROOTS.put((View) root, Boolean.TRUE);
                                }
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                    hooked++;
                } catch (Throwable ignored) {
                }
            }
        }
        if (hooked > 0) {
            XLog.i("track netease overlay roots addView x" + hooked);
        }
    }

    private static void hookBaseViewDraw(com.rainbow.statusbarlyric.xp.Pkg lpparam) {
        try {
            Xp.findAndHookMethod("android.view.View", lpparam.classLoader,
                    "draw", Canvas.class, new XpHook() {
                        @Override
                        protected void before(XpHook.Param param) {
                            if (!suppressByConfig) {
                                return;
                            }
                            Object self = param.thisObject;
                            if (self instanceof View && isUnderHiddenRoot((View) self)) {
                                param.setResult(null);
                            }
                        }
                    });
            XLog.i("netease overlay draw tree suppressed");
        } catch (Throwable t) {
            XLog.e("netease overlay draw tree hook failed: " + t);
        }
    }

    private static boolean isUnderHiddenRoot(View view) {
        View current = view;
        while (current != null) {
            if (HIDDEN_ROOTS.containsKey(current)) {
                return true;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    private static boolean isNeteaseLyricRoot(String className) {
        return className != null
                && (className.contains(".module.lyric.floatlyric.")
                || className.contains(".module.lyric.statuslyric."));
    }
}
