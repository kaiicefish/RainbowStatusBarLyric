package com.rainbow.statusbarlyric.xp;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import io.github.libxposed.api.XposedInterface;

/** libxposed API 之上的薄封装。 */
public final class Xp {

    private static volatile XposedInterface xposed;
    private static volatile ClassLoader moduleLoader;

    private Xp() {
    }

    public static void attach(XposedInterface xp, ClassLoader loader) {
        xposed = xp;
        moduleLoader = loader;
    }

    public static XposedInterface iface() {
        return xposed;
    }

    public static void log(String msg) {
        XposedInterface xp = xposed;
        if (xp != null) {
            try {
                xp.log(4, "RainbowLyric", msg);
            } catch (Throwable ignored) {
            }
        }
        android.util.Log.i("RainbowLyric", msg);
    }

    public static Class<?> findClass(String name, ClassLoader loader) {
        try {
            return Class.forName(name, false, loader != null ? loader : moduleLoader);
        } catch (Throwable t) {
            throw new IllegalStateException("class not found: " + name, t);
        }
    }

    public static Method findMethodExact(Class<?> cls, String name, Class<?>... params) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name, params);
                m.setAccessible(true);
                return m;
            } catch (Throwable ignored) {
            }
        }
        throw new IllegalStateException("method not found: " + cls.getName() + "#" + name);
    }

    public static void hook(Method method, XpHook hook) {
        XposedInterface xp = xposed;
        if (xp == null) {
            throw new IllegalStateException("libxposed not attached");
        }
        xp.hook(method).intercept(hook);
    }

    public static void hook(Constructor<?> ctor, XpHook hook) {
        XposedInterface xp = xposed;
        if (xp == null) {
            throw new IllegalStateException("libxposed not attached");
        }
        xp.hook(ctor).intercept(hook);
    }

    public static void findAndHookMethod(String className, ClassLoader loader,
                                        String methodName, Object... paramsAndCallback) {
        Object last = paramsAndCallback[paramsAndCallback.length - 1];
        Class<?>[] types = new Class<?>[paramsAndCallback.length - 1];
        for (int i = 0; i < types.length; i++) {
            types[i] = (Class<?>) paramsAndCallback[i];
        }
        hook(findMethodExact(findClass(className, loader), methodName, types), (XpHook) last);
    }

    public static void findAndHookMethod(Class<?> cls, String methodName, Object... paramsAndCallback) {
        Object last = paramsAndCallback[paramsAndCallback.length - 1];
        Class<?>[] types = new Class<?>[paramsAndCallback.length - 1];
        for (int i = 0; i < types.length; i++) {
            types[i] = (Class<?>) paramsAndCallback[i];
        }
        hook(findMethodExact(cls, methodName, types), (XpHook) last);
    }

    public static void hookAllMethods(Class<?> cls, String methodName, XpHook hook) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals(methodName)) {
                    continue;
                }
                try {
                    m.setAccessible(true);
                    hook(m, hook);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static Object getObjectField(Object obj, String name) {
        try {
            return findField(obj.getClass(), name).get(obj);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Field findField(Class<?> cls, String name) throws NoSuchFieldException {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }
}