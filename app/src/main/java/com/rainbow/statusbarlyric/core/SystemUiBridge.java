package com.rainbow.statusbarlyric.core;

import com.rainbow.statusbarlyric.xp.XpHook;

import com.rainbow.statusbarlyric.xp.Xp;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.rainbow.statusbarlyric.lyric.LyricDataReceiver;
import com.rainbow.statusbarlyric.lyric.TouchMonitor;
import com.rainbow.statusbarlyric.view.RainbowOverlayHost;

import java.util.HashMap;
import java.util.Map;


/**
 * 在 com.android.systemui 进程里绘制歌词/粒子（现在唯一的渲染方式）。
 * <p>
 * 好处：SystemUI 是系统进程，不受“显示在应用上层”提示影响，且划掉本应用后
 * 依然能继续绘制。需要用户在 LSPosed 里把本模块作用域加上
 * {@code com.android.systemui} 并重启 SystemUI。
 * <p>
 * 配置来源：优先 XSharedPreferences / /data/local/tmp；若两者都读不到，
 * 会向本应用发 {@code REQ_CONFIG} 请求，本应用把完整配置广播回来。
 * <p>
 * 本类含 Xposed API 引用，只在被注入的 SystemUI 进程里加载。
 */
public final class SystemUiBridge {

    private static volatile boolean started;
    private static volatile Application appRef;
    private static int rescanTick;
    /** 暂停计时与暂停清词状态 */
    private static volatile long pausedAtMs;
    private static volatile boolean clearedOnPause;
    private static volatile boolean lastPlaying;
    private static volatile SuperLyricBridge.LyricPacket lastPacket;
    private static final long PAUSE_CLEAR_MS = 30_000L;
    /** 上一首歌的标题：标题变化说明换歌，立刻清掉旧歌词 */
    private static volatile String lastSongTitle;
    /** 上一次看到的媒体会话数量：从有到无 = 音乐软件被划掉/杀掉 */
    private static volatile int lastSessionCount;
    private static volatile long pendingPauseAt;
    /** 息屏：不显示、也不生成粒子 */
    private static volatile boolean screenOff;
    private static MediaSessionManager sessionManager;
    private static final java.util.List<MediaController> watchedControllers =
            new java.util.ArrayList<>();

    /** 最近一次收到歌词/位置广播的时间；音乐软件被杀后彻底没了数据，用它做看门狗清屏。 */
    private static volatile long lastDataAt = 0L;
    private static volatile boolean staleCleared = false;
    /** 当前句预计结束的时刻（elapsedRealtime），用于避免长句被看门狗误清 */
    private static volatile long lineEndsAt = 0L;
    private static final long STALE_TIMEOUT_MS = 8000L;
    /** 歌词监听器：开机时先不注册，等真正开始播放再注册，避免 SuperLyric 尚未启动时注册成死连接 */
    private static volatile SuperLyricBridge.Listener lyricListener;
    /** 上次重建 SuperLyric 连接的时间，避免频繁重连 */
    private static volatile long lastLyricReconnectAt = 0L;

    private SystemUiBridge() {
    }

    /** 由 XposedEntry 在加载到 com.android.systemui 时调用。 */
    /** HookEntrance 分支用：直接拿当前 Application 初始化（不依赖 Instrumentation 钩子）。 */
    public static void startWithCurrentApp() {
        final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            private int tries;

            @Override
            public void run() {
                Application app = currentApplicationCompat();
                if (app != null) {
                    onReady(app);
                    return;
                }
                if (++tries < 40) {
                    h.postDelayed(this, 500L);
                }
            }
        }, 800L);
    }

    public static void install(String pkg, String proc, ClassLoader loader) {
        install(new com.rainbow.statusbarlyric.xp.Pkg(pkg, proc, loader));
    }

    public static void install(final com.rainbow.statusbarlyric.xp.Pkg lp) {
        // 只在 SystemUI 主进程装；子进程（:xxx/keyguard 等）不重复装，避免多份绘制。
        if (lp.processName != null && !lp.processName.equals(BroadcastBus.SYSTEMUI_PKG)) {
            XLog.d("skip systemui sub-process: " + lp.processName);
            return;
        }
        try {
            Xp.findAndHookMethod("android.app.Instrumentation", lp.classLoader,
                    "callApplicationOnCreate", Application.class, new XpHook() {
                        @Override
                        protected void after(XpHook.Param param) {
                            onReady((Application) param.args[0]);
                        }
                    });
            XLog.i("systemui bridge hooked");
        } catch (Throwable t) {
            XLog.e("systemui bridge hook failed: " + t);
        }
        // 备用入口：Application.attach 时也补一次
        try {
            Xp.findAndHookMethod(Application.class, "attach",
                    android.content.Context.class, new XpHook() {
                        @Override
                        protected void after(XpHook.Param param) {
                            onReady((Application) param.thisObject);
                        }
                    });
        } catch (Throwable ignored) {
        }
        // 备用入口：注入晚于 Application.onCreate 时也能初始化
        try {
            Xp.hookAllMethods(
                    Application.class, "onCreate", new XpHook() {
                        @Override
                        protected void after(XpHook.Param param) {
                            onReady((Application) param.thisObject);
                        }
                    });
        } catch (Throwable ignored) {
        }
        // 已经启动完成（注入偏晚）时立即补初始化；否则轮询等待 Application
        final Handler h = new Handler(Looper.getMainLooper());
        h.post(new Runnable() {
            private int tries;

            @Override
            public void run() {
                if (started) {
                    return;
                }
                Application app = currentApplicationCompat();
                if (app != null) {
                    onReady(app);
                    return;
                }
                if (++tries < 120) {
                    h.postDelayed(this, 250L);
                }
            }
        });
    }

    /** 反射拿当前 Application（ActivityThread / AndroidAppHelper 两条路）。 */
    private static Application currentApplicationCompat() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Application app = (Application) at.getMethod("currentApplication").invoke(null);
            if (app != null) {
                return app;
            }
        } catch (Throwable ignored) {
        }
        try {
            Class<?> helper = Class.forName("android.app.AndroidAppHelper");
            return (Application) helper.getMethod("currentApplication").invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 直接在 SystemUI 里接 SuperLyric v4：不依赖音乐软件进程是否被注入。 */
    private static Handler mainHandler;
    private static final java.util.HashMap<String, MediaController> trackedControllers =
            new java.util.HashMap<>();
    private static final java.util.HashMap<String, Boolean> playingStates =
            new java.util.HashMap<>();

    /** 媒体会话监听：暂停/播放事件带回调，立刻冻结或恢复着色。 */
    private static void startPlaybackWatcher() {
        mainHandler = new Handler(Looper.getMainLooper());
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Application app = appRef;
                    if (app == null) {
                        return;
                    }
                    sessionManager = (MediaSessionManager)
                            app.getSystemService(Context.MEDIA_SESSION_SERVICE);
                    if (sessionManager == null) {
                        return;
                    }
                    sessionManager.addOnActiveSessionsChangedListener(
                            new MediaSessionManager.OnActiveSessionsChangedListener() {
                                @Override
                                public void onActiveSessionsChanged(
                                        java.util.List<MediaController> controllers) {
                                    if (mainHandler != null) {
                                        mainHandler.post(new Runnable() {
                                            @Override
                                            public void run() {
                                                rescanSessions();
                                            }
                                        });
                                    }
                                }
                            }, null);
                    rescanSessions();
                } catch (Throwable t) {
                    XLog.e("playback watcher failed: " + t);
                }
            }
        });
    }

    /** 重新扫描会话并为新会话注册回调（必须在主线程执行）。 */
    private static void rescanSessions() {
        try {
            MediaSessionManager mgr = sessionManager;
            if (mgr == null) {
                return;
            }
            java.util.List<MediaController> list = null;
            try {
                list = mgr.getActiveSessions(null);
            } catch (Throwable t) {
                android.util.Log.e("RBL", "getActiveSessions failed: " + t);
                return;
            }
            java.util.HashSet<String> alive = new java.util.HashSet<>();
            if (list != null) {
                for (int i = 0; i < list.size(); i++) {
                    final MediaController c = list.get(i);
                    if (c == null) {
                        continue;
                    }
                    final String id;
                    try {
                        id = c.getSessionToken().toString();
                    } catch (Throwable t) {
                        continue;
                    }
                    alive.add(id);
                    if (trackedControllers.containsKey(id)) {
                        continue;
                    }
                    trackedControllers.put(id, c);
                    try {
                        MediaController.Callback cb = new MediaController.Callback() {
                            @Override
                            public void onPlaybackStateChanged(PlaybackState state) {
                                boolean p = state != null
                                        && (state.getState() == PlaybackState.STATE_PLAYING
                                        || state.getState() == PlaybackState.STATE_BUFFERING);
                                playingStates.put(id, p);
                                publishPlaybackState();
                            }

                            @Override
                            public void onSessionDestroyed() {
                                playingStates.remove(id);
                                publishPlaybackState();
                            }
                        };
                        c.registerCallback(cb, mainHandler);
                    } catch (Throwable ignored) {
                    }
                    try {
                        PlaybackState st = c.getPlaybackState();
                        playingStates.put(id, st != null
                                && (st.getState() == PlaybackState.STATE_PLAYING
                                || st.getState() == PlaybackState.STATE_BUFFERING));
                    } catch (Throwable ignored) {
                    }
                }
            }
            java.util.Iterator<String> it = trackedControllers.keySet().iterator();
            while (it.hasNext()) {
                String id = it.next();
                if (!alive.contains(id)) {
                    playingStates.remove(id);
                    it.remove();
                }
            }
            publishPlaybackState();
            checkSongChanged(list);
            checkPlayerClosed(list == null ? 0 : list.size());
        } catch (Throwable ignored) {
        }
    }

    /** 音乐软件被划掉：会话从有到无，立刻炸开并清掉歌词（不走 30 秒暂停逻辑）。 */
    private static void checkPlayerClosed(int count) {
        int prev = lastSessionCount;
        lastSessionCount = count;
        if (count == 0 && prev > 0) {
            lastPacket = null;
            clearedOnPause = true;
            try {
                PlaybackGate.setPlaying(false);
            } catch (Throwable ignored) {
            }
            pausedAtMs = 0L;
            try {
                // 清词会触发当前行的爆裂粒子
                RainbowOverlayHost.setLyric("");
            } catch (Throwable ignored) {
            }
        }
    }

    /** 媒体标题变化（换歌）时立刻清掉上一首的歌词。 */
    private static void checkSongChanged(java.util.List<MediaController> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        String title = null;
        try {
            for (int i = 0; i < list.size(); i++) {
                MediaController c = list.get(i);
                if (c == null) {
                    continue;
                }
                android.media.MediaMetadata md = c.getMetadata();
                if (md == null) {
                    continue;
                }
                CharSequence t = md.getDescription() == null
                        ? null : md.getDescription().getTitle();
                if (t != null && t.length() > 0) {
                    title = t.toString();
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
        if (title == null) {
            return;
        }
        String prev = lastSongTitle;
        lastSongTitle = title;
        if (prev != null && !prev.equals(title)) {
            clearedOnPause = false;
            pausedAtMs = 0L;
            try {
                RainbowOverlayHost.setLyric("");
            } catch (Throwable ignored) {
            }
        }
    }

    /** 播放/暂停切换（v271 行为：暂停立即冻结，恢复时放回歌词）。 */
    public static void onPlaybackStateChanged(boolean playing) {
        if (playing) {
            pausedAtMs = 0L;
            restoreLyricIfCleared();
        } else if (pausedAtMs == 0L) {
            pausedAtMs = SystemClock.elapsedRealtime();
        }
        lastPlaying = playing;
    }

    private static void publishPlaybackState() {
        if (SuperLyricBridge.isStateSeen()) {
            return;   // 有 SuperLyric 状态就以它为准，音频只做兜底
        }
        boolean any = false;
        try {
            Application app = appRef;
            if (app != null) {
                android.media.AudioManager am = (android.media.AudioManager)
                        app.getSystemService(Context.AUDIO_SERVICE);
                any = am != null && am.isMusicActive();
            }
        } catch (Throwable ignored) {
            any = false;
        }
        PlaybackGate.setPlaying(any);
    }

    /** 暂停清掉歌词后，恢复播放时把上一句重新放出来。 */
    private static void restoreLyricIfCleared() {
        if (!clearedOnPause) {
            return;
        }
        clearedOnPause = false;
        SuperLyricBridge.LyricPacket pkt = lastPacket;
        if (pkt == null) {
            return;
        }
        try {
            RainbowOverlayHost.setLyricPacket(pkt);
        } catch (Throwable ignored) {
        }
    }

    /** 当前是否有媒体会话正在播放（SystemUI 有 MEDIA_CONTENT_CONTROL，可直接读）。 */
    /** 是否有音频在播放（不依赖媒体会话权限，作为注册触发条件更可靠）。 */
    private static boolean musicActive() {
        try {
            Application app = appRef;
            if (app == null) {
                return false;
            }
            android.media.AudioManager am = (android.media.AudioManager)
                    app.getSystemService(Context.AUDIO_SERVICE);
            return am != null && am.isMusicActive();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 当前正在播放的会话（用于网络取词）。 */
    private static MediaController playingController() {
        try {
            if (sessionManager == null) {
                return null;
            }
            java.util.List<MediaController> list = sessionManager.getActiveSessions(null);
            for (MediaController c : list) {
                PlaybackState st = c.getPlaybackState();
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    return c;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean mediaPlaying() {
        try {
            Application app = appRef;
            if (app == null) {
                return false;
            }
            MediaSessionManager mgr = (MediaSessionManager)
                    app.getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (mgr == null) {
                return false;
            }
            java.util.List<MediaController> sessions = mgr.getActiveSessions(null);
            for (int i = 0; i < sessions.size(); i++) {
                MediaController c = sessions.get(i);
                PlaybackState st = c == null ? null : c.getPlaybackState();
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void startLyricReceiver() {
        try {
            lyricListener = new SuperLyricBridge.Listener() {
                @Override
                public void onLyric(SuperLyricBridge.LyricPacket packet) {
                    if (packet == null) {
                        return;
                    }
                    // 间奏等场景可能推来空歌词：只要还在播放就保留上一句，不清屏
                    String pt = packet.text == null ? "" : packet.text.trim();
                    if (pt.isEmpty() && mediaPlaying()) {
                        return;
                    }
                    lastDataAt = SystemClock.elapsedRealtime();
                    staleCleared = false;
                    lastPacket = packet;
                    if (screenOff) {
                        return;
                    }
                    boolean pausedPast = pausedAtMs > 0L && !PlaybackGate.isPlaying()
                            && SystemClock.elapsedRealtime() - pausedAtMs >= PAUSE_CLEAR_MS;
                    if (pausedPast) {
                        // 暂停已超 10 秒：歌词保持隐藏，只留最后一包供恢复时使用
                        return;
                    }
                    clearedOnPause = false;
                    // SuperLyric 只在换句时推送，长句中途不会有新包：
                    // 按当前句剩余时长延长"允许无数据"的时间，避免整句被清掉。
                    long pos = PlaybackPosition.get();
                    long remain = 0L;
                    if (packet.lineEnd > 0 && pos >= 0 && packet.lineEnd > pos) {
                        remain = packet.lineEnd - pos;
                    } else if (packet.lineEnd > packet.lineStart && packet.lineStart >= 0) {
                        remain = packet.lineEnd - packet.lineStart;
                    }
                    lineEndsAt = lastDataAt + Math.max(0L, remain);
                    try {
                        RainbowOverlayHost.setLyricPacket(packet);
                    } catch (Throwable ignored) {
                    }
                }

                @Override
                public void onStop() {
                    // 歌曲结束：播放中直接清；暂停时留给 10 秒计时器处理
                    lineEndsAt = 0L;
                    if (!PlaybackGate.isPlaying()) {
                        return;
                    }
                    try {
                        RainbowOverlayHost.setLyric("");
                    } catch (Throwable ignored) {
                    }
                }
            };
            SuperLyricBridge.start(lyricListener);
        } catch (Throwable t) {
            XLog.e("systemui superlyric start failed: " + t);
        }
    }

    private static long lastServiceStartAt = 0L;

    /** 触摸监听在常驻服务里；App 被划掉后由 SystemUI 定期把它拉回来（已运行则无副作用）。 */
    private static void ensureLyricService(Application app) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastServiceStartAt < 60_000L) {
            return;
        }
        lastServiceStartAt = now;
        try {
            Intent svc = new Intent();
            svc.setClassName(Config.PKG,
                    "com.rainbow.statusbarlyric.lyric.LyricFloatingService");
            if (Build.VERSION.SDK_INT >= 26) {
                app.startForegroundService(svc);
            } else {
                app.startService(svc);
            }
        } catch (Throwable ignored) {
        }
    }

    private static final java.util.concurrent.atomic.AtomicInteger initAttempts =
            new java.util.concurrent.atomic.AtomicInteger();

    private static void onReady(final Application app) {
        if (app == null || started) {
            return;
        }
        appRef = app;
        AppContext.set(app);
        final Handler main = new Handler(Looper.getMainLooper());
        main.post(new Runnable() {
            @Override
            public void run() {
                // 核心初始化失败时允许有限次重试；成功后才置 started
                try {
                    Config boot = ConfigHost.host();
                    RainbowOverlayHost.start(app, boot);
                } catch (Throwable t) {
                    XLog.e("overlay init failed: " + t);
                    if (initAttempts.incrementAndGet() < 60) {
                        main.postDelayed(this, 1000L);
                    }
                    return;
                }
                started = true;
                main.postDelayed(RainbowOverlayHost::ensureAttached, 3000L);
                main.postDelayed(RainbowOverlayHost::ensureAttached, 10000L);
                // 子系统互相独立，单个失败不影响歌词主流程
                try {
                    startLyricReceiver();
                } catch (Throwable t) {
                    XLog.e("lyric receiver failed: " + t);
                }
                try {
                    startPlaybackWatcher();
                } catch (Throwable t) {
                    XLog.e("playback watcher failed: " + t);
                }
                    try {
                        android.os.PowerManager pm = (android.os.PowerManager)
                                app.getSystemService(Context.POWER_SERVICE);
                        screenOff = pm != null && !pm.isInteractive();
                        if (screenOff) {
                            RainbowOverlayHost.clearImmediately();
                        }
                    } catch (Throwable ignored) {
                    }
                    // 再向本应用要一份权威配置（即使本地读不到也能拿到真实值）
                    BroadcastBus.requestConfig(app);

                    BroadcastReceiver receiver = new BroadcastReceiver() {
                        @Override
                        public void onReceive(Context c, Intent intent) {
                            if (intent == null) {
                                return;
                            }
                            String action = intent.getAction();
                            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                                screenOff = true;
                                // 息屏：字幕和粒子全部立刻清掉，亮屏后不留残留
                                try {
                                    RainbowOverlayHost.clearImmediately();
                                } catch (Throwable ignored) {
                                }
                                return;
                            }
                            if (Intent.ACTION_SCREEN_ON.equals(action)) {
                                screenOff = false;
                                BroadcastBus.requestConfig(app);
                                if (PlaybackGate.isPlaying() && lastPacket != null) {
                                    try {
                                        RainbowOverlayHost.setLyricPacket(lastPacket);
                                    } catch (Throwable ignored) {
                                    }
                                }
                                return;
                            }
                            if (LyricBus.ACTION_CONFIG.equals(action)) {
                                Map<String, String> map = new HashMap<>();
                                Bundle b = intent.getExtras();
                                if (b != null) {
                                    for (String k : b.keySet()) {
                                        Object v = b.get(k);
                                        if (v instanceof String) {
                                            map.put(k, (String) v);
                                        }
                                    }
                                }
                                if (!map.isEmpty()) {
                                    try {
                                        RainbowOverlayHost.start(app, new Config(map));
                                    } catch (Throwable ignored) {
                                    }
                                }
                                return;
                            }
                            if (BroadcastBus.ACTION_TOUCH.equals(action)) {
                                try {
                                    // 触摸是归一化原始坐标，由渲染端按当前显示旋转换算
                                    RainbowOverlayHost.setNormalizedTouch(
                                            intent.getFloatExtra(BroadcastBus.EXTRA_TOUCH_X, -1f),
                                            intent.getFloatExtra(BroadcastBus.EXTRA_TOUCH_Y, -1f),
                                            intent.getIntExtra(BroadcastBus.EXTRA_TOUCH_ACTION, 0));
                                } catch (Throwable ignored) {
                                }
                                return;
                            }
                            if (screenOff) {
                                return;   // 息屏时不生成新的字幕/粒子
                            }
                            // 歌词/位置/逐字都算“音乐软件还活着”的信号
                            lastDataAt = SystemClock.elapsedRealtime();
                            staleCleared = false;
                            ensureLyricService(app);
                            LyricDataReceiver.handleToOverlay(intent);
                        }
                    };
                    IntentFilter filter = new IntentFilter();
                    filter.addAction(LyricDataReceiver.ACTION);
                    filter.addAction(LyricBus.ACTION_CONFIG);
                    filter.addAction(BroadcastBus.ACTION_TOUCH);
                    filter.addAction(Intent.ACTION_SCREEN_ON);
                    filter.addAction(Intent.ACTION_SCREEN_OFF);
                    if (Build.VERSION.SDK_INT >= 33) {
                        app.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
                    } else {
                        app.registerReceiver(receiver, filter);
                    }
                    XLog.i("systemui overlay started");
                    try {
                        BroadcastBus.broadcastActive(app, true);
                    } catch (Throwable ignored) {
                    }
                    // 在 SystemUI 进程内直接监听触摸（root getevent），不再依赖本应用服务转发，
                    // 划掉 App 后台也不影响触摸；换算后直接喂给渲染端。
                    try {
                        TouchMonitor.start(app, (nx, ny, action) ->
                                RainbowOverlayHost.setNormalizedTouch(nx, ny, action));
                    } catch (Throwable t) {
                        XLog.e("touch monitor start failed: " + t);
                    }
                    // 同时拉起本应用的常驻服务：触摸监听（TouchMonitor）在它里面，
                    // 这样重启后不用先打开 App 也有粒子互动。SystemUI 是系统进程，
                    // 启动别的前台服务不受后台限制。
                    try {
                        Intent svc = new Intent();
                        svc.setClassName(Config.PKG,
                                "com.rainbow.statusbarlyric.lyric.LyricFloatingService");
                        if (Build.VERSION.SDK_INT >= 26) {
                            app.startForegroundService(svc);
                        } else {
                            app.startService(svc);
                        }
                    } catch (Throwable t) {
                        XLog.e("start lyric service failed: " + t);
                    }
                    // 重启后 SystemUI 可能先于解锁/先于本应用启动，补拉几次配置保证生效
                    for (final long delay : new long[]{5000L, 15000L, 30000L, 60000L, 120000L}) {
                        main.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                BroadcastBus.requestConfig(app);
                            }
                        }, delay);
                    }
                    // 看门狗：音乐软件被划掉/杀掉后不再有歌词/位置广播，5 秒后清掉字幕
                    // （已开的粒子仍会自然消散）。
                    main.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            long nowRt = SystemClock.elapsedRealtime();
                            // 暂停满 10 秒才清歌词；恢复播放会立刻放回来
                            if (!clearedOnPause && pausedAtMs > 0L
                                    && nowRt - pausedAtMs >= PAUSE_CLEAR_MS) {
                                clearedOnPause = true;
                                staleCleared = true;
                                try {
                                    RainbowOverlayHost.setLyric("");
                                } catch (Throwable ignored) {
                                }
                            }
                            if (++rescanTick % 2 == 0) {
                                rescanSessions();
                            }
                            // 开机后 SuperLyric 服务可能晚于 SystemUI 启动：
                            // 检测到正在播放但迟迟没有歌词数据时，重建一次连接
                            publishPlaybackState();
                            main.postDelayed(this, 500L);
                        }
                    }, 1000L);
            }
        });
    }
}
