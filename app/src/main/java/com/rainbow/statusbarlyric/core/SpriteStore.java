package com.rainbow.statusbarlyric.core;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/** PNG 贴图加载：先普通读，失败时用 root 复制到应用目录再读。 */
public final class SpriteStore {

    private static volatile Bitmap cached;
    private static volatile String cachedPath = "";

    private SpriteStore() {
    }

    public static Bitmap load(Context ctx, String path) {
        if (path == null || path.trim().isEmpty()) {
            return null;
        }
        String p = path.trim();
        if (p.equals(cachedPath) && cached != null && !cached.isRecycled()) {
            return cached;
        }
        cached = null;
        cachedPath = p;
        Bitmap bmp = tryDecode(p);
        if (bmp == null && ctx != null) {
            File temp = new File(ctx.getFilesDir(), "sprite_tmp.png");
            try {
                Runtime.getRuntime().exec(new String[]{
                        "su", "-c",
                        "cp '" + p + "' " + temp.getAbsolutePath()
                                + " && chmod 644 " + temp.getAbsolutePath()})
                        .waitFor();
                bmp = tryDecode(temp.getAbsolutePath());
            } catch (Throwable ignored) {
            }
        }
        cached = bmp;
        XLog.i("sprite load path=" + p + " ok=" + (bmp != null)
                + (bmp != null ? " size=" + bmp.getWidth() + "x" + bmp.getHeight() : ""));
        return bmp;
    }

    private static Bitmap tryDecode(String path) {
        try {
            File f = new File(path);
            if (!f.exists() || !f.canRead()) {
                return null;
            }
            return BitmapFactory.decodeFile(path);
        } catch (Throwable t) {
            return null;
        }
    }
}
