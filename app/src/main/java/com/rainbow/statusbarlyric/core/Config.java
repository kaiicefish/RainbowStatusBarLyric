package com.rainbow.statusbarlyric.core;

import android.content.SharedPreferences;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 跨进程配置。
 * <p>
 * 取值优先级：/data/local/tmp 上的公共副本 -> XSharedPreferences -> 内置默认值。
 * 所有值统一以 String 形式存储，避免类型解析差异。
 * <p>
 * 注意：本类<b>不允许引用任何 Xposed API</b>。Xposed 依赖是 compileOnly，
 * 不会打进 APK，而模块自己的设置界面会加载 Config —— 一旦引用就会
 * NoClassDefFoundError 直接闪退。需要 XSharedPreferences 请走 {@link ConfigHost}。
 */
public class Config {

    public static final String PKG = "com.maple.starcurtain";
    public static final String PREF_NAME = "rainbow_config";
    /** 便于被网易云进程读取的公共副本 */
    public static final String TMP_PATH = "/data/local/tmp/rainbow_lyric_prefs.xml";

    public static final String KEY_ENABLED = "enabled";
    /** 新架构：自绘歌词悬浮窗（true 时不再接管网易云原歌词 View） */
    public static final String KEY_OWN_OVERLAY = "own_overlay";
    /** 隐藏网易云原版歌词（供对比用；true 时网易云原歌词不可见，只留自绘悬浮窗） */
    public static final String KEY_HIDE_ORIGINAL = "hide_original";
    /** 自绘歌词的水平位置，0~100，默认居中 */
    public static final String KEY_OVERLAY_X = "overlay_x";
    /** 自绘歌词的垂直位置，0~100 */
    public static final String KEY_OVERLAY_Y = "overlay_y";
    /** 歌词字号（sp） */
    public static final String KEY_FONT_SIZE = "font_size";
    /** 歌词字号是否跟随系统字体缩放 */
    public static final String KEY_FOLLOW_SYSTEM_FONT = "follow_system_font";
    /** 粒子触摸互动：碰到粒子会把它们挤开 */
    public static final String KEY_TOUCH_REACT = "touch_react";
    /** 自定义 PNG 贴图粒子 */
    public static final String KEY_PARTICLE_SPRITE = "particle_sprite";
    public static final String KEY_PARTICLE_SPRITE_ENABLED = "particle_sprite_enabled";
    public static final String KEY_SPRITE_COLOR_CUSTOM = "sprite_color_custom";
    public static final String KEY_SPRITE_COLOR = "sprite_color";
    public static final String KEY_PARTICLE_SPRITE_SIZE = "particle_sprite_size";
    /** 粒子形状：0=圆 1=五角星 2=三角形（自定义 PNG 贴图仍优先）
     *  同时作用于持续冒出/唱完炸开两类粒子。 */
    public static final String KEY_PARTICLE_SHAPE = "particle_shape";
    public static final int PARTICLE_SHAPE_CIRCLE = 0;
    public static final int PARTICLE_SHAPE_STAR = 1;
    public static final int PARTICLE_SHAPE_TRIANGLE = 2;
    public static final int PARTICLE_SHAPE_SAKURA = 3;
    public static final int PARTICLE_SHAPE_THIN = 4;
    public static final int PARTICLE_SHAPE_CROSS = 5;
    public static final int PARTICLE_SHAPE_SNOWFLAKE = 6;
    public static final int PARTICLE_SHAPE_RANDOM = 7;
    /** 粒子随机小幅一直旋转（每个粒子按 seed 随机相位小幅摆动） */
    public static final String KEY_PARTICLE_SPIN = "particle_spin";
    /** 粒子 3D 旋转（可选）：粒子像绕纵轴/横轴翻转的立体效果 */
    public static final String KEY_PARTICLE_3D = "particle_3d";
    /** 粒子拖尾（可选）：拖尾长度(px)、存在时间(ms)、透明度(%) */
    public static final String KEY_PARTICLE_TRAIL = "particle_trail";
    public static final String KEY_TRAIL_LENGTH = "trail_length";
    public static final String KEY_TRAIL_DURATION = "trail_duration";
    public static final String KEY_TRAIL_OPACITY = "trail_opacity";
    /** 副歌词（可选）：主歌词上下显示上一句/下一句 */
    public static final String KEY_SUB_LYRIC = "sub_lyric";
    /** 副歌词与主歌词的间距（dp） */
    public static final String KEY_SUB_LYRIC_GAP = "sub_lyric_gap";
    /** 高刷新率偏好（可选）：开关 + 挡位 60/90/120 */
    public static final String KEY_FRAME_RATE_ENABLED = "frame_rate_enabled";
    public static final String KEY_FRAME_RATE = "frame_rate";
    /** 歌词随手机摆动（陀螺仪视差，可选） */
    public static final String KEY_TILT_LYRIC = "tilt_lyric";
    /** 摆动幅度（百分比，0..300，默认 100） */
    public static final String KEY_TILT_AMOUNT = "tilt_amount";
    /** 归位速度：回中衰减时间常数（ms，默认 450，越小回得越快） */
    public static final String KEY_TILT_RETURN = "tilt_return";
    /** 反转摆动方向（X=左右，Y=上下） */
    public static final String KEY_TILT_INVERT_X = "tilt_invert_x";
    public static final String KEY_TILT_INVERT_Y = "tilt_invert_y";
    /** 专辑主色主题：配色跟随歌曲封面主色 */
    public static final String KEY_ALBUM_THEME = "album_theme";
    /** 专辑取色模式：0=常用（最高频），1=凝光（最鲜亮） */
    public static final String KEY_ALBUM_MODE = "album_mode";
    /** 滚动歌词上下边缘渐隐 */
    public static final String KEY_EDGE_FADE = "edge_fade";
    /** 换句时旧句溶解成细粒子 */
    public static final String KEY_LINE_DISSOLVE = "line_dissolve";
    /** 粒子物理计算使用的核心数（1..总核心数） */
    public static final String KEY_PARTICLE_CORES = "particle_cores";
    /** 整屏吹风：开关 / 风速 / 风向（度） */
    public static final String KEY_WIND = "wind";
    public static final String KEY_WIND_SPEED = "wind_speed";
    public static final String KEY_WIND_ANGLE = "wind_angle";
    /** 开机自启常驻歌词服务（关掉省空闲内存，需手动拉起/收到歌词时才启动） */
    public static final String KEY_BOOT_AUTOSTART = "boot_autostart";

    /** 粒子与歌词分离：开关 + 自定义粒子位置（X% / Y%） */
    public static final String KEY_PARTICLE_SEPARATE = "particle_separate";
    public static final String KEY_PARTICLE_PX = "particle_px";
    public static final String KEY_PARTICLE_PY = "particle_py";
    /** 桌面歌词（自绘 / TextView 都覆盖） */
    public static final String KEY_DESKTOP = "desktop";
    /** 状态栏歌词 */
    public static final String KEY_STATUS = "status";
    public static final String KEY_FLOW_SPEED = "flow_speed";
    public static final String KEY_BREATH_RANGE = "breath_range";
    public static final String KEY_BREATH_PERIOD = "breath_period";
    /** 0=关 1=热浪 2=水波 3=抖动 */
    public static final String KEY_WARP_EFFECT = "warp_effect";
    public static final String KEY_WARP_AMP = "warp_amp";
    public static final String KEY_WARP_FREQ = "warp_freq";
    public static final String KEY_WARP_SPEED = "warp_speed";
    public static final String KEY_DISSOLVE = "dissolve";
    /** 采样间隔，越小粒子越密 */
    public static final String KEY_DISSOLVE_STEP = "dissolve_step";
    /** 消散时长，实际 /10 秒 */
    public static final String KEY_DISSOLVE_LIFE = "dissolve_life";
    public static final String KEY_DISSOLVE_RISE = "dissolve_rise";
    public static final String KEY_DISSOLVE_SPREAD = "dissolve_spread";
    /** 粒子从原位上升多高后消散，px */
    public static final String KEY_DISSOLVE_HEIGHT = "dissolve_height";
    /** 粒子边长，实际 /10 px */
    public static final String KEY_DISSOLVE_SIZE = "dissolve_size";
    /** 可选效果：每句/逐字唱完时炸成粒子，而不是持续向外冒 */
    public static final String KEY_BURST = "burst";
    /** 已废弃：向四周持续冒粒子模式不再提供 */
    public static final String KEY_RADIAL = "radial";
    public static final String KEY_RADIAL_LIFE = "radial_life";
    public static final String KEY_RADIAL_SPEED = "radial_speed";
    public static final String KEY_RADIAL_SPREAD = "radial_spread";
    public static final String KEY_RADIAL_SIZE = "radial_size";
    /** 逐字炸粒间隔，ms/字 */
    public static final String KEY_BURST_INTERVAL = "burst_interval";
    /** 炸粒整体提前量，ms */
    public static final String KEY_BURST_ADVANCE = "burst_advance";
    /** 烟花初速度 px/s */
    public static final String KEY_BURST_SPEED = "burst_speed";
    /** 火花寿命，实际 /10 秒 */
    public static final String KEY_BURST_LIFE = "burst_life";
    /** 火花直径，实际 /10 px */
    public static final String KEY_BURST_SIZE = "burst_size";
    /** 火花下落重力 px/s² */
    public static final String KEY_BURST_GRAVITY = "burst_gravity";
    /** 空气阻力 0~100，越大火花越快停下 */
    public static final String KEY_BURST_DRAG = "burst_drag";
    /** 爆炸粒子密度 1~10，越大每个字炸出的粒子越多 */
    public static final String KEY_BURST_DENSITY = "burst_density";
    /** 粒子密度（十分位，例如 105 = 10.5） */
    public static final String KEY_BURST_DENSITY_TENTHS = "burst_density_tenths";
    /** 炸开算法：0=球形烟花 1=字形外扩 2=心形 3=环形 4=螺旋 */
    public static final String KEY_BURST_ALGORITHM = "burst_algorithm";
    public static final int BURST_ALGO_SPHERE = 0;
    public static final int BURST_ALGO_GLYPH = 1;
    public static final int BURST_ALGO_HEART = 2;
    public static final int BURST_ALGO_RING = 3;
    public static final int BURST_ALGO_SPIRAL = 4;
    /** 双层烟花：先小爆，再二次爆开 */
    public static final int BURST_ALGO_DOUBLE = 5;
    /** 音符：粒子画成音符飞散 */
    public static final int BURST_ALGO_NOTES = 6;
    /** 星座：粒子飞到随机点停住并连线 */
    public static final int BURST_ALGO_CONSTELLATION = 7;
    /** 萤火虫：慢速游走、明暗呼吸 */
    public static final int BURST_ALGO_FIREFLY = 8;
    /** 樱花飘落：花瓣左右摇摆慢落 */
    public static final int BURST_ALGO_SAKURA = 9;
    /** 黑洞吸入：先向字心聚拢再炸开 */
    public static final int BURST_ALGO_BLACKHOLE = 10;
    /** 引力弹弓：绕字半圈加速甩出 */
    public static final int BURST_ALGO_SLINGSHOT = 11;
    /** 流星雨：从字上方向下砸，带长尾 */
    public static final int BURST_ALGO_METEOR = 12;
    /** 波纹：沿轮廓一圈圈向外推 */
    public static final int BURST_ALGO_RIPPLE = 13;
    /** 像素风：方块粒子按网格散开 */
    public static final int BURST_ALGO_PIXEL = 14;
    /** 墨滴：大而柔的墨点扩散 */
    public static final int BURST_ALGO_INK = 15;
    /** 闪电：折线快速射出 */
    public static final int BURST_ALGO_LIGHTNING = 16;
    /** 心跳脉冲：一阵一阵涌出 */
    public static final int BURST_ALGO_PULSE = 17;
    public static final int BURST_ALGO_KALEIDO = 18;
    public static final int BURST_ALGO_GALAXY = 19;
    public static final int BURST_ALGO_TORNADO = 20;
    public static final int BURST_ALGO_FLAME = 21;
    public static final int BURST_ALGO_MAGNETIC = 22;
    public static final int BURST_ALGO_SPHERE3D = 23;
    public static final int BURST_ALGO_SWARM = 24;
    public static final int BURST_ALGO_MATRIX = 25;
    public static final int BURST_ALGO_CONFETTI = 26;
    public static final int BURST_ALGO_SHOCKWAVE = 27;
    public static final int BURST_ALGO_LIGHTPAINT = 28;
    public static final int BURST_ALGO_QUANTUM = 29;
    public static final int BURST_ALGO_NEON = 30;
    public static final int BURST_ALGO_DROPLET = 31;
    public static final int BURST_ALGO_REWIND = 32;
    public static final int BURST_ALGO_COUNT = 33;
    /** 星座自定义：扩散范围(%)、连线距离(dp)、每点连线数、连线透明度(%) */
    public static final String KEY_CONST_SPREAD = "const_spread";
    public static final String KEY_CONST_LINK_DIST = "const_link_dist";
    public static final String KEY_CONST_LINKS = "const_links";
    public static final String KEY_CONST_OPACITY = "const_opacity";
    /** 连线渐隐时间（ms） */
    public static final String KEY_CONST_FADE = "const_fade";
    /** 星座星点数量 */
    public static final String KEY_CONST_NODES = "const_nodes";
    /** 翻译字幕：字号百分比、相对主歌词的水平/垂直偏移（dp） */
    public static final String KEY_TRANS_SIZE = "trans_size_pct";
    public static final String KEY_TRANS_OFS_X = "trans_ofs_x";
    public static final String KEY_TRANS_OFS_Y = "trans_ofs_y";
    /** 副歌词（上一句/下一句）也显示翻译 */
    public static final String KEY_SUB_TRANS = "sub_trans";
    /** 开启副歌词翻译后，副歌词与主歌词额外拉开的间距（dp） */
    public static final String KEY_SUB_TRANS_GAP = "sub_trans_gap";
    /** 单个星座最多连多少个点 */
    public static final String KEY_CONST_MAX_POINTS = "const_max_points";
    /** 同屏最多同时存在几个星座 */
    public static final String KEY_CONST_MAX_SETS = "const_max_sets";

    public int constSpreadPct() {
        return clamp(getInt(KEY_CONST_SPREAD, 100), 40, 300);
    }

    public int constLinkDistDp() {
        return clamp(getInt(KEY_CONST_LINK_DIST, 220), 80, 700);
    }

    public int constLinks() {
        return clamp(getInt(KEY_CONST_LINKS, 2), 1, 3);
    }

    public int constOpacityPct() {
        return clamp(getInt(KEY_CONST_OPACITY, 70), 0, 100);
    }

    public int constFadeMs() {
        return clamp(getInt(KEY_CONST_FADE, 600), 0, 4000);
    }

    public int constNodes() {
        return clamp(getInt(KEY_CONST_NODES, 12), 3, 32);
    }

    public int transSizePct() {
        return clamp(getInt(KEY_TRANS_SIZE, 62), 30, 150);
    }

    public int transOffsetXDp() {
        return clamp(getInt(KEY_TRANS_OFS_X, 0), -300, 300);
    }

    public int transOffsetYDp() {
        return clamp(getInt(KEY_TRANS_OFS_Y, 0), -200, 300);
    }

    public boolean subTranslationEnabled() {
        return raw(KEY_SUB_TRANS, "false").equals("true");
    }

    public int subTransExtraGapDp() {
        // 允许负数：负值会压缩主歌词与副歌词的间距
        return clamp(getInt(KEY_SUB_TRANS_GAP, 6), -40, 60);
    }

    public int constMaxPoints() {
        return clamp(getInt(KEY_CONST_MAX_POINTS, 12), 3, 32);
    }

    public int constMaxSets() {
        return clamp(getInt(KEY_CONST_MAX_SETS, 3), 1, 8);
    }

    /** 本次炸开是否包含星座效果（组合模式也算）。 */
    public boolean constellationActive() {
        int[] list = comboAlgorithms();
        for (int i = 0; i < list.length; i++) {
            if (list[i] == BURST_ALGO_CONSTELLATION) {
                return true;
            }
        }
        return false;
    }

    /** 多效果组合 */
    public static final String KEY_COMBO_ENABLED = "combo_enabled";
    public static final String KEY_COMBO_MODE = "combo_mode";
    public static final String KEY_COMBO_LIST = "combo_list";

    public boolean comboEnabled() {
        return raw(KEY_COMBO_ENABLED, "false").equals("true");
    }

    /** 0 = 平分粒子，1 = 每种效果各自足量 */
    public int comboMode() {
        return clamp(getInt(KEY_COMBO_MODE, 0), 0, 1);
    }

    /** 选中的算法列表；未启用组合时退回单一算法。 */
    public int[] comboAlgorithms() {
        String csv = raw(KEY_COMBO_LIST, "");
        if (csv == null || csv.isEmpty()) {
            return new int[]{burstAlgorithm()};
        }
        String[] parts = csv.split(",");
        int[] tmp = new int[parts.length];
        int n = 0;
        for (int i = 0; i < parts.length; i++) {
            try {
                int v = Integer.parseInt(parts[i].trim());
                if (v >= BURST_ALGO_SPHERE && v < BURST_ALGO_COUNT) {
                    tmp[n++] = v;
                }
            } catch (Throwable ignored) {
            }
        }
        if (n == 0) {
            return new int[]{burstAlgorithm()};
        }
        int[] out = new int[n];
        System.arraycopy(tmp, 0, out, 0, n);
        return out;
    }
    /** 逐字跟唱模式：0=关闭(原一次性炸) 1=开启(唱到哪个字炸哪个字) */
    public static final String KEY_BURST_SYNC = "burst_sync";
    public static final int BURST_SYNC_OFF = 0;
    public static final int BURST_SYNC_ON = 1;
    /** 同屏粒子上限 */
    public static final String KEY_MAX_PARTICLES = "max_particles";
    /**
     * 配置写入时间戳。两份副本写同一份值，读取时比大小决定用哪份 ——
     * 防止写不进去的那份变成陈旧数据、永久盖住新配置。
     */
    public static final String KEY_STAMP = "stamp";
    /** 优先在 SystemUI 进程绘制（免“显示在应用上层”提示）；未注入时自动回退到本应用悬浮窗 */
    public static final String KEY_RENDER_SYSTEMUI = "render_systemui";
    /** 渐变色值，#RRGGBB 逗号分隔，至少 2 个 */
    public static final String KEY_COLORS = "colors";
    /** 剥掉网易云自带的逐字染色 span，否则它会盖掉我们的渐变 */
    public static final String KEY_STRIP_SPANS = "strip_spans";

    /** 默认色值：一整套彩虹，首尾同色保证流光循环无跳变 */
    public static final String DEFAULT_COLORS =
            "#FF4D6D,#FF8A3D,#FFD84D,#5BE59A,#4CC9F0,#9D7BFF,#FF4D6D";
    /** 粒子上限的安全硬上限，避免误填大数导致 OOM */
    public static final int MAX_PARTICLES_CAP = 12000;

    /**
     * 配置来源列表，按顺序取第一个有值的。
     * <p>
     * 之所以要多个：LSPosed 下模块界面在独立进程，配置得用 XSharedPreferences
     * 跨进程读；LSPatch 下模块被 patch 进宿主 APK，界面和 hook 在同一个进程，
     * 直接读宿主的普通 SP 就行。两种都要支持，所以做成多源。
     */
    private final SharedPreferences[] sources;
    private final Reloader reloader;
    /**
     * 内存配置（最高优先）。来自设置界面通过广播 Intent extras 直接推过来的值，
     * 不依赖 XSharedPreferences / 公共文件，改完开关即时生效。
     */
    private final Map<String, String> memory;
    private Map<String, String> tmp;
    /** tmp 是否比 SP 新（决定用哪份） */
    private boolean tmpWins;
    /** 时间戳最新的 SP 来源；多份 SP 并存时不能按数组顺序硬选旧的 */
    private int bestSpIndex = -1;
    /** 上一次取值命中的来源，用于诊断 */
    private int hitIndex = -3;

    /** 负责重新加载底层存储，屏蔽 XSharedPreferences 这一层实现细节 */
    public interface Reloader {
        void reload();
    }

    /** 模块界面进程使用：只读私有 SP，没有 reload 能力 */
    public Config(SharedPreferences sp) {
        this(sp == null ? null : new SharedPreferences[]{sp}, null, null);
    }

    /** Hook 进程使用：由 {@link ConfigHost} 传入可 reload 的实现 */
    public Config(SharedPreferences sp, Reloader reloader) {
        this(sp == null ? null : new SharedPreferences[]{sp}, reloader, null);
    }

    /** 多来源构造，由 {@link ConfigHost} 使用 */
    public Config(SharedPreferences[] sources, Reloader reloader) {
        this(sources, reloader, null);
    }

    /**
     * 直接用一份内存里的键值对构造（来自配置变更广播携带的 extras）。
     * 优先级最高、完全不碰跨进程文件，是开关「点保存就生效」的主通道。
     */
    public Config(Map<String, String> memory) {
        this(null, null, memory);
    }

    private Config(SharedPreferences[] sources, Reloader reloader, Map<String, String> memory) {
        this.sources = sources;
        this.reloader = reloader;
        this.memory = memory;
        resolveSource();
    }

    public void refresh() {
        if (reloader != null) {
            reloader.reload();
        }
        resolveSource();
    }

    /**
     * 决定这一轮用哪份配置。
     * <p>
     * <b>关键是比时间戳，而不是无脑优先 tmp。</b>
     * tmp（{@code /data/local/tmp}）在很多 ROM 上应用进程根本写不进去，
     * 写失败时它会一直停留在旧内容 —— 如果无脑优先 tmp，
     * 这份陈旧数据就会永久盖住新存的配置，表现正是
     * 「改了设置、甚至强制停止重开都不生效」。
     * 两份都带同一份时间戳，谁新用谁；只有一份可读就用那份。
     */
    private void resolveSource() {
        tmp = TmpPrefs.read();
        long tmpStamp = tmp == null ? -1L : stampOf(tmp.get(KEY_STAMP));

        long spStamp = -1L;
        int bestSp = -1;
        if (sources != null) {
            for (int i = 0; i < sources.length; i++) {
                SharedPreferences sp = sources[i];
                if (sp == null) {
                    continue;
                }
                String rawStamp = null;
                try {
                    rawStamp = sp.getString(KEY_STAMP, null);
                } catch (Throwable ignored) {
                    rawStamp = null;
                }
                long parsed = stampOf(rawStamp);
                if (parsed > spStamp) {
                    spStamp = parsed;
                    bestSp = i;
                }
            }
        }
        bestSpIndex = bestSp;
        // 时间戳相等时优先 tmp：它不依赖 world-readable 权限，更可靠
        tmpWins = tmpStamp >= 0 && tmpStamp >= spStamp;
    }

    private static long stampOf(String value) {
        if (value == null) {
            return -1L;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (Throwable t) {
            return -1L;
        }
    }

    private String raw(String key, String def) {
        String v = null;
        // 广播推来的内存配置最高优先：它就是用户刚点「保存」的那份值
        if (memory != null) {
            v = memory.get(key);
            if (v != null) {
                hitIndex = -4;
                return v;
            }
        }
        if (tmpWins && tmp != null) {
            v = tmp.get(key);
            if (v != null) {
                hitIndex = -2;
                return v;
            }
        }
        if (sources != null) {
            if (bestSpIndex >= 0 && bestSpIndex < sources.length) {
                SharedPreferences sp = sources[bestSpIndex];
                if (sp == null) {
                    sp = null;
                } else {
                    try {
                        v = sp.getString(key, null);
                    } catch (Throwable ignored) {
                        v = null;
                    }
                    if (v != null) {
                        hitIndex = bestSpIndex;
                        return v;
                    }
                }
            }
            for (int i = 0; i < sources.length; i++) {
                if (i == bestSpIndex) {
                    continue;
                }
                SharedPreferences sp = sources[i];
                if (sp == null) {
                    continue;
                }
                try {
                    v = sp.getString(key, null);
                } catch (Throwable ignored) {
                    v = null;
                }
                if (v != null) {
                    hitIndex = i;
                    return v;
                }
            }
        }
        // 首选来源没有这个值，再回头看另一份，最后才是默认值
        if (!tmpWins && tmp != null) {
            v = tmp.get(key);
            if (v != null) {
                hitIndex = -2;
                return v;
            }
        }
        hitIndex = -3;
        return def;
    }

    /**
     * 上一次取值命中的来源，排查「改了配置没生效」时很有用。
     * 索引对应 {@link ConfigHost} 里传入的顺序。
     */
    public String debugSource() {
        if (hitIndex == -4) {
            return "intent";
        }
        if (hitIndex == -2) {
            return "tmp";
        }
        if (hitIndex >= 0) {
            return "sp[" + hitIndex + "]";
        }
        return "default";
    }

    /** 当前实际采用哪份配置，以及各自的时间戳 */
    public String debugStamp() {
        long tmpStamp = tmp == null ? -1L : stampOf(tmp.get(KEY_STAMP));
        long spStamp = -1L;
        if (sources != null) {
            for (SharedPreferences sp : sources) {
                if (sp == null) {
                    continue;
                }
                try {
                    long v = stampOf(sp.getString(KEY_STAMP, null));
                    if (v > spStamp) {
                        spStamp = v;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return "use=" + (tmpWins ? "tmp" : "sp") + " tmp=" + tmpStamp + " sp=" + spStamp;
    }

    public boolean enabled() {
        return raw(KEY_ENABLED, "true").equals("true");
    }

    /** 桌面歌词开关已移除，保留兼容。 */
    public boolean desktopEnabled() {
        return true;
    }

    /** 状态栏歌词开关已移除，保留兼容。 */
    public boolean statusEnabled() {
        return true;
    }

    /** 只接管 SystemUI，桌面/状态栏歌词开关已移除，始终视为开启。 */
    public boolean anyTargetEnabled() {
        return true;
    }

    /** 始终替换原歌词。 */
    public boolean ownOverlayEnabled() {
        return true;
    }

    /** 隐藏网易云原版歌词（供与自绘悬浮窗对比）。 */
    public boolean hideOriginal() {
        // 默认就是隐藏网易云原版歌词；已去掉界面开关，始终隐藏（不依赖旧配置值）
        return true;
    }

    public int overlayX() {
        return clamp(getInt(KEY_OVERLAY_X, 50), 0, 100);
    }

    public int overlayY() {
        return clamp(getInt(KEY_OVERLAY_Y, 62), 0, 100);
    }

    public int fontSizeSp() {
        return Math.max(12, getInt(KEY_FONT_SIZE, 22));
    }

    public boolean followSystemFont() {
        return raw(KEY_FOLLOW_SYSTEM_FONT, "true").equals("true");
    }

    public boolean touchReactEnabled() {
        return raw(KEY_TOUCH_REACT, "false").equals("true");
    }

    public boolean particleSpriteEnabled() {
        return raw(KEY_PARTICLE_SPRITE_ENABLED, "false").equals("true");
    }

    public String particleSpritePath() {
        return raw(KEY_PARTICLE_SPRITE, "");
    }

    public boolean spriteColorCustom() {
        return raw(KEY_SPRITE_COLOR_CUSTOM, "false").equals("true");
    }

    public int spriteColor() {
        try {
            String c = raw(KEY_SPRITE_COLOR, "#FFFFFF").trim();
            if (c.length() == 7) {
                return 0xFF000000 | Integer.parseInt(c.substring(1), 16);
            }
            if (c.length() == 9) {
                return (int) Long.parseLong(c.substring(1), 16);
            }
        } catch (Throwable ignored) {
        }
        return 0xFFFFFFFF;
    }

    /** PNG 粒子显示边长，px（与文字像素密度无关，直接按屏幕 px） */
    public int particleSpriteSize() {
        return Math.max(4, getInt(KEY_PARTICLE_SPRITE_SIZE, 32));
    }

    /**
     * 粒子形状：0=圆 1=五角星 2=三角形 3=樱花 4=细长条 5=随机（各粒子随机挑一个）。
     * 自定义 PNG 贴图（{@link #particleSpriteEnabled()}）开启时仍优先贴图，此值不生效。
     */
    public int particleShape() {
        return clamp(getInt(KEY_PARTICLE_SHAPE, PARTICLE_SHAPE_CIRCLE),
                PARTICLE_SHAPE_CIRCLE, PARTICLE_SHAPE_RANDOM);
    }

    /** 是否让粒子按各自 seed 随机相位小幅持续旋转 */
    public boolean particleSpin() {
        return raw(KEY_PARTICLE_SPIN, "false").equals("true");
    }

    /** 是否开启粒子 3D 旋转（可选） */
    public boolean particle3dEnabled() {
        return raw(KEY_PARTICLE_3D, "false").equals("true");
    }

    /** 是否开启粒子拖尾 */
    public boolean particleTrail() {
        return raw(KEY_PARTICLE_TRAIL, "false").equals("true");
    }

    /** 拖尾长度（像素） */
    public float trailLengthPx() {
        return clamp(getInt(KEY_TRAIL_LENGTH, 40), 0, 200);
    }

    /** 拖尾存在时间（毫秒） */
    public int trailDurationMs() {
        return clamp(getInt(KEY_TRAIL_DURATION, 160), 0, 800);
    }

    /** 拖尾透明度（0..100） */
    public int trailOpacityPct() {
        return clamp(getInt(KEY_TRAIL_OPACITY, 60), 0, 100);
    }

    /** 副歌词开关（默认关）：主歌词上下显示上一句/下一句 */
    public boolean subLyricEnabled() {
        return raw(KEY_SUB_LYRIC, "false").equals("true");
    }

    /** 副歌词与主歌词的间距（dp，0..40，默认 5） */
    public int subLyricGapDp() {
        return clamp(getInt(KEY_SUB_LYRIC_GAP, 5), 0, 40);
    }

    /** 是否向系统申请高刷新率（默认开） */
    public boolean frameRateEnabled() {
        return raw(KEY_FRAME_RATE_ENABLED, "true").equals("true");
    }

    /** 高刷新率挡位：0=不限制（跟随系统），60 / 90 / 120（默认 120） */
    public int frameRate() {
        int v = getInt(KEY_FRAME_RATE, 120);
        return (v == 0 || v == 60 || v == 90 || v == 120) ? v : 120;
    }

    /** 歌词随手机摆动（陀螺仪视差，默认关） */
    public boolean tiltLyricEnabled() {
        return raw(KEY_TILT_LYRIC, "false").equals("true");
    }

    /** 摆动幅度百分比 0..300（默认 100） */
    public int tiltAmountPct() {
        return clamp(getInt(KEY_TILT_AMOUNT, 100), 0, 300);
    }

    /** 归位速度：回中衰减时间常数（ms，80..2000，默认 450；越小回得越快） */
    public int tiltReturnMs() {
        return clamp(getInt(KEY_TILT_RETURN, 450), 80, 2000);
    }

    /** 反转左右摆动方向（默认关） */
    public boolean tiltInvertX() {
        return raw(KEY_TILT_INVERT_X, "false").equals("true");
    }

    /** 反转上下摆动方向（默认关） */
    public boolean tiltInvertY() {
        return raw(KEY_TILT_INVERT_Y, "false").equals("true");
    }

    /** 专辑主色主题（默认关） */
    public boolean albumThemeEnabled() {
        return raw(KEY_ALBUM_THEME, "false").equals("true");
    }

    /** 专辑取色模式：0=常用（最高频色），1=凝光（最鲜亮色） */
    public int albumMode() {
        return getInt(KEY_ALBUM_MODE, 0) == 1 ? 1 : 0;
    }

    /** 滚动歌词上下边缘渐隐（默认开） */
    public boolean edgeFadeEnabled() {
        return !"false".equals(raw(KEY_EDGE_FADE, "true"));
    }

    /** 换句溶解（默认开） */
    /** 换句溶解已移除。 */
    public boolean lineDissolveEnabled() {
        return false;
    }

    /** 是否优先在 SystemUI 进程绘制（免“显示在应用上层”提示）。默认开启，未注入时自动回退。 */
    public boolean renderInSystemUi() {
        return raw(KEY_RENDER_SYSTEMUI, "true").equals("true");
    }

    /** 粒子效果是否与歌词分离（独立定位） */
    public boolean particleSeparate() {
        return raw(KEY_PARTICLE_SEPARATE, "false").equals("true");
    }

    /** 自定义粒子位置 X%（0..100） */
    public int particleXPercent() {
        return clamp(getInt(KEY_PARTICLE_PX, 50), 0, 100);
    }

    /** 自定义粒子位置 Y%（0..100） */
    public int particleYPercent() {
        return clamp(getInt(KEY_PARTICLE_PY, 50), 0, 100);
    }

    /** 粒子物理计算使用的核心数：1..总核心数；默认 2。 */
    public int particleCores() {
        int total = Math.max(1, Runtime.getRuntime().availableProcessors());
        return clamp(getInt(KEY_PARTICLE_CORES, 2), 1, total);
    }

    /** 整屏吹风是否开启 */
    public boolean windEnabled() {
        return raw(KEY_WIND, "false").equals("true");
    }

    /** 风速（0..100，越大吹得越快） */
    public int windSpeed() {
        return clamp(getInt(KEY_WIND_SPEED, 30), 0, 100);
    }

    /** 风向角度（0..360 度；0=向右，顺时针） */
    public int windAngle() {
        return clamp(getInt(KEY_WIND_ANGLE, 0), 0, 360);
    }

    /** 是否开机自启常驻服务；false 时不常驻，省空闲内存（默认关） */
    /** 开机自启已移除。 */
    public boolean bootAutostart() {
        return false;
    }

    /** 是否使用“唱完才炸开”的可选粒子模式 */
    public boolean burstEnabled() {
        return raw(KEY_BURST, "false").equals("true");
    }

    /** 旧“向四周”模式已下线，永远不启用。 */
    public boolean radialEnabled() {
        return false;
    }

    public float radialLifeS() {
        return 1.4f;
    }

    public float radialSpeed() {
        return 140f;
    }

    public float radialSpread() {
        return 60f;
    }

    public float radialSize() {
        return 4f;
    }

    public int burstIntervalMs() {
        // 最小 100ms：避免 interval 为 0 时所有字 delay=0 同时炸（失去"逐字慢炸"节奏感）
        return Math.max(100, getInt(KEY_BURST_INTERVAL, 330));
    }

    public int burstAdvanceMs() {
        return Math.max(0, getInt(KEY_BURST_ADVANCE, 100));
    }

    /** 烟花初速度 px/s */
    public int burstSpeed() {
        return Math.max(0, getInt(KEY_BURST_SPEED, 260));
    }

    /** 烟花火花寿命，秒；配置存 /10 */
    public float burstLifeS() {
        return Math.max(3, getInt(KEY_BURST_LIFE, 18)) / 10f;
    }

    /** 烟花火花直径，px；配置存 /10 */
    public float burstSize() {
        return Math.max(1, getInt(KEY_BURST_SIZE, 30)) / 10f;
    }

    /** 火花下落重力 px/s² */
    public int burstGravity() {
        return Math.max(0, getInt(KEY_BURST_GRAVITY, 150));
    }

    /** 空气阻力 0~100，越大火花越快停下 */
    public int burstDrag() {
        return Math.max(0, getInt(KEY_BURST_DRAG, 35));
    }

    /** 爆炸粒子密度（支持小数，存十分位），默认 10；值越大采样越密、单字粒子预算越高 */
    public float burstDensity() {
        int tenths = getInt(KEY_BURST_DENSITY_TENTHS, -1);
        if (tenths >= 0) {
            return Math.max(0f, tenths / 10f);
        }
        // 兼容旧版整数密度
        return Math.max(0, getInt(KEY_BURST_DENSITY, 10));
    }

    /** 当前炸开算法 */
    public int burstAlgorithm() {
        return clamp(getInt(KEY_BURST_ALGORITHM, BURST_ALGO_SPHERE),
                BURST_ALGO_SPHERE, BURST_ALGO_COUNT - 1);
    }

    /** 逐字跟唱模式：0=关闭 1=开启 */
    public int burstSync() {
        // 兼容历史版本把布尔值写进这个整数键的情况
        String v = raw(KEY_BURST_SYNC, String.valueOf(BURST_SYNC_OFF)).trim();
        if ("true".equals(v)) {
            return BURST_SYNC_ON;
        }
        if ("false".equals(v)) {
            return BURST_SYNC_OFF;
        }
        return clamp(getInt(KEY_BURST_SYNC, BURST_SYNC_OFF),
                BURST_SYNC_OFF, BURST_SYNC_ON);
    }

    public boolean burstSyncEnabled() {
        return burstSync() == BURST_SYNC_ON;
    }

    public int maxParticles() {
        int value = Math.max(100, getInt(KEY_MAX_PARTICLES, 1600));
        return Math.min(MAX_PARTICLES_CAP, value);
    }

    /** 流光速度，px/s */
    public int flowSpeed() {
        return Math.max(0, getInt(KEY_FLOW_SPEED, 80));
    }

    /** 呼吸幅度 0~90，值越大明暗变化越明显 */
    public int breathRange() {
        return Math.max(0, getInt(KEY_BREATH_RANGE, 40));
    }

    /** 呼吸周期，ms */
    public int breathPeriodMs() {
        return Math.max(100, getInt(KEY_BREATH_PERIOD, 2600));
    }

    /** 热浪：逐行正弦位移，相位随时间向上流动 */
    public static final int WARP_OFF = 0;
    public static final int WARP_HEAT = 1;
    public static final int WARP_RIPPLE = 2;
    public static final int WARP_JITTER = 3;

    public int warpEffect() {
        String v = raw(KEY_WARP_EFFECT, String.valueOf(WARP_HEAT)).trim();
        if ("true".equals(v)) {
            return WARP_HEAT;
        }
        if ("false".equals(v)) {
            return WARP_OFF;
        }
        return clamp(getInt(KEY_WARP_EFFECT, WARP_HEAT), WARP_OFF, WARP_JITTER);
    }

    /** 扭曲位移的最大像素数 */
    public float warpAmplitude() {
        return Math.max(0, getInt(KEY_WARP_AMP, 3));
    }

    /** 空间频率，实际值 = 配置 / 100 */
    public float warpFrequency() {
        return Math.max(0, getInt(KEY_WARP_FREQ, 9)) / 100f;
    }

    /** 时间流速，实际值 = 配置 / 10 */
    public float warpSpeed() {
        return Math.max(0, getInt(KEY_WARP_SPEED, 12)) / 10f;
    }

    /**
     * 扭曲效果是否启用。水波(WARP_RIPPLE)已从实现中移除，视为关闭，
     * 只保留热浪 / 抖动两种。
     */
    public boolean warpEnabled() {
        int eff = warpEffect();
        return eff != WARP_OFF && eff != WARP_RIPPLE && warpAmplitude() > 0;
    }

    // ---- 消散 ----

    public boolean dissolveEnabled() {
        // 持续冒出粒子（溶解）效果已移除
        return false;
    }

    /** 采样间隔（px），越小粒子越密 */
    public int dissolveStep() {
        return Math.max(1, getInt(KEY_DISSOLVE_STEP, 2));
    }

    /** 消散时长，秒；实际值 = 配置 / 10 */
    public float dissolveLifeS() {
        return Math.max(3, getInt(KEY_DISSOLVE_LIFE, 18)) / 10f;
    }

    /** 上升初速度 px/s */
    public float dissolveRise() {
        return Math.max(0, getInt(KEY_DISSOLVE_RISE, 60));
    }

    /** 水平扩散强度 px/s */
    public float dissolveSpread() {
        return Math.max(0, getInt(KEY_DISSOLVE_SPREAD, 42));
    }

    /** 粒子上升高度 px，超过后开始淡出消失 */
    public float dissolveHeight() {
        // 已改为默认整个屏幕：返回一个足够大的值，忽略旧滑块取值
        return 100000f;
    }

    /** 粒子直径 px；实际值 = 配置 / 10 */
    public float dissolveSize() {
        return Math.max(1, getInt(KEY_DISSOLVE_SIZE, 26)) / 10f;
    }

    public String colorsRaw() {
        return raw(KEY_COLORS, DEFAULT_COLORS);
    }

    public boolean stripSpans() {
        return raw(KEY_STRIP_SPANS, "true").equals("true");
    }

    /** 呼吸时的最低亮度 0~1 */
    public float breathMin() {
        return 1f - breathRange() / 100f;
    }

    public boolean breathing() {
        return breathMin() < 1f;
    }

    /**
     * 是否需要持续重绘（流光、呼吸、扭曲、粒子任一开启）。
     * 粒子必须算进来：粒子是按帧推进位置的，不驱动下一帧粒子就会冻在原地。
     */
    public boolean needsAnimation() {
        return flowSpeed() > 0 || breathing() || warpEnabled()
                || burstEnabled();
    }

    /**
     * 最终使用的渐变色数组。
     * 解析失败时退回默认彩虹，保证任何时候都有可见效果。
     */
    public int[] colors() {
        int[] parsed = parseColors(colorsRaw());
        if (parsed != null && parsed.length >= 2) {
            return parsed;
        }
        return parseColors(DEFAULT_COLORS);
    }

    /** 解析 "#RRGGBB,#RRGGBB,..." 或 "#AARRGGBB,..."，支持中英文逗号/分号/空格分隔 */
    public static int[] parseColors(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String[] parts = raw.split("[,，;；\\s]+");
        int[] out = new int[parts.length];
        int n = 0;
        for (String part : parts) {
            String s = part.trim();
            if (s.isEmpty()) {
                continue;
            }
            Integer color = parseSingleColor(s);
            if (color == null) {
                return null;
            }
            out[n++] = color;
        }
        if (n < 2) {
            return null;
        }
        int[] result = new int[n];
        System.arraycopy(out, 0, result, 0, n);
        return result;
    }

    private static Integer parseSingleColor(String s) {
        try {
            String hex = s.startsWith("#") ? s.substring(1) : s;
            if (hex.length() != 6 && hex.length() != 8) {
                return null;
            }
            long value = Long.parseLong(hex, 16);
            if (hex.length() == 6) {
                value |= 0xFF000000L;
            }
            return (int) value;
        } catch (Throwable t) {
            return null;
        }
    }

    private int getInt(String key, int def) {
        try {
            return Integer.parseInt(raw(key, String.valueOf(def)));
        } catch (Throwable t) {
            return def;
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** /data/local/tmp 上的 SharedPreferences 风格 XML 读写 */
    static final class TmpPrefs {

        static Map<String, String> read() {
            File f = new File(TMP_PATH);
            if (!f.exists() || !f.canRead()) {
                return null;
            }
            Map<String, String> map = new HashMap<>();
            InputStream in = null;
            try {
                in = new FileInputStream(f);
                XmlPullParser parser = XmlPullParserFactory.newInstance().newPullParser();
                parser.setInput(in, "UTF-8");
                int event = parser.getEventType();
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && "string".equals(parser.getName())) {
                        String name = parser.getAttributeValue(null, "name");
                        String value = parser.getAttributeValue(null, "value");
                        if (name != null) {
                            map.put(name, value == null ? "" : value);
                        }
                    }
                    event = parser.next();
                }
                return map;
            } catch (Throwable t) {
                return map.isEmpty() ? null : map;
            } finally {
                close(in);
            }
        }

        static boolean write(Map<String, String> values) {
            File f = new File(TMP_PATH);
            try {
                FileOutputStream out = new FileOutputStream(f, false);
                OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                writer.write(toXml(values));
                writer.flush();
                writer.close();
                // 让网易云进程有权限读取
                f.setReadable(true, false);
                return true;
            } catch (Throwable t) {
                return false;
            }
        }

        /** 生成与 SharedPreferences 风格一致的 XML（供 root 写入公共副本时复用）。 */
        static String toXml(Map<String, String> values) {
            StringBuilder sb = new StringBuilder();
            sb.append("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n");
            for (Map.Entry<String, String> e : values.entrySet()) {
                sb.append("    <string name=\"").append(e.getKey()).append("\" value=\"")
                        .append(escape(e.getValue())).append("\" />\n");
            }
            sb.append("</map>\n");
            return sb.toString();
        }

        private static String escape(String s) {
            if (s == null) {
                return "";
            }
            return s.replace("&", "&amp;").replace("\"", "&quot;")
                    .replace("<", "&lt;").replace(">", "&gt;");
        }

        private static void close(InputStream in) {
            if (in == null) {
                return;
            }
            try {
                in.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
