package com.rainbow.statusbarlyric.view;

import android.content.BroadcastReceiver;
import android.content.ComponentCallbacks;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import com.rainbow.statusbarlyric.core.Config;
import com.rainbow.statusbarlyric.core.ConfigStore;
import com.rainbow.statusbarlyric.core.DissolveEffect;
import com.rainbow.statusbarlyric.core.InputEavesdropper;
import com.rainbow.statusbarlyric.core.LyricBus;
import com.rainbow.statusbarlyric.core.SuperLyricBridge;
import com.rainbow.statusbarlyric.core.XLog;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * 自绘歌词悬浮窗的生命周期与布局管理。
 *
 * <p>窗口使用 TYPE_APPLICATION_OVERLAY，声明为不可触摸，因此网易云本身
 * 的操作/点击不受影响；窗口大小按“歌词高度 + 粒子消散高度”计算，粒子不会再
 * 被网易云的小 View 边界切断。
 */
public final class RainbowOverlayHost {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final long LEASE_TIMEOUT_MS = 90_000L;

    private static volatile RainbowOverlayHost instance;

    private final Context context;
    private final WindowManager windowManager;
    private final ConfigHolder holder = new ConfigHolder();
    private final File leaseFile;

    private RainbowOverlayView view;
    private WindowManager.LayoutParams lastParams;
    private WindowManager.LayoutParams params;
    private boolean started;
    private boolean leaseHeld;

    private final ComponentCallbacks configCallbacks = new ComponentCallbacks() {
        @Override
        public void onConfigurationChanged(Configuration newConfig) {
            updateLayout();
        }

        @Override
        public void onLowMemory() {
        }
    };

    private DisplayManager displayManager;
    /** 旋转/折叠/分辨率变化也要重新摆窗，否则横屏会把竖屏尺寸的画布拉伸/错位。 */
    private final DisplayManager.DisplayListener displayListener =
            new DisplayManager.DisplayListener() {
                @Override
                public void onDisplayAdded(int displayId) {
                }

                @Override
                public void onDisplayRemoved(int displayId) {
                }

                @Override
                public void onDisplayChanged(int displayId) {
                    if (Looper.myLooper() == Looper.getMainLooper()) {
                        updateLayout();
                    } else {
                        MAIN.post(RainbowOverlayHost.this::updateLayout);
                    }
                }
            };

    private final InputEavesdropper.TouchListener inputTouch = (rawX, rawY, action) -> {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            applyInputTouch(rawX, rawY, action);
        } else {
            MAIN.post(() -> applyInputTouch(rawX, rawY, action));
        }
    };

    private final BroadcastReceiver configReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            try {
                Map<String, String> mem = extrasToMap(intent);
                Config cfg = mem != null && !mem.isEmpty()
                        ? new Config(mem) : null;
                if (cfg != null) {
                    // 只在模块自己的进程里落盘；SystemUI 进程只应用、不写配置，
                    // 否则会把配置写进 SystemUI 的私有目录/公共副本。
                    if (Config.PKG.equals(ctx.getPackageName())) {
                        ConfigStore.save(ctx, mem);
                    }
                    applyConfig(cfg);
                }
            } catch (Throwable t) {
                XLog.e("overlay config update failed: " + t);
            }
        }
    };

    private RainbowOverlayHost(Context ctx) {
        context = ctx.getApplicationContext();
        windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        leaseFile = new File(context.getFilesDir(), "rainbow_overlay_lease");
    }

    public static void start(Context ctx, Config cfg) {
        synchronized (RainbowOverlayHost.class) {
            if (instance == null) {
                instance = new RainbowOverlayHost(ctx);
            }
            instance.applyConfig(cfg);
        }
    }

    public static void stop() {
        RainbowOverlayHost host;
        synchronized (RainbowOverlayHost.class) {
            host = instance;
        }
        if (host != null) {
            host.stopInternal();
        }
    }

    public static void setLyric(final String lyric) {
        setLyricPacket(lyric == null || lyric.isEmpty()
                ? null : new SuperLyricBridge.LyricPacket(lyric, null, null, null));
    }

    public static void setLyricPacket(final SuperLyricBridge.LyricPacket packet) {
        onLyricEvent(packet);
    }

    /** 熄屏/强制关闭：立即清掉字幕与粒子（不炸开）。 */
    public static void clearImmediately() {
        final RainbowOverlayHost host = instance;
        if (host == null) {
            return;
        }
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (host.view != null) {
                        host.view.clearImmediately();
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    /** 收到歌词：可能由主进程或同包其它进程承载，谁拿到租约谁显示。 */
    public static void onLyricEvent(final SuperLyricBridge.LyricPacket packet) {
        final RainbowOverlayHost host = instance;
        if (host == null || !host.holder.enabled) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            host.onLyricEventOnMain(packet);
        } else {
            MAIN.post(() -> {
                host.onLyricEventOnMain(packet);
            });
        }
    }

    private void onLyricEventOnMain(SuperLyricBridge.LyricPacket packet) {
        if (!holder.enabled) {
            return;
        }
        if (!holder.active && !acquireLease()) {
            // 同包另一个进程正持有悬浮窗，本进程不重复弹窗
            return;
        }
        if (!holder.active) {
            holder.active = true;
        }
        touchLease();
        ensureVisibleOnMain();
        updateLyric(packet);
    }

    /** 收到歌词前调用：首次加窗被系统拒掉后，等权限可用时能自动补上。 */
    public static void ensureVisible() {
        RainbowOverlayHost host = instance;
        if (host == null || !host.holder.active) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            host.ensureVisibleOnMain();
        } else {
            MAIN.post(host::ensureVisibleOnMain);
        }
    }

    private void ensureVisibleOnMain() {
        if (view == null || !view.isAttachedToWindow()) {
            updateLayout();
        }
    }

    public static boolean isActive() {
        RainbowOverlayHost host = instance;
        return host != null && host.holder.active;
    }

    private void applyConfig(final Config cfg) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(() -> applyConfigOnMain(cfg));
            return;
        }
        applyConfigOnMain(cfg);
    }

    private void applyConfigOnMain(Config cfg) {
        if (cfg == null) {
            return;
        }
        holder.config = cfg;
        ensureStarted();
        boolean enabled = cfg.enabled() && cfg.anyTargetEnabled() && cfg.ownOverlayEnabled();
        holder.enabled = enabled;
        if (cfg.touchReactEnabled()) {
            InputEavesdropper.setListener(inputTouch);
        }
        if (!enabled) {
            if (holder.active) {
                holder.active = false;
                hide();
            }
            return;
        }
        if (!holder.active && !acquireLease()) {
            // 同包其它进程已持窗；本进程等到歌词事件时再尝试接管
            return;
        }
        if (!holder.active) {
            holder.active = true;
        }
        if (view != null) {
            view.setConfig(cfg);
        }
        updateLayout();
    }

    private synchronized boolean acquireLease() {
        if (leaseHeld) {
            writeLease();
            return true;
        }
        long now = System.currentTimeMillis();
        long[] owner = readLease();
        if (owner != null
                && owner[0] != android.os.Process.myPid()
                && isProcessAlive((int) owner[0])
                && now - owner[1] < LEASE_TIMEOUT_MS) {
            return false;
        }
        leaseHeld = true;
        writeLease();
        return true;
    }

    private synchronized void touchLease() {
        if (leaseHeld) {
            writeLease();
        }
    }

    private void writeLease() {
        try {
            FileOutputStream out = new FileOutputStream(leaseFile, false);
            try {
                out.write((android.os.Process.myPid() + "\n"
                        + System.currentTimeMillis()).getBytes("UTF-8"));
            } finally {
                out.close();
            }
        } catch (Throwable ignored) {
        }
    }

    private long[] readLease() {
        try {
            FileInputStream in = new FileInputStream(leaseFile);
            try {
                BufferedReader reader = new BufferedReader(new InputStreamReader(in));
                String pid = reader.readLine();
                String time = reader.readLine();
                if (pid != null && time != null) {
                    return new long[]{Long.parseLong(pid.trim()),
                            Long.parseLong(time.trim())};
                }
            } finally {
                in.close();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean isProcessAlive(int pid) {
        return new File("/proc/" + pid).exists();
    }

    private void ensureStarted() {
        if (started) {
            return;
        }
        try {
            IntentFilter filter = new IntentFilter(LyricBus.ACTION_CONFIG);
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(configReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                context.registerReceiver(configReceiver, filter);
            }
            context.registerComponentCallbacks(configCallbacks);
            try {
                displayManager = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
                if (displayManager != null) {
                    displayManager.registerDisplayListener(displayListener, MAIN);
                }
            } catch (Throwable ignored) {
            }
            started = true;
            XLog.i("overlay host started");
        } catch (Throwable t) {
            XLog.e("overlay host register failed: " + t);
        }
    }

    private void updateLyric(SuperLyricBridge.LyricPacket packet) {
        if (!holder.active || view == null) {
            return;
        }
        if (packet == null || packet.text == null || packet.text.trim().isEmpty()) {
            // 歌词为空（暂停/停止）：清词，但让已有粒子自然消散后再隐藏（由 view 的 idleListener 回调 hide）
            view.setLyric("");
        } else {
            if (!view.isAttachedToWindow()) {
                ensureVisibleOnMain();   // 之前 hide() 过，重新 addView
            }
            view.setLyricPacket(packet);
        }
    }

    /** 输入旁听来的屏幕坐标 -> overlay 内部坐标，交给粒子视图。 */
    private void applyInputTouch(float rawX, float rawY, int action) {
        if (view == null || params == null) {
            return;
        }
        view.setExternalTouch(rawX - params.x, rawY - params.y, action);
    }

    /** Root 全局触摸监听喂进来的屏幕坐标（同包多进程共享同一静态实现）。 */
    public static void setScreenTouch(float rawX, float rawY, int action) {
        RainbowOverlayHost host = instance;
        if (host == null || host.view == null || host.params == null) {
            return;
        }
        // 只在「粒子触摸互动」开启时才处理（回调端判断，用实时 config，权威可靠）
        Config cfg = host.holder.config;
        if (cfg == null || !cfg.touchReactEnabled()) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            host.applyInputTouch(rawX, rawY, action);
        } else {
            MAIN.post(() -> host.applyInputTouch(rawX, rawY, action));
        }
    }

    /**
     * 归一化原始触摸（0..1，沿原生竖屏 X/Y）→ 屏幕坐标。
     * 用渲染视图自己的宽高与显示旋转换算，横屏/竖屏都按当前画面走，
     * 不再依赖上报端进程的 Display（那里可能拿到过期 rotation）。
     */
    public static void setNormalizedTouch(float nx, float ny, int action) {
        RainbowOverlayHost host = instance;
        if (host == null || host.view == null || host.params == null) {
            return;
        }
        int w = host.view.getWidth();
        int h = host.view.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        int rot = 0;
        try {
            android.view.Display d = host.view.getDisplay();
            if (d != null) {
                rot = d.getRotation();
            }
        } catch (Throwable ignored) {
        }
        float lx;
        float ly;
        switch (rot) {
            case android.view.Surface.ROTATION_90:
                lx = ny * w;
                ly = (1f - nx) * h;
                break;
            case android.view.Surface.ROTATION_270:
                lx = (1f - ny) * w;
                ly = nx * h;
                break;
            case android.view.Surface.ROTATION_180:
                lx = (1f - nx) * w;
                ly = (1f - ny) * h;
                break;
            default:
                lx = nx * w;
                ly = ny * h;
                break;
        }
        setScreenTouch(lx, ly, action);
    }

    private void updateLayout() {
        if (!holder.active || holder.config == null) {
            return;
        }
        Config cfg = holder.config;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        // 悬浮窗要铺满真实屏幕，不能用「应用窗口」尺寸：模块 App 被打开成小窗/分屏时，
        // getResources().getDisplayMetrics() 会返回缩小的应用窗口尺寸，导致歌词上移/错位。
        // 用默认显示的真实尺寸，保证任何窗口形态下歌词悬浮窗恒为全屏、歌词位置稳定。
        DisplayMetrics real = new DisplayMetrics();
        try {
            windowManager.getDefaultDisplay().getRealMetrics(real);
        } catch (Throwable t) {
            real.setTo(dm);
        }
        float density = dm.density;
        float fontScale = cfg.followSystemFont() ? dm.scaledDensity / density : 1f;
        float textSp = cfg.fontSizeSp() * fontScale;
        int textHeight = Math.round(density * textSp * 1.65f);
        int bottomPad = Math.round(density * 12f);
        boolean particlesEnabled = cfg.dissolveEnabled() || cfg.burstEnabled()
                || cfg.burstSyncEnabled() || cfg.radialEnabled();
        int particleSpace = particlesEnabled
                ? Math.round(cfg.dissolveHeight() + density * 16f)
                : Math.round(density * 12f);
        int height = textHeight + bottomPad + particleSpace;
        if (height > real.heightPixels) {
            height = real.heightPixels;
        }
        // 悬浮窗恒用全屏画布 + 歌词按 overlayY 定位：任何粒子开关组合下歌词位置一致，
        // 不会因开/关「逐字炸」「整段全炸」而上下移。悬浮窗透明且不可触摸，不影响下层。
        boolean fullParticleCanvas = true;
        int maxTop = Math.max(0, real.heightPixels - height);

        if (params == null) {
            params = new WindowManager.LayoutParams();
            params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            params.format = PixelFormat.TRANSLUCENT;
            params.gravity = Gravity.TOP | Gravity.START;
        }
        // 高刷偏好：可选开关 + 挡位（不限制/60/90/120）；"不限制"或关闭时下发 0，不提偏好
        try {
            int fps = cfg.frameRate();
            params.preferredRefreshRate =
                    (cfg.frameRateEnabled() && fps > 0) ? fps : 0f;
        } catch (Throwable ignored) {
        }
        // 悬浮窗永远不可触摸：粒子互动的触摸坐标来自输入旁听，不挡下面的操作。
        params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                // 让悬浮窗延伸到状态栏/系统栏区域（不被系统内缩到状态栏下方），
                // 否则 overlay_y=0 时歌词到不了真正的屏幕顶部。
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (fullParticleCanvas) {
            // 用 MATCH_PARENT 而不是写死真实像素：窗口管理器会按当前显示尺寸布局，
            // 旋转（横↔竖）时自动跟随，避免"窗口还是旧尺寸→触摸坐标全错"。
            params.width = WindowManager.LayoutParams.MATCH_PARENT;
            params.height = WindowManager.LayoutParams.MATCH_PARENT;
            params.x = 0;
            params.y = 0;
        } else {
            // 横竖屏统一：窗口横贯屏幕（横屏=横屏的长边），垂直位置沿用 overlayY 百分比。
            // 屏幕旋转时 DisplayMetrics 已是旋转后的尺寸，窗口自然跟着屏幕摆正/横过来。
            params.width = real.widthPixels;
            params.height = height;
            params.x = 0;
            params.y = Math.round(maxTop * cfg.overlayY() / 100f);
        }

        lastParams = params;
        if (view == null) {
            view = new RainbowOverlayView(context);
            view.setConfig(cfg);
            view.setIdleListener(this::hide);
        }
        try {
            if (view.isAttachedToWindow()) {
                windowManager.updateViewLayout(view, params);
            } else {
                windowManager.addView(view, params);
            }
        } catch (Throwable t) {
            // addView 偶发「已在窗口管理器」的竞态（小窗冷启动时 view 尚未 attach
            // 但已被加入）。用 updateViewLayout 兜底一次，避免反复抛错导致歌词乱跳。
            try {
                windowManager.updateViewLayout(view, params);
            } catch (Throwable ignored1) {
                try {
                    windowManager.removeView(view);
                    windowManager.addView(view, params);
                } catch (Throwable ignored2) {
                }
            }
        }
        // 诊断：旋转/尺寸变化时记一笔，方便排查横竖屏错位
        try {
            int rot = windowManager.getDefaultDisplay().getRotation();
            XLog.i("layout rot=" + rot
                    + " real=" + real.widthPixels + "x" + real.heightPixels
                    + " win=" + params.width + "x" + params.height
                    + " view=" + view.getWidth() + "x" + view.getHeight());
        } catch (Throwable ignored) {
        }
    }

    /** 开机兜底：窗口可能因为 WindowManager 未就绪没真正挂上，检查并补挂一次。 */
    public static void ensureAttached() {
        final RainbowOverlayHost host = instance;
        if (host == null) {
            return;
        }
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (host.view == null || host.lastParams == null) {
                        return;
                    }
                    boolean attached = host.view.isAttachedToWindow();
                    XLog.e("overlay check attached=" + attached);
                    if (!attached) {
                        try {
                            host.windowManager.addView(host.view, host.lastParams);
                            XLog.e("overlay re-attached");
                        } catch (Throwable t) {
                            XLog.e("overlay re-attach failed: " + t);
                        }
                    }
                } catch (Throwable t) {
                    XLog.e("overlay check failed: " + t);
                }
            }
        });
    }

    private void hide() {
        if (view != null && view.isAttachedToWindow()) {
            try {
                windowManager.removeView(view);
            } catch (Throwable ignored) {
            }
        }
        DissolveEffect.clear(view);
    }

    private void stopInternal() {
        hide();
        try {
            if (started) {
                context.unregisterReceiver(configReceiver);
                context.unregisterComponentCallbacks(configCallbacks);
                try {
                    if (displayManager != null) {
                        displayManager.unregisterDisplayListener(displayListener);
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        started = false;
        holder.active = false;
        holder.enabled = false;
        leaseHeld = false;
        InputEavesdropper.setListener(null);
        instance = null;
    }

    private static Map<String, String> extrasToMap(Intent intent) {
        if (intent == null) {
            return null;
        }
        try {
            Bundle bundle = intent.getExtras();
            if (bundle == null || bundle.isEmpty()) {
                return null;
            }
            Map<String, String> map = new HashMap<>();
            for (String key : bundle.keySet()) {
                Object value = bundle.get(key);
                if (value != null) {
                    map.put(key, String.valueOf(value));
                }
            }
            return map;
        } catch (Throwable t) {
            return null;
        }
    }

    private static final class ConfigHolder {
        Config config;
        boolean enabled;
        boolean active;
    }
}
