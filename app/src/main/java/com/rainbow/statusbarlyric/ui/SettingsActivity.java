package com.rainbow.statusbarlyric.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.rainbow.statusbarlyric.R;
import com.rainbow.statusbarlyric.core.Config;
import com.rainbow.statusbarlyric.core.ConfigStore;
import com.rainbow.statusbarlyric.core.DiagLog;
import com.rainbow.statusbarlyric.view.ColorPickerView;
import com.rainbow.statusbarlyric.core.LyricBus;
import com.rainbow.statusbarlyric.view.RainbowController;
import com.rainbow.statusbarlyric.view.RainbowLyricsView;

import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class SettingsActivity extends AppCompatActivity {

    private CompoundButton cbEnable;
    private CompoundButton cbBootAutostart;
    private CompoundButton cbOwn;
    private CompoundButton cbDesktop;
    private CompoundButton cbStatus;
    private CompoundButton cbHideOriginal;
    private SeekBar sbFlow;
    private SeekBar sbBreath;
    private SeekBar sbPeriod;
    private EditText etFlow;
    private EditText etBreath;
    private EditText etPeriod;
    private EditText etColors;
    private LinearLayout rowSwatches;
    private TextView tvFlow;
    private TextView tvBreath;
    private TextView tvPeriod;
    private Spinner spWarp;
    private Spinner spBurstAlgorithm;
    private SeekBar sbWarpAmp;
    private SeekBar sbWarpFreq;
    private SeekBar sbWarpSpeed;
    private EditText etWarpAmp;
    private EditText etWarpFreq;
    private EditText etWarpSpeed;
    private TextView tvWarpAmp;
    private TextView tvWarpFreq;
    private TextView tvWarpSpeed;
    private Spinner spParticleShape;
    private CompoundButton cbDissolve;
    private CompoundButton cbBurst;
    private CompoundButton cbRadial;
    private CompoundButton cbFollowFont;
    private CompoundButton cbTouch;
    private CompoundButton cbParticleSpin;
    private CompoundButton cbParticle3d;
    private CompoundButton cbParticleTrail;
    private CompoundButton cbSubLyric;
    private android.widget.LinearLayout layoutSubGap;
    private TextView tvSubGap;
    private SeekBar sbSubGap;
    private CompoundButton cbFrameRate;
    private android.widget.RadioGroup rgFrameRate;
    private CompoundButton cbTiltLyric;
    private android.widget.LinearLayout layoutTiltAmount;
    private TextView tvTiltAmount;
    private SeekBar sbTiltAmount;
    private TextView tvTiltReturn;
    private SeekBar sbTiltReturn;
    private CompoundButton cbNiguang;
    private CompoundButton cbEdgeFade;
    private CompoundButton cbLineDissolve;
    private android.widget.LinearLayout layoutTrail;
    private TextView tvTrailLength;
    private SeekBar sbTrailLength;
    private TextView tvTrailDuration;
    private SeekBar sbTrailDuration;
    private TextView tvTrailOpacity;
    private SeekBar sbTrailOpacity;
    private CompoundButton cbSprite;
    private TextView tvSpritePath;
    private EditText etSpritePath;
    private CompoundButton cbSpriteColorCustom;
    private ColorPickerView colorPicker;
    private com.rainbow.statusbarlyric.view.ColorFlowView colorFlowBar;
    private int currentSpriteColor = 0xFFFFFFFF;
    private EditText etSpriteSize;
    private SeekBar sbFontSize;
    private TextView tvFontSize;
    private EditText etFontSize;
    private SeekBar sbDissolveStep;
    private SeekBar sbDissolveLife;
    private SeekBar sbDissolveRise;
    private SeekBar sbDissolveSpread;
    private SeekBar sbDissolveHeight;
    private SeekBar sbDissolveSize;
    private EditText etDissolveStep;
    private EditText etDissolveLife;
    private EditText etDissolveRise;
    private EditText etDissolveSpread;
    private EditText etDissolveHeight;
    private EditText etDissolveSize;
    private TextView tvDissolveStep;
    private TextView tvDissolveLife;
    private TextView tvDissolveRise;
    private TextView tvDissolveSpread;
    private TextView tvDissolveHeight;
    private TextView tvDissolveSize;
    private TextView tvOverlayX;
    private TextView tvOverlayY;
    private SeekBar sbOverlayX;
    private SeekBar sbOverlayY;
    private EditText etOverlayX;
    private EditText etOverlayY;
    private SeekBar sbRadialLife;
    private SeekBar sbRadialSpeed;
    private SeekBar sbRadialSpread;
    private SeekBar sbRadialSize;
    private TextView tvRadialLife;
    private TextView tvRadialSpeed;
    private TextView tvRadialSpread;
    private TextView tvRadialSize;
    private EditText etRadialLife;
    private EditText etRadialSpeed;
    private EditText etRadialSpread;
    private EditText etRadialSize;
    private TextView tvBurstInterval;
    private TextView tvBurstAdvance;
    private SeekBar sbBurstInterval;
    private SeekBar sbBurstAdvance;
    private EditText etBurstInterval;
    private EditText etBurstAdvance;
    private android.widget.CompoundButton swBurstSync;
    private TextView tvBurstHeader;
    private TextView tvBurstSpeed;
    private TextView tvBurstLife;
    private TextView tvBurstSize;
    private TextView tvBurstGravity;
    private TextView tvBurstDrag;
    private SeekBar sbBurstSpeed;
    private SeekBar sbBurstLife;
    private SeekBar sbBurstSize;
    private SeekBar sbBurstGravity;
    private SeekBar sbBurstDrag;
    private EditText etBurstSpeed;
    private EditText etBurstLife;
    private EditText etBurstSize;
    private EditText etBurstGravity;
    private EditText etBurstDrag;
    private TextView tvBurstDensity;
    private SeekBar sbBurstDensity;
    private EditText etBurstDensity;
    private TextView tvMaxParticles;
    private SeekBar sbMaxParticles;
    private EditText etMaxParticles;
    private TextView tvParticleCores;
    private SeekBar sbParticleCores;
    private CompoundButton cbWind;
    private TextView tvWindSpeed;
    private SeekBar sbWindSpeed;
    private TextView tvWindAngle;
    private SeekBar sbWindAngle;
    private com.rainbow.statusbarlyric.ui.WindPreviewView windPreview;
    private CompoundButton cbParticleSeparate;
    private android.widget.LinearLayout layoutParticlePos;
    private TextView tvParticlePx;
    private SeekBar sbParticlePx;
    private TextView tvParticlePy;
    private SeekBar sbParticlePy;
    private TextView tabMain;
    private TextView tabAppearance;
    private TextView tabEffects;
    private TextView tabParticles;
    private TextView tabPosition;
    private View panelMain;
    private View panelAppearance;
    private View panelEffects;
    private View panelParticles;
    private View panelPosition;
    private boolean programmaticText;
    private final Set<EditText> editedTexts = new HashSet<>();
    private final Map<SeekBar, Integer> defaultMaxes = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViews();
        styleAppearance();
        setupRanges();
        bindLabels();
        bindActions();
        setupMenus();
        showVersion();
        load();
        selectMenu(0);
        bindNumericEdits();
        tryRootOverlayGrant();
    }

    /** 打开 App 即用 Root 自动授予悬浮窗权限（失败静默；无 Root 时走设置里的手动授权按钮）。 */
    private void tryRootOverlayGrant() {
        new Thread(() -> {
            try {
                String pkg = getPackageName();
                String[] cmds = {
                        "appops set " + pkg + " SYSTEM_ALERT_WINDOW allow",
                        "appops set " + pkg + " SYSTEM_ALERT_WINDOW 0",
                };
                for (String cmd : cmds) {
                    try {
                        Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                        p.waitFor();
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
        }).start();
    }

    /** 顶部显示版本号，装没装上新包一眼可辨 */
    private void showVersion() {
    }

    private void styleAppearance() {
        EditText[] edits = {etColors, etFlow, etBreath, etPeriod,
                etWarpAmp, etWarpFreq, etWarpSpeed,
                etDissolveStep, etDissolveLife, etDissolveRise, etDissolveSpread,
                etDissolveHeight, etDissolveSize,
                etFontSize, etOverlayX, etOverlayY,
                etRadialLife, etRadialSpeed, etRadialSpread, etRadialSize,
                etBurstInterval, etBurstAdvance, etMaxParticles};
        EditText[] burstEdits = {etBurstSpeed, etBurstLife, etBurstSize,
                etBurstGravity, etBurstDrag, etBurstDensity};
        for (EditText et : edits) {
            if (et != null) {
                et.setBackgroundResource(R.drawable.bg_edit_round);
                et.setTextColor(0xFF263238);
                et.setHintTextColor(0xFF9AA5B1);
            }
        }
        for (EditText et : burstEdits) {
            if (et != null) {
                et.setBackgroundResource(R.drawable.bg_edit_round);
                et.setTextColor(0xFF263238);
                et.setHintTextColor(0xFF9AA5B1);
            }
        }
        View save = findViewById(R.id.btn_save);
        if (save instanceof android.widget.Button) {
            android.widget.Button btn = (android.widget.Button) save;
            btn.setBackgroundResource(R.drawable.bg_button_primary);
            btn.setTextColor(0xFFFFFFFF);
            btn.setTextSize(16f);
        }
    }

    private void findViews() {
        cbEnable = findViewById(R.id.cb_enable);
        cbBootAutostart = findViewById(R.id.cb_boot_autostart);
        cbOwn = findViewById(R.id.cb_own);
        cbHideOriginal = findViewById(R.id.cb_hide_original);
        cbDesktop = findViewById(R.id.cb_desktop);
        cbStatus = findViewById(R.id.cb_status);
        sbFlow = findViewById(R.id.sb_flow);
        sbBreath = findViewById(R.id.sb_breath);
        sbPeriod = findViewById(R.id.sb_period);
        etFlow = findViewById(R.id.et_flow);
        etBreath = findViewById(R.id.et_breath);
        etPeriod = findViewById(R.id.et_period);
        etColors = findViewById(R.id.et_colors);
        rowSwatches = findViewById(R.id.row_swatches);
        tvFlow = findViewById(R.id.tv_flow);
        tvBreath = findViewById(R.id.tv_breath);
        tvPeriod = findViewById(R.id.tv_period);
        spWarp = findViewById(R.id.sp_warp);
        spBurstAlgorithm = findViewById(R.id.sp_burst_algorithm);
        sbWarpAmp = findViewById(R.id.sb_warp_amp);
        sbWarpFreq = findViewById(R.id.sb_warp_freq);
        sbWarpSpeed = findViewById(R.id.sb_warp_speed);
        etWarpAmp = findViewById(R.id.et_warp_amp);
        etWarpFreq = findViewById(R.id.et_warp_freq);
        etWarpSpeed = findViewById(R.id.et_warp_speed);
        tvWarpAmp = findViewById(R.id.tv_warp_amp);
        tvWarpFreq = findViewById(R.id.tv_warp_freq);
        tvWarpSpeed = findViewById(R.id.tv_warp_speed);
        cbDissolve = findViewById(R.id.cb_dissolve);
        cbBurst = findViewById(R.id.cb_burst);
        cbRadial = findViewById(R.id.cb_radial);
        cbFollowFont = findViewById(R.id.cb_follow_font);
        cbTouch = findViewById(R.id.cb_touch);
        cbParticleSpin = findViewById(R.id.cb_particle_spin);
        cbParticle3d = findViewById(R.id.cb_particle_3d);
        cbParticleTrail = findViewById(R.id.cb_particle_trail);
        cbSubLyric = findViewById(R.id.cb_sub_lyric);
        layoutSubGap = findViewById(R.id.layout_sub_gap);
        tvSubGap = findViewById(R.id.tv_sub_gap);
        sbSubGap = findViewById(R.id.sb_sub_gap);
        cbFrameRate = findViewById(R.id.cb_frame_rate);
        rgFrameRate = findViewById(R.id.rg_frame_rate);
        cbTiltLyric = findViewById(R.id.cb_tilt_lyric);
        layoutTiltAmount = findViewById(R.id.layout_tilt_amount);
        tvTiltAmount = findViewById(R.id.tv_tilt_amount);
        sbTiltAmount = findViewById(R.id.sb_tilt_amount);
        tvTiltReturn = findViewById(R.id.tv_tilt_return);
        sbTiltReturn = findViewById(R.id.sb_tilt_return);
        cbNiguang = findViewById(R.id.cb_niguang);
        cbEdgeFade = findViewById(R.id.cb_edge_fade);
        cbLineDissolve = findViewById(R.id.cb_line_dissolve);
        layoutTrail = findViewById(R.id.layout_trail);
        tvTrailLength = findViewById(R.id.tv_trail_length);
        sbTrailLength = findViewById(R.id.sb_trail_length);
        tvTrailDuration = findViewById(R.id.tv_trail_duration);
        sbTrailDuration = findViewById(R.id.sb_trail_duration);
        tvTrailOpacity = findViewById(R.id.tv_trail_opacity);
        sbTrailOpacity = findViewById(R.id.sb_trail_opacity);
        cbSprite = findViewById(R.id.cb_sprite);
        tvSpritePath = findViewById(R.id.tv_sprite_path);
        etSpritePath = findViewById(R.id.et_sprite_path);
        cbSpriteColorCustom = findViewById(R.id.cb_sprite_color_custom);
        colorPicker = findViewById(R.id.color_picker);
        colorFlowBar = findViewById(R.id.color_flow_bar);
        etSpriteSize = findViewById(R.id.et_sprite_size);
        spParticleShape = findViewById(R.id.sp_particle_shape);
        sbFontSize = findViewById(R.id.sb_font_size);
        tvFontSize = findViewById(R.id.tv_font_size);
        etFontSize = findViewById(R.id.et_font_size);
        sbDissolveStep = findViewById(R.id.sb_dissolve_step);
        sbDissolveLife = findViewById(R.id.sb_dissolve_life);
        sbDissolveRise = findViewById(R.id.sb_dissolve_rise);
        sbDissolveSpread = findViewById(R.id.sb_dissolve_spread);
        sbDissolveHeight = findViewById(R.id.sb_dissolve_height);
        sbDissolveSize = findViewById(R.id.sb_dissolve_size);
        etDissolveStep = findViewById(R.id.et_dissolve_step);
        etDissolveLife = findViewById(R.id.et_dissolve_life);
        etDissolveRise = findViewById(R.id.et_dissolve_rise);
        etDissolveSpread = findViewById(R.id.et_dissolve_spread);
        etDissolveHeight = findViewById(R.id.et_dissolve_height);
        etDissolveSize = findViewById(R.id.et_dissolve_size);
        tvDissolveStep = findViewById(R.id.tv_dissolve_step);
        tvDissolveLife = findViewById(R.id.tv_dissolve_life);
        tvDissolveRise = findViewById(R.id.tv_dissolve_rise);
        tvDissolveSpread = findViewById(R.id.tv_dissolve_spread);
        tvDissolveHeight = findViewById(R.id.tv_dissolve_height);
        tvDissolveSize = findViewById(R.id.tv_dissolve_size);
        tvOverlayX = findViewById(R.id.tv_overlay_x);
        tvOverlayY = findViewById(R.id.tv_overlay_y);
        sbOverlayX = findViewById(R.id.sb_overlay_x);
        sbOverlayY = findViewById(R.id.sb_overlay_y);
        etOverlayX = findViewById(R.id.et_overlay_x);
        etOverlayY = findViewById(R.id.et_overlay_y);
        sbRadialLife = findViewById(R.id.sb_radial_life);
        sbRadialSpeed = findViewById(R.id.sb_radial_speed);
        sbRadialSpread = findViewById(R.id.sb_radial_spread);
        sbRadialSize = findViewById(R.id.sb_radial_size);
        tvRadialLife = findViewById(R.id.tv_radial_life);
        tvRadialSpeed = findViewById(R.id.tv_radial_speed);
        tvRadialSpread = findViewById(R.id.tv_radial_spread);
        tvRadialSize = findViewById(R.id.tv_radial_size);
        etRadialLife = findViewById(R.id.et_radial_life);
        etRadialSpeed = findViewById(R.id.et_radial_speed);
        etRadialSpread = findViewById(R.id.et_radial_spread);
        etRadialSize = findViewById(R.id.et_radial_size);
        tvBurstInterval = findViewById(R.id.tv_burst_interval);
        tvBurstAdvance = findViewById(R.id.tv_burst_advance);
        sbBurstInterval = findViewById(R.id.sb_burst_interval);
        sbBurstAdvance = findViewById(R.id.sb_burst_advance);
        etBurstInterval = findViewById(R.id.et_burst_interval);
        etBurstAdvance = findViewById(R.id.et_burst_advance);
        swBurstSync = findViewById(R.id.sw_burst_sync);
        tvBurstHeader = findViewById(R.id.tv_burst_header);
        tvBurstSpeed = findViewById(R.id.tv_burst_speed);
        tvBurstLife = findViewById(R.id.tv_burst_life);
        tvBurstSize = findViewById(R.id.tv_burst_size);
        tvBurstGravity = findViewById(R.id.tv_burst_gravity);
        tvBurstDrag = findViewById(R.id.tv_burst_drag);
        sbBurstSpeed = findViewById(R.id.sb_burst_speed);
        sbBurstLife = findViewById(R.id.sb_burst_life);
        sbBurstSize = findViewById(R.id.sb_burst_size);
        sbBurstGravity = findViewById(R.id.sb_burst_gravity);
        sbBurstDrag = findViewById(R.id.sb_burst_drag);
        etBurstSpeed = findViewById(R.id.et_burst_speed);
        etBurstLife = findViewById(R.id.et_burst_life);
        etBurstSize = findViewById(R.id.et_burst_size);
        etBurstGravity = findViewById(R.id.et_burst_gravity);
        etBurstDrag = findViewById(R.id.et_burst_drag);
        tvBurstDensity = findViewById(R.id.tv_burst_density);
        sbBurstDensity = findViewById(R.id.sb_burst_density);
        etBurstDensity = findViewById(R.id.et_burst_density);
        tvMaxParticles = findViewById(R.id.tv_max_particles);
        sbMaxParticles = findViewById(R.id.sb_max_particles);
        etMaxParticles = findViewById(R.id.et_max_particles);
        tvParticleCores = findViewById(R.id.tv_particle_cores);
        sbParticleCores = findViewById(R.id.sb_particle_cores);
        cbWind = findViewById(R.id.cb_wind);
        tvWindSpeed = findViewById(R.id.tv_wind_speed);
        sbWindSpeed = findViewById(R.id.sb_wind_speed);
        tvWindAngle = findViewById(R.id.tv_wind_angle);
        sbWindAngle = findViewById(R.id.sb_wind_angle);
        windPreview = findViewById(R.id.wind_preview);
        cbParticleSeparate = findViewById(R.id.cb_particle_separate);
        layoutParticlePos = findViewById(R.id.layout_particle_pos);
        tvParticlePx = findViewById(R.id.tv_particle_px);
        sbParticlePx = findViewById(R.id.sb_particle_px);
        tvParticlePy = findViewById(R.id.tv_particle_py);
        sbParticlePy = findViewById(R.id.sb_particle_py);
        tabMain = findViewById(R.id.tab_main);
        tabAppearance = findViewById(R.id.tab_appearance);
        tabEffects = findViewById(R.id.tab_effects);
        tabParticles = findViewById(R.id.tab_particles);
        tabPosition = findViewById(R.id.tab_position);
        panelMain = findViewById(R.id.panel_main);
        panelAppearance = findViewById(R.id.panel_appearance);
        panelEffects = findViewById(R.id.panel_effects);
        panelParticles = findViewById(R.id.panel_particles);
        panelPosition = findViewById(R.id.panel_position);
    }

    /** 粒子形状下拉展示顺序（按性能损耗低→高），元素为 Config 里的形状 id。 */
    private static final int[] SHAPE_ORDER = {0, 4, 5, 1, 2, 3, 6, 7};

    /** 取形状 id 在 SHAPE_ORDER 中的下标（用于设置下拉选中位置）。 */
    private static int indexOfShape(int id) {
        for (int i = 0; i < SHAPE_ORDER.length; i++) {
            if (SHAPE_ORDER[i] == id) {
                return i;
            }
        }
        return 0;
    }

    /** 粒子形状下拉：名称 + 「性能损耗:级别」，级别低绿 / 中蓝 / 高橙 / 严重红。随机=视情况而定(黑)。 */
    private android.widget.BaseAdapter makeShapeAdapter() {
        final String[] names = {"圆形", "细长条", "十字", "五角星", "三角形", "樱花", "雪花", "随机（全部形状）"};
        final String[] cost = {"低", "低", "低", "中", "中", "高", "严重", "视情况而定"};
        final int[] color = {
                0xFF2E7D32, 0xFF2E7D32, 0xFF2E7D32, 0xFF1565C0,
                0xFF1565C0, 0xFFEF6C00, 0xFFC62828, 0xFF000000,
        };
        return new android.widget.BaseAdapter() {
            @Override public int getCount() { return names.length; }
            @Override public Object getItem(int p) { return names[p]; }
            @Override public long getItemId(int p) { return p; }
            @Override public android.view.View getView(int p, android.view.View cv, android.view.ViewGroup parent) {
                return row(p, cv);
            }
            @Override public android.view.View getDropDownView(int p, android.view.View cv, android.view.ViewGroup parent) {
                return row(p, cv);
            }
            private android.view.View row(int pos, android.view.View convertView) {
                android.widget.LinearLayout ll = convertView instanceof android.widget.LinearLayout
                        ? (android.widget.LinearLayout) convertView
                        : new android.widget.LinearLayout(SettingsActivity.this);
                ll.removeAllViews();
                ll.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                ll.setGravity(android.view.Gravity.CENTER_VERTICAL);
                int pad = Math.round(14 * getResources().getDisplayMetrics().density);
                ll.setPadding(pad, Math.round(pad / 2f), pad, Math.round(pad / 2f));
                android.widget.TextView name = new android.widget.TextView(SettingsActivity.this);
                name.setText(names[pos]);
                name.setTextColor(0xFF1F333C);
                name.setTextSize(14);
                ll.addView(name);
                android.widget.TextView c = new android.widget.TextView(SettingsActivity.this);
                c.setText("  性能损耗:" + cost[pos]);
                c.setTextColor(color[pos]);
                c.setTextSize(14);
                c.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                ll.addView(c);
                return ll;
            }
        };
    }

    private void setupRanges() {
        sbFlow.setMax(300);
        sbBreath.setMax(90);
        sbPeriod.setMax(72);            // 800 + progress * 100

        spWarp.setAdapter(ArrayAdapter.createFromResource(this,
                R.array.warp_entries, android.R.layout.simple_spinner_dropdown_item));
        spBurstAlgorithm.setAdapter(ArrayAdapter.createFromResource(this,
                R.array.burst_algorithm_entries,
                android.R.layout.simple_spinner_dropdown_item));
        spParticleShape.setAdapter(makeShapeAdapter());
        sbWarpAmp.setMax(24);           // px
        sbWarpFreq.setMax(40);          // 实际 /100
        sbWarpSpeed.setMax(60);         // 实际 /10

        // 密度：进度 0..7 -> step 8..1（进度越大越密）
        sbDissolveStep.setMax(7);
        sbDissolveLife.setMax(27);      // 0.3 + progress * 0.1
        sbDissolveRise.setMax(160);
        sbDissolveSpread.setMax(100);
        sbDissolveHeight.setMax(230);   // 10 + progress
        sbDissolveSize.setMax(54);      // 0.6 + progress * 0.1
        sbRadialLife.setMax(27);        // 0.3 + progress * 0.1
        sbRadialSpeed.setMax(340);
        sbRadialSpread.setMax(180);
        sbRadialSize.setMax(74);        // 0.6 + progress * 0.1
        sbBurstInterval.setMax(2000);
        sbBurstAdvance.setMax(1000);
        sbBurstSpeed.setMax(2000);
        sbBurstLife.setMax(297);
        sbBurstSize.setMax(200);
        sbBurstGravity.setMax(600);
        sbBurstDrag.setMax(100);
        sbBurstDensity.setMax(99);      // 显示 1~100，进度 0~99
        sbMaxParticles.setMax(5000);
        sbFontSize.setMax(36);          // 12 + progress
        sbOverlayX.setMax(100);
        sbOverlayY.setMax(100);
        // 粒子计算核心数：1..总核心数，仅拉条、不可输入
        int cores = Math.max(1, Runtime.getRuntime().availableProcessors());
        sbParticleCores.setMin(1);
        sbParticleCores.setMax(cores);
        sbParticleCores.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int c = Math.max(1, progress);
                tvParticleCores.setText(getString(R.string.particle_cores_n, c));
            }
        });
        // 整屏吹风：风速 0..100，风向 0..360（度）
        sbWindSpeed.setMin(0);
        sbWindSpeed.setMax(100);
        sbWindSpeed.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvWindSpeed.setText(getString(R.string.wind_speed_n, progress));
            }
        });
        sbWindAngle.setMin(0);
        sbWindAngle.setMax(360);
        sbWindAngle.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvWindAngle.setText(getString(R.string.wind_angle_n, progress));
                if (windPreview != null) {
                    windPreview.setAngle(progress);
                }
            }
        });
        // 粒子与歌词分离：勾选后弹出自定义粒子位置
        sbParticlePx.setMin(0);
        sbParticlePx.setMax(100);
        sbParticlePx.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvParticlePx.setText(getString(R.string.particle_px_n, progress));
            }
        });
        sbParticlePy.setMin(0);
        sbParticlePy.setMax(100);
        sbParticlePy.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvParticlePy.setText(getString(R.string.particle_py_n, progress));
            }
        });
        cbParticleSeparate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutParticlePos.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        // 副歌词：勾选后显示"上下句间距"滑条
        cbSubLyric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutSubGap.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        sbSubGap.setMin(0);
        sbSubGap.setMax(40);
        sbSubGap.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvSubGap.setText(getString(R.string.sub_lyric_gap_n, progress));
            }
        });
        // 高刷新率：勾选后显示 60/90/120 三个挡位
        cbFrameRate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            rgFrameRate.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        // 歌词随手机摆动：勾选后显示幅度滑条
        sbTiltAmount.setMin(0);
        sbTiltAmount.setMax(300);
        sbTiltAmount.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvTiltAmount.setText(getString(R.string.tilt_amount_n, progress));
            }
        });
        sbTiltReturn.setMin(80);
        sbTiltReturn.setMax(2000);
        sbTiltReturn.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvTiltReturn.setText(getString(R.string.tilt_return_n, progress));
            }
        });
        cbTiltLyric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutTiltAmount.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        // 粒子拖尾：勾选后显示长度/存在时间/透明度
        sbTrailLength.setMin(0);
        sbTrailLength.setMax(200);
        sbTrailLength.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvTrailLength.setText(getString(R.string.trail_length_n, progress));
            }
        });
        sbTrailDuration.setMin(0);
        sbTrailDuration.setMax(800);
        sbTrailDuration.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvTrailDuration.setText(getString(R.string.trail_duration_n, progress));
            }
        });
        sbTrailOpacity.setMin(0);
        sbTrailOpacity.setMax(100);
        sbTrailOpacity.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tvTrailOpacity.setText(getString(R.string.trail_opacity_n, progress));
            }
        });
        cbParticleTrail.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutTrail.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        defaultMaxes.put(sbFlow, sbFlow.getMax());
        defaultMaxes.put(sbBreath, sbBreath.getMax());
        defaultMaxes.put(sbPeriod, sbPeriod.getMax());
        defaultMaxes.put(sbWarpAmp, sbWarpAmp.getMax());
        defaultMaxes.put(sbWarpFreq, sbWarpFreq.getMax());
        defaultMaxes.put(sbWarpSpeed, sbWarpSpeed.getMax());
        defaultMaxes.put(sbDissolveStep, sbDissolveStep.getMax());
        defaultMaxes.put(sbDissolveLife, sbDissolveLife.getMax());
        defaultMaxes.put(sbDissolveRise, sbDissolveRise.getMax());
        defaultMaxes.put(sbDissolveSpread, sbDissolveSpread.getMax());
        defaultMaxes.put(sbDissolveHeight, sbDissolveHeight.getMax());
        defaultMaxes.put(sbDissolveSize, sbDissolveSize.getMax());
        defaultMaxes.put(sbFontSize, sbFontSize.getMax());
        defaultMaxes.put(sbOverlayX, sbOverlayX.getMax());
        defaultMaxes.put(sbOverlayY, sbOverlayY.getMax());
        defaultMaxes.put(sbRadialLife, sbRadialLife.getMax());
        defaultMaxes.put(sbRadialSpeed, sbRadialSpeed.getMax());
        defaultMaxes.put(sbRadialSpread, sbRadialSpread.getMax());
        defaultMaxes.put(sbRadialSize, sbRadialSize.getMax());
        defaultMaxes.put(sbBurstSpeed, sbBurstSpeed.getMax());
        defaultMaxes.put(sbBurstLife, sbBurstLife.getMax());
        defaultMaxes.put(sbBurstSize, sbBurstSize.getMax());
        defaultMaxes.put(sbBurstGravity, sbBurstGravity.getMax());
        defaultMaxes.put(sbBurstDrag, sbBurstDrag.getMax());
        defaultMaxes.put(sbBurstDensity, sbBurstDensity.getMax());
        defaultMaxes.put(sbBurstInterval, sbBurstInterval.getMax());
        defaultMaxes.put(sbBurstAdvance, sbBurstAdvance.getMax());
        defaultMaxes.put(sbMaxParticles, sbMaxParticles.getMax());
    }

    private void bindLabels() {
        // 滑块/输入框/文案的双向同步统一在 bindNumericEdits() 中通过 bindSeekPair() 绑定。
        cbDissolve.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    cbBurst.setChecked(false);
                    cbRadial.setChecked(false);
                }
                setParticleModeUi();
            }
        });
        cbBurst.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    cbDissolve.setChecked(false);
                    cbRadial.setChecked(false);
                }
                setParticleModeUi();
            }
        });
        cbRadial.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    cbDissolve.setChecked(false);
                    cbBurst.setChecked(false);
                }
                setParticleModeUi();
            }
        });
        spWarp.setOnItemSelectedListener(new SimpleSelectListener() {
            @Override
            public void onSelected(int position) {
                setWarpControlsEnabled(position != Config.WARP_OFF);
            }
        });
        etColors.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refreshSwatches(s == null ? "" : s.toString());
                refreshPreview();
            }
        });
    }

    /** 色值实时预览：解析成功就显示一排色块 */
    private void refreshSwatches(String raw) {
        rowSwatches.removeAllViews();
        int[] colors = Config.parseColors(raw);
        if (colors == null) {
            TextView tip = new TextView(this);
            tip.setText("色值格式有误（需 #RRGGBB，至少 2 个）");
            tip.setTextSize(11f);
            tip.setTextColor(0xFFE57373);
            rowSwatches.addView(tip);
            return;
        }
        int size = (int) (28 * getResources().getDisplayMetrics().density + 0.5f);
        int margin = (int) (4 * getResources().getDisplayMetrics().density + 0.5f);
        for (int color : colors) {
            View swatch = new View(this);
            GradientDrawable d = new GradientDrawable();
            d.setColor(color);
            d.setCornerRadius(size / 2f);
            swatch.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(0, 0, margin, 0);
            rowSwatches.addView(swatch, lp);
        }
    }

    private void setupMenus() {
        tabMain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectMenu(0);
            }
        });
        tabAppearance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectMenu(1);
            }
        });
        tabEffects.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectMenu(2);
            }
        });
        tabParticles.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectMenu(3);
            }
        });
        tabPosition.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectMenu(4);
            }
        });
    }

    private void selectMenu(int index) {
        panelMain.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        panelAppearance.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        panelEffects.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        panelParticles.setVisibility(index == 3 ? View.VISIBLE : View.GONE);
        panelPosition.setVisibility(index == 4 ? View.VISIBLE : View.GONE);
        // 「恢复默认参数」「授权悬浮窗权限」只保留在总开关页
        boolean main = index == 0;
        findViewById(R.id.btn_reset).setVisibility(main ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_overlay_permission).setVisibility(main ? View.VISIBLE : View.GONE);
        styleMenuTab(tabMain, index == 0);
        styleMenuTab(tabAppearance, index == 1);
        styleMenuTab(tabEffects, index == 2);
        styleMenuTab(tabParticles, index == 3);
        styleMenuTab(tabPosition, index == 4);
    }

    private static void styleMenuTab(TextView tab, boolean active) {
        tab.setBackgroundResource(active
                ? R.drawable.bg_nav_selected : android.R.color.transparent);
        tab.setTextColor(active ? 0xFF08344A : 0xFF5E7480);
    }

    private void bindActions() {
        findViewById(R.id.btn_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        findViewById(R.id.btn_reset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetDefaults();
            }
        });
        findViewById(R.id.btn_overlay_permission)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            Intent intent = new Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        } catch (Throwable t) {
                            try {
                                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
                            } catch (Throwable t2) {
                                Toast.makeText(SettingsActivity.this,
                                        "请在系统设置中允许本应用显示悬浮窗",
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    }
                });
        cbEnable.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                setControlsEnabled(isChecked);
            }
        });
        cbSprite.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                tvSpritePath.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                etSpritePath.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                updateSpriteColorVisibility();
            }
        });
        cbSpriteColorCustom.setOnCheckedChangeListener(
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        updateSpriteColorVisibility();
                    }
                });
        setupSpriteColorPicker();
    }

    /** 色盘取色：选中后更新内存色值 + 预览 hex */
    private void setupSpriteColorPicker() {
        if (colorPicker == null) {
            return;
        }
        colorPicker.setOnColorChangedListener(new ColorPickerView.OnColorChangedListener() {
            @Override
            public void onColorChanged(int argb) {
                currentSpriteColor = argb | 0xFF000000;
                updateSpriteColorPreview();
            }
        });
    }

    /** 勾选「自定义颜色」：长条显示所选单色 + hex 文字 */
    private void updateSpriteColorPreview() {
        if (colorFlowBar == null) {
            return;
        }
        int argb = currentSpriteColor & 0x00FFFFFF;
        String hex = String.format("#%06X", argb);
        colorFlowBar.setSingleColor(argb, hex);
    }

    /** 不勾选「自定义颜色」：长条显示横向流动彩虹，不显示文字 */
    private void updateSpriteColorGradientPreview() {
        if (colorFlowBar == null) {
            return;
        }
        colorFlowBar.setFlowColors(previewGradientColors());
    }

    /** 解析 #RRGGBB / #AARRGGBB / RRGGBB 十六进制色值，失败返回默认值 */
    private static int parseHexColor(String raw, int def) {
        if (raw == null) {
            return def;
        }
        String s = raw.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        try {
            if (s.length() == 6) {
                return 0xFF000000 | (int) Long.parseLong(s, 16);
            }
            if (s.length() == 8) {
                return (int) Long.parseLong(s, 16);
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    /**
     * 根据「自定义粒子颜色」勾选状态切换色盘：
     * 勾选 = 取色器模式（HSV 选色）；不勾选 = 渐变预览模式
     * （流光彩虹 + 呼吸，模拟粒子默认配色，与歌词字幕一致）。
     */
    private void updateSpriteColorVisibility() {
        boolean custom = cbSpriteColorCustom != null
                && cbSpriteColorCustom.isChecked();
        // 颜色预览长条：两种状态都显示
        if (custom) {
            updateSpriteColorPreview();      // 单色 + hex 文字
        } else {
            updateSpriteColorGradientPreview(); // 流动彩虹，无文字
        }
        if (colorPicker == null) {
            return;
        }
        if (custom) {
            colorPicker.setVisibility(View.VISIBLE);
            colorPicker.setPickerMode();
            colorPicker.setColor(currentSpriteColor);
        } else {
            colorPicker.setVisibility(View.VISIBLE);
            // 用当前配置的歌词渐变参数做预览：颜色数组 + 流光速度 + 呼吸幅度/周期
            colorPicker.setPreview(previewGradientColors(),
                    currentFlowSpeed(), currentBreathRange(), currentBreathPeriod());
        }
    }

    /** 当前渐变色数组（colorsRaw 解析失败则用默认彩虹） */
    private int[] previewGradientColors() {
        try {
            int[] parsed = Config.parseColors(colorRawValue());
            if (parsed != null && parsed.length >= 2) {
                return parsed;
            }
        } catch (Throwable ignored) {
        }
        return Config.parseColors(Config.DEFAULT_COLORS);
    }

    private String colorRawValue() {
        try {
            android.widget.EditText et = findViewById(R.id.et_colors);
            return et == null ? Config.DEFAULT_COLORS
                    : et.getText().toString().trim();
        } catch (Throwable t) {
            return Config.DEFAULT_COLORS;
        }
    }

    private int currentFlowSpeed() {
        try {
            SeekBar sb = findViewById(R.id.sb_flow);
            return sb != null ? sb.getProgress() : 80;
        } catch (Throwable t) {
            return 80;
        }
    }

    private int currentBreathRange() {
        try {
            SeekBar sb = findViewById(R.id.sb_breath);
            return sb != null ? sb.getProgress() : 40;
        } catch (Throwable t) {
            return 40;
        }
    }

    private int currentBreathPeriod() {
        try {
            SeekBar sb = findViewById(R.id.sb_period);
            return sb != null ? 800 + sb.getProgress() * 100 : 2600;
        } catch (Throwable t) {
            return 2600;
        }
    }

    private void setControlsEnabled(boolean enabled) {
        int[] ids = {R.id.cb_own, R.id.cb_desktop, R.id.cb_status,
                R.id.tv_overlay_x, R.id.tv_overlay_y,
                R.id.sb_overlay_x, R.id.sb_overlay_y,
                R.id.sb_flow, R.id.sb_breath,
                R.id.sb_period, R.id.et_colors, R.id.sp_warp,
                R.id.sb_warp_amp, R.id.sb_warp_freq, R.id.sb_warp_speed,
                R.id.et_flow, R.id.et_breath, R.id.et_period,
                R.id.et_warp_amp, R.id.et_warp_freq, R.id.et_warp_speed,
                R.id.cb_dissolve, R.id.sb_dissolve_step, R.id.sb_dissolve_life,
                R.id.sb_dissolve_rise, R.id.sb_dissolve_spread, R.id.sb_dissolve_height,
                R.id.sb_dissolve_size, R.id.cb_burst,
                R.id.cb_radial, R.id.tv_radial_life, R.id.tv_radial_speed,
                R.id.tv_radial_spread, R.id.tv_radial_size,
                R.id.sb_radial_life, R.id.sb_radial_speed,
                R.id.sb_radial_spread, R.id.sb_radial_size,
                R.id.et_radial_life, R.id.et_radial_speed,
                R.id.et_radial_spread, R.id.et_radial_size,
                R.id.tv_burst_interval, R.id.tv_burst_advance,
                R.id.sb_burst_interval, R.id.sb_burst_advance,
                R.id.et_burst_interval, R.id.et_burst_advance,
                R.id.tv_burst_header,
                R.id.tv_burst_algorithm, R.id.sp_burst_algorithm,
                R.id.tv_burst_speed, R.id.tv_burst_life,
                R.id.tv_burst_size, R.id.tv_burst_gravity, R.id.tv_burst_drag,
                R.id.sb_burst_speed, R.id.sb_burst_life,
                R.id.sb_burst_size, R.id.sb_burst_gravity, R.id.sb_burst_drag,
                R.id.et_burst_speed, R.id.et_burst_life,
                R.id.et_burst_size, R.id.et_burst_gravity, R.id.et_burst_drag,
                R.id.tv_max_particles, R.id.sb_max_particles, R.id.et_max_particles,
                R.id.cb_follow_font, R.id.tv_font_size, R.id.sb_font_size,
                R.id.et_dissolve_step, R.id.et_dissolve_life, R.id.et_dissolve_rise,
                R.id.et_dissolve_spread, R.id.et_dissolve_height, R.id.et_dissolve_size,
                R.id.et_font_size, R.id.et_overlay_x, R.id.et_overlay_y};
        for (int id : ids) {
            View view = findViewById(id);
            if (view != null) {
                view.setEnabled(enabled);
            }
        }
    }

    // ---------------- 读取 / 保存 ----------------

    private void load() {
        Map<String, String> v = ConfigStore.load(this);
        cbEnable.setChecked(!"false".equals(v.get(Config.KEY_ENABLED)));
        cbBootAutostart.setChecked(!"false".equals(v.get(Config.KEY_BOOT_AUTOSTART)));
        cbOwn.setChecked(!"false".equals(v.get(Config.KEY_OWN_OVERLAY)));
        cbHideOriginal.setChecked(!"false".equals(v.get(Config.KEY_HIDE_ORIGINAL)));
        cbDesktop.setChecked(!"false".equals(v.get(Config.KEY_DESKTOP)));
        cbStatus.setChecked(!"false".equals(v.get(Config.KEY_STATUS)));
        sbFlow.setProgress(intOf(v.get(Config.KEY_FLOW_SPEED), 80));
        sbBreath.setProgress(intOf(v.get(Config.KEY_BREATH_RANGE), 40));
        sbPeriod.setProgress((intOf(v.get(Config.KEY_BREATH_PERIOD), 2600) - 800) / 100);
        etColors.setText(v.get(Config.KEY_COLORS));
        spWarp.setSelection(intOf(v.get(Config.KEY_WARP_EFFECT), Config.WARP_HEAT), false);
        sbWarpAmp.setProgress(intOf(v.get(Config.KEY_WARP_AMP), 3));
        sbWarpFreq.setProgress(intOf(v.get(Config.KEY_WARP_FREQ), 9));
        sbWarpSpeed.setProgress(intOf(v.get(Config.KEY_WARP_SPEED), 12));
        cbDissolve.setChecked(!"false".equals(v.get(Config.KEY_DISSOLVE)));
        cbBurst.setChecked(!"false".equals(v.get(Config.KEY_BURST)));
        cbRadial.setChecked(!"false".equals(v.get(Config.KEY_RADIAL)));
        spBurstAlgorithm.setSelection(clampInt(
                intOf(v.get(Config.KEY_BURST_ALGORITHM), Config.BURST_ALGO_SPHERE),
                Config.BURST_ALGO_SPHERE, Config.BURST_ALGO_SPIRAL), false);
        int shapeId = clampInt(
                intOf(v.get(Config.KEY_PARTICLE_SHAPE), Config.PARTICLE_SHAPE_CIRCLE),
                Config.PARTICLE_SHAPE_CIRCLE, Config.PARTICLE_SHAPE_RANDOM);
        spParticleShape.setSelection(indexOfShape(shapeId), false);
        cbFollowFont.setChecked(!"false".equals(v.get(Config.KEY_FOLLOW_SYSTEM_FONT)));
        cbTouch.setChecked(!"false".equals(v.get(Config.KEY_TOUCH_REACT)));
        cbParticleSpin.setChecked(!"false".equals(v.get(Config.KEY_PARTICLE_SPIN)));
        cbParticle3d.setChecked("true".equals(v.get(Config.KEY_PARTICLE_3D)));
        cbParticleTrail.setChecked("true".equals(v.get(Config.KEY_PARTICLE_TRAIL)));
        cbSubLyric.setChecked("true".equals(v.get(Config.KEY_SUB_LYRIC)));
        layoutSubGap.setVisibility(cbSubLyric.isChecked() ? View.VISIBLE : View.GONE);
        int subGap = raw(v, Config.KEY_SUB_LYRIC_GAP);
        if (subGap < 0) {
            subGap = 5;
        }
        sbSubGap.setProgress(Math.max(0, Math.min(subGap, sbSubGap.getMax())));
        // 高刷新率
        cbFrameRate.setChecked(!"false".equals(v.get(Config.KEY_FRAME_RATE_ENABLED)));
        int fps = raw(v, Config.KEY_FRAME_RATE);
        if (fps == -1) {
            fps = 120;
        }
        if (fps != 0 && fps != 60 && fps != 90 && fps != 120) {
            fps = 120;
        }
        rgFrameRate.check(fps == 0 ? R.id.rb_fps_unlimited
                : (fps == 60 ? R.id.rb_fps_60
                : (fps == 90 ? R.id.rb_fps_90 : R.id.rb_fps_120)));
        rgFrameRate.setVisibility(cbFrameRate.isChecked() ? View.VISIBLE : View.GONE);
        cbTiltLyric.setChecked("true".equals(v.get(Config.KEY_TILT_LYRIC)));
        cbNiguang.setChecked("true".equals(v.get(Config.KEY_ALBUM_THEME)));
        cbEdgeFade.setChecked(!"false".equals(v.get(Config.KEY_EDGE_FADE)));
        cbLineDissolve.setChecked(!"false".equals(v.get(Config.KEY_LINE_DISSOLVE)));
        layoutTiltAmount.setVisibility(cbTiltLyric.isChecked() ? View.VISIBLE : View.GONE);
        int tiltAmt = raw(v, Config.KEY_TILT_AMOUNT);
        if (tiltAmt < 0) {
            tiltAmt = 100;
        }
        sbTiltAmount.setProgress(Math.max(0, Math.min(tiltAmt, sbTiltAmount.getMax())));
        tvTiltAmount.setText(getString(R.string.tilt_amount_n,
                Math.max(0, sbTiltAmount.getProgress())));
        int tiltRet = raw(v, Config.KEY_TILT_RETURN);
        if (tiltRet < 0) {
            tiltRet = 450;
        }
        sbTiltReturn.setProgress(Math.max(80, Math.min(tiltRet, sbTiltReturn.getMax())));
        tvTiltReturn.setText(getString(R.string.tilt_return_n,
                Math.max(80, sbTiltReturn.getProgress())));
        tvSubGap.setText(getString(R.string.sub_lyric_gap_n, Math.max(0, sbSubGap.getProgress())));
        layoutTrail.setVisibility(cbParticleTrail.isChecked() ? View.VISIBLE : View.GONE);
        int tLen = intOf(v.get(Config.KEY_TRAIL_LENGTH), 40);
        sbTrailLength.setProgress(Math.max(0, Math.min(tLen, sbTrailLength.getMax())));
        tvTrailLength.setText(getString(R.string.trail_length_n, Math.max(0, sbTrailLength.getProgress())));
        int tDur = intOf(v.get(Config.KEY_TRAIL_DURATION), 160);
        sbTrailDuration.setProgress(Math.max(0, Math.min(tDur, sbTrailDuration.getMax())));
        tvTrailDuration.setText(getString(R.string.trail_duration_n, Math.max(0, sbTrailDuration.getProgress())));
        int tOpa = intOf(v.get(Config.KEY_TRAIL_OPACITY), 60);
        sbTrailOpacity.setProgress(Math.max(0, Math.min(tOpa, sbTrailOpacity.getMax())));
        tvTrailOpacity.setText(getString(R.string.trail_opacity_n, Math.max(0, sbTrailOpacity.getProgress())));
        cbSprite.setChecked(!"false".equals(v.get(Config.KEY_PARTICLE_SPRITE_ENABLED)));
        etSpritePath.setText(v.get(Config.KEY_PARTICLE_SPRITE));
        tvSpritePath.setVisibility(cbSprite.isChecked() ? View.VISIBLE : View.GONE);
        etSpritePath.setVisibility(cbSprite.isChecked() ? View.VISIBLE : View.GONE);
        cbSpriteColorCustom.setChecked(!"false".equals(v.get(Config.KEY_SPRITE_COLOR_CUSTOM)));
        currentSpriteColor = 0xFF000000
                | (0x00FFFFFF & parseHexColor(v.get(Config.KEY_SPRITE_COLOR), 0xFFFFFF));
        if (colorPicker != null) {
            colorPicker.setColor(currentSpriteColor);
        }
        updateSpriteColorPreview();
        etSpriteSize.setText(v.get(Config.KEY_PARTICLE_SPRITE_SIZE));
        updateSpriteColorVisibility();
        sbFontSize.setProgress(intOf(v.get(Config.KEY_FONT_SIZE), 22) - 12);
        sbDissolveStep.setProgress(stepToProgress(intOf(v.get(Config.KEY_DISSOLVE_STEP), 2)));
        sbDissolveLife.setProgress(intOf(v.get(Config.KEY_DISSOLVE_LIFE), 18) - 3);
        sbDissolveRise.setProgress(intOf(v.get(Config.KEY_DISSOLVE_RISE), 60));
        sbDissolveSpread.setProgress(intOf(v.get(Config.KEY_DISSOLVE_SPREAD), 42));
        sbDissolveHeight.setProgress(intOf(v.get(Config.KEY_DISSOLVE_HEIGHT), 90) - 10);
        sbDissolveSize.setProgress(intOf(v.get(Config.KEY_DISSOLVE_SIZE), 26) - 6);
        sbOverlayX.setProgress(intOf(v.get(Config.KEY_OVERLAY_X), 50));
        sbOverlayY.setProgress(intOf(v.get(Config.KEY_OVERLAY_Y), 62));
        sbRadialLife.setProgress(intOf(v.get(Config.KEY_RADIAL_LIFE), 14) - 3);
        sbRadialSpeed.setProgress(intOf(v.get(Config.KEY_RADIAL_SPEED), 140));
        sbRadialSpread.setProgress(intOf(v.get(Config.KEY_RADIAL_SPREAD), 60));
        sbRadialSize.setProgress(intOf(v.get(Config.KEY_RADIAL_SIZE), 40) - 6);
        int fallbackSpeed = Math.round(intOf(v.get(Config.KEY_RADIAL_SPEED), 140)
                * 2.2f + intOf(v.get(Config.KEY_RADIAL_SPREAD), 60) * 1.1f);
        sbBurstSpeed.setProgress(intOf(v.get(Config.KEY_BURST_SPEED), fallbackSpeed));
        sbBurstLife.setProgress(intOf(v.get(Config.KEY_BURST_LIFE),
                intOf(v.get(Config.KEY_RADIAL_LIFE), 14)) - 3);
        sbBurstSize.setProgress(intOf(v.get(Config.KEY_BURST_SIZE),
                intOf(v.get(Config.KEY_RADIAL_SIZE), 40)) - 6);
        sbBurstGravity.setProgress(intOf(v.get(Config.KEY_BURST_GRAVITY), 150));
        sbBurstDrag.setProgress(intOf(v.get(Config.KEY_BURST_DRAG), 35));
        sbBurstDensity.setProgress(intOf(v.get(Config.KEY_BURST_DENSITY), 10) - 1);
        sbBurstInterval.setProgress(intOf(v.get(Config.KEY_BURST_INTERVAL), 330));
        sbBurstAdvance.setProgress(intOf(v.get(Config.KEY_BURST_ADVANCE), 100));
        sbMaxParticles.setProgress(intOf(v.get(Config.KEY_MAX_PARTICLES), 1600));
        int coresVal = intOf(v.get(Config.KEY_PARTICLE_CORES), 2);
        sbParticleCores.setProgress(Math.max(1, Math.min(coresVal, sbParticleCores.getMax())));
        tvParticleCores.setText(getString(R.string.particle_cores_n,
                Math.max(1, sbParticleCores.getProgress())));
        cbWind.setChecked("true".equals(v.get(Config.KEY_WIND)));
        int windSpeed = intOf(v.get(Config.KEY_WIND_SPEED), 30);
        sbWindSpeed.setProgress(Math.max(0, Math.min(windSpeed, sbWindSpeed.getMax())));
        tvWindSpeed.setText(getString(R.string.wind_speed_n, Math.max(0, sbWindSpeed.getProgress())));
        int windAngle = intOf(v.get(Config.KEY_WIND_ANGLE), 0);
        sbWindAngle.setProgress(Math.max(0, Math.min(windAngle, sbWindAngle.getMax())));
        tvWindAngle.setText(getString(R.string.wind_angle_n, Math.max(0, sbWindAngle.getProgress())));
        if (windPreview != null) {
            windPreview.setAngle(Math.max(0, sbWindAngle.getProgress()));
        }
        cbParticleSeparate.setChecked("true".equals(v.get(Config.KEY_PARTICLE_SEPARATE)));
        layoutParticlePos.setVisibility(cbParticleSeparate.isChecked() ? View.VISIBLE : View.GONE);
        int ppx = intOf(v.get(Config.KEY_PARTICLE_PX), 50);
        sbParticlePx.setProgress(Math.max(0, Math.min(ppx, sbParticlePx.getMax())));
        tvParticlePx.setText(getString(R.string.particle_px_n, Math.max(0, sbParticlePx.getProgress())));
        int ppy = intOf(v.get(Config.KEY_PARTICLE_PY), 50);
        sbParticlePy.setProgress(Math.max(0, Math.min(ppy, sbParticlePy.getMax())));
        tvParticlePy.setText(getString(R.string.particle_py_n, Math.max(0, sbParticlePy.getProgress())));
        swBurstSync.setChecked(intOf(v.get(Config.KEY_BURST_SYNC),
                Config.BURST_SYNC_OFF) == Config.BURST_SYNC_ON);

        setParticleModeUi();
        setWarpControlsEnabled(spWarp.getSelectedItemPosition() != Config.WARP_OFF);
        setControlsEnabled(cbEnable.isChecked());
        restoreCustomSliders(v);
        refreshLabels();
        restoreCustomValues(v);
        refreshSwatches(etColors.getText().toString());
        refreshPreview();
    }

    private void restoreCustomSliders(Map<String, String> v) {
        boostSlider(sbFlow, raw(v, Config.KEY_FLOW_SPEED), 1, 0);
        boostSlider(sbBreath, raw(v, Config.KEY_BREATH_RANGE), 1, 0);
        boostSlider(sbPeriod, raw(v, Config.KEY_BREATH_PERIOD), 100, -8);
        boostSlider(sbWarpAmp, raw(v, Config.KEY_WARP_AMP), 1, 0);
        boostSlider(sbWarpFreq, raw(v, Config.KEY_WARP_FREQ), 1, 0);
        boostSlider(sbWarpSpeed, raw(v, Config.KEY_WARP_SPEED), 1, 0);
        boostSlider(sbDissolveLife, raw(v, Config.KEY_DISSOLVE_LIFE), 1, -3);
        boostSlider(sbDissolveRise, raw(v, Config.KEY_DISSOLVE_RISE), 1, 0);
        boostSlider(sbDissolveSpread, raw(v, Config.KEY_DISSOLVE_SPREAD), 1, 0);
        boostSlider(sbDissolveHeight, raw(v, Config.KEY_DISSOLVE_HEIGHT), 1, -10);
        boostSlider(sbDissolveSize, raw(v, Config.KEY_DISSOLVE_SIZE), 1, -6);
        boostSlider(sbFontSize, raw(v, Config.KEY_FONT_SIZE), 1, -12);
        boostSlider(sbOverlayX, raw(v, Config.KEY_OVERLAY_X), 1, 0);
        boostSlider(sbOverlayY, raw(v, Config.KEY_OVERLAY_Y), 1, 0);
        boostSlider(sbRadialLife, raw(v, Config.KEY_RADIAL_LIFE), 1, -3);
        boostSlider(sbRadialSpeed, raw(v, Config.KEY_RADIAL_SPEED), 1, 0);
        boostSlider(sbRadialSpread, raw(v, Config.KEY_RADIAL_SPREAD), 1, 0);
        boostSlider(sbRadialSize, raw(v, Config.KEY_RADIAL_SIZE), 1, -6);
        boostSlider(sbBurstSpeed, raw(v, Config.KEY_BURST_SPEED), 1, 0);
        boostSlider(sbBurstLife, raw(v, Config.KEY_BURST_LIFE), 1, -3);
        boostSlider(sbBurstSize, raw(v, Config.KEY_BURST_SIZE), 1, -6);
        boostSlider(sbBurstGravity, raw(v, Config.KEY_BURST_GRAVITY), 1, 0);
        boostSlider(sbBurstDrag, raw(v, Config.KEY_BURST_DRAG), 1, 0);
        boostSlider(sbBurstDensity, raw(v, Config.KEY_BURST_DENSITY), 1, -1);
        boostSlider(sbBurstInterval, raw(v, Config.KEY_BURST_INTERVAL), 1, 0);
        boostSlider(sbBurstAdvance, raw(v, Config.KEY_BURST_ADVANCE), 1, 0);
        boostSlider(sbMaxParticles, raw(v, Config.KEY_MAX_PARTICLES), 1, 0);
    }

    private static int raw(Map<String, String> v, String key) {
        try {
            return Integer.parseInt(v.get(key));
        } catch (Throwable t) {
            return -1;
        }
    }

    private static void boostSlider(SeekBar sb, int rawValue, int divide, int offset) {
        if (sb == null || rawValue < 0 || divide <= 0) {
            return;
        }
        int progress = rawValue / divide + offset;
        boolean overflow = progress > sb.getMax();
        if (progress > sb.getMax()) {
            sb.setMax(progress);
        }
        if (progress >= 0) {
            sb.setProgress(progress);
        }
        tintSlider(sb, overflow);
    }

    private static void tintSlider(SeekBar sb, boolean overflow) {
        if (sb == null) {
            return;
        }
        sb.setProgressTintList(ColorStateList.valueOf(
                overflow ? 0xFFFF4D6D : 0xFF4CC9F0));
        sb.setSecondaryProgressTintList(ColorStateList.valueOf(
                overflow ? 0xFF4CC9F0 : 0xFFD7DCE5));
    }

    /** 超出滑块范围的自定义值，加载后要显示输入框里的真实值。 */
    private void restoreCustomValues(Map<String, String> v) {
        showIfBeyond(etFlow, v.get(Config.KEY_FLOW_SPEED), sbFlow.getMax(), 1);
        showIfBeyond(etBreath, v.get(Config.KEY_BREATH_RANGE), sbBreath.getMax(), 1);
        showIfBeyond(etPeriod, v.get(Config.KEY_BREATH_PERIOD),
                800 + sbPeriod.getMax() * 100, 1);
        showIfBeyond(etWarpAmp, v.get(Config.KEY_WARP_AMP), sbWarpAmp.getMax(), 1);
        showIfBeyond(etWarpFreq, v.get(Config.KEY_WARP_FREQ), sbWarpFreq.getMax(), 100);
        showIfBeyond(etWarpSpeed, v.get(Config.KEY_WARP_SPEED), sbWarpSpeed.getMax(), 10);
        showIfBeyond(etDissolveStep, v.get(Config.KEY_DISSOLVE_STEP), 8, 1);
        showIfBeyond(etDissolveLife, v.get(Config.KEY_DISSOLVE_LIFE),
                3 + sbDissolveLife.getMax(), 10);
        showIfBeyond(etDissolveRise, v.get(Config.KEY_DISSOLVE_RISE),
                sbDissolveRise.getMax(), 1);
        showIfBeyond(etDissolveSpread, v.get(Config.KEY_DISSOLVE_SPREAD),
                sbDissolveSpread.getMax(), 1);
        showIfBeyond(etDissolveHeight, v.get(Config.KEY_DISSOLVE_HEIGHT),
                10 + sbDissolveHeight.getMax(), 1);
        showIfBeyond(etDissolveSize, v.get(Config.KEY_DISSOLVE_SIZE),
                6 + sbDissolveSize.getMax(), 10);
        showIfBeyond(etFontSize, v.get(Config.KEY_FONT_SIZE), 12 + sbFontSize.getMax(), 1);
        showIfBeyond(etOverlayX, v.get(Config.KEY_OVERLAY_X), sbOverlayX.getMax(), 1);
        showIfBeyond(etOverlayY, v.get(Config.KEY_OVERLAY_Y), sbOverlayY.getMax(), 1);
        showIfBeyond(etRadialLife, v.get(Config.KEY_RADIAL_LIFE),
                3 + sbRadialLife.getMax(), 10);
        showIfBeyond(etRadialSpeed, v.get(Config.KEY_RADIAL_SPEED),
                sbRadialSpeed.getMax(), 1);
        showIfBeyond(etRadialSpread, v.get(Config.KEY_RADIAL_SPREAD),
                sbRadialSpread.getMax(), 1);
        showIfBeyond(etRadialSize, v.get(Config.KEY_RADIAL_SIZE),
                6 + sbRadialSize.getMax(), 10);
        showIfBeyond(etBurstSpeed, v.get(Config.KEY_BURST_SPEED),
                sbBurstSpeed.getMax(), 1);
        showIfBeyond(etBurstLife, v.get(Config.KEY_BURST_LIFE),
                3 + sbBurstLife.getMax(), 10);
        showIfBeyond(etBurstSize, v.get(Config.KEY_BURST_SIZE),
                6 + sbBurstSize.getMax(), 10);
        showIfBeyond(etBurstGravity, v.get(Config.KEY_BURST_GRAVITY),
                sbBurstGravity.getMax(), 1);
        showIfBeyond(etBurstDrag, v.get(Config.KEY_BURST_DRAG),
                sbBurstDrag.getMax(), 1);
        showIfBeyond(etBurstDensity, v.get(Config.KEY_BURST_DENSITY),
                1 + sbBurstDensity.getMax(), 1);
        showIfBeyond(etBurstInterval, v.get(Config.KEY_BURST_INTERVAL),
                sbBurstInterval.getMax(), 1);
        showIfBeyond(etBurstAdvance, v.get(Config.KEY_BURST_ADVANCE),
                sbBurstAdvance.getMax(), 1);
        showIfBeyond(etMaxParticles, v.get(Config.KEY_MAX_PARTICLES),
                sbMaxParticles.getMax(), 1);
    }

    private void showIfBeyond(EditText et, String raw, int rawMax, int scale) {
        if (et == null || raw == null) {
            return;
        }
        double rawValue;
        try {
            rawValue = Double.parseDouble(raw);
        } catch (Throwable t) {
            return;
        }
        if (rawValue > rawMax) {
            double display = rawValue / scale;
            String text;
            if (display == Math.rint(display)) {
                text = String.valueOf((long) display);
            } else {
                text = String.format(java.util.Locale.US, "%.2f", display);
            }
            setProgrammaticText(et, text);
            editedTexts.add(et);
        }
    }

    /** 滑块不会主动触发 onChange，手动把文案刷一遍 */
    private void refreshLabels() {
        setProgrammaticText(etFlow, String.valueOf(sbFlow.getProgress()));
        setProgrammaticText(etBreath, String.valueOf(sbBreath.getProgress()));
        setProgrammaticText(etPeriod, String.valueOf(800 + sbPeriod.getProgress() * 100));
        setProgrammaticText(etWarpAmp, String.valueOf(sbWarpAmp.getProgress()));
        setProgrammaticText(etWarpFreq, String.format(java.util.Locale.US, "%.2f",
                sbWarpFreq.getProgress() / 100f));
        setProgrammaticText(etWarpSpeed, String.format(java.util.Locale.US, "%.1f",
                sbWarpSpeed.getProgress() / 10f));
        setProgrammaticText(etDissolveStep, String.valueOf(progressToStep(sbDissolveStep.getProgress())));
        setProgrammaticText(etDissolveLife, String.format(java.util.Locale.US, "%.1f",
                0.3f + sbDissolveLife.getProgress() * 0.1f));
        setProgrammaticText(etDissolveRise, String.valueOf(sbDissolveRise.getProgress()));
        setProgrammaticText(etDissolveSpread, String.valueOf(sbDissolveSpread.getProgress()));
        setProgrammaticText(etDissolveHeight, String.valueOf(10 + sbDissolveHeight.getProgress()));
        setProgrammaticText(etDissolveSize, String.format(java.util.Locale.US, "%.1f",
                0.6f + sbDissolveSize.getProgress() * 0.1f));
        setProgrammaticText(etFontSize, String.valueOf(12 + sbFontSize.getProgress()));
        setProgrammaticText(etOverlayX, String.valueOf(sbOverlayX.getProgress()));
        setProgrammaticText(etOverlayY, String.valueOf(sbOverlayY.getProgress()));
        setProgrammaticText(etRadialLife, String.format(java.util.Locale.US, "%.1f",
                0.3f + sbRadialLife.getProgress() * 0.1f));
        setProgrammaticText(etRadialSpeed, String.valueOf(sbRadialSpeed.getProgress()));
        setProgrammaticText(etRadialSpread, String.valueOf(sbRadialSpread.getProgress()));
        setProgrammaticText(etRadialSize, String.format(java.util.Locale.US, "%.1f",
                0.6f + sbRadialSize.getProgress() * 0.1f));
        setProgrammaticText(etBurstSpeed, String.valueOf(sbBurstSpeed.getProgress()));
        setProgrammaticText(etBurstLife, String.format(java.util.Locale.US, "%.1f",
                0.3f + sbBurstLife.getProgress() * 0.1f));
        setProgrammaticText(etBurstSize, String.format(java.util.Locale.US, "%.1f",
                0.6f + sbBurstSize.getProgress() * 0.1f));
        setProgrammaticText(etBurstGravity, String.valueOf(sbBurstGravity.getProgress()));
        setProgrammaticText(etBurstDrag, String.valueOf(sbBurstDrag.getProgress()));
        setProgrammaticText(etBurstDensity, String.valueOf(1 + sbBurstDensity.getProgress()));
        setProgrammaticText(etBurstInterval, String.valueOf(sbBurstInterval.getProgress()));
        setProgrammaticText(etBurstAdvance, String.valueOf(sbBurstAdvance.getProgress()));
        setProgrammaticText(etMaxParticles, String.valueOf(sbMaxParticles.getProgress()));
        tvRadialLife.setText(getString(R.string.radial_life) + "：" +
                String.format(java.util.Locale.US, "%.1f",
                0.3f + sbRadialLife.getProgress() * 0.1f) + " s");
        tvRadialSpeed.setText(getString(R.string.radial_speed) + "：" +
                sbRadialSpeed.getProgress() + " px/s");
        tvRadialSpread.setText(getString(R.string.radial_spread) + "：" +
                sbRadialSpread.getProgress());
        tvRadialSize.setText(getString(R.string.radial_size) + "：" +
                String.format(java.util.Locale.US, "%.1f",
                0.6f + sbRadialSize.getProgress() * 0.1f) + " px");
        tvBurstSpeed.setText(getString(R.string.burst_speed) + "：" +
                sbBurstSpeed.getProgress() + " px/s");
        tvBurstLife.setText(getString(R.string.burst_life) + "：" +
                String.format(java.util.Locale.US, "%.1f",
                0.3f + sbBurstLife.getProgress() * 0.1f) + " s");
        tvBurstSize.setText(getString(R.string.burst_size) + "：" +
                String.format(java.util.Locale.US, "%.1f",
                0.6f + sbBurstSize.getProgress() * 0.1f) + " px");
        tvBurstGravity.setText(getString(R.string.burst_gravity) + "：" +
                sbBurstGravity.getProgress() + " px/s²");
        tvBurstDensity.setText(getString(R.string.burst_density) + "：" +
                (1 + sbBurstDensity.getProgress()));
        tvBurstDrag.setText(getString(R.string.burst_drag) + "：" +
                sbBurstDrag.getProgress());
        tvBurstInterval.setText(getString(R.string.burst_interval) + "：" +
                sbBurstInterval.getProgress() + " ms");
        tvBurstAdvance.setText(getString(R.string.burst_advance) + "：" +
                sbBurstAdvance.getProgress() + " ms");
        tvMaxParticles.setText(getString(R.string.max_particles) + "：" +
                sbMaxParticles.getProgress());
        tvFontSize.setText(getString(R.string.font_size) + "："
                + (12 + sbFontSize.getProgress()) + " sp");
        tvOverlayX.setText(getString(R.string.overlay_x) + "：" + sbOverlayX.getProgress() + "%");
        tvOverlayY.setText(getString(R.string.overlay_y) + "：" + sbOverlayY.getProgress() + "%");
        tvFlow.setText(getString(R.string.flow_speed) + "：" + sbFlow.getProgress() + " px/s");
        tvBreath.setText(getString(R.string.breath_range) + "：" + sbBreath.getProgress() + "%");
        tvPeriod.setText(getString(R.string.breath_period) + "："
                + (800 + sbPeriod.getProgress() * 100) + " ms");
        tvWarpAmp.setText(getString(R.string.warp_amp) + "：" + sbWarpAmp.getProgress() + " px");
        tvWarpFreq.setText(getString(R.string.warp_freq) + "："
                + String.format(java.util.Locale.US, "%.2f", sbWarpFreq.getProgress() / 100f));
        tvWarpSpeed.setText(getString(R.string.warp_speed) + "："
                + String.format(java.util.Locale.US, "%.1f", sbWarpSpeed.getProgress() / 10f));
        tvDissolveStep.setText(getString(R.string.dissolve_step) + "："
                + densityText(sbDissolveStep.getProgress()));
        tvDissolveLife.setText(getString(R.string.dissolve_life) + "："
                + String.format(java.util.Locale.US, "%.1f",
                0.3f + sbDissolveLife.getProgress() * 0.1f) + " s");
        tvDissolveRise.setText(getString(R.string.dissolve_rise) + "："
                + sbDissolveRise.getProgress() + " px/s");
        tvDissolveSpread.setText(getString(R.string.dissolve_spread) + "："
                + sbDissolveSpread.getProgress() + " px/s");
        tvDissolveHeight.setText(getString(R.string.dissolve_height) + "："
                + (10 + sbDissolveHeight.getProgress()) + " px");
        tvDissolveSize.setText(getString(R.string.dissolve_size) + "："
                + String.format(java.util.Locale.US, "%.1f",
                0.6f + sbDissolveSize.getProgress() * 0.1f) + " px");
    }

    /** 密度滑块：进度 0..7 映射成采样间隔 8..1，进度越大越密 */
    private static int progressToStep(int progress) {
        return 8 - progress;
    }

    private static int stepToProgress(int step) {
        int p = 8 - step;
        return Math.max(0, Math.min(7, p));
    }

    private String densityText(int progress) {
        switch (progress) {
            case 0:
                return "很稀疏";
            case 1:
                return "稀疏";
            case 2:
                return "偏稀";
            case 3:
                return "适中";
            case 4:
                return "偏密";
            case 5:
                return "密集";
            default:
                return "极密";
        }
    }

    /** 粒子模式切换时切换“向上粒子”和“向四周/炸开”两组参数 */
    private void setParticleModeUi() {
        boolean showOld = cbDissolve.isChecked() && !cbBurst.isChecked()
                && !cbRadial.isChecked();
        int[] oldIds = {R.id.tv_dissolve_step, R.id.sb_dissolve_step, R.id.et_dissolve_step,
                R.id.tv_dissolve_life, R.id.sb_dissolve_life, R.id.et_dissolve_life,
                R.id.tv_dissolve_rise, R.id.sb_dissolve_rise, R.id.et_dissolve_rise,
                R.id.tv_dissolve_spread, R.id.sb_dissolve_spread, R.id.et_dissolve_spread,
                R.id.tv_dissolve_height, R.id.sb_dissolve_height, R.id.et_dissolve_height,
                R.id.tv_dissolve_size, R.id.sb_dissolve_size, R.id.et_dissolve_size};
        for (int id : oldIds) {
            View view = findViewById(id);
            if (view != null) {
                view.setVisibility(showOld ? View.VISIBLE : View.GONE);
            }
        }
        int[] radialIds = {R.id.tv_radial_life, R.id.sb_radial_life, R.id.et_radial_life,
                R.id.tv_radial_speed, R.id.sb_radial_speed, R.id.et_radial_speed,
                R.id.tv_radial_spread, R.id.sb_radial_spread, R.id.et_radial_spread,
                R.id.tv_radial_size, R.id.sb_radial_size, R.id.et_radial_size};
        boolean showRadial = cbRadial.isChecked() && !cbBurst.isChecked()
                && !cbDissolve.isChecked();
        for (int id : radialIds) {
            View view = findViewById(id);
            if (view != null) {
                view.setVisibility(showRadial ? View.VISIBLE : View.GONE);
            }
        }
        int[] burstIds = {R.id.tv_burst_header,
                R.id.tv_burst_algorithm, R.id.sp_burst_algorithm,
                R.id.tv_burst_speed, R.id.sb_burst_speed, R.id.et_burst_speed,
                R.id.tv_burst_life, R.id.sb_burst_life, R.id.et_burst_life,
                R.id.tv_burst_size, R.id.sb_burst_size, R.id.et_burst_size,
                R.id.tv_burst_gravity, R.id.sb_burst_gravity, R.id.et_burst_gravity,
                R.id.tv_burst_drag, R.id.sb_burst_drag, R.id.et_burst_drag,
                R.id.tv_burst_density, R.id.sb_burst_density, R.id.et_burst_density,
                R.id.tv_burst_interval, R.id.sb_burst_interval, R.id.et_burst_interval,
                R.id.tv_burst_advance, R.id.sb_burst_advance, R.id.et_burst_advance,
                R.id.tv_max_particles, R.id.sb_max_particles, R.id.et_max_particles};
        boolean showBurst = cbBurst.isChecked() && !cbRadial.isChecked()
                && !cbDissolve.isChecked();
        for (int id : burstIds) {
            View view = findViewById(id);
            if (view != null) {
                view.setVisibility(showBurst ? View.VISIBLE : View.GONE);
            }
        }
    }

    /** 扭曲关闭时，振幅/频率/速度三个滑块一并置灰 */
    private void setWarpControlsEnabled(boolean enabled) {
        sbWarpAmp.setEnabled(enabled);
        sbWarpFreq.setEnabled(enabled);
        sbWarpSpeed.setEnabled(enabled);
    }

    private Map<String, String> collect() {
        Map<String, String> v = new HashMap<>();
        v.put(Config.KEY_ENABLED, String.valueOf(cbEnable.isChecked()));
        v.put(Config.KEY_BOOT_AUTOSTART, String.valueOf(cbBootAutostart.isChecked()));
        v.put(Config.KEY_OWN_OVERLAY, String.valueOf(cbOwn.isChecked()));
        v.put(Config.KEY_HIDE_ORIGINAL, String.valueOf(cbHideOriginal.isChecked()));
        v.put(Config.KEY_OVERLAY_X, String.valueOf(
                editedInt(etOverlayX, sbOverlayX.getProgress())));
        v.put(Config.KEY_OVERLAY_Y, String.valueOf(
                editedInt(etOverlayY, sbOverlayY.getProgress())));
        v.put(Config.KEY_DESKTOP, String.valueOf(cbDesktop.isChecked()));
        v.put(Config.KEY_STATUS, String.valueOf(cbStatus.isChecked()));
        v.put(Config.KEY_FLOW_SPEED, String.valueOf(
                editedInt(etFlow, sbFlow.getProgress())));
        v.put(Config.KEY_BREATH_RANGE, String.valueOf(
                editedInt(etBreath, sbBreath.getProgress())));
        v.put(Config.KEY_BREATH_PERIOD, String.valueOf(
                editedInt(etPeriod, 800 + sbPeriod.getProgress() * 100)));
        v.put(Config.KEY_COLORS, etColors.getText().toString().trim());
        v.put(Config.KEY_WARP_EFFECT, String.valueOf(spWarp.getSelectedItemPosition()));
        v.put(Config.KEY_WARP_AMP, String.valueOf(
                editedInt(etWarpAmp, sbWarpAmp.getProgress())));
        v.put(Config.KEY_WARP_FREQ, String.valueOf(
                editedScaledInt(etWarpFreq, sbWarpFreq.getProgress(), 100)));
        v.put(Config.KEY_WARP_SPEED, String.valueOf(
                editedScaledInt(etWarpSpeed, sbWarpSpeed.getProgress(), 10)));
        v.put(Config.KEY_DISSOLVE, String.valueOf(cbDissolve.isChecked()));
        v.put(Config.KEY_BURST, String.valueOf(cbBurst.isChecked()));
        v.put(Config.KEY_RADIAL, String.valueOf(cbRadial.isChecked()));
        v.put(Config.KEY_FOLLOW_SYSTEM_FONT, String.valueOf(cbFollowFont.isChecked()));
        v.put(Config.KEY_TOUCH_REACT, String.valueOf(cbTouch.isChecked()));
        v.put(Config.KEY_PARTICLE_SPIN, String.valueOf(cbParticleSpin.isChecked()));
        v.put(Config.KEY_PARTICLE_3D, String.valueOf(cbParticle3d.isChecked()));
        v.put(Config.KEY_PARTICLE_TRAIL, String.valueOf(cbParticleTrail.isChecked()));
        v.put(Config.KEY_SUB_LYRIC, String.valueOf(cbSubLyric.isChecked()));
        v.put(Config.KEY_SUB_LYRIC_GAP, String.valueOf(sbSubGap.getProgress()));
        v.put(Config.KEY_FRAME_RATE_ENABLED, String.valueOf(cbFrameRate.isChecked()));
        int fpsSel = rgFrameRate.getCheckedRadioButtonId();
        int fpsOut = fpsSel == R.id.rb_fps_unlimited ? 0
                : (fpsSel == R.id.rb_fps_60 ? 60 : (fpsSel == R.id.rb_fps_90 ? 90 : 120));
        v.put(Config.KEY_FRAME_RATE, String.valueOf(fpsOut));
        v.put(Config.KEY_TILT_LYRIC, String.valueOf(cbTiltLyric.isChecked()));
        v.put(Config.KEY_TILT_AMOUNT, String.valueOf(sbTiltAmount.getProgress()));
        v.put(Config.KEY_TILT_RETURN, String.valueOf(sbTiltReturn.getProgress()));
        v.put(Config.KEY_ALBUM_THEME, String.valueOf(cbNiguang.isChecked()));
        v.put(Config.KEY_ALBUM_MODE, "1");
        v.put(Config.KEY_EDGE_FADE, String.valueOf(cbEdgeFade.isChecked()));
        v.put(Config.KEY_LINE_DISSOLVE, String.valueOf(cbLineDissolve.isChecked()));
        v.put(Config.KEY_TRAIL_LENGTH, String.valueOf(sbTrailLength.getProgress()));
        v.put(Config.KEY_TRAIL_DURATION, String.valueOf(sbTrailDuration.getProgress()));
        v.put(Config.KEY_TRAIL_OPACITY, String.valueOf(sbTrailOpacity.getProgress()));
        v.put(Config.KEY_PARTICLE_SPRITE_ENABLED, String.valueOf(cbSprite.isChecked()));
        v.put(Config.KEY_PARTICLE_SPRITE,
                etSpritePath.getText() == null ? "" : etSpritePath.getText().toString().trim());
        v.put(Config.KEY_SPRITE_COLOR_CUSTOM, String.valueOf(cbSpriteColorCustom.isChecked()));
        v.put(Config.KEY_SPRITE_COLOR, String.format("#%06X", 0x00FFFFFF & currentSpriteColor));
        v.put(Config.KEY_PARTICLE_SPRITE_SIZE,
                etSpriteSize.getText() == null ? "32"
                        : etSpriteSize.getText().toString().trim());
        v.put(Config.KEY_PARTICLE_SHAPE,
                String.valueOf(SHAPE_ORDER[spParticleShape.getSelectedItemPosition()]));
        v.put(Config.KEY_FONT_SIZE, String.valueOf(
                editedInt(etFontSize, 12 + sbFontSize.getProgress())));
        v.put(Config.KEY_DISSOLVE_STEP,
                String.valueOf(editedInt(etDissolveStep,
                        progressToStep(sbDissolveStep.getProgress()))));
        v.put(Config.KEY_DISSOLVE_LIFE, String.valueOf(
                editedScaledInt(etDissolveLife, 3 + sbDissolveLife.getProgress(), 10)));
        v.put(Config.KEY_DISSOLVE_RISE, String.valueOf(
                editedInt(etDissolveRise, sbDissolveRise.getProgress())));
        v.put(Config.KEY_DISSOLVE_SPREAD, String.valueOf(
                editedInt(etDissolveSpread, sbDissolveSpread.getProgress())));
        v.put(Config.KEY_DISSOLVE_HEIGHT, String.valueOf(
                editedInt(etDissolveHeight, 10 + sbDissolveHeight.getProgress())));
        v.put(Config.KEY_DISSOLVE_SIZE, String.valueOf(
                editedScaledInt(etDissolveSize, 6 + sbDissolveSize.getProgress(), 10)));
        v.put(Config.KEY_RADIAL_LIFE, String.valueOf(
                editedScaledInt(etRadialLife, 3 + sbRadialLife.getProgress(), 10)));
        v.put(Config.KEY_RADIAL_SPEED, String.valueOf(
                editedInt(etRadialSpeed, sbRadialSpeed.getProgress())));
        v.put(Config.KEY_RADIAL_SPREAD, String.valueOf(
                editedInt(etRadialSpread, sbRadialSpread.getProgress())));
        v.put(Config.KEY_RADIAL_SIZE, String.valueOf(
                editedScaledInt(etRadialSize, 6 + sbRadialSize.getProgress(), 10)));
        v.put(Config.KEY_BURST_ALGORITHM, String.valueOf(
                spBurstAlgorithm.getSelectedItemPosition()));
        v.put(Config.KEY_BURST_SYNC, String.valueOf(
                swBurstSync.isChecked() ? Config.BURST_SYNC_ON : Config.BURST_SYNC_OFF));
        v.put(Config.KEY_BURST_SPEED, String.valueOf(
                editedInt(etBurstSpeed, sbBurstSpeed.getProgress())));
        v.put(Config.KEY_BURST_LIFE, String.valueOf(
                editedScaledInt(etBurstLife, 3 + sbBurstLife.getProgress(), 10)));
        v.put(Config.KEY_BURST_SIZE, String.valueOf(
                editedScaledInt(etBurstSize, 6 + sbBurstSize.getProgress(), 10)));
        v.put(Config.KEY_BURST_GRAVITY, String.valueOf(
                editedInt(etBurstGravity, sbBurstGravity.getProgress())));
        v.put(Config.KEY_BURST_DRAG, String.valueOf(
                editedInt(etBurstDrag, sbBurstDrag.getProgress())));
        v.put(Config.KEY_BURST_DENSITY, String.valueOf(
                editedInt(etBurstDensity, 1 + sbBurstDensity.getProgress())));
        v.put(Config.KEY_BURST_INTERVAL, String.valueOf(
                editedInt(etBurstInterval, sbBurstInterval.getProgress())));
        v.put(Config.KEY_BURST_ADVANCE, String.valueOf(
                editedInt(etBurstAdvance, sbBurstAdvance.getProgress())));
        v.put(Config.KEY_MAX_PARTICLES, String.valueOf(
                editedInt(etMaxParticles, sbMaxParticles.getProgress())));
        v.put(Config.KEY_PARTICLE_CORES, String.valueOf(
                Math.max(1, sbParticleCores.getProgress())));
        v.put(Config.KEY_WIND, cbWind.isChecked() ? "true" : "false");
        v.put(Config.KEY_WIND_SPEED, String.valueOf(sbWindSpeed.getProgress()));
        v.put(Config.KEY_WIND_ANGLE, String.valueOf(sbWindAngle.getProgress()));
        v.put(Config.KEY_PARTICLE_SEPARATE, cbParticleSeparate.isChecked() ? "true" : "false");
        v.put(Config.KEY_PARTICLE_PX, String.valueOf(sbParticlePx.getProgress()));
        v.put(Config.KEY_PARTICLE_PY, String.valueOf(sbParticlePy.getProgress()));
        return v;
    }

    private void save() {
        refreshLabels();
        if (Config.parseColors(etColors.getText().toString().trim()) == null) {
            Toast.makeText(this, "色值格式有误，已改用默认彩虹配色", Toast.LENGTH_SHORT).show();
        }
        Map<String, String> values = collect();
        boolean tmpOk = ConfigStore.save(this, values);
        // 广播带上补全默认值后的完整配置，宿主音乐软件进程收到即用
        Map<String, String> broadcast = ConfigStore.defaults();
        broadcast.putAll(values);
        LyricBus.sendConfigChanged(this, broadcast);
        DiagLog.put("mode", runningInsideHost() ? "LSPatch(宿主进程)" : "LSPosed(独立进程)");
        // 先读一次值，debugSource 才会记录命中的来源
        Config probe = new Config(prefs());
        probe.enabled();
        DiagLog.put("config_source", probe.debugSource());
        DiagLog.put("tmp_write", tmpOk ? "ok" : "FAILED(仅靠SP)");
        refreshPreview();

        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
    }

    private void resetDefaults() {
        ConfigStore.reset(this);
        LyricBus.sendConfigChanged(this, ConfigStore.defaults());
        editedTexts.clear();
        load();
        Toast.makeText(this, "已恢复默认参数", Toast.LENGTH_SHORT).show();
    }

    private void refreshPreview() {
    }

    /** 当前是否运行在宿主音乐软件进程里（LSPatch 模式），仅用于诊断日志。 */
    private boolean runningInsideHost() {
        try {
            return !Config.PKG.equals(getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }
    private SharedPreferences prefs() {
        return getSharedPreferences(Config.PREF_NAME, MODE_PRIVATE);
    }

    private void bindNumericEdits() {
        bindSeekPair(sbFlow, etFlow, tvFlow, R.string.flow_speed, "direct", " px/s", null);
        bindSeekPair(sbBreath, etBreath, tvBreath, R.string.breath_range, "direct", "%", null);
        bindSeekPair(sbPeriod, etPeriod, tvPeriod, R.string.breath_period, "period", " ms", null);
        bindSeekPair(sbWarpAmp, etWarpAmp, tvWarpAmp, R.string.warp_amp, "direct", " px",
                () -> setWarpControlsEnabled(spWarp.getSelectedItemPosition() != 0));
        bindSeekPair(sbWarpFreq, etWarpFreq, tvWarpFreq, R.string.warp_freq, "hundred", "", null);
        bindSeekPair(sbWarpSpeed, etWarpSpeed, tvWarpSpeed, R.string.warp_speed, "ten", "", null);
        bindSeekPair(sbDissolveStep, etDissolveStep, tvDissolveStep, R.string.dissolve_step,
                "step", "", null);
        bindSeekPair(sbDissolveLife, etDissolveLife, tvDissolveLife, R.string.dissolve_life,
                "life", " s", null);
        bindSeekPair(sbDissolveRise, etDissolveRise, tvDissolveRise, R.string.dissolve_rise,
                "direct", " px/s", null);
        bindSeekPair(sbDissolveSpread, etDissolveSpread, tvDissolveSpread, R.string.dissolve_spread,
                "direct", " px/s", null);
        bindSeekPair(sbDissolveHeight, etDissolveHeight, tvDissolveHeight, R.string.dissolve_height,
                "height", " px", null);
        bindSeekPair(sbDissolveSize, etDissolveSize, tvDissolveSize, R.string.dissolve_size,
                "size", " px", null);
        bindSeekPair(sbFontSize, etFontSize, tvFontSize, R.string.font_size, "font", " sp", null);
        bindSeekPair(sbOverlayX, etOverlayX, tvOverlayX, R.string.overlay_x, "direct", "%", null);
        bindSeekPair(sbOverlayY, etOverlayY, tvOverlayY, R.string.overlay_y, "direct", "%", null);
        bindSeekPair(sbRadialLife, etRadialLife, tvRadialLife, R.string.radial_life,
                "life", " s", null);
        bindSeekPair(sbRadialSpeed, etRadialSpeed, tvRadialSpeed, R.string.radial_speed,
                "direct", " px/s", null);
        bindSeekPair(sbRadialSpread, etRadialSpread, tvRadialSpread, R.string.radial_spread,
                "direct", "", null);
        bindSeekPair(sbRadialSize, etRadialSize, tvRadialSize, R.string.radial_size,
                "size", " px", null);
        bindSeekPair(sbBurstSpeed, etBurstSpeed, tvBurstSpeed, R.string.burst_speed,
                "direct", " px/s", null);
        bindSeekPair(sbBurstLife, etBurstLife, tvBurstLife, R.string.burst_life,
                "life", " s", null);
        bindSeekPair(sbBurstSize, etBurstSize, tvBurstSize, R.string.burst_size,
                "size", " px", null);
        bindSeekPair(sbBurstGravity, etBurstGravity, tvBurstGravity, R.string.burst_gravity,
                "direct", " px/s²", null);
        bindSeekPair(sbBurstDrag, etBurstDrag, tvBurstDrag, R.string.burst_drag,
                "direct", "", null);
        bindSeekPair(sbBurstDensity, etBurstDensity, tvBurstDensity, R.string.burst_density,
                "density", "", null);
        bindSeekPair(sbBurstInterval, etBurstInterval, tvBurstInterval, R.string.burst_interval,
                "direct", " ms", null);
        bindSeekPair(sbBurstAdvance, etBurstAdvance, tvBurstAdvance, R.string.burst_advance,
                "direct", " ms", null);
        bindSeekPair(sbMaxParticles, etMaxParticles, tvMaxParticles, R.string.max_particles,
                "direct", "", null);
    }

    private void setProgrammaticText(EditText et, String value) {
        if (et == null) {
            return;
        }
        if (editedTexts.contains(et)) {
            return;
        }
        programmaticText = true;
        try {
            et.setText(value);
        } finally {
            programmaticText = false;
        }
    }

    private void syncEditOnSeek(EditText et, String value) {
        if (et == null) {
            return;
        }
        editedTexts.remove(et);
        programmaticText = true;
        try {
            et.setText(value);
        } finally {
            programmaticText = false;
        }
    }

    private static String realFromProgress(String kind, int progress) {
        if ("period".equals(kind)) {
            return String.valueOf(800 + progress * 100);
        }
        if ("hundred".equals(kind)) {
            return String.format(java.util.Locale.US, "%.2f", progress / 100f);
        }
        if ("ten".equals(kind)) {
            return String.format(java.util.Locale.US, "%.1f", progress / 10f);
        }
        if ("life".equals(kind)) {
            return String.format(java.util.Locale.US, "%.1f", 0.3f + progress * 0.1f);
        }
        if ("size".equals(kind)) {
            return String.format(java.util.Locale.US, "%.1f", 0.6f + progress * 0.1f);
        }
        if ("step".equals(kind)) {
            return String.valueOf(8 - progress);
        }
        if ("height".equals(kind)) {
            return String.valueOf(10 + progress);
        }
        if ("font".equals(kind)) {
            return String.valueOf(12 + progress);
        }
        if ("density".equals(kind)) {
            return String.valueOf(progress + 1);
        }
        return String.valueOf(progress);
    }

    private String labelText(int labelRes, String kind, String unit, int progress) {
        if ("step".equals(kind)) {
            return getString(labelRes) + "：" + densityText(progress);
        }
        return getString(labelRes) + "：" + realFromProgress(kind, progress)
                + (unit == null ? "" : unit);
    }

    private void bindSeekPair(final SeekBar sb, final EditText et, final TextView tv,
                              final int labelRes, final String kind, final String unit,
                              final Runnable extra) {
        if (sb == null || et == null || tv == null) {
            return;
        }
        final int baseMax = defaultMaxes.containsKey(sb) ? defaultMaxes.get(sb) : sb.getMax();
        sb.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                tv.setText(labelText(labelRes, kind, unit, progress));
                if (fromUser) {
                    syncEditOnSeek(et, realFromProgress(kind, progress));
                }
                tintSlider(bar, progress > baseMax);
                if (extra != null) {
                    extra.run();
                }
            }
        });
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (programmaticText) {
                    return;
                }
                editedTexts.add(et);
                int progress = numericProgress(et, sb.getProgress(), kind);
                boolean overflow = progress > baseMax;
                if (progress > sb.getMax()) {
                    sb.setMax(progress);
                }
                if (progress >= 0) {
                    sb.setProgress(progress);
                }
                tintSlider(sb, overflow);
                tv.setText(labelText(labelRes, kind, unit, sb.getProgress()));
            }
        });
    }

    private int numericProgress(EditText et, int fallback, String kind) {
        String raw = et.getText() == null ? "" : et.getText().toString().trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (Throwable t) {
            return fallback;
        }
        if ("period".equals(kind)) {
            return (int) Math.round(value - 800) / 100;
        }
        if ("hundred".equals(kind)) {
            return (int) Math.round(value * 100);
        }
        if ("ten".equals(kind)) {
            return (int) Math.round(value * 10);
        }
        if ("life".equals(kind)) {
            return (int) Math.round(value * 10) - 3;
        }
        if ("size".equals(kind)) {
            return (int) Math.round(value * 10) - 6;
        }
        if ("step".equals(kind)) {
            return 8 - (int) Math.round(value);
        }
        if ("height".equals(kind)) {
            return (int) Math.round(value) - 10;
        }
        if ("font".equals(kind)) {
            return (int) Math.round(value) - 12;
        }
        if ("density".equals(kind)) {
            return (int) Math.round(value) - 1;
        }
        return (int) Math.round(value);
    }

    private int editedInt(EditText et, int fallback) {
        if (et == null || !editedTexts.contains(et)) {
            return fallback;
        }
        String raw = et.getText() == null ? "" : et.getText().toString().trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return (int) Math.round(Double.parseDouble(raw));
        } catch (Throwable t) {
            return fallback;
        }
    }

    private int editedScaledInt(EditText et, int fallback, int scale) {
        if (et == null || !editedTexts.contains(et)) {
            return fallback;
        }
        String raw = et.getText() == null ? "" : et.getText().toString().trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return (int) Math.round(Double.parseDouble(raw) * scale);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int intOf(String value, int def) {
        try {
            return Integer.parseInt(value);
        } catch (Throwable t) {
            return def;
        }
    }

    private static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }

    /** Spinner 选择监听的简化基类：只需实现 onSelected(position) */
    private static abstract class SimpleSelectListener
            implements android.widget.AdapterView.OnItemSelectedListener {
        public abstract void onSelected(int position);

        @Override
        public void onItemSelected(android.widget.AdapterView<?> parent, View view,
                                   int position, long id) {
            onSelected(position);
        }

        @Override
        public void onNothingSelected(android.widget.AdapterView<?> parent) {
        }
    }
}
