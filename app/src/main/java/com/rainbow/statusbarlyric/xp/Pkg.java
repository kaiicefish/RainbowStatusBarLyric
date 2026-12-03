package com.rainbow.statusbarlyric.xp;

import com.rainbow.statusbarlyric.xp.Xp;

/** 替代 com.rainbow.statusbarlyric.xp.Pkg 的最小参数载体。 */
public final class Pkg {
    public final String packageName;
    public final String processName;
    public final ClassLoader classLoader;

    public Pkg(String packageName, String processName, ClassLoader classLoader) {
        this.packageName = packageName;
        this.processName = processName;
        this.classLoader = classLoader;
    }
}