package com.rainbow.statusbarlyric.core;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.hchen.superlyricapi.LyricListener;
import com.hchen.superlyricapi.LyricView;
import com.hchen.superlyricapi.Receiver;
import com.hchen.superlyricapi.SuperLyric;
import com.hchen.superlyricapi.model.Line;
import com.hchen.superlyricapi.model.Lyric;
import com.hchen.superlyricapi.model.Stop;
import com.hchen.superlyricapi.model.Word;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * SuperLyric v4 API 接收端。
 *
 * <p>SuperLyric 4.x 发布的是「整份歌词 + 播放状态 + 当前句索引」，本类注册 {@code LyricListener}
 * 后从 {@link LyricView} 取当前句（含逐字）、上一句、下一句和播放位置，再转成
 * {@link LyricPacket} 交给上层。
 *
 * <p>相比旧的 3.x Binder 接口，v4 一次能拿到整份歌词，所以副歌词（上一句/下一句）
 * 和播放位置都不再需要额外猜测。
 */
public final class SuperLyricBridge {

    public interface Listener {
        /** 收到一行歌词；可能在 Binder 线程，自行切到 UI 线程 */
        void onLyric(LyricPacket packet);

        /** 暂停/停止/发布进程退出时清除歌词 */
        void onStop();
    }

    /** 当前歌词行、逐字时间、整行起止以及上一句/下一句。 */
    public static final class LyricPacket {
        public final String text;
        public final String[] words;
        public final long[] wordStarts;
        public final long[] wordEnds;
        public final long lineStart;
        public final long lineEnd;
        /** 上一句/下一句（副歌词用；可能为 null） */
        public final String prevText;
        public final String nextText;
        /** 当前句翻译（可能为 null） */
        public final String translation;
        /** 上一句/下一句翻译（副歌词用） */
        public final String prevTranslation;
        public final String nextTranslation;

        public LyricPacket(String text, String[] words, long[] starts, long[] ends) {
            this(text, words, starts, ends, -1L, -1L, null, null);
        }

        public LyricPacket(String text, String[] words, long[] starts, long[] ends,
                           long lineStart, long lineEnd) {
            this(text, words, starts, ends, lineStart, lineEnd, null, null);
        }

        public LyricPacket(String text, String[] words, long[] starts, long[] ends,
                           long lineStart, long lineEnd, String prevText, String nextText) {
            this(text, words, starts, ends, lineStart, lineEnd, prevText, nextText, null);
        }

        public LyricPacket(String text, String[] words, long[] starts, long[] ends,
                           long lineStart, long lineEnd, String prevText, String nextText,
                           String translation) {
            this(text, words, starts, ends, lineStart, lineEnd, prevText, nextText,
                    translation, null, null);
        }

        public LyricPacket(String text, String[] words, long[] starts, long[] ends,
                           long lineStart, long lineEnd, String prevText, String nextText,
                           String translation, String prevTranslation, String nextTranslation) {
            this.text = text;
            this.words = words;
            this.wordStarts = starts;
            this.wordEnds = ends;
            this.lineStart = lineStart;
            this.lineEnd = lineEnd;
            this.prevText = prevText;
            this.nextText = nextText;
            this.translation = translation;
            this.prevTranslation = prevTranslation;
            this.nextTranslation = nextTranslation;
        }
    }

    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static volatile Listener listener;
    private static volatile Receiver receiver;
    private static volatile boolean stateSeen;
    private static volatile LyricListener listenerImpl;

    private SuperLyricBridge() {
    }

    public static void start(Listener l) {
        if (l == null || !STARTED.compareAndSet(false, true)) {
            return;
        }
        listener = l;
        register();
    }

    /**
     * 主动拉取最新歌词。
     * <p>开机时 SuperLyric 的回调偶发不投递（注册成功但收不到数据），
     * 用 latest() 轮询可以保证拿到同一份数据，不依赖回调是否送达。
     */
    public static boolean pollLatest() {
        Receiver r = receiver;
        if (r == null) {
            return false;
        }
        try {
            LyricView v = r.latest();
            if (v == null) {
                return false;
            }
            LyricPacket packet = toPacket(v);
            Listener l = listener;
            if (packet != null && l != null) {
                l.onLyric(packet);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** 重新建立 SuperLyric 连接（开机后服务晚启动、或连接僵死时使用）。 */
    public static void reconnect() {
        try {
            if (receiver != null && listenerImpl != null) {
                receiver.unregister(listenerImpl);
            }
        } catch (Throwable ignored) {
        }
        receiver = null;
        listenerImpl = null;
        stateSeen = false;
        register();
    }

    public static boolean isConnected() {
        return receiver != null && listenerImpl != null;
    }

    /** SuperLyric 是否已经给过播放状态（给过就以它为准）。 */
    public static boolean isStateSeen() {
        return stateSeen;
    }

    public static void stop() {
        STARTED.set(false);
        listener = null;
        LyricListener impl = listenerImpl;
        Receiver r = receiver;
        listenerImpl = null;
        receiver = null;
        if (impl != null && r != null) {
            try {
                r.unregister(impl);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void register() {
        if (!STARTED.get() || listenerImpl != null) {
            return;
        }
        try {
            Receiver r = SuperLyric.receiver();
            LyricListener impl = new LyricListener() {
                @Override
                public void onLyric(LyricView view) {
                    try {
                        LyricPacket packet = toPacket(view);
                        if (packet != null) {
                            LyricProgressProbe.LyricProgressLineHolder.set(packet.text);
                        }
                        Listener l = listener;
                        if (l != null && packet != null) {
                            l.onLyric(packet);
                        }
                    } catch (Throwable ignored) {
                    }
                }

                @Override
                public void onStop(Stop stop) {
                    stateSeen = true;
                    PlaybackGate.setPlaying(false);
                    Listener l = listener;
                    if (l != null) {
                        l.onStop();
                    }
                }
            };
            Receiver.RegisterResult result = r.register(impl);
            if (result != Receiver.RegisterResult.OK) {
                // 服务未就绪时不能当作已注册，否则会一直拿着一条死连接
                XLog.e("SuperLyric register rejected: " + result);
                MAIN.postDelayed(SuperLyricBridge::register, 2000L);
                return;
            }
            receiver = r;
            listenerImpl = impl;
            XLog.i("SuperLyric v4 receiver registered");
        } catch (Throwable t) {
            XLog.e("SuperLyric v4 register failed: " + t);
            listenerImpl = null;
            receiver = null;
            MAIN.postDelayed(SuperLyricBridge::register, 3000L);
        }
    }

    /** LyricView -> 我们自己的行数据（当前行 + 逐字 + 上一句/下一句）。 */
    /** 取一行翻译并规整；空/只有空白返回 null。 */
    private static String cleanTranslation(Line line) {
        if (line == null) {
            return null;
        }
        try {
            String tr = line.getTranslation();
            if (tr == null) {
                return null;
            }
            tr = tr.trim().replace('\n', ' ');
            return tr.isEmpty() ? null : tr;
        } catch (Throwable t) {
            return null;
        }
    }

    private static LyricPacket toPacket(LyricView view) {
        if (view == null) {
            return null;
        }
        // 播放位置/速度也一并更新，逐字染色不用再依赖其它探针
        try {
            PlaybackPosition.update(view.getPosition(), SystemClock.elapsedRealtime(),
                    view.getSpeed());
        } catch (Throwable ignored) {
        }
        // 播放状态由 SuperLyric 直接给出（最准），暂停时冻结着色与重绘
        try {
            com.hchen.superlyricapi.model.PlaybackState st = view.getState();
            boolean playing = st == com.hchen.superlyricapi.model.PlaybackState.PLAYING
                    || st == com.hchen.superlyricapi.model.PlaybackState.BUFFERING;
            stateSeen = true;
            PlaybackGate.setPlaying(playing);
        } catch (Throwable ignored) {
        }
        Line line = view.getLine();
        if (line == null) {
            return null;
        }
        String text = line.getText();
        if (text == null) {
            return null;
        }
        text = text.trim();
        if (text.isEmpty() || text.equals("......")) {
            return null;
        }
        String prev = null;
        String next = null;
        String prevTranslation = null;
        String nextTranslation = null;
        try {
            Lyric doc = view.getLyric();
            int index = view.getIndex();
            if (doc != null && doc.getLines() != null) {
                List<Line> lines = doc.getLines();
                if (index > 0 && index - 1 < lines.size()) {
                    Line p = lines.get(index - 1);
                    prev = p == null ? null : p.getText();
                    prevTranslation = cleanTranslation(p);
                }
                if (index >= 0 && index + 1 < lines.size()) {
                    Line n = lines.get(index + 1);
                    next = n == null ? null : n.getText();
                    nextTranslation = cleanTranslation(n);
                }
            }
        } catch (Throwable ignored) {
        }
        long start = line.getStart();
        long end = line.getEnd();
        String translation = cleanTranslation(line);
        if (translation != null && translation.equals(text)) {
            translation = null;
        }
        List<Word> rawWords = line.getWords();
        if (rawWords == null || rawWords.isEmpty()) {
            return new LyricPacket(text, null, null, null, start, end, prev, next,
                    translation, prevTranslation, nextTranslation);
        }
        String[] words = new String[rawWords.size()];
        long[] starts = new long[rawWords.size()];
        long[] ends = new long[rawWords.size()];
        for (int i = 0; i < rawWords.size(); i++) {
            Word w = rawWords.get(i);
            words[i] = w == null ? "" : w.getText();
            starts[i] = w == null ? 0L : w.getStart();
            ends[i] = w == null ? 0L : w.getEnd();
        }
        return new LyricPacket(text, words, starts, ends, start, end, prev, next,
                translation, prevTranslation, nextTranslation);
    }
}
