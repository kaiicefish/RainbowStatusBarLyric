package com.rainbow.statusbarlyric.core;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;

import java.util.List;

/**
 * 专辑主色主题：从当前播放的媒体会话取封面，算主色，再生成一组渐变配色。
 * <p>
 * 在 SystemUI 进程里以 5 秒轮询（换歌才重算），渲染端在 {@code album_theme} 开启时
 * 用它替代自定义配色，实现"整套配色跟着歌变"。
 */
public final class AlbumPalette {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final long POLL_MS = 5000L;

    private static volatile int color;
    private static volatile String trackKey = "";
    private static volatile boolean running;
    private static volatile Context appCtx;
    private static volatile MediaController boundController;
    private static volatile MediaController.Callback controllerCallback;
    private static volatile MediaSessionManager sessionManager;

    private AlbumPalette() {
    }

    public static void start(Context ctx) {
        if (running) {
            return;
        }
        running = true;
        appCtx = ctx == null ? null : ctx.getApplicationContext();
        // 切歌/换封面立刻感知：监听活跃会话 + 绑定当前播放会话的元数据回调；
        // 轮询只作为兜底（例如事件丢失）。
        try {
            MediaSessionManager msm = (MediaSessionManager)
                    appCtx.getSystemService(Context.MEDIA_SESSION_SERVICE);
            sessionManager = msm;
            if (msm != null) {
                msm.addOnActiveSessionsChangedListener(
                        new MediaSessionManager.OnActiveSessionsChangedListener() {
                            @Override
                            public void onActiveSessionsChanged(List<MediaController> controllers) {
                                scheduleRefresh();
                            }
                        }, null);
            }
        } catch (Throwable t) {
            XLog.i("album: session listener unavailable: " + t);
        }
        scheduleRefresh();
        MAIN.postDelayed(poll, POLL_MS);
    }

    public static void stop() {
        running = false;
        unbindController();
    }

    /** 当前歌曲的统一色（0 表示还没拿到封面）。 */
    public static int color() {
        return color;
    }



    private static void scheduleRefresh() {
        if (!running) {
            return;
        }
        final Context ctx = appCtx;
        if (ctx == null) {
            return;
        }
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    refresh(ctx);
                } catch (Throwable t) {
                    XLog.e("album: refresh failed: " + t);
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private static final Runnable poll = new Runnable() {
        @Override
        public void run() {
            if (!running) {
                return;
            }
            scheduleRefresh();
            MAIN.postDelayed(this, POLL_MS);
        }
    };

    /** 绑定当前播放会话的元数据回调：换歌瞬间就能拿到新封面。 */
    private static void bindController(MediaController controller) {
        if (controller == boundController) {
            return;
        }
        unbindController();
        boundController = controller;
        MediaController.Callback cb = new MediaController.Callback() {
            @Override
            public void onMetadataChanged(MediaMetadata metadata) {
                scheduleRefresh();
            }

            @Override
            public void onPlaybackStateChanged(PlaybackState state) {
                scheduleRefresh();
            }
        };
        controllerCallback = cb;
        try {
            controller.registerCallback(cb, MAIN);
        } catch (Throwable t) {
            XLog.e("album: registerCallback failed: " + t);
        }
    }

    private static void unbindController() {
        MediaController c = boundController;
        MediaController.Callback cb = controllerCallback;
        boundController = null;
        controllerCallback = null;
        if (c != null && cb != null) {
            try {
                c.unregisterCallback(cb);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void refresh(Context ctx) {
        MediaSessionManager msm =
                (MediaSessionManager) ctx.getSystemService(Context.MEDIA_SESSION_SERVICE);
        if (msm == null) {
            return;
        }
        List<MediaController> sessions;
        try {
            sessions = msm.getActiveSessions(null);
        } catch (Throwable t) {
            XLog.e("album: getActiveSessions failed: " + t);
            return;
        }
        if (sessions == null) {
            XLog.i("album: sessions=null");
            return;
        }
        MediaController playing = null;
        for (MediaController c : sessions) {
            try {
                PlaybackState st = c.getPlaybackState();
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    playing = c;
                    break;
                }
            } catch (Throwable t) {
                XLog.e("album: playbackState failed: " + t);
            }
        }
        if (playing == null) {
            return;
        }
        // 绑定元数据回调：换歌时立刻 refresh，不必等轮询
        bindController(playing);
        MediaMetadata md;
        try {
            md = playing.getMetadata();
        } catch (Throwable t) {
            XLog.e("album: metadata failed: " + t);
            return;
        }
        if (md == null) {
            return;
        }
        String title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
        String key = (title == null ? "" : title) + "|" + (artist == null ? "" : artist);
        if (key.equals(trackKey)) {
            return;   // 同一首歌不重复算
        }
        Bitmap cover = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (cover == null) {
            cover = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        }
        if (cover == null || cover.isRecycled()) {
            return;
        }
        int base = pickColor(cover, mode == 1);
        if (base == 0) {
            return;
        }
        color = buildColor(base, mode == 1);
        trackKey = key;
        XLog.i("album: color ok key=" + key + " mode=" + mode
                + " base=" + Integer.toHexString(base)
                + " out=" + Integer.toHexString(color));
    }

    /**
     * 从封面取一个基准色。
     *
     * @param vivid false=出现次数最多的可用色（常用）；true=最鲜亮的色（凝光）
     */
    private static int pickColor(Bitmap src, boolean vivid) {
        Bitmap small;
        try {
            small = Bitmap.createScaledBitmap(src, 24, 24, true);
        } catch (Throwable t) {
            return 0;
        }
        int[] px = new int[24 * 24];
        small.getPixels(px, 0, 24, 0, 0, 24, 24);
        int[] counts = new int[32768];      // 32 x 32 x 32 个 RGB 桶
        long[] sumR = new long[32768];
        long[] sumG = new long[32768];
        long[] sumB = new long[32768];
        for (int c : px) {
            int r = (c >> 16) & 0xFF;
            int g = (c >> 8) & 0xFF;
            int b = c & 0xFF;
            int bucket = ((r >> 3) << 10) | ((g >> 3) << 5) | (b >> 3);
            counts[bucket]++;
            sumR[bucket] += r;
            sumG[bucket] += g;
            sumB[bucket] += b;
        }
        int best = -1;
        float bestScore = -1f;
        int fallback = -1;
        int fallbackCount = 0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] == 0) {
                continue;
            }
            int r = (int) (sumR[i] / counts[i]);
            int g = (int) (sumG[i] / counts[i]);
            int b = (int) (sumB[i] / counts[i]);
            int color = Color.rgb(r, g, b);
            if (counts[i] > fallbackCount) {
                fallbackCount = counts[i];
                fallback = color;
            }
            float[] hsv = new float[3];
            Color.colorToHSV(color, hsv);
            boolean usable = hsv[2] > 0.18f && hsv[2] < 0.95f && hsv[1] > 0.18f;
            if (!usable) {
                continue;
            }
            // 凝光：按"鲜亮程度"打分（出现次数只作弱权重），挑最亮最艳的颜色
            float score = vivid
                    ? (float) (Math.pow(counts[i], 0.35f) * hsv[1] * hsv[2])
                    : counts[i];
            if (score > bestScore) {
                bestScore = score;
                best = color;
            }
        }
        return best != -1 ? best : fallback;
    }


    /** 取色模式：0=常用（最高频色），1=凝光（最鲜亮色） */
    private static volatile int mode;

    public static void setMode(int m) {
        int v = m == 1 ? 1 : 0;
        if (mode != v) {
            mode = v;
            trackKey = "";      // 强制重算
            color = 0;
            scheduleRefresh();
        }
    }

    /**
     * 由基准色生成"一个"统一色（参考星流的凝光取色：歌词/粒子/特效共用同一个颜色，不做渐变）。
     * 黑白/灰封面走中性灰，不强行染色。
     */
    private static int buildColor(int dominant, boolean vivid) {
        float[] hsv = new float[3];
        Color.colorToHSV(dominant, hsv);
        if (hsv[1] < 0.14f) {
            float v = Math.min(1f, Math.max(0.86f, hsv[2] * 1.05f));
            int c = Math.round(255f * v);
            return Color.rgb(c, c, c);
        }
        // 凝光：提亮提饱和，接近系统取色的高亮强调色；常用：保持原色但保证亮度可读
        float s = vivid
                ? Math.min(1f, Math.max(0.55f, hsv[1] * 1.12f))
                : Math.min(1f, Math.max(0.42f, hsv[1]));
        float v = vivid
                ? Math.min(1f, Math.max(0.86f, hsv[2] * 1.1f))
                : Math.min(1f, Math.max(0.66f, hsv[2]));
        return Color.HSVToColor(255, new float[]{hsv[0], s, v});
    }
}
