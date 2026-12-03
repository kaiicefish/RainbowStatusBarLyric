package com.rainbow.statusbarlyric.lyric;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;

import com.rainbow.statusbarlyric.core.BroadcastBus;
import com.rainbow.statusbarlyric.core.Config;
import com.rainbow.statusbarlyric.core.ConfigFile;
import com.rainbow.statusbarlyric.core.ConfigHost;
import com.rainbow.statusbarlyric.core.ConfigStore;
import com.rainbow.statusbarlyric.core.PlaybackPosition;
import com.rainbow.statusbarlyric.core.OwnLyricEngine;
import com.rainbow.statusbarlyric.core.XLog;
import com.rainbow.statusbarlyric.view.RainbowOverlayHost;

/** 常驻歌词服务：悬浮窗、粒子、SuperLyric 接收都在模块自己的进程里。 */
public final class LyricFloatingService extends Service {

    private static final String CHANNEL = "rainbow_lyric_silent";

    /** 消息类型：网易云进程推送播放位置。obj = long[]{positionMs, senderElapsedMs, speedMillisF*1000} */
    public static final int MSG_POSITION = 1;

    private final Messenger messenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what != MSG_POSITION) {
                return;
            }
            try {
                Object obj = msg.obj;
                long[] d = obj instanceof long[] ? (long[]) obj : null;
                if (d != null && d.length >= 3) {
                    float speed = d[2] / 1000f;
                    PlaybackPosition.update(d[0], d[1], speed);
                }
            } catch (Throwable ignored) {
            }
        }
    });

    public static Intent intent(Context context) {
        return new Intent(context, LyricFloatingService.class);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startAsForeground();
        applyRootKeepAlive();
        try {
            // 系统 UI 独占渲染：本应用不再创建悬浮窗；触摸监听也已移到 SystemUI 进程内。
            XLog.i("lyric service started (systemui-render mode)");
            // 服务一启动就把完整配置推给 SystemUI，避免它重启后读不到配置要等开 App。
            // 同时把配置刷新到 /data/local/tmp 公共副本（普通写失败会用 root 兜底）。
            try {
                ConfigStore.publishSharedCopy(this);
                BroadcastBus.replyConfig(this, ConfigStore.load(this));
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            XLog.e("lyric service start failed: " + t);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // 被从最近任务划掉：立刻重启服务，保住触摸监听（触摸必须常驻）。
        try {
            Intent restart = new Intent(getApplicationContext(), LyricFloatingService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(restart);
            } else {
                startService(restart);
            }
            XLog.i("task removed, service restarted");
        } catch (Throwable ignored) {
        }
        super.onTaskRemoved(rootIntent);
    }

    /** 用 root 把自己加进电池优化白名单 / 允许后台运行，减少被 ColorOS 冻结。 */
    private void applyRootKeepAlive() {
        new Thread(() -> {
            try {
                String pkg = "com.maple.starcurtain";
                String[] cmds = {
                        "cmd deviceidle whitelist +" + pkg,
                        "appops set " + pkg + " RUN_IN_BACKGROUND allow",
                        "appops set " + pkg + " START_FOREGROUND allow",
                };
                for (String cmd : cmds) {
                    try {
                        Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                        p.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
        }, "rainbow-keepalive").start();
    }

    @Override
    public void onDestroy() {
        try {
            OwnLyricEngine.stop();
        } catch (Throwable ignored) {
        }
        try {
            TouchMonitor.stop();
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return messenger.getBinder();
    }

    private void startAsForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            // 旧的低优先通道删掉（通道创建后重要性不可改）
            try {
                nm.deleteNotificationChannel("rainbow_lyric_silent");
            } catch (Throwable ignored) {
            }
            // 用可见通道：ColorOS 会因为“通知不可见”把进程冻结，导致触摸失灵
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL, "歌词与粒子互动", NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            channel.enableVibration(false);
            channel.setSound(null, null);
            nm.createNotificationChannel(channel);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        Notification notification = b
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("彩虹歌词")
                .setContentText("粒子互动运行中")
                .setOngoing(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                startForeground(1, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                                | ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                return;
            } catch (Throwable t) {
                XLog.e("fgs type failed, fallback: " + t);
            }
        }
        startForeground(1, notification);
    }

    /** 有 Root 时自动授予本应用的悬浮窗权限，省去手动设置。 */
    private static void tryRootOverlayGrant() {
        try {
            String pkg = "com.maple.starcurtain";
            String[] cmds = {
                    "appops set " + pkg + " SYSTEM_ALERT_WINDOW allow",
                    "appops set " + pkg + " SYSTEM_ALERT_WINDOW 0",
            };
            for (String cmd : cmds) {
                try {
                    Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                    p.waitFor();
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
