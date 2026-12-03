package com.rainbow.statusbarlyric.core;

import android.os.SystemClock;

/**
 * 网易云当前播放位置的跨进程缓存。
 *
 * <p>由 NeteaseHook 在网易云进程里抓到播放器 position 后，经 Messenger 推给模块进程，
 * 写入这里；自绘悬浮窗（RainbowOverlayView）读它做「逐字跟唱」的精确对时。
 * 读不到（进程没连上、网易云没在播等）返回 -1，调用方自动降级为相对时间轴。
 */
public final class PlaybackPosition {

    private static volatile long positionMs = -1L;
    private static volatile long receivedAtElapsedMs = -1L;
    private static volatile float speed = 1f;
    private static volatile boolean paused = false;
    private static volatile long frozenMs = -1L;
    private static volatile long pausedAtElapsedMs;

    private PlaybackPosition() {
    }

    /** 网易云进程/监听器把最新的播放位置推进来。 */
    public static void update(long positionMs, long senderElapsedMs, float speed) {
        // 以模块进程自己的 elapsedRealtime 为基准，外推到「现在」
        long live = positionMs;
        if (speed > 0f && senderElapsedMs > 0L) {
            long now = SystemClock.elapsedRealtime();
            long delta = now - senderElapsedMs;
            if (delta > 0L) {
                live = positionMs + (long) (delta * speed);
            }
        }
        PlaybackPosition.positionMs = live;
        PlaybackPosition.receivedAtElapsedMs = SystemClock.elapsedRealtime();
        PlaybackPosition.speed = speed;
    }

    /** 读取当前播放位置；读不到或已超出会话有效期返回 -1。 */
    /** 暂停时冻结当前位置（返回暂停瞬间的值）；恢复时把暂停时长从外推时间里扣掉。 */
    public static void setPaused(boolean value) {
        if (value && !paused) {
            frozenMs = get();
            pausedAtElapsedMs = SystemClock.elapsedRealtime();
        }
        if (!value && paused) {
            // 恢复播放：把暂停期间的时长补进 receivedAt，避免位置一下子跳到"暂停前+暂停时长"
            long now = SystemClock.elapsedRealtime();
            if (receivedAtElapsedMs > 0L && pausedAtElapsedMs > 0L) {
                receivedAtElapsedMs += now - pausedAtElapsedMs;
            }
            pausedAtElapsedMs = 0L;
            frozenMs = -1L;
        }
        paused = value;
    }

    /** 不看暂停冻结的"原始"位置，用来判断恢复后位置是否真的前进了。 */
    public static long rawNow() {
        long pos = positionMs;
        if (pos < 0L) {
            return -1L;
        }
        long received = receivedAtElapsedMs;
        if (received < 0L) {
            return pos;
        }
        long now = SystemClock.elapsedRealtime();
        float sp = speed;
        long delta = now - received;
        if (delta > 0L && sp > 0f) {
            pos += (long) (delta * sp);
        }
        return pos;
    }

    public static boolean isPaused() {
        return paused;
    }

    public static long get() {
        if (paused && frozenMs >= 0L) {
            return frozenMs;
        }
        long pos = positionMs;
        if (pos < 0L) {
            return -1L;
        }
        long received = receivedAtElapsedMs;
        if (received < 0L) {
            return pos;
        }
        long now = SystemClock.elapsedRealtime();
        // 超过 2 分钟没刷新视为播放器已停/不可靠，返回 -1 走降级
        if (now - received > 120_000L) {
            return -1L;
        }
        // 按速度外推到“现在”，让逐字染色/炸点每帧都平滑推进（广播约 500ms 一次）
        float s = speed;
        long delta = now - received;
        if (delta > 0L && s > 0f) {
            pos += (long) (delta * s);
        }
        return pos;
    }

    public static void clear() {
        paused = false;
        frozenMs = -1L;
        positionMs = -1L;
        receivedAtElapsedMs = -1L;
    }
}
