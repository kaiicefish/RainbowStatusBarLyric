package com.rainbow.statusbarlyric.core;

import android.content.Context;
import android.content.Intent;

/**
 * 跨进程广播辅助：把一份 Intent 同时投递到本应用与 com.android.systemui。
 * <p>
 * 不引用任何 Xposed API，音乐软件进程 / 模块自身进程 / 设置界面都能安全使用。
 */
public final class BroadcastBus {

    /** SystemUI 进程包名 */
    public static final String SYSTEMUI_PKG = "com.android.systemui";

    /** SystemUI 侧渲染成功后的“我在画”心跳（发往本应用，用于让本应用让位） */
    public static final String ACTION_ACTIVE =
            "com.rainbow.statusbarlyric.action.SYSTEMUI_ACTIVE";

    /** SystemUI 启动时向本应用请求一份完整配置（避免它读不到配置只能用默认值） */
    public static final String ACTION_REQ_CONFIG =
            "com.rainbow.statusbarlyric.action.REQ_CONFIG";

    /** 触摸坐标转发（本应用服务 -> SystemUI 粒子，供“粒子触摸互动”用） */
    public static final String ACTION_TOUCH =
            "com.rainbow.statusbarlyric.action.TOUCH";
    public static final String EXTRA_TOUCH_X = "tx";
    public static final String EXTRA_TOUCH_Y = "ty";
    public static final String EXTRA_TOUCH_ACTION = "ta";

    /** 最近一次收到 SystemUI 渲染心跳的时间（进程内） */
    private static volatile long lastActiveAt = 0L;
    /** 心跳多久没来就认为 SystemUI 不再绘制（回退到本应用） */
    private static final long ACTIVE_TIMEOUT_MS = 8000L;

    private BroadcastBus() {
    }

    /** 把同一个 Intent 再投递一份给 SystemUI 进程（SystemUI 未注入时无人接收，无害）。 */
    public static void mirrorToSystemUi(Context context, Intent source) {
        if (context == null || source == null) {
            return;
        }
        try {
            Intent copy = new Intent(source);
            copy.setPackage(SYSTEMUI_PKG);
            context.sendBroadcast(copy);
        } catch (Throwable ignored) {
        }
    }

    /** SystemUI 侧调用：告诉本应用“我正在绘制”。 */
    public static void broadcastActive(Context context, boolean active) {
        if (context == null) {
            return;
        }
        try {
            Intent intent = new Intent(ACTION_ACTIVE);
            intent.setPackage(Config.PKG);
            intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            intent.putExtra("active", active);
            context.sendBroadcast(intent);
        } catch (Throwable ignored) {
        }
    }

    /** 收到 SystemUI 心跳时调用。 */
    public static void noteSystemUiActive() {
        lastActiveAt = System.currentTimeMillis();
    }

    /** SystemUI 是否正在绘制（心跳仍新鲜）。 */
    public static boolean isSystemUiActive() {
        return System.currentTimeMillis() - lastActiveAt < ACTIVE_TIMEOUT_MS;
    }

    /** SystemUI 启动时调用：向本应用要一份完整配置。 */
    public static void requestConfig(Context context) {
        if (context == null) {
            return;
        }
        try {
            Intent intent = new Intent(ACTION_REQ_CONFIG);
            intent.setPackage(Config.PKG);
            intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND
                    | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            context.sendBroadcast(intent);
        } catch (Throwable ignored) {
        }
    }

    /** 本应用服务把触摸的归一化原始坐标（0..1）转发给 SystemUI（粒子触摸互动）。 */
    public static void sendTouch(Context context, float nx, float ny, int action) {
        if (context == null) {
            return;
        }
        try {
            Intent intent = new Intent(ACTION_TOUCH);
            intent.setPackage(SYSTEMUI_PKG);
            intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            intent.putExtra(EXTRA_TOUCH_X, nx);
            intent.putExtra(EXTRA_TOUCH_Y, ny);
            intent.putExtra(EXTRA_TOUCH_ACTION, action);
            context.sendBroadcast(intent);
        } catch (Throwable ignored) {
        }
    }

    /** 本应用收到配置请求后调用：把完整配置回给 SystemUI。 */
    public static void replyConfig(Context context, java.util.Map<String, String> values) {
        if (context == null || values == null) {
            return;
        }
        try {
            Intent intent = new Intent(LyricBus.ACTION_CONFIG);
            for (java.util.Map.Entry<String, String> e : values.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    intent.putExtra(e.getKey(), e.getValue());
                }
            }
            intent.setPackage(SYSTEMUI_PKG);
            intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            context.sendBroadcast(intent);
        } catch (Throwable ignored) {
        }
    }
}
