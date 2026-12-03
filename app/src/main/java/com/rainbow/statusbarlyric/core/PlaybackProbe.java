package com.rainbow.statusbarlyric.core;

import com.rainbow.statusbarlyric.xp.XpHook;

import com.rainbow.statusbarlyric.xp.Xp;

import android.content.Context;
import android.content.Intent;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.rainbow.statusbarlyric.lyric.LyricDataReceiver;

import java.lang.reflect.Method;


/**
 * 在网易云进程里抓播放位置，并跨进程推给模块常驻服务。
 *
 * <p>网易云的播放位置（相对歌曲毫秒）是「逐字跟唱」精确对时的唯一可靠来源。
 * 本类 hook 平台 {@code MediaSession#setPlaybackState}（网易云给系统媒体控制提供
 * 状态必然走到这），从 {@link PlaybackState} 读 position + speed，再经广播
 * （{@link LyricDataReceiver}.ACTION + EXTRA_POSITION）推给模块进程。
 *
 * <p>广播对跨进程比 Messenger bind 更可靠（DirectLyricHook 已用同链路验证可用）。
 * 若网易云某版本不经过该方法，本类安静降级：模块侧自动走相对时间轴兜底。
 */
public final class PlaybackProbe {

    private static volatile long cachedPosition = -1L;
    private static volatile long cachedElapsed = -1L;
    private static volatile float cachedSpeed = 1f;
    private static volatile boolean hooked;
    private static volatile boolean started;
    /** 上一次的播放状态，用于识别“歌曲结束/切歌” */
    private static volatile int lastState = -1;

    private PlaybackProbe() {
    }

    /** 网易云进程内安装。返回是否成功 hook 到 setPlaybackState。 */
    public static boolean install(Context ctx) {
        if (hooked) {
            return true;
        }
        try {
            Method m = MediaSession.class.getDeclaredMethod(
                    "setPlaybackState", PlaybackState.class);
            m.setAccessible(true);
            Xp.hook(m, new XpHook() {
                @Override
                protected void after(XpHook.Param param) {
                    try {
                        Object arg = param.args[0];
                        if (arg instanceof PlaybackState) {
                            PlaybackState state = (PlaybackState) arg;
                            long pos = state.getPosition();
                            int st = state.getState();
                            // 歌曲结束（停止/无状态）→ 清掉残留歌词
                            if ((st == PlaybackState.STATE_STOPPED
                                    || st == PlaybackState.STATE_NONE)
                                    && lastState != st) {
                                broadcastClear(ctx);
                            }
                            // 切歌：播放位置从较大值跌回接近 0
                            if (cachedPosition >= 0L && pos + 500L < cachedPosition
                                    && pos < 2000L) {
                                broadcastClear(ctx);
                            }
                            lastState = st;
                            cachedPosition = pos;
                            cachedSpeed = state.getPlaybackSpeed() > 0f
                                    ? state.getPlaybackSpeed() : 1f;
                            cachedElapsed = SystemClock.elapsedRealtime();
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            hooked = true;
            startPusher(ctx);
            XLog.i("playback probe installed (hook setPlaybackState)");
            return true;
        } catch (Throwable t) {
            XLog.e("playback probe install failed: " + t);
            return false;
        }
    }

    /** 每 ~500ms 把缓存的 position 经广播推给模块常驻进程。 */
    private static void startPusher(final Context ctx) {
        if (started) {
            return;
        }
        started = true;
        final Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (cachedPosition >= 0L && ctx != null) {
                    broadcastPosition(ctx);
                }
                h.postDelayed(this, 500L);
            }
        }, 500L);
    }

    /** 歌曲结束/切歌：发广播让渲染端清掉残留歌词。 */
    private static void broadcastClear(Context ctx) {
        try {
            if (ctx == null) {
                return;
            }
            Intent intent = LyricDataReceiver.clearIntent();
            ctx.sendBroadcast(intent);
            BroadcastBus.mirrorToSystemUi(ctx, intent);
        } catch (Throwable ignored) {
        }
    }

    private static void broadcastPosition(Context ctx) {
        try {
            Intent intent = new Intent(LyricDataReceiver.ACTION);
            intent.setPackage(Config.PKG);
            intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND
                    | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            intent.putExtra(LyricDataReceiver.EXTRA_POSITION,
                    new long[]{cachedPosition, cachedElapsed,
                            (long) (cachedSpeed * 1000f)});
            ctx.sendBroadcast(intent);
            BroadcastBus.mirrorToSystemUi(ctx, intent);
        } catch (Throwable ignored) {
        }
    }
}
