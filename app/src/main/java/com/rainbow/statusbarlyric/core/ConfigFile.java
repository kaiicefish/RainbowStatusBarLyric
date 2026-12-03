package com.rainbow.statusbarlyric.core;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** 用普通文件存配置，绕开部分 ROM 上 SharedPreferences 静默写不进去的问题。 */
public final class ConfigFile {

    private static final String NAME = "rainbow.conf";

    private ConfigFile() {
    }

    public static File file(Context ctx) {
        return new File(ctx.getFilesDir(), NAME);
    }

    public static boolean save(Context ctx, Map<String, String> values) {
        try {
            File f = file(ctx);
            FileOutputStream out = new FileOutputStream(f, false);
            try {
                OutputStreamWriter w = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                for (Map.Entry<String, String> e : values.entrySet()) {
                    if (e.getKey() != null && e.getValue() != null) {
                        w.write(e.getKey());
                        w.write('=');
                        w.write(e.getValue());
                        w.write('\n');
                    }
                }
                w.flush();
            } finally {
                out.close();
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Map<String, String> load(Context ctx) {
        return loadFile(file(ctx));
    }

    /** 直接按绝对路径读（供被注入的音乐软件/SystemUI 进程读模块私有配置）。 */
    public static Map<String, String> loadPath(String path) {
        if (path == null) {
            return null;
        }
        return loadFile(new File(path));
    }

    private static Map<String, String> loadFile(File f) {
        if (f == null || !f.exists() || !f.canRead()) {
            return null;
        }
        Map<String, String> map = new HashMap<>();
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
                StringBuilder sb = new StringBuilder();
                int c;
                while ((c = reader.read()) != -1) {
                    if (c == '\n') {
                        putLine(map, sb.toString());
                        sb.setLength(0);
                    } else {
                        sb.append((char) c);
                    }
                }
                if (sb.length() > 0) {
                    putLine(map, sb.toString());
                }
            } finally {
                in.close();
            }
            return map.isEmpty() ? null : map;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void putLine(Map<String, String> map, String line) {
        if (line == null || line.isEmpty()) {
            return;
        }
        int idx = line.indexOf('=');
        if (idx > 0) {
            map.put(line.substring(0, idx), line.substring(idx + 1));
        }
    }
}
