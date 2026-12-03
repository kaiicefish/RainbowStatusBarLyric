package com.rainbow.statusbarlyric.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** SuperLyric 已支持的音乐软件包名清单。 */
public final class SupportedApps {

    public static final String NETEASE = "com.netease.cloudmusic";

    private static final Set<String> PACKAGES =
            Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
                    "remix.myplayer",
                    "com.apple.android.music",
                    "cn.aqzscn.stream_music",
                    "cn.wenyu.bodian",
                    "org.akanework.gramophone",
                    "com.heytap.music",
                    "com.hiby.music",
                    "com.hihonor.cloudmusic",
                    "com.huawei.music",
                    "org.kde.kdeconnect_tp",
                    "com.kugou.android",
                    "com.kugou.android.lite",
                    "cn.kuwo.player",
                    "com.lalilu.lmusic",
                    "cn.toside.music.mobile",
                    "com.meizu.media.music",
                    "com.mimicry.mymusic",
                    "com.miui.player",
                    "cmccwm.mobilemusic",
                    "fun.upup.musicfree",
                    "com.netease.cloudmusic",
                    "com.oppo.music",
                    "com.maxmpz.audioplayer",
                    "com.xuncorp.qinalt.music",
                    "com.luna.music",
                    "com.tencent.qqmusic",
                    "com.r.rplayer",
                    "com.salt.music",
                    "com.xuncorp.suvine.music",
                    "app.symfonik.music.player",
                    "com.spotify.music"
            )));

    private SupportedApps() {
    }

    public static boolean isSupported(String packageName) {
        return packageName != null && PACKAGES.contains(packageName);
    }

    public static boolean isNetease(String packageName) {
        return NETEASE.equals(packageName);
    }

    public static String[] packages() {
        return PACKAGES.toArray(new String[0]);
    }
}
