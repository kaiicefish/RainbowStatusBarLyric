package com.rainbow.statusbarlyric.core;

import com.rainbow.statusbarlyric.xp.XpHook;

import com.rainbow.statusbarlyric.xp.Xp;

import android.view.InputEvent;
import android.view.MotionEvent;

import java.lang.reflect.Method;


/**
 * 旁听宿主窗口收到的触摸事件。
 *
 * <p>悬浮窗保持不可触摸，不影响点下面的音乐软件；这里从宿主进程自己的
 * {@code InputEventReceiver} 回调里读出手指坐标，只读不改，再交给粒子系统。
 */
public final class InputEavesdropper {

    public interface TouchListener {
        void onTouch(float rawX, float rawY, int action);
    }

    private static volatile TouchListener listener;
    private static volatile boolean installed;

    private InputEavesdropper() {
    }

    public static void setListener(TouchListener l) {
        listener = l;
    }

    public static void install(com.rainbow.statusbarlyric.xp.Pkg lpparam) {
        if (installed) {
            return;
        }
        try {
            Class<?> receiver = Xp.findClass(
                    "android.view.InputEventReceiver", lpparam.classLoader);
            boolean hooked = false;
            for (Method method : receiver.getDeclaredMethods()) {
                String name = method.getName();
                Class<?>[] types = method.getParameterTypes();
                if (!"dispatchInputEvent".equals(name) && !"onInputEvent".equals(name)) {
                    continue;
                }
                boolean hasInputEvent = false;
                for (Class<?> type : types) {
                    if (type == InputEvent.class) {
                        hasInputEvent = true;
                        break;
                    }
                }
                if (!hasInputEvent) {
                    continue;
                }
                method.setAccessible(true);
                Xp.hook(method, new XpHook() {
                    @Override
                    protected void after(XpHook.Param param) {
                        Object event = findEvent(param.args);
                        if (event instanceof MotionEvent) {
                            dispatch((MotionEvent) event);
                        }
                    }
                });
                hooked = true;
            }
            installed = hooked;
            XLog.i("input eavesdrop hooked=" + hooked);
        } catch (Throwable t) {
            XLog.e("input eavesdrop install failed: " + t);
        }
    }

    private static Object findEvent(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof MotionEvent) {
                return arg;
            }
        }
        return null;
    }

    private static void dispatch(MotionEvent event) {
        TouchListener l = listener;
        if (l == null) {
            return;
        }
        try {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN
                    || action == MotionEvent.ACTION_MOVE
                    || action == MotionEvent.ACTION_UP
                    || action == MotionEvent.ACTION_CANCEL) {
                l.onTouch(event.getRawX(), event.getRawY(), action);
            }
        } catch (Throwable ignored) {
        }
    }
}
