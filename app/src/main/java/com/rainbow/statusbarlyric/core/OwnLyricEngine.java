package com.rainbow.statusbarlyric.core;

import android.content.Context;
import com.rainbow.statusbarlyric.view.RainbowOverlayHost;

/**
 * 新渲染链路的入口：SuperLyric 接收歌词 -> 模块自绘悬浮窗。
 */
public final class OwnLyricEngine {

    private OwnLyricEngine() {
    }

    public static void start(Context ctx, Config cfg) {
        RainbowOverlayHost.start(ctx, cfg);
        SuperLyricBridge.start(new SuperLyricBridge.Listener() {
            @Override
            public void onLyric(SuperLyricBridge.LyricPacket packet) {
                if (packet == null || isStatusMessage(packet.text)) {
                    return;
                }
                // 不在这里判断进程是否持有窗口；RainbowOverlayHost 内部用
                // 同包租约决定由哪个进程显示，避免主进程注入不了时悬浮窗消失。
                RainbowOverlayHost.onLyricEvent(packet);
            }

            @Override
            public void onStop() {
                if (RainbowOverlayHost.isActive()) {
                    RainbowOverlayHost.setLyric("");
                }
            }
        });
    }

    public static void stop() {
        SuperLyricBridge.stop();
        RainbowOverlayHost.stop();
    }

    private static boolean isStatusMessage(String text) {
        if (text == null) {
            return true;
        }
        String t = text.trim();
        if (t.isEmpty()) {
            return true;
        }
        String[] block = {
                "努力获取歌词", "暂不支持滚动", "纯音乐", "暂无歌词",
                "无歌词", "歌词加载失败", "......"
        };
        for (String s : block) {
            if (t.contains(s)) {
                return true;
            }
        }
        return false;
    }
}
