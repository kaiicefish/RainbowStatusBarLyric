package com.rainbow.statusbarlyric.lyric;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import com.rainbow.statusbarlyric.core.BroadcastBus;
import com.rainbow.statusbarlyric.core.ConfigStore;
import com.rainbow.statusbarlyric.core.LyricProgress;
import com.rainbow.statusbarlyric.core.PlaybackPosition;
import com.rainbow.statusbarlyric.core.SuperLyricBridge;
import com.rainbow.statusbarlyric.view.RainbowOverlayHost;

/**
 * 系统 UI 独占渲染后，本接收器不再创建悬浮窗：
 * 只负责响应 SystemUI 的“要配置”请求（把完整配置回给它）。
 * <p>
 * 歌词/位置/逐字数据全部直接投递给 SystemUI 进程（见 BroadcastBus.mirrorToSystemUi）。
 */
public final class LyricDataReceiver extends BroadcastReceiver {

    public static final String ACTION =
            "com.rainbow.statusbarlyric.action.LYRIC_DATA";
    public static final String EXTRA_TEXT = "text";
    public static final String EXTRA_WORDS = "words";
    public static final String EXTRA_STARTS = "starts";
    public static final String EXTRA_ENDS = "ends";
    /** 位置广播（逐字跟唱对时）：int 数组 {positionMs, senderElapsedMs, speedF*1000} */
    public static final String EXTRA_POSITION = "position";
    /** 逐字进度广播（完全跟实时逐字）：EXTRA_WORD_LINE 行文本 + EXTRA_WORD_CHAR 已唱字符数 */
    public static final String EXTRA_WORD_SEQ = "word_seq";
    public static final String EXTRA_WORD_LINE = "word_line";
    public static final String EXTRA_WORD_CHAR = "word_char";
    /** 整行起止时间（歌曲绝对毫秒），用于“随进度炸”对时 */
    public static final String EXTRA_LINE_START = "line_start";
    public static final String EXTRA_LINE_END = "line_end";
    /** 歌曲结束/切歌：清掉残留歌词，等下一首数据来了再显示 */
    public static final String EXTRA_CLEAR = "clear";
    public static final String EXTRA_TRANSLATION = "translation";
    /** 副歌词：上一句 / 下一句（可选） */
    public static final String EXTRA_PREV = "prev";
    public static final String EXTRA_NEXT = "next";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** 构造一个“清歌词”广播（歌曲结束时发）。 */
    public static Intent clearIntent() {
        Intent intent = new Intent(ACTION);
        intent.setPackage(com.rainbow.statusbarlyric.core.Config.PKG);
        intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND
                | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        intent.putExtra(EXTRA_CLEAR, true);
        return intent;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        // SystemUI 启动：把完整配置回给它（它读不到本应用私有配置时也不至于退回默认值）
        if (BroadcastBus.ACTION_REQ_CONFIG.equals(intent.getAction())) {
            try {
                BroadcastBus.replyConfig(context, ConfigStore.load(context));
            } catch (Throwable ignored) {
            }
            return;
        }
        // 其余歌词/位置广播由 SystemUI 进程直接接收，本应用不再绘制。
    }

    /**
     * 只做“喂给悬浮窗”的部分（位置 / 逐字 / 歌词），不启动本应用的服务。
     * SystemUI 进程复用同一份数据通道时调用。
     */
    public static void handleToOverlay(Intent intent) {
        if (intent == null) {
            return;
        }
        // 歌曲结束/切歌：清掉残留歌词（已开的粒子自然消散），等下一首数据再显示
        if (intent.getBooleanExtra(EXTRA_CLEAR, false)) {
            // 暂停时不立即清空：由 SystemUI 侧 10 秒计时器统一处理
            if (!com.rainbow.statusbarlyric.core.PlaybackGate.isPlaying()) {
                return;
            }
            RainbowOverlayHost.setLyric("");
            return;
        }
        long[] pos = intent.getLongArrayExtra(EXTRA_POSITION);
        if (pos != null && pos.length >= 3) {
            PlaybackPosition.update(pos[0], pos[1], pos[2] / 1000f);
            return;
        }
        if (intent.hasExtra(EXTRA_WORD_CHAR)) {
            LyricProgress.update(intent.getLongExtra(EXTRA_WORD_SEQ, 0L),
                    intent.getStringExtra(EXTRA_WORD_LINE),
                    intent.getIntExtra(EXTRA_WORD_CHAR, -1));
            return;
        }
        String text = intent.getStringExtra(EXTRA_TEXT);
        if (text == null || text.isEmpty()) {
            return;
        }
        String prev = intent.getStringExtra(EXTRA_PREV);
        String next = intent.getStringExtra(EXTRA_NEXT);
        // 有的宿主一次性给多行（当前句 + 下一句），这里拆出副歌词
        if (text.indexOf('\n') >= 0) {
            java.util.List<String> lines = new java.util.ArrayList<>();
            for (String part : text.split("\n")) {
                String t = part.trim();
                if (!t.isEmpty()) {
                    lines.add(t);
                }
            }
            if (lines.size() >= 2) {
                text = lines.get(0);
                next = lines.get(1);
            }
        }
        String[] words = intent.getStringArrayExtra(EXTRA_WORDS);
        long[] starts = intent.getLongArrayExtra(EXTRA_STARTS);
        long[] ends = intent.getLongArrayExtra(EXTRA_ENDS);
        long lineStart = intent.getLongExtra(EXTRA_LINE_START, -1L);
        long lineEnd = intent.getLongExtra(EXTRA_LINE_END, -1L);
        String translation = intent.getStringExtra(EXTRA_TRANSLATION);
        RainbowOverlayHost.setLyricPacket(
                new SuperLyricBridge.LyricPacket(text, words, starts, ends,
                        lineStart, lineEnd, prev, next, translation));
    }
}
