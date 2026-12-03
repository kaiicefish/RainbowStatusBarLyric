package com.rainbow.statusbarlyric.core;

/**
 * 网易云「当前唱到第几个字符」的跨进程缓存（逐字跟唱用）。
 *
 * <p>网易云的歌词界面用 ForegroundColorSpan 逐字染色表示进度，「已唱字的 span end」
 * ≈ 已唱到第几个字符。网易云进程把「已唱字符数」经广播推进来，写入这里；
 * 自绘悬浮窗（RainbowOverlayView）读它，按字符位置映射到自己的字槽，做到完全跟随
 * 实时逐字进度（不按行时长均分）。读不到（-1 或无数据）时调用方自动退回时间窗均分。
 */
public final class LyricProgress {

    private static volatile long sequence = 0L;          // 防旧数据：收到的序号，只接受递增
    private static volatile int charIndex = -1;          // 已唱到第几个字符（0 起），-1=未知
    private static volatile String line = "";            // 当前行文本（校验是否同一行）
    private static volatile long receivedAtElapsedMs = -1L;

    private LyricProgress() {
    }

    /** 网易云进程推送逐字进度。 */
    public static void update(long seq, String line, int charIndex) {
        if (seq < sequence) {
            return; // 旧数据，丢弃
        }
        sequence = seq;
        if (line != null) {
            LyricProgress.line = line;
        }
        LyricProgress.charIndex = charIndex;
        LyricProgress.receivedAtElapsedMs = android.os.SystemClock.elapsedRealtime();
    }

    /** 已唱到第几个字符（0 起）；-1 表示未知（调用方退回均分）。 */
    public static int charIndex() {
        long received = receivedAtElapsedMs;
        if (received < 0L) {
            return -1;
        }
        // 超过 10 秒没刷新视为失效，退回均分
        if (android.os.SystemClock.elapsedRealtime() - received > 10_000L) {
            return -1;
        }
        return charIndex;
    }

    /** 当前行文本（用于校验是否与 view 当前行一致） */
    public static String line() {
        return line;
    }

    public static void clear() {
        sequence++;
        charIndex = -1;
        line = "";
        receivedAtElapsedMs = -1L;
    }
}
