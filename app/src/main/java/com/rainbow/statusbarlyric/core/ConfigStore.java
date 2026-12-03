package com.rainbow.statusbarlyric.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** 设置界面使用的写入端。 */
public final class ConfigStore {

    private static final String[] ALL_KEYS = {
            Config.KEY_ENABLED,
            Config.KEY_OWN_OVERLAY,
            Config.KEY_HIDE_ORIGINAL,
            Config.KEY_OVERLAY_X,
            Config.KEY_OVERLAY_Y,
            Config.KEY_FONT_SIZE,
            Config.KEY_FOLLOW_SYSTEM_FONT,
            Config.KEY_TOUCH_REACT,
            Config.KEY_PARTICLE_SPRITE,
            Config.KEY_PARTICLE_SPRITE_ENABLED,
            Config.KEY_SPRITE_COLOR_CUSTOM,
            Config.KEY_SPRITE_COLOR,
            Config.KEY_PARTICLE_SPRITE_SIZE,
            Config.KEY_PARTICLE_SHAPE,
            Config.KEY_PARTICLE_SPIN,
            Config.KEY_BOOT_AUTOSTART,
            Config.KEY_BURST,
            Config.KEY_BURST_INTERVAL,
            Config.KEY_BURST_ADVANCE,
            Config.KEY_BURST_SPEED,
            Config.KEY_BURST_LIFE,
            Config.KEY_BURST_SIZE,
            Config.KEY_BURST_GRAVITY,
            Config.KEY_BURST_DRAG,
            Config.KEY_BURST_ALGORITHM,
            Config.KEY_BURST_SYNC,
            Config.KEY_MAX_PARTICLES,
            Config.KEY_BURST_DENSITY,
            Config.KEY_CONST_SPREAD,
            Config.KEY_CONST_LINK_DIST,
            Config.KEY_CONST_LINKS,
            Config.KEY_CONST_OPACITY,
            Config.KEY_CONST_FADE,
            Config.KEY_CONST_NODES,
            Config.KEY_TRANS_SIZE,
            Config.KEY_TRANS_OFS_X,
            Config.KEY_TRANS_OFS_Y,
            Config.KEY_SUB_TRANS,
            Config.KEY_SUB_TRANS_GAP,
            Config.KEY_CONST_MAX_POINTS,
            Config.KEY_CONST_MAX_SETS,
            Config.KEY_BURST_DENSITY_TENTHS,
            Config.KEY_COMBO_ENABLED,
            Config.KEY_COMBO_MODE,
            Config.KEY_COMBO_LIST,
            Config.KEY_DESKTOP,
            Config.KEY_STATUS,
            Config.KEY_FLOW_SPEED,
            Config.KEY_BREATH_RANGE,
            Config.KEY_BREATH_PERIOD,
            Config.KEY_COLORS,
            Config.KEY_STRIP_SPANS,
            Config.KEY_WARP_EFFECT,
            Config.KEY_WARP_AMP,
            Config.KEY_WARP_FREQ,
            Config.KEY_WARP_SPEED,
            Config.KEY_DISSOLVE,
            Config.KEY_DISSOLVE_STEP,
            Config.KEY_DISSOLVE_LIFE,
            Config.KEY_DISSOLVE_RISE,
            Config.KEY_DISSOLVE_SPREAD,
            Config.KEY_DISSOLVE_HEIGHT,
            Config.KEY_DISSOLVE_SIZE,
            Config.KEY_STAMP,
            Config.KEY_RENDER_SYSTEMUI,
            Config.KEY_PARTICLE_TRAIL,
            Config.KEY_TRAIL_LENGTH,
            Config.KEY_TRAIL_DURATION,
            Config.KEY_TRAIL_OPACITY,
            Config.KEY_SUB_LYRIC,
            Config.KEY_SUB_LYRIC_GAP,
            Config.KEY_FRAME_RATE_ENABLED,
            Config.KEY_FRAME_RATE,
            Config.KEY_TILT_LYRIC,
            Config.KEY_TILT_AMOUNT,
            Config.KEY_TILT_RETURN,
            Config.KEY_TILT_INVERT_X,
            Config.KEY_TILT_INVERT_Y,
            Config.KEY_ALBUM_THEME,
            Config.KEY_ALBUM_MODE,
            Config.KEY_EDGE_FADE,
            Config.KEY_LINE_DISSOLVE,
    };

    private ConfigStore() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(Config.PREF_NAME, Context.MODE_PRIVATE);
    }

    /** 各配置项的默认值 */
    public static Map<String, String> defaults() {
        Map<String, String> d = new HashMap<>();
        d.put(Config.KEY_ENABLED, "true");
        d.put(Config.KEY_OWN_OVERLAY, "true");
        d.put(Config.KEY_HIDE_ORIGINAL, "true");
        d.put(Config.KEY_OVERLAY_X, "50");
        d.put(Config.KEY_OVERLAY_Y, "62");
        d.put(Config.KEY_FONT_SIZE, "22");
        d.put(Config.KEY_FOLLOW_SYSTEM_FONT, "true");
        d.put(Config.KEY_TOUCH_REACT, "false");
        d.put(Config.KEY_PARTICLE_SPRITE, "");
        d.put(Config.KEY_PARTICLE_SPRITE_ENABLED, "false");
        d.put(Config.KEY_SPRITE_COLOR_CUSTOM, "false");
        d.put(Config.KEY_SPRITE_COLOR, "#FFFFFF");
        d.put(Config.KEY_PARTICLE_SPRITE_SIZE, "32");
        d.put(Config.KEY_PARTICLE_SHAPE, String.valueOf(Config.PARTICLE_SHAPE_CIRCLE));
        d.put(Config.KEY_PARTICLE_SPIN, "false");
        d.put(Config.KEY_BOOT_AUTOSTART, "true");
        d.put(Config.KEY_BURST, "false");
        d.put(Config.KEY_BURST_ALGORITHM, "0");
        d.put(Config.KEY_BURST_SYNC, "0");
        d.put(Config.KEY_BURST_INTERVAL, "330");
        d.put(Config.KEY_BURST_ADVANCE, "100");
        d.put(Config.KEY_MAX_PARTICLES, "1600");
        d.put(Config.KEY_BURST_DENSITY, "10");
        d.put(Config.KEY_CONST_SPREAD, "100");
        d.put(Config.KEY_CONST_LINK_DIST, "220");
        d.put(Config.KEY_CONST_LINKS, "2");
        d.put(Config.KEY_CONST_OPACITY, "70");
        d.put(Config.KEY_CONST_FADE, "600");
        d.put(Config.KEY_CONST_NODES, "12");
        d.put(Config.KEY_TRANS_SIZE, "62");
        d.put(Config.KEY_TRANS_OFS_X, "0");
        d.put(Config.KEY_TRANS_OFS_Y, "0");
        d.put(Config.KEY_SUB_TRANS, "false");
        d.put(Config.KEY_SUB_TRANS_GAP, "6");
        d.put(Config.KEY_CONST_MAX_POINTS, "12");
        d.put(Config.KEY_CONST_MAX_SETS, "3");
        d.put(Config.KEY_BURST_DENSITY_TENTHS, "100");
        d.put(Config.KEY_COMBO_ENABLED, "false");
        d.put(Config.KEY_COMBO_MODE, "0");
        d.put(Config.KEY_COMBO_LIST, "");
        d.put(Config.KEY_DESKTOP, "true");
        d.put(Config.KEY_STATUS, "true");
        d.put(Config.KEY_FLOW_SPEED, "80");
        d.put(Config.KEY_BREATH_RANGE, "40");
        d.put(Config.KEY_BREATH_PERIOD, "2600");
        d.put(Config.KEY_COLORS, Config.DEFAULT_COLORS);
        d.put(Config.KEY_STRIP_SPANS, "true");
        d.put(Config.KEY_WARP_EFFECT, String.valueOf(Config.WARP_HEAT));
        d.put(Config.KEY_WARP_AMP, "3");
        d.put(Config.KEY_WARP_FREQ, "9");
        d.put(Config.KEY_WARP_SPEED, "12");
        d.put(Config.KEY_DISSOLVE, "true");
        d.put(Config.KEY_DISSOLVE_STEP, "2");
        d.put(Config.KEY_DISSOLVE_LIFE, "18");
        d.put(Config.KEY_DISSOLVE_RISE, "60");
        d.put(Config.KEY_DISSOLVE_SPREAD, "42");
        d.put(Config.KEY_DISSOLVE_HEIGHT, "90");
        d.put(Config.KEY_DISSOLVE_SIZE, "26");
        d.put(Config.KEY_RENDER_SYSTEMUI, "true");
        d.put(Config.KEY_PARTICLE_TRAIL, "false");
        d.put(Config.KEY_TRAIL_LENGTH, "40");
        d.put(Config.KEY_TRAIL_DURATION, "160");
        d.put(Config.KEY_TRAIL_OPACITY, "60");
        d.put(Config.KEY_SUB_LYRIC, "false");
        d.put(Config.KEY_SUB_LYRIC_GAP, "5");
        d.put(Config.KEY_FRAME_RATE_ENABLED, "true");
        d.put(Config.KEY_FRAME_RATE, "120");
        d.put(Config.KEY_TILT_LYRIC, "false");
        d.put(Config.KEY_TILT_AMOUNT, "100");
        d.put(Config.KEY_TILT_RETURN, "450");
        d.put(Config.KEY_TILT_INVERT_X, "false");
        d.put(Config.KEY_TILT_INVERT_Y, "false");
        d.put(Config.KEY_ALBUM_THEME, "false");
        d.put(Config.KEY_ALBUM_MODE, "0");
        d.put(Config.KEY_EDGE_FADE, "true");
        d.put(Config.KEY_LINE_DISSOLVE, "true");
        // 当前用户配置作为应用默认值（2026-12-02 采集）
        d.put("dissolve_step", "2");
        d.put("particle_separate", "false");
        d.put("burst_drag", "60");
        d.put("particle_py", "50");
        d.put("particle_px", "10");
        d.put("burst_density", "1");
        d.put("particle_trail", "false");
        d.put("radial_spread", "60");
        d.put("trail_length", "200");
        d.put("follow_system_font", "true");
        d.put("render_systemui", "true");
        d.put("particle_spin", "true");
        d.put("particle_3d", "false");
        d.put("trans_size_pct", "80");
        d.put("const_max_sets", "3");
        d.put("dissolve_rise", "60");
        d.put("album_theme", "true");
        d.put("touch_react", "true");
        d.put("radial", "false");
        d.put("sub_trans_gap", "-7");
        d.put("sub_trans", "false");
        d.put("tilt_return", "453");
        d.put("flow_speed", "80");
        d.put("radial_size", "40");
        d.put("warp_effect", "0");
        d.put("breath_period", "2600");
        d.put("burst_sync", "1");
        d.put("particle_cores", "2");
        d.put("particle_sprite_enabled", "false");
        d.put("sprite_color", "#000000");
        d.put("radial_life", "14");
        d.put("tilt_lyric", "true");
        d.put("burst_advance", "0");
        d.put("max_particles", "1175");
        d.put("frame_rate", "0");
        d.put("line_dissolve", "false");
        d.put("own_overlay", "true");
        d.put("sub_lyric", "true");
        d.put("dissolve_height", "90");
        d.put("sprite_color_custom", "false");
        d.put("strip_spans", "true");
        d.put("const_links", "2");
        d.put("trail_duration", "800");
        d.put("boot_autostart", "true");
        d.put("burst_size", "35");
        d.put("radial_speed", "140");
        d.put("burst", "true");
        d.put("overlay_x", "50");
        d.put("overlay_y", "79");
        d.put("status", "true");
        d.put("wind", "true");
        d.put("combo_list", "1");
        d.put("burst_algorithm", "7");
        d.put("trans_ofs_x", "0");
        d.put("const_fade", "600");
        d.put("trans_ofs_y", "-5");
        d.put("font_size", "14");
        d.put("const_link_dist", "700");
        d.put("particle_sprite", "");
        d.put("burst_interval", "0");
        d.put("warp_amp", "3");
        d.put("frame_rate_enabled", "true");
        d.put("tilt_amount", "150");
        d.put("sub_lyric_gap", "10");
        d.put("burst_life", "50");
        d.put("enabled", "true");
        d.put("colors", "#FF4D6D,#FF8A3D,#FFD84D,#5BE59A,#4CC9F0,#9D7BFF,#FF4D6D");
        d.put("burst_density_tenths", "10");
        d.put("hide_original", "true");
        d.put("wind_angle", "210");
        d.put("const_opacity", "80");
        d.put("desktop", "true");
        d.put("const_max_points", "32");
        d.put("dissolve_size", "26");
        d.put("burst_gravity", "220");
        d.put("dissolve", "false");
        d.put("combo_mode", "0");
        d.put("wind_speed", "19");
        d.put("const_nodes", "12");
        d.put("dissolve_life", "2623");
        d.put("tilt_invert_x", "false");
        d.put("burst_speed", "340");
        d.put("particle_shape", "0");
        d.put("tilt_invert_y", "true");
        d.put("edge_fade", "true");
        d.put("warp_speed", "12");
        d.put("combo_enabled", "true");
        d.put("dissolve_spread", "42");
        d.put("tilt_landscape", "0");
        d.put("const_spread", "75");
        d.put("particle_sprite_size", "32");
        d.put("trail_opacity", "30");
        d.put("warp_freq", "9");
        d.put("album_mode", "1");
        d.put("breath_range", "0");
        return d;
    }

    /** 读取当前值（模块自身进程内） */
    public static Map<String, String> load(Context ctx) {
        Map<String, String> fromFile = ConfigFile.load(ctx);
        if (fromFile != null) {
            Map<String, String> out = defaults();
            out.putAll(fromFile);
            return out;
        }
        SharedPreferences sp = prefs(ctx);
        Map<String, String> out = defaults();
        Map<String, ?> stored = sp.getAll();
        for (String key : ALL_KEYS) {
            if (stored.containsKey(key)) {
                out.put(key, String.valueOf(stored.get(key)));
            }
        }
        return out;
    }

    /**
     * 保存到私有 SP，并同步一份到 /data/local/tmp 供网易云进程读取。
     * 统一按 String 存储，和 {@link Config#raw} 的读取方式保持一致。
     *
     * @return tmp 副本是否写入成功；失败不致命（还有 SP 兜底），但要让用户知道
     */
    public static boolean save(Context ctx, Map<String, String> values) {
        Map<String, String> merged = defaults();
        merged.putAll(values);
        // 两份副本写同一个时间戳，读取时比大小决定用哪份
        merged.put(Config.KEY_STAMP, String.valueOf(System.currentTimeMillis()));

        SharedPreferences.Editor editor = prefs(ctx).edit();
        editor.clear();
        for (String key : ALL_KEYS) {
            editor.putString(key, merged.get(key));
        }
        // 必须同步落盘：紧接着就发配置广播，apply() 是异步写盘，
        // 接收端（或冷启动）去读时文件可能还没更新，表现就是「开关不生效」。
        editor.commit();

        ConfigFile.save(ctx, merged);
        boolean tmpOk = writeSharedCopy(ctx, merged);
        // LSPatch 下模块就在宿主进程里，配置本来就能读到，
        // 没必要放开网易云数据目录的权限；只有 LSPosed 才需要。
        // tmp 写不进去时，world-readable 的 SP 就是唯一通道，更要确保放开。
        if (!isRunningInsideHost(ctx)) {
            makeWorldReadable(ctx);
        }
        return tmpOk;
    }

    /** 当前进程是不是被 Hook 的宿主进程（音乐软件），模块自身进程返回 false */
    private static boolean isRunningInsideHost(Context ctx) {
        try {
            return !Config.PKG.equals(ctx.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    /** 恢复默认参数 */
    public static boolean reset(Context ctx) {
        Map<String, String> d = defaults();
        d.put(Config.KEY_STAMP, String.valueOf(System.currentTimeMillis()));

        SharedPreferences.Editor editor = prefs(ctx).edit();
        editor.clear();
        for (String key : ALL_KEYS) {
            editor.putString(key, d.get(key));
        }
        editor.commit();

        ConfigFile.save(ctx, d);
        boolean tmpOk = writeSharedCopy(ctx, d);
        if (!isRunningInsideHost(ctx)) {
            makeWorldReadable(ctx);
        }
        return tmpOk;
    }

    /**
     * 把配置写到 /data/local/tmp 公共副本，供被注入的音乐软件/SystemUI 进程读取。
     * 普通 App 通常没有写权限，失败时用 root 兜底（设备有 KernelSU/Magisk）。
     */
    public static boolean writeSharedCopy(Context ctx, Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return false;
        }
        if (Config.TmpPrefs.write(values)) {
            return true;
        }
        // 普通写失败（没权限）：root 兜底放后台线程，避免阻塞 UI/服务主线程
        final Context app = ctx.getApplicationContext();
        final Map<String, String> copy = new HashMap<>(values);
        Thread t = new Thread(() -> writeSharedCopyViaRoot(app, copy), "rainbow-cfgroot");
        t.setDaemon(true);
        t.start();
        return false;
    }

    private static boolean writeSharedCopyViaRoot(Context ctx, Map<String, String> values) {
        try {
            File tmp = new File(ctx.getCacheDir(), "rainbow_shared.xml");
            FileOutputStream out = new FileOutputStream(tmp, false);
            out.write(Config.TmpPrefs.toXml(values).getBytes(StandardCharsets.UTF_8));
            out.close();
            tmp.setReadable(true, false);
            String cmd = "cat '" + tmp.getAbsolutePath() + "' > " + Config.TMP_PATH
                    + " && chmod 644 " + Config.TMP_PATH;
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            // 最多等 3 秒，避免 root 授权弹窗把调用方卡住
            boolean done = p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS);
            if (!done) {
                p.destroy();
                return false;
            }
            boolean ok = new File(Config.TMP_PATH).exists();
            if (ok) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 服务启动时调用：把当前配置刷新到公共副本，保证重启后音乐软件/SystemUI 能读到。 */
    public static void publishSharedCopy(Context ctx) {
        try {
            Map<String, String> v = new HashMap<>(load(ctx));
            v.put(Config.KEY_STAMP, String.valueOf(System.currentTimeMillis()));
            writeSharedCopy(ctx, v);
        } catch (Throwable ignored) {
        }
    }

    /** Android 高版本私有目录不可读，放开 shared_prefs 目录与文件权限做兜底。 */
    private static void makeWorldReadable(Context ctx) {
        try {
            File dataDir = new File(ctx.getApplicationInfo().dataDir);
            if (dataDir.exists()) {
                dataDir.setExecutable(true, false);
                dataDir.setReadable(true, false);
            }
            File dir = new File(dataDir, "shared_prefs");
            if (dir.exists()) {
                dir.setExecutable(true, false);
                dir.setReadable(true, false);
            }
            File f = new File(dir, Config.PREF_NAME + ".xml");
            if (f.exists()) {
                f.setReadable(true, false);
            }
            // 让被注入进程（音乐软件 / SystemUI）也能直接读模块私有目录里的 rainbow.conf
            File filesDir = new File(dataDir, "files");
            if (filesDir.exists()) {
                filesDir.setExecutable(true, false);
            }
            File conf = new File(filesDir, "rainbow.conf");
            if (conf.exists()) {
                conf.setReadable(true, false);
            }
        } catch (Throwable ignored) {
        }
    }
}
