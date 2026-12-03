package com.hchen.superlyric;

/** 让 SuperLyric 源码在宿主包内继续使用自己的 BuildConfig 名字。 */
public final class BuildConfig {
    public static final String APPLICATION_ID = com.rainbow.statusbarlyric.BuildConfig.APPLICATION_ID;
    public static final boolean DEBUG = com.rainbow.statusbarlyric.BuildConfig.DEBUG;
    public static final String BUILD_TYPE = com.rainbow.statusbarlyric.BuildConfig.BUILD_TYPE;
    public static final int VERSION_CODE = com.rainbow.statusbarlyric.BuildConfig.VERSION_CODE;
    public static final String VERSION_NAME = com.rainbow.statusbarlyric.BuildConfig.VERSION_NAME;

    private BuildConfig() {
    }
}