package com.rainbow.statusbarlyric.lyric;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 音乐软件进程发广播让模块自己拉起常驻歌词服务，避开跨 App 前台服务限制。 */
public final class LyricStartReceiver extends BroadcastReceiver {
    public static final String ACTION_START =
            "com.rainbow.statusbarlyric.action.START_LYRIC";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Intent service = LyricFloatingService.intent(context);
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(service);
            } else {
                context.startService(service);
            }
        } catch (Throwable ignored) {
        }
    }
}
