package com.rainbow.statusbarlyric;

import android.app.Application;

import com.rainbow.statusbarlyric.core.CrashLogger;

/**
 * 模块自身进程的 Application。
 * <p>
 * 只做一件事：装上崩溃日志捕获。
 * <p>
 * 注意：本进程<b>没有 Xposed 环境</b>（模块不会被注入到自己身上），
 * 所以这里以及它调用到的任何代码都<b>不能引用 Xposed API</b>，
 * 包括 XLog —— 那会直接 NoClassDefFoundError 闪退。
 * 同理，Hook 逻辑也不要放这里，一律走 XposedEntry。
 */
public class RainbowApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        migrateFromTemp();
        applyDefaultsOnFirstRun();
        CrashLogger.install(this);
    }

    /** 换包名后首次启动：把 /data/local/tmp 的公共配置副本导入新包。 */
    private void migrateFromTemp() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(
                    com.rainbow.statusbarlyric.core.Config.PREF_NAME, MODE_PRIVATE);
            if (!sp.getAll().isEmpty()) {
                return;
            }
            java.util.Map<String, String> saved = com.rainbow.statusbarlyric.core.ConfigFile
                    .loadPath(com.rainbow.statusbarlyric.core.Config.TMP_PATH);
            if (saved == null || saved.isEmpty()) {
                return;
            }
            android.content.SharedPreferences.Editor e = sp.edit();
            for (java.util.Map.Entry<String, String> en : saved.entrySet()) {
                e.putString(en.getKey(), en.getValue());
            }
            e.apply();
        } catch (Throwable ignored) {
        }
    }

    /** 首次安装：直接把默认配置写盘并同步公共副本，避免要先点一次“保存”才生效。 */
    private void applyDefaultsOnFirstRun() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(
                    com.rainbow.statusbarlyric.core.Config.PREF_NAME, MODE_PRIVATE);
            if (!sp.getAll().isEmpty()) {
                return;
            }
            java.util.Map<String, String> d = com.rainbow.statusbarlyric.core.ConfigStore.defaults();
            com.rainbow.statusbarlyric.core.ConfigStore.save(this, d);
            try {
                com.rainbow.statusbarlyric.core.ConfigStore.publishSharedCopy(this);
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }
}
