package com.rainbow.statusbarlyric.lyric;

import android.content.Context;
import android.graphics.Point;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.WindowManager;

import com.rainbow.statusbarlyric.core.XLog;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 用 Root 读触摸屏设备，全局拿到手指坐标，不占用任何窗口触摸。
 * 前台是什么 App 都能用；悬浮窗本身保持不可触摸。
 */
public final class TouchMonitor {

    public interface Callback {
        /** nx/ny 为归一化原始坐标（0..1，沿原生竖屏 X/Y），由渲染端换算旋转。 */
        void onScreenTouch(float nx, float ny, int action);
    }

    private static final Pattern CODE = Pattern.compile(
            "EV_ABS\\s+ABS_MT_POSITION_([XY])\\s+([0-9a-fA-F]+)");
    private static final Pattern TRACK = Pattern.compile(
            "EV_ABS\\s+ABS_MT_TRACKING_ID\\s+([0-9a-fA-F]+)");
    private static final Pattern KEY = Pattern.compile(
            "EV_KEY\\s+BTN_TOUCH\\s+(DOWN|UP)");
    private static final Pattern SYN = Pattern.compile("EV_SYN\\s+SYN_REPORT");
    private static volatile Thread thread;

    private TouchMonitor() {
    }

    public static synchronized void start(Context ctx, Callback cb) {
        if (thread != null && thread.isAlive()) {
            XLog.i("touch monitor already running");
            return;
        }
        thread = new Thread(() -> run(ctx, cb), "rainbow-touch");
        thread.setDaemon(true);
        thread.start();
        XLog.i("touch monitor started (rainbow-touch)");
    }

    /** 停止触摸监听（服务销毁时调用，避免 getevent 线程残留吃 CPU） */
    public static synchronized void stop() {
        Thread t = thread;
        if (t == null) {
            return;
        }
        thread = null;
        t.interrupt();
    }

    /** 找可用的 su（不同 root 方案路径不同；SystemUI 里也要能找到）。 */
    private static String suBin() {
        String[] cands = {"/system/bin/su", "/data/adb/ksu/bin/su",
                "/system/xbin/su", "/sbin/su", "/data/adb/magisk/su"};
        for (String c : cands) {
            try {
                if (new File(c).exists()) {
                    return c;
                }
            } catch (Throwable ignored) {
            }
        }
        return "su";
    }

    private static void run(Context ctx, Callback cb) {
        DeviceInfo device = findTouchDevice();
        if (device == null) {
            XLog.e("touch monitor: no touch device found");
            return;
        }
        try {
            Process p = Runtime.getRuntime().exec(new String[]{
                    suBin(), "-c", "getevent -lt " + device.path});
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(p.getInputStream()));
            Handler main = new Handler(Looper.getMainLooper());
            boolean down = false;
            boolean downReported = true;
            boolean upReported = true;
            // 物理（原生竖屏）坐标：rawX∈[0,maxX]，rawY∈[0,maxY]
            float physX = 0f;
            float physY = 0f;
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    Matcher key = KEY.matcher(line);
                    if (key.find()) {
                        boolean pressed = "DOWN".equals(key.group(1));
                        if (pressed) {
                            down = true;
                            downReported = false;
                        } else {
                            down = false;
                            upReported = false;
                        }
                        continue;
                    }
                    Matcher track = TRACK.matcher(line);
                    if (track.find()) {
                        long id = Long.parseLong(track.group(1), 16);
                        if (id != 0xffffffffL) {
                            down = true;
                            downReported = false;
                        } else {
                            down = false;
                            upReported = false;
                        }
                        continue;
                    }
                    Matcher code = CODE.matcher(line);
                    if (code.find()) {
                        float value = Integer.parseInt(code.group(2), 16);
                        if ("X".equals(code.group(1))) {
                            physX = value / device.maxX;
                        } else {
                            physY = value / device.maxY;
                        }
                    } else if (SYN.matcher(line).find()) {
                        // 只上报“归一化原始坐标”（0..1，沿原生竖屏的 X/Y），
                        // 由渲染进程按它自己的显示旋转换算成屏幕坐标，
                        // 避免 App 服务进程拿到过期 rotation 导致横屏错位。
                        if (down && !downReported) {
                            downReported = true;
                            report(main, cb, physX, physY, MotionEvent.ACTION_DOWN);
                        } else if (down && downReported) {
                            report(main, cb, physX, physY, MotionEvent.ACTION_MOVE);
                        } else if (!down && !upReported) {
                            upReported = true;
                            report(main, cb, physX, physY, MotionEvent.ACTION_UP);
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable t) {
            XLog.e("touch monitor died: " + t);
        }
    }

    /**
     * 把物理坐标系（像素/归一化，原生竖屏：X=物理宽上限，Y=物理高上限）
     * 变换成当前逻辑屏幕坐标。横屏时 X/Y 轴对调并翻转，竖屏恒等。
     * @param nx 归一化物理 X [0,1]
     * @param ny 归一化物理 Y [0,1]
     */
    private static float[] toLogical(float nx, float ny, Context ctx) {
        try {
            Display d = ((WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE))
                    .getDefaultDisplay();
            Point s = new Point();
            d.getRealSize(s);
            // 逻辑屏幕尺寸，已随转动变化（横屏 W=2800,H=1272；竖屏 W=1272,H=2800）
            // 原生物理尺寸：短边为原生宽(1272)，长边为原生高(2800)
            int naturalW = Math.min(s.x, s.y);
            int naturalH = Math.max(s.x, s.y);
            // 用转动确定方向
            int rot = d.getRotation();
            float px = nx * naturalW; // 物理 X（原生宽）
            float py = ny * naturalH; // 物理 Y（原生高）
            float lx, ly;
            switch (rot) {
                case Surface.ROTATION_90:
                    // 顺时针转 90°：逻辑X=物理Y，逻辑Y=物理宽 - 物理X
                    lx = py;
                    ly = naturalW - px;
                    break;
                case Surface.ROTATION_270:
                    // 逆时针转 90°：逻辑X=物理高 - 物理Y，逻辑Y=物理X
                    lx = naturalH - py;
                    ly = px;
                    break;
                case Surface.ROTATION_180:
                    lx = naturalW - px;
                    ly = naturalH - py;
                    break;
                default: // ROTATION_0：恒等
                    lx = px;
                    ly = py;
                    break;
            }
            return new float[]{lx, ly};
        } catch (Throwable t) {
            return new float[]{nx * 1080f, ny * 2400f};
        }
    }

    private static void report(Handler main, Callback cb,
                               float x, float y, int action) {
        main.post(() -> {
            try {
                cb.onScreenTouch(x, y, action);
            } catch (Throwable ignored) {
            }
        });
    }

    private static DeviceInfo findTouchDevice() {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{suBin(), "-c", "getevent -lp"});
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(p.getInputStream()));
            DeviceInfo current = null;
            DeviceInfo best = null;
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    if (line.startsWith("add device")) {
                        String path = line.replaceAll(".*(/dev/input/event[0-9]+).*", "$1");
                        if (!path.startsWith("/dev/input/")) {
                            path = null;
                        }
                        current = path == null ? null : new DeviceInfo(path);
                        continue;
                    }
                    if (current == null) {
                        continue;
                    }
                    if (line.contains("ABS_MT_POSITION_X")) {
                        current.maxX = parseMax(line);
                    } else if (line.contains("ABS_MT_POSITION_Y")) {
                        current.maxY = parseMax(line);
                    } else if (line.contains("name:")
                            && (line.contains("touchpanel") || line.contains("touch"))) {
                        current.touchName = true;
                    }
                    if (current.maxX > 1f && current.maxY > 1f) {
                        if (best == null || (current.touchName && !best.touchName)) {
                            best = new DeviceInfo(current.path);
                            best.maxX = current.maxX;
                            best.maxY = current.maxY;
                            best.touchName = current.touchName;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            reader.close();
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    private static float parseMax(String line) {
        try {
            String[] parts = line.split(",");
            for (String part : parts) {
                String p = part.trim();
                if (p.startsWith("max ")) {
                    return Math.max(1f, Float.parseFloat(p.substring(4).trim()));
                }
            }
        } catch (Throwable ignored) {
        }
        return 1f;
    }

    private static final class DeviceInfo {
        final String path;
        float maxX = 1f;
        float maxY = 1f;
        boolean touchName;

        DeviceInfo(String path) {
            this.path = path;
        }
    }
}
