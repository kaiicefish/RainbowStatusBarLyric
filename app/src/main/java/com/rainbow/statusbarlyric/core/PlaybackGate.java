package com.rainbow.statusbarlyric.core;

/** 全局播放状态：暂停时冻结逐字着色与时间兜底推进。 */
public final class PlaybackGate {

    private static volatile boolean playing = true;

    private PlaybackGate() {
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static void setPlaying(boolean value) {
        boolean changed = playing != value;
        playing = value;
        PlaybackPosition.setPaused(!value);
        if (changed) {
            SystemUiBridge.onPlaybackStateChanged(value);
        }
    }
}