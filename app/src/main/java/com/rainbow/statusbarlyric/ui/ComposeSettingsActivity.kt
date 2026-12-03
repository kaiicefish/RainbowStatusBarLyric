package com.rainbow.statusbarlyric.ui

import android.os.Bundle
import android.content.Context
import android.os.Build
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.toIntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rainbow.statusbarlyric.BuildConfig
import com.rainbow.statusbarlyric.R
import com.rainbow.statusbarlyric.core.Config
import com.rainbow.statusbarlyric.core.ConfigStore
import com.rainbow.statusbarlyric.core.LyricBus
import com.rainbow.statusbarlyric.view.ColorPickerView
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

private val Bg = Color(0xFFF4F5F7)
private val CardBg = Color(0xCC0E1830)
private val TextMain = Color(0xFFE8F0FF)
private val TextSub = Color(0xFFA8B8D8)
private val Accent = Color(0xFF6C8CF5)
private val DividerColor = Color(0x22FFFFFF)
private val TrackBg = Color(0x33FFFFFF)

/** 折叠分区状态：按标题记忆，默认展开；pending 用于把标题和紧随其后的卡片配对 */
private object SectionState {
    private val openMap = mutableStateMapOf<String, Boolean>()
    var pending: String? = null

    /** 关于页的分区默认展开，其余页面默认收起。 */
    private val openByDefault = setOf(
        // 总开关页：全部展开
        "模块", "支持的软件", "备份",
        // 关于页：全部展开
        "作者", "简介", "作用域", "联系开发者", "重置", "致谢", "SuperLyric", "赞助"
    )

    fun isOpen(key: String?): Boolean {
        if (key == null) return true
        openMap[key]?.let { return it }
        return openByDefault.contains(key)
    }

    fun reset() {
        openMap.clear()
    }

    fun toggle(key: String) {
        openMap[key] = !isOpen(key)
    }
}

/** 统一动效曲线：强 ease-out，进入/按压反馈都更利落 */
private val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)


/**
 * 歌词随手机摆动（陀螺仪视差）：与 RainbowOverlayView 使用同一套算法与同一份配置。
 * 低通滤波角速度 -> 按 tilt_amount 缩放 -> 按屏幕旋转/反向开关映射 -> 指数回中。
 */
@Composable
private fun rememberGyroOffset(
    enabled: Boolean,
    amountPct: Float,
    returnMs: Int,
    invertX: Boolean,
    invertY: Boolean
): Offset {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    var offset by remember { androidx.compose.runtime.mutableStateOf(Offset.Zero) }
    val rate = remember { floatArrayOf(0f, 0f, 0f) }   // 0:x 1:y 2:filtered?

    androidx.compose.runtime.DisposableEffect(enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE)
                    as android.hardware.SensorManager
            val gyro = sm.getDefaultSensor(android.hardware.Sensor.TYPE_GYROSCOPE)
            val listener = object : android.hardware.SensorEventListener {
                override fun onSensorChanged(event: android.hardware.SensorEvent) {
                    // 低通滤波，抑制瞬时抖动
                    rate[0] += (event.values[0] - rate[0]) * 0.18f
                    rate[1] += (event.values[1] - rate[1]) * 0.18f
                }
                override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
            }
            if (gyro != null) {
                sm.registerListener(listener, gyro, android.hardware.SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose { sm.unregisterListener(listener) }
        }
    }

    androidx.compose.runtime.LaunchedEffect(enabled, amountPct, returnMs, invertX, invertY) {
        if (!enabled) {
            offset = Offset.Zero
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) {
                    last = now
                } else {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0.0001f, 0.05f)
                    last = now
                    val amount = (amountPct / 100f).coerceIn(0f, 3f)
                    val gain = 46f * density * amount
                    val bx = rate[1] * gain * dt
                    val by = -rate[0] * gain * dt
                    val rotation = context.display?.rotation ?: android.view.Surface.ROTATION_0
                    var dx: Float
                    var dy: Float
                    when (rotation) {
                        android.view.Surface.ROTATION_90 -> { dx = -by; dy = bx }
                        android.view.Surface.ROTATION_180 -> { dx = -bx; dy = by }
                        android.view.Surface.ROTATION_270 -> { dx = by; dy = -bx }
                        else -> { dx = bx; dy = by }
                    }
                    if (invertX) dx = -dx
                    if (invertY) dy = -dy
                    var nx = (offset.x + dx * 0.72f)
                    var ny = (offset.y + dy * 0.72f)
                    val tau = (returnMs / 1000f).coerceAtLeast(0.08f)
                    val decay = kotlin.math.exp(-dt / tau)
                    nx *= decay
                    ny *= decay
                    val maxX = 26f * density * amount
                    val maxY = 18f * density * amount
                    nx = nx.coerceIn(-maxX, maxX)
                    ny = ny.coerceIn(-maxY, maxY)
                    offset = Offset(nx, ny)
                }
            }
        }
    }
    return offset
}

/** 星空背景：星点闪烁 + 偶尔划过的流星 */
@Composable
private fun StarfieldBackground(
    modifier: Modifier = Modifier,
    touchPos: Offset?,
    touchUntil: Long,
    tiltEnabled: Boolean = false,
    tiltAmountPct: Float = 100f,
    tiltReturnMs: Int = 450,
    tiltInvertX: Boolean = false,
    tiltInvertY: Boolean = false
) {
    var time by remember { mutableFloatStateOf(0f) }
    val gyro = rememberGyroOffset(tiltEnabled, tiltAmountPct, tiltReturnMs, tiltInvertX, tiltInvertY)
    val stars = remember {
        val rnd = java.util.Random(20261202L)
        List(900) {
            val tinted = rnd.nextFloat() < 0.22f      // 约 22% 的星星带颜色
            val tint = if (tinted) {
                Color.hsv(rnd.nextFloat() * 360f, 0.45f + rnd.nextFloat() * 0.45f, 1f)
            } else {
                Color.White
            }
            StarDot(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                radius = if (tinted) 0.8f + rnd.nextFloat() * 2.2f else 0.5f + rnd.nextFloat() * 1.7f,
                baseAlpha = if (tinted) 0.5f + rnd.nextFloat() * 0.5f else 0.28f + rnd.nextFloat() * 0.5f,
                twinkleSpeed = 0.6f + rnd.nextFloat() * 1.8f,
                phase = rnd.nextFloat() * 6.283f,
                tint = tint
            )
        }
    }
    LaunchedEffect(Unit) {
        var start = 0L
        while (true) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                time = (now - start) / 1_000_000_000f
            }
        }
    }
    Canvas(modifier) {
        drawRect(
            Brush.verticalGradient(
                listOf(
                    Color(0xFF04060D),
                    Color(0xFF0A1730),
                    Color(0xFF071022)
                )
            )
        )
        // 星点（闪烁）+ 亮星十字光晕
        val nowMs = android.os.SystemClock.uptimeMillis()
        val touchStrength = if (touchPos == null) 0f else {
            if (touchUntil == Long.MAX_VALUE) 1f
            else ((touchUntil - nowMs) / 600f).coerceIn(0f, 1f)
        }
        val radius = size.minDimension * 0.22f
        stars.forEachIndexed { i, s ->
            val tw = 0.55f + 0.45f * kotlin.math.sin(time * s.twinkleSpeed + s.phase)
            var alpha = (s.baseAlpha * tw).coerceIn(0.05f, 1f)
            val depth = (s.radius / 3.0f).coerceIn(0.2f, 1.2f)
            var c = Offset(s.x * size.width + gyro.x * depth, s.y * size.height + gyro.y * depth)
            if (touchPos != null && touchStrength > 0.01f) {
                val dx = c.x - touchPos.x
                val dy = c.y - touchPos.y
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                if (dist < radius && dist > 0.5f) {
                    val f = 1f - dist / radius
                    val push = f * 26f * touchStrength
                    c = Offset(c.x + dx / dist * push, c.y + dy / dist * push)
                    alpha = (alpha + f * 0.6f * touchStrength).coerceAtMost(1f)
                }
            }
            drawCircle(
                color = s.tint.copy(alpha = alpha),
                radius = s.radius,
                center = c
            )
            if (i % 20 == 0) {
                val glow = alpha * 0.35f
                val len = s.radius * 7f
                drawLine(
                    color = s.tint.copy(alpha = glow),
                    start = Offset(c.x - len, c.y),
                    end = Offset(c.x + len, c.y),
                    strokeWidth = 1f
                )
                drawLine(
                    color = s.tint.copy(alpha = glow),
                    start = Offset(c.x, c.y - len),
                    end = Offset(c.x, c.y + len),
                    strokeWidth = 1f
                )
            }
        }
        // 流星雨：数量、颜色、速度、大小、拖尾长短与粗细各不相同
        val meteorCount = 6
        for (m in 0 until meteorCount) {
            val s1 = kotlin.math.sin((m + 1) * 12.9898f) * 43758.5453f
            val ra = s1 - kotlin.math.floor(s1)
            val s2 = kotlin.math.sin((m + 1) * 78.233f) * 12345.6789f
            val rb = s2 - kotlin.math.floor(s2)
            val s3 = kotlin.math.sin((m + 1) * 45.164f) * 9876.5432f
            val rc = s3 - kotlin.math.floor(s3)
            val s4 = kotlin.math.sin((m + 1) * 22.179f) * 5432.1098f
            val rd = s4 - kotlin.math.floor(s4)
            val s5 = kotlin.math.sin((m + 1) * 91.733f) * 7654.3219f
            val re = s5 - kotlin.math.floor(s5)

            val slow = re < 0.18f                     // 约 18% 是极慢流星
            val big = rd > 0.88f                      // 约 12% 是超大火流星
            val cycle = 4.0f + ra * 6.0f + (if (slow) 6.5f else 0f)
            val local = (time + rb * cycle) % cycle
            val dur = (0.85f + rc * 1.15f) * (if (slow) 3.2f else 1f)
            if (local > dur) continue

            val progress = (local / dur).coerceIn(0f, 1f)
            val startX = size.width * (-0.32f + ra * 0.55f) + gyro.x * 1.1f
            val startY = size.height * (-0.18f + rb * 0.85f) + gyro.y * 1.1f
            val dx = size.width * (1.15f + rc * 0.75f)
            val dy = size.height * (0.28f + rd * 0.72f)
            val headX = startX + dx * progress
            val headY = startY + dy * progress

            val tailFactor = (0.05f + re * 0.34f) * (if (big) 1.7f else 1f)
            val tailX = headX - dx * tailFactor
            val tailY = headY - dy * tailFactor

            val alpha = (1f - progress) * (0.55f + rd * 0.45f)
            val hue = (m * 43f + ra * 90f) % 360f
            val sat = 0.35f + rb * 0.55f
            val meteorColor = Color.hsv(hue, sat, 1f)
            val strokeW = (1.0f + rc * 3.0f) * (if (big) 2.4f else 1f)
            val headR = (1.0f + rd * 2.8f) * (if (big) 2.8f else 1f)

            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, meteorColor.copy(alpha = alpha)),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY)
                ),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY),
                strokeWidth = strokeW
            )
            drawCircle(
                color = meteorColor.copy(alpha = alpha),
                radius = headR,
                center = Offset(headX, headY)
            )
            drawCircle(
                color = meteorColor.copy(alpha = alpha * 0.28f),
                radius = headR * 2.4f,
                center = Offset(headX, headY)
            )
        }

    }
}

private data class StarDot(
    val x: Float,
    val y: Float,
    val radius: Float,
    val baseAlpha: Float,
    val twinkleSpeed: Float,
    val phase: Float,
    val tint: Color = Color.White
)


/**
 * 液态玻璃总开关。
 * PixelCopy 会把自己（导航栏）也截进去，造成画面反馈；在改成独立悬浮窗之前先关闭，
 * 保留代码便于后续启用。
 */
private const val LIQUID_GLASS_ENABLED = false

/** 液态玻璃 AGSL：边缘折射 + 内部轻微放大 + 镜面高光 */
private val LIQUID_GLASS_AGSL = """
uniform shader backdrop;
uniform float2 pad;
uniform float2 size;

half4 main(float2 coord) {
    float2 uv = coord / size;
    float2 p = uv * 2.0 - 1.0;
    float r = length(p);
    float edge = smoothstep(1.0, 0.30, r);
    float2 dir = r > 0.0001 ? p / r : float2(0.0);
    float2 disp = dir * (0.26 * edge * edge) * size * 0.5 - p * 0.02 * size * 0.5;
    float2 s = coord + pad + disp;
    half4 c0 = backdrop.eval(s);
    half4 c1 = backdrop.eval(s + float2(2.0, 0.0));
    half4 c2 = backdrop.eval(s - float2(2.0, 0.0));
    half4 c3 = backdrop.eval(s + float2(0.0, 2.0));
    half4 c = (c0 + c1 + c2 + c3) * 0.25;
    float ca = edge * edge * 3.0;
    half4 cr = backdrop.eval(s + dir * ca);
    half4 cb = backdrop.eval(s - dir * ca);
    c.r = mix(c.r, cr.r, 0.55);
    c.b = mix(c.b, cb.b, 0.55);
    half l = dot(c.rgb, half3(0.299, 0.587, 0.114));
    c.rgb = mix(half3(l), c.rgb, 1.15);
    float spec = pow(max(0.0, 1.0 - r), 4.0) * 0.5;
    c.rgb = mix(c.rgb, half3(1.0), 0.02) + half3(spec);
    c.a = 1.0;
    return c;
}
"""


/** 按压缩放反馈：120ms，按下 96%，松手回弹 */
@Composable
private fun Modifier.pressScale(
    interaction: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(120, easing = EaseOut),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun Modifier.clickableNoRipple(
    interaction: MutableInteractionSource,
    onClick: () -> Unit
): Modifier = this.clickable(
    interactionSource = interaction,
    indication = null,
    onClick = onClick
)

private val PAGE_TITLES = listOf("总开关", "外观", "动效", "粒子", "位置", "关于")

/** 兼容旧版本把整数开关误存成 "true"/"false" 的配置 */
private fun normalizeIntSwitches(values: HashMap<String, String>) {
    listOf(Config.KEY_BURST_SYNC, Config.KEY_WARP_EFFECT).forEach { k ->
        when (values[k]) {
            "true" -> values[k] = "1"
            "false" -> values[k] = "0"
        }
    }
}

class ComposeSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        SectionState.reset()
        val initial = HashMap(ConfigStore.defaults())
        try {
            initial.putAll(ConfigStore.load(this))
        } catch (t: Throwable) {
        }
        normalizeIntSwitches(initial)
        setContent {
            RainbowTheme {
                SettingsScreen(
                    initial = initial,
                    onSave = { values ->
                        val merged = HashMap(ConfigStore.defaults())
                        merged.putAll(values)
                        try {
                            ConfigStore.save(this, merged)
                            LyricBus.sendConfigChanged(this, merged)
                        } catch (t: Throwable) {
                        }
                        Toast.makeText(this, "保存完成", Toast.LENGTH_SHORT).show()
                    },
                    onReset = {
                        try {
                            ConfigStore.reset(this)
                        } catch (t: Throwable) {
                        }
                        Toast.makeText(this, "已恢复默认，点保存生效", Toast.LENGTH_SHORT).show()
                        HashMap(ConfigStore.defaults())
                    }
                )
            }
        }
    }
}

@Composable
private fun RainbowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Accent,
            background = Bg,
            surface = CardBg,
            onSurface = TextMain
        ),
        content = content
    )
}

@Composable
private fun SettingsScreen(
    initial: HashMap<String, String>,
    onSave: (Map<String, String>) -> Unit,
    onReset: () -> HashMap<String, String>
) {
    val values = remember { mutableStateMapOf<String, String>().apply { putAll(initial) } }
    val pagerState = rememberPagerState(pageCount = { PAGE_TITLES.size })
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    val contentLayer = rememberGraphicsLayer()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBlurHeight = statusTop + 56.dp
    val page = pagerState.currentPage

    var bgTouch by remember { mutableStateOf<Offset?>(null) }
    var bgTouchUntil by remember { mutableLongStateOf(0L) }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null) {
                            if (change.pressed) {
                                bgTouch = change.position
                                bgTouchUntil = Long.MAX_VALUE
                            } else if (bgTouch != null) {
                                bgTouchUntil = android.os.SystemClock.uptimeMillis() + 600L
                            }
                        }
                    }
                }
            }
    ) {
        StarfieldBackground(
            modifier = Modifier.fillMaxSize(),
            touchPos = bgTouch,
            touchUntil = bgTouchUntil,
            tiltEnabled = values[Config.KEY_TILT_LYRIC] == "true",
            tiltAmountPct = (values[Config.KEY_TILT_AMOUNT]?.toFloatOrNull() ?: 100f),
            tiltReturnMs = (values[Config.KEY_TILT_RETURN]?.toIntOrNull() ?: 450),
            tiltInvertX = values[Config.KEY_TILT_INVERT_X] == "true",
            tiltInvertY = values[Config.KEY_TILT_INVERT_Y] == "true"
        )
        Column(
            Modifier.fillMaxSize().hazeSource(hazeState)
                .drawWithContent {
                    contentLayer.record(density, layoutDirection, size.toIntSize()) {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(contentLayer)
                }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { p ->
                Column(
                    modifier = Modifier.fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = topBlurHeight + 34.dp, bottom = 124.dp)
                ) {
                    when (p) {
                        0 -> PageMain(values)
                        1 -> PageAppearance(values)
                        2 -> PageEffects(values)
                        3 -> PageParticles(values)
                        4 -> PagePosition(values)
                        else -> PageAbout(values) {
                            val d = onReset()
                            values.clear()
                            values.putAll(d)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .padding(start = 26.dp, end = 18.dp, top = statusTop + 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                PAGE_TITLES[page],
                style = TextStyle(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF8FC2FF), Color(0xFFC7A7FF))
                    ),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                modifier = Modifier.weight(1f)
            )
            GradientPillButton("保存") { onSave(values.toMap()) }
        }

        Popup(
            alignment = Alignment.BottomCenter,
            offset = IntOffset(0, -with(density) { navBottom.roundToPx() }),
            properties = PopupProperties(
                focusable = false,
                dismissOnClickOutside = false,
                clippingEnabled = false
            )
        ) {
            Box(Modifier.fillMaxWidth()) {
                PillNav(
                    selected = page,
                    onSelect = { target ->
                        scope.launch { pagerState.animateScrollToPage(target) }
                    },
                    hazeState = hazeState,
                    pagerState = pagerState,
                    contentLayer = contentLayer,
                    navBottomPx = with(density) { navBottom.toPx() }
                )
            }
        }
    }
}

@Composable
private fun GradientPillButton(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .pressScale(interaction, 0.95f)
            .clip(RoundedCornerShape(50))
            .background(Color(0x2EFFFFFF))
            .border(1.dp, Color(0x66CFE3FF), RoundedCornerShape(50))
            .clickableNoRipple(interaction, onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(text, color = Color(0xFFEAF2FF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(50),
        color = CardBg,
        shadowElevation = 4.dp,
        modifier = Modifier.pressScale(interaction, 0.95f)
            .clickableNoRipple(interaction, onClick)
    ) {
        Text(
            text,
            fontSize = 15.sp,
            color = Accent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp)
        )
    }
}

/** 点击不显示水波纹（避免白色控件上出现难看的黑底） */
@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    return this.clickable(
        interactionSource = interaction,
        indication = null,
        onClick = onClick
    )
}

@Composable
private fun SectionLabel(text: String) {
    SectionState.pending = text
    val interaction = remember(text) { MutableInteractionSource() }
    val open = SectionState.isOpen(text)
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(220, easing = EaseOut),
        label = "chevron"
    )
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(top = 18.dp, bottom = 6.dp)
            .pressScale(interaction, 0.98f)
            .clickableNoRipple(interaction) { SectionState.toggle(text) }
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(width = 4.dp, height = 15.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(Accent, Color(0xFF8B5CF6))))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            color = Color(0xFFE8F0FF),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Canvas(Modifier.size(18.dp)) {
            rotate(degrees = rotation, pivot = center) {
                val p = Path().apply {
                    moveTo(size.width * 0.26f, size.height * 0.42f)
                    lineTo(size.width * 0.5f, size.height * 0.62f)
                    lineTo(size.width * 0.74f, size.height * 0.42f)
                }
                drawPath(
                    path = p,
                    color = Color(0xFFB9C9E8),
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
private fun CardBox(sectionKey: String, content: @Composable ColumnScope.() -> Unit) {
    val open = SectionState.isOpen(sectionKey)
    AnimatedVisibility(
        visible = open,
        enter = expandVertically(tween(220, easing = EaseOut)) +
                fadeIn(tween(160, easing = EaseOut)),
        exit = shrinkVertically(tween(180, easing = EaseOut)) +
                fadeOut(tween(120))
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CardBg,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(24.dp))
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 2.dp), content = content)
        }
    }
}

@Composable
private fun RowDivider(show: Boolean) {
    if (show) {
        HorizontalDivider(color = DividerColor, thickness = 0.7.dp)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    first: Boolean = false,
    sub: String? = null
) {
    Column {
        RowDivider(!first)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, color = TextMain, fontSize = 17.sp)
                if (sub != null) {
                    Text(sub, color = TextSub, fontSize = 13.sp)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = Accent,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = TrackBg,
                    uncheckedThumbColor = Color.White
                )
            )
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    suffix: String = "",
    onChange: (Int) -> Unit,
    first: Boolean = false
) {
    Column {
        RowDivider(!first)
        Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = TextMain, fontSize = 17.sp, modifier = Modifier.weight(1f))
                CapsuleValueField(value, suffix, min, onChange)
            }
            RainbowSlider(value = value, min = min, max = max, onChange = onChange)
        }
    }
}

/** 十分之一单位的参数（如 px、秒）：显示真实值，输入不设上限。 */
@Composable
private fun TenthsRow(
    label: String,
    key: String,
    v: SnapshotStateMap<String, String>,
    defaultStored: Int,
    minStored: Int,
    maxStored: Int,
    suffix: String,
    first: Boolean = false
) {
    val stored = v.n(key, defaultStored).coerceAtLeast(minStored)
    val real = stored / 10f
    Column {
        RowDivider(!first)
        Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = TextMain, fontSize = 17.sp, modifier = Modifier.weight(1f))
                CapsuleFloatField(real, " $suffix", minStored / 10f) { newReal ->
                    v[key] = (newReal * 10f).roundToInt().coerceAtLeast(minStored).toString()
                }
            }
            RainbowSlider(
                value = stored.coerceIn(minStored, maxStored),
                min = minStored,
                max = maxStored,
                onChange = { v[key] = it.toString() }
            )
        }
    }
}

/** 数值胶囊输入框：点击可手动输入精确值；大于最小值即生效，不设上限。 */
@Composable
private fun CapsuleValueField(
    value: Int,
    suffix: String,
    min: Int,
    onCommit: (Int) -> Unit
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    Row(
        modifier = Modifier
            .height(34.dp)
            .background(Color(0x1FFFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        BasicTextField(
            value = text,
            onValueChange = { s ->
                // 允许负号：min < 0 时保留开头的 "-"，其余只留数字
                val negative = s.trimStart().startsWith("-")
                val digits = s.filter { it.isDigit() }.take(6)
                val candidate = if (negative) "-" + digits else digits
                text = candidate
                val n = candidate.toIntOrNull()
                if (n != null && n >= min) {
                    onCommit(n)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (min < 0) KeyboardType.Text else KeyboardType.Number
            ),
            textStyle = LocalTextStyle.current.copy(
                fontSize = 15.sp,
                color = TextMain,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .width(if (min < 0) 64.dp else 52.dp)
                .onFocusChanged { st ->
                    if (!st.isFocused) {
                        val n = text.toIntOrNull()
                        if (n == null || n < min) {
                            text = value.toString()
                        } else if (n != value) {
                            onCommit(n)
                        }
                    }
                }
        )
        if (suffix.isNotEmpty()) {
            Text(suffix, fontSize = 12.sp, color = TextSub)
        }
    }
}

/** 小数胶囊输入（px 类参数）：支持一位小数，大于最小值即生效，不设上限。 */
@Composable
private fun CapsuleFloatField(
    value: Float,
    suffix: String,
    min: Float,
    onCommit: (Float) -> Unit
) {
    var text by remember(value) { mutableStateOf(trimFloat(value)) }
    Row(
        modifier = Modifier
            .height(34.dp)
            .background(Color(0x1FFFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        BasicTextField(
            value = text,
            onValueChange = { s ->
                val cleaned = s.filter { it.isDigit() || it == '.' }
                val oneDot = if (cleaned.count { it == '.' } > 1) {
                    cleaned.substring(0, cleaned.lastIndexOf('.'))
                } else {
                    cleaned
                }
                text = oneDot.take(6)
                val f = text.toFloatOrNull()
                if (f != null && f >= min) {
                    onCommit(f)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done
            ),
            textStyle = LocalTextStyle.current.copy(
                fontSize = 15.sp,
                color = TextMain,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .width(52.dp)
                .onFocusChanged { st ->
                    if (!st.isFocused) {
                        val f = text.toFloatOrNull()
                        if (f == null || f < min) {
                            text = trimFloat(value)
                        } else if (f != value) {
                            onCommit(f)
                        }
                    }
                }
        )
        if (suffix.isNotEmpty()) {
            Text(suffix, fontSize = 12.sp, color = TextSub)
        }
    }
}

private fun trimFloat(v: Float): String {
    val s = String.format(java.util.Locale.US, "%.1f", v)
    return s.trimEnd('0').trimEnd('.')
}

/** 系统/星流风格的滑条：厚圆角轨道 + 白色大圆滑块。 */
@Composable
private fun RainbowSlider(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val range = (max - min).coerceAtLeast(1)
    val frac = ((value - min).toFloat() / range).coerceIn(0f, 1f)
    val thumbR = 13.dp
    var active by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (active) 1.16f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "thumbScale"
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(min, max) {
                detectTapGestures(
                    onPress = {
                        active = true
                        tryAwaitRelease()
                        active = false
                    },
                    onTap = { offset ->
                        val usable = (size.width - thumbR.toPx() * 2).coerceAtLeast(1f)
                        val f = ((offset.x - thumbR.toPx()) / usable).coerceIn(0f, 1f)
                        onChange((min + f * range).roundToInt())
                    }
                )
            }
            .pointerInput(min, max) {
                detectHorizontalDragGestures(
                    onDragStart = { active = true },
                    onDragEnd = { active = false },
                    onDragCancel = { active = false }
                ) { change, _ ->
                    val usable = (size.width - thumbR.toPx() * 2).coerceAtLeast(1f)
                    val f = ((change.position.x - thumbR.toPx()) / usable).coerceIn(0f, 1f)
                    onChange((min + f * range).roundToInt())
                }
            }
    ) {
        val usable = (maxWidth - thumbR * 2).coerceAtLeast(0.dp)
        val centerX = thumbR + usable * frac
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2f
            val h = 16.dp.toPx()
            val r = CornerRadius(h / 2f)
            val left = thumbR.toPx()
            val trackW = usable.toPx()
            drawRoundRect(
                color = TrackBg,
                topLeft = Offset(left, y - h / 2f),
                size = Size(trackW, h),
                cornerRadius = r
            )
            if (frac > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF5B7CFF), Color(0xFF9C7BFF)),
                        startX = left,
                        endX = left + trackW
                    ),
                    topLeft = Offset(left, y - h / 2f),
                    size = Size(trackW * frac, h),
                    cornerRadius = r
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = centerX - thumbR)
                .size(thumbR * 2)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun MultiOptionsRow(
    label: String,
    selectedCsv: String,
    options: List<Pair<Int, String>>,
    onChange: (String) -> Unit,
    first: Boolean = false,
    onLongPress: ((Int) -> Unit)? = null
) {
    val selected = remember(selectedCsv) {
        selectedCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }
    Column {
        RowDivider(!first)
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(label, color = TextMain, fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            Text("已选 ${selected.size} 种", color = TextSub, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (optionValue, name) ->
                    val on = selected.contains(optionValue)
                    val chipInteraction = remember { MutableInteractionSource() }
                    val chipBg by animateColorAsState(
                        targetValue = if (on) Accent else DividerColor,
                        animationSpec = tween(160, easing = EaseOut),
                        label = "multiChipBg"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (on) Color.White else TextSub,
                        animationSpec = tween(160, easing = EaseOut),
                        label = "multiChipFg"
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = chipBg,
                        modifier = Modifier.pressScale(chipInteraction, 0.94f).combinedClickable(
                            interactionSource = chipInteraction,
                            indication = null,
                            onClick = {
                                val next = selected.toMutableSet()
                                if (on) next.remove(optionValue) else next.add(optionValue)
                                onChange(next.sorted().joinToString(","))
                            },
                            onLongClick = onLongPress?.let { cb -> { cb(optionValue) } }
                        )
                    ) {
                        Text(
                            name,
                            color = chipFg,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun OptionsRow(
    label: String,
    value: Int,
    options: List<Pair<Int, String>>,
    onChange: (Int) -> Unit,
    first: Boolean = false,
    onLongPress: ((Int) -> Unit)? = null
) {
    Column {
        RowDivider(!first)
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(label, color = TextMain, fontSize = 17.sp)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (v, name) ->
                    val selected = v == value
                    val chipInteraction = remember { MutableInteractionSource() }
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) Accent else DividerColor,
                        animationSpec = tween(160, easing = EaseOut),
                        label = "chipBg"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (selected) Color.White else TextSub,
                        animationSpec = tween(160, easing = EaseOut),
                        label = "chipFg"
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = chipBg,
                        modifier = Modifier.pressScale(chipInteraction, 0.94f).combinedClickable(
                            interactionSource = chipInteraction,
                            indication = null,
                            onClick = { onChange(v) },
                            onLongClick = onLongPress?.let { cb -> { cb(v) } }
                        )
                    ) {
                        Text(
                            name,
                            color = chipFg,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    first: Boolean = false
) {
    Column {
        RowDivider(!first)
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(label, color = TextMain, fontSize = 17.sp)
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = TextMain),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }
}

/**
 * 颜色卡片：色标预览 + HSV 调色盘 + 胶囊十六进制输入 + 添加/重置。
 * 配色仍以 `colors` 字符串为准，调色盘只负责挑一个颜色后追加。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorsCard(v: SnapshotStateMap<String, String>, first: Boolean = false) {
    val raw = v.t(Config.KEY_COLORS)
    val colors = remember(raw) { parseColorList(raw) }
    val defaultRaw = remember { ConfigStore.defaults()[Config.KEY_COLORS] ?: raw }
    var pending by remember { mutableIntStateOf(colors.firstOrNull() ?: 0xFF3482FF.toInt()) }
    var hexText by remember { mutableStateOf(formatHex(pending)) }

    Column {
        RowDivider(!first)
        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("歌词颜色", color = TextMain, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Text("${colors.size} 个色标", color = TextSub, fontSize = 14.sp)
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colors.forEach { c ->
                    Box(Modifier.size(26.dp).background(Color(c), CircleShape))
                }
            }
            Spacer(Modifier.height(14.dp))
            AndroidView(
                factory = { ctx ->
                    ColorPickerView(ctx).apply {
                        setPickerMode()
                        setColor(pending)
                        setOnColorChangedListener { argb ->
                            pending = argb or 0xFF000000.toInt()
                            hexText = formatHex(pending)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(190.dp)
            )
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).height(38.dp)
                        .background(Color(0x1FFFFFFF), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("#", color = TextSub, fontSize = 15.sp)
                    BasicTextField(
                        value = hexText.trimStart('#'),
                        onValueChange = { s ->
                            val h = s.filter { it.isLetterOrDigit() }.take(6).uppercase()
                            hexText = "#" + h
                            if (h.length == 6) {
                                try {
                                    pending = android.graphics.Color.parseColor("#$h") or
                                            0xFF000000.toInt()
                                } catch (_: Throwable) {
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp, color = TextMain),
                        modifier = Modifier.weight(1f)
                    )
                }
                PillButton("添加") {
                    v[Config.KEY_COLORS] = formatColors(colors + pending)
                }
                PillButton("重置") {
                    v[Config.KEY_COLORS] = defaultRaw
                }
            }
        }
    }
}

private fun parseColorList(raw: String): List<Int> {
    val out = ArrayList<Int>()
    for (part in raw.split(',')) {
        val s = part.trim()
        if (s.isEmpty()) {
            continue
        }
        try {
            out.add(android.graphics.Color.parseColor(if (s.startsWith("#")) s else "#$s"))
        } catch (_: Throwable) {
        }
    }
    return out
}

private fun formatHex(color: Int): String = String.format("#%06X", color and 0xFFFFFF)

private fun formatColors(colors: List<Int>): String =
    colors.joinToString(",") { formatHex(it) }

@Composable
private fun PillNav(
    selected: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState? = null,
    pagerState: PagerState? = null,
    contentLayer: androidx.compose.ui.graphics.layer.GraphicsLayer? = null,
    navBottomPx: Float = 0f
) {
    val navStyle = HazeStyle(
        backgroundColor = Color.Transparent,
        tint = HazeTint(Color(0xFF0E1830).copy(alpha = 0.55f)),
        blurRadius = 30.dp,
        noiseFactor = 0.03f
    )
    val shape = RoundedCornerShape(32.dp)
    val itemShape = RoundedCornerShape(26.dp)
    val count = PAGE_TITLES.size
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val sheen = rememberSheenOffset()
    var pendingDrag by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState) {
        val ps = pagerState ?: return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val d = pendingDrag
            if (d != 0f) {
                pendingDrag = 0f
                if (dragging) {
                    try {
                        ps.scrollBy(d)
                    } catch (t: Throwable) {
                    }
                }
            }
        }
    }
    val panelShift = remember { Animatable(0f) }
    val view = androidx.compose.ui.platform.LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    val backdrop = remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pillRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
    val padPx = with(density) { 22.dp.toPx() }.toInt()
    var navHeightPx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(activity, pillRect) {
        if (!LIQUID_GLASS_ENABLED || activity == null || Build.VERSION.SDK_INT < 26) return@LaunchedEffect
        while (true) {
            val r = pillRect
            if (r != null && r.width() > 0 && r.height() > 0) {
                val screenH = activity.window?.decorView?.height ?: 0
                val offsetY = screenH - navHeightPx - navBottomPx
                val padded = android.graphics.Rect(
                    r.left - padPx,
                    (r.top + offsetY).toInt() - padPx,
                    r.right + padPx,
                    (r.bottom + offsetY).toInt() + padPx
                )
                val w = padded.width()
                val h = padded.height()
                if (w > 0 && h > 0) {
                    try {
                        val bmp = android.graphics.Bitmap.createBitmap(
                            w, h, android.graphics.Bitmap.Config.ARGB_8888
                        )
                        android.view.PixelCopy.request(
                            activity.window, padded, bmp,
                            { result ->
                                if (result == android.view.PixelCopy.SUCCESS) {
                                    backdrop.value = bmp
                                }
                            },
                            android.os.Handler(android.os.Looper.getMainLooper())
                        )
                    } catch (t: Throwable) {
                    }
                }
            }
            delay(120L)
        }
    }
    val glassShader = remember(backdrop.value) {
        val bmp = backdrop.value
        if (!LIQUID_GLASS_ENABLED || Build.VERSION.SDK_INT < 33 || bmp == null) {
            null
        } else {
            try {
                android.graphics.RuntimeShader(LIQUID_GLASS_AGSL).apply {
                    setInputShader(
                        "backdrop",
                        android.graphics.BitmapShader(
                            bmp,
                            android.graphics.Shader.TileMode.CLAMP,
                            android.graphics.Shader.TileMode.CLAMP
                        )
                    )
                }
            } catch (t: Throwable) {
                null
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxWidth()
            .onGloballyPositioned { navHeightPx = it.size.height.toFloat() }
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .offset { androidx.compose.ui.unit.IntOffset(panelShift.value.roundToInt(), 0) }
            .clip(shape)
            .then(
                if (hazeState != null) {
                    Modifier.hazeEffect(hazeState, navStyle)
                } else {
                    Modifier.background(Color.White.copy(alpha = 0.58f), shape)
                }
            )
            .border(1.dp, Color(0x40CFE3FF), shape)
            .padding(6.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(44.dp)) {
            val itemWidth = maxWidth / count
            val itemWidthPx = with(density) { itemWidth.toPx() }
            val indicatorPos = remember { Animatable(selected.toFloat()) }
            val press by animateFloatAsState(
                targetValue = if (dragging) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 900f),
                label = "navPress"
            )
            val pagerPos = pagerState?.let {
                it.currentPage + it.currentPageOffsetFraction
            } ?: selected.toFloat()
            LaunchedEffect(pagerPos, dragging) {
                if (!dragging) {
                    indicatorPos.snapTo(pagerPos.coerceIn(0f, (count - 1).toFloat()))
                }
            }

            Box(
                Modifier
                    .offset(x = itemWidth * indicatorPos.value)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .onGloballyPositioned { coords ->
                        val p = coords.positionInRoot()
                        pillRect = android.graphics.Rect(
                            p.x.roundToInt(), p.y.roundToInt(),
                            (p.x + coords.size.width).roundToInt(),
                            (p.y + coords.size.height).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1f + 0.06f * press
                        scaleY = 1f + 0.10f * press
                    }
                    .clip(itemShape)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF3D5AA8), Color(0xFF6A4FC8))
                        ),
                        cornerRadius = r
                    )
                    drawRoundRect(
                        color = Color(0x66DCE8FF),
                        cornerRadius = r,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )
                }
            }

            Row(
                Modifier.fillMaxSize()
                    .pointerInput(count, itemWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { off ->
                                dragging = true
                                val v = (off.x / itemWidthPx).coerceIn(0f, (count - 1).toFloat())
                                scope.launch { indicatorPos.snapTo(v) }
                            },
                            onDragEnd = {
                                dragging = false
                                pendingDrag = 0f
                                val target = indicatorPos.value.roundToInt().coerceIn(0, count - 1)
                                onSelect(target)
                                pagerState?.let { ps ->
                                    scope.launch {
                                        ps.animateScrollToPage(
                                            target,
                                            animationSpec = tween(320, easing = EaseOut)
                                        )
                                    }
                                }
                                scope.launch {
                                    panelShift.animateTo(0f, spring(dampingRatio = 1f, stiffness = 300f))
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                pendingDrag = 0f
                                pagerState?.let { ps ->
                                    scope.launch { ps.animateScrollToPage(selected) }
                                }
                                scope.launch {
                                    indicatorPos.animateTo(
                                        selected.toFloat(),
                                        spring(dampingRatio = 1f, stiffness = 1000f)
                                    )
                                    panelShift.animateTo(0f, spring(dampingRatio = 1f, stiffness = 300f))
                                }
                            }
                        ) { _, dragAmount ->
                            scope.launch {
                                indicatorPos.snapTo(
                                    (indicatorPos.value + dragAmount / itemWidthPx)
                                        .coerceIn(0f, (count - 1).toFloat())
                                )
                                panelShift.snapTo(
                                    (panelShift.value + dragAmount * 0.22f)
                                        .coerceIn(-18f, 18f)
                                )
                                pendingDrag += dragAmount * count
                            }
                        }
                    }
            ) {
                PAGE_TITLES.forEachIndexed { i, name ->
                    val sel = i == selected
                    val interaction = remember(i) { MutableInteractionSource() }
                    val fg by animateColorAsState(
                        targetValue = if (sel) Color(0xFFF6FAFF) else Color(0xFFCBD8F2),
                        animationSpec = tween(200, easing = EaseOut),
                        label = "navFg"
                    )
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .pressScale(interaction, 0.95f)
                            .clickableNoRipple(interaction) { onSelect(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            name,
                            color = fg,
                            fontSize = 13.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/** 陀螺仪驱动的高光位置（-0.35 ~ 0.35 的归一化偏移） */
@Composable
private fun rememberSheenOffset(): androidx.compose.ui.geometry.Offset {
    val context = LocalContext.current
    var offset by remember {
        mutableStateOf(androidx.compose.ui.geometry.Offset(0f, 0f))
    }
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        var x = 0f
        var y = 0f
        var last = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = event.timestamp
                val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                last = now
                x += -event.values[1] * dt * 0.35f
                y += event.values[0] * dt * 0.35f
                x *= 0.94f
                y *= 0.94f
                x = x.coerceIn(-0.3f, 0.3f)
                y = y.coerceIn(-0.25f, 0.25f)
                offset = androidx.compose.ui.geometry.Offset(x, y)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) {
            sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { sm?.unregisterListener(listener) }
    }
    return offset
}

// ---------------- 数据辅助 ----------------

private fun SnapshotStateMap<String, String>.b(key: String): Boolean =
    this[key]?.equals("true") ?: false

private fun SnapshotStateMap<String, String>.n(key: String, def: Int): Int =
    this[key]?.toIntOrNull() ?: def

private fun SnapshotStateMap<String, String>.t(key: String): String = this[key] ?: ""

private fun SnapshotStateMap<String, String>.setBool(key: String): (Boolean) -> Unit =
    { v -> this[key] = v.toString() }

private fun SnapshotStateMap<String, String>.setInt(key: String): (Int) -> Unit =
    { v -> this[key] = v.toString() }

/** 有些键在 Config 里是整数型（0/1），不能用 "true"/"false" 存 */
private fun SnapshotStateMap<String, String>.setIntSwitch(key: String, onValue: Int): (Boolean) -> Unit =
    { v -> this[key] = (if (v) onValue else 0).toString() }

private fun SnapshotStateMap<String, String>.intSwitch(key: String, onValue: Int): Boolean =
    (this[key]?.toIntOrNull() ?: 0) == onValue

// ---------------- 页面 ----------------

@Composable
private fun PageAbout(v: SnapshotStateMap<String, String>, onReset: () -> Unit) {
    var showResetConfirm by remember { mutableStateOf(false) }
    var restartArmed by remember { mutableStateOf(false) }
    var resetArmed by remember { mutableStateOf(false) }
    LaunchedEffect(resetArmed) {
        if (resetArmed) {
            kotlinx.coroutines.delay(3000)
            resetArmed = false
        }
    }
    LaunchedEffect(restartArmed) {
        if (restartArmed) {
            kotlinx.coroutines.delay(3000)
            restartArmed = false
        }
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    SectionLabel("作者")
    CardBox("作者") {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.about_avatar),
                contentDescription = "作者头像",
                modifier = Modifier.size(96.dp).clip(CircleShape)
            )
            Spacer(Modifier.height(12.dp))
            Text("星幕 StarCurtain", color = TextMain, fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("作者 Maple_kai", color = TextSub, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text("版本 " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")",
                color = TextSub, fontSize = 13.sp)
        }
    }
    SectionLabel("简介")
    CardBox("简介") {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Text(
                "基于 Xposed 的状态栏/桌面歌词模块，在 SystemUI 中绘制歌词与粒子特效。",
                color = TextSub, fontSize = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "歌词数据来自 SuperLyric，粒子、渐染、星座等效果均为本地渲染。",
                color = TextSub, fontSize = 14.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "GitHub：github.com/kaiicefish/RainbowStatusBarLyric",
                color = Accent, fontSize = 14.sp,
                modifier = Modifier.clickableNoRipple {
                    try {
                        val i = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://github.com/kaiicefish/RainbowStatusBarLyric")
                        )
                        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(i)
                    } catch (t: Throwable) {
                        Toast.makeText(ctx, "无法打开浏览器", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
    SectionLabel("作用域")
    val armedBg by animateColorAsState(
        targetValue = if (restartArmed) Color(0x66E5484D) else Color(0xCC0E1830),
        animationSpec = tween(220, easing = EaseOut),
        label = "restartBg"
    )
    AnimatedVisibility(
        visible = SectionState.isOpen("作用域"),
        enter = expandVertically(tween(220, easing = EaseOut)) + fadeIn(tween(160, easing = EaseOut)),
        exit = shrinkVertically(tween(180, easing = EaseOut)) + fadeOut(tween(120))
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
        color = armedBg,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .border(
                1.dp,
                if (restartArmed) Color(0x99FF8A8A) else Color(0x26FFFFFF),
                RoundedCornerShape(24.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple {
                    if (restartArmed) {
                        restartArmed = false
                        try {
                            Runtime.getRuntime().exec(
                                arrayOf("su", "-c", "kill $(pidof com.android.systemui)")
                            )
                            Toast.makeText(ctx, "已请求重启 SystemUI", Toast.LENGTH_SHORT).show()
                        } catch (t: Throwable) {
                            Toast.makeText(ctx, "重启失败：${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        restartArmed = true
                    }
                }
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = restartArmed,
                transitionSpec = {
                    (fadeIn(tween(180, easing = EaseOut)) +
                            scaleIn(tween(180, easing = EaseOut), initialScale = 0.92f)) togetherWith
                            (fadeOut(tween(140)) +
                                    scaleOut(tween(140), targetScale = 1.06f))
                },
                label = "restartLabel"
            ) { armed ->
                Text(
                    if (armed) "请再次点击确认" else "重启作用域",
                    color = if (armed) Color(0xFFFFA3A3) else Color(0xFF8FC2FF),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
    }
    SectionLabel("联系开发者")
    CardBox("联系开发者") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple {
                    var opened = false
                    try {
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(
                                "mqqwpa://im/chat?chat_type=wpa&uin=1503757095&version=1&src_type=web"
                            )
                        )
                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(intent)
                        opened = true
                    } catch (t: Throwable) {
                        opened = false
                    }
                    if (!opened) {
                        try {
                            val launch = ctx.packageManager
                                .getLaunchIntentForPackage("com.tencent.mobileqq")
                            if (launch != null) {
                                launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                ctx.startActivity(launch)
                            } else {
                                Toast.makeText(ctx, "未安装 QQ", Toast.LENGTH_SHORT).show()
                            }
                        } catch (t2: Throwable) {
                            Toast.makeText(ctx, "打开 QQ 失败", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "QQ：1503757095",
                color = Color(0xFF6CB6FF),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
    SectionLabel("重置")
    val armedResetBg by animateColorAsState(
        targetValue = if (resetArmed) Color(0x66E5484D) else CardBg,
        animationSpec = tween(220, easing = EaseOut),
        label = "resetBg"
    )
    AnimatedVisibility(
        visible = SectionState.isOpen("重置"),
        enter = expandVertically(tween(220, easing = EaseOut)) + fadeIn(tween(160, easing = EaseOut)),
        exit = shrinkVertically(tween(180, easing = EaseOut)) + fadeOut(tween(120))
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
        color = armedResetBg,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .border(
                1.dp,
                if (resetArmed) Color(0x99FF8A8A) else Color(0x26FFFFFF),
                RoundedCornerShape(24.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple {
                    if (resetArmed) {
                        resetArmed = false;
                        onReset();
                        Toast.makeText(ctx, "已恢复默认设置", Toast.LENGTH_SHORT).show()
                    } else {
                        resetArmed = true
                    }
                }
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (resetArmed) "再点一次确认恢复默认" else "恢复默认设置",
                color = if (resetArmed) Color(0xFFFFB3B3) else Color(0xFFE5484D),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
    }
    SectionLabel("赞助")
    CardBox("赞助") {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Text("如果你喜欢星幕的话，欢迎请我喝杯咖啡 ☕", color = TextMain, fontSize = 15.sp,
                fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text(
                "爱发电：afdian.com/a/Maplekai",
                color = Color(0xFFFF8FB1), fontSize = 14.sp,
                modifier = Modifier.clickableNoRipple {
                    try {
                        val i = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://afdian.com/a/Maplekai")
                        )
                        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(i)
                    } catch (t: Throwable) {
                        Toast.makeText(ctx, "无法打开浏览器", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
    SectionLabel("致谢")
    CardBox("致谢") {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Text("SuperLyric · 歌词获取方案", color = TextMain, fontSize = 15.sp,
                fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text("作者：HChenX", color = TextSub, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "github.com/HChenX/SuperLyric",
                color = Color(0xFF6CB6FF), fontSize = 13.sp,
                modifier = Modifier.clickableNoRipple {
                    try {
                        val i = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://github.com/HChenX/SuperLyric")
                        )
                        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(i)
                    } catch (t: Throwable) {
                    }
                }
            )
        }
    }
    SectionLabel("SuperLyric")
    CardBox("SuperLyric") {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickableNoRipple {
                        try {
                            ctx.startActivity(
                                android.content.Intent().setClassName(
                                    ctx.packageName,
                                    "com.hchen.superlyric.ui.MainActivity"
                                )
                            )
                        } catch (t: Throwable) {
                            Toast.makeText(ctx, "打开失败：${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    "打开 SuperLyric 设置",
                    color = Color(0xFF8FC2FF),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("恢复默认设置") },
            text = { Text("所有选项会恢复为默认值，确定继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onReset()
                }) {
                    Text("确定恢复", color = Color(0xFFE5484D))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun PageMain(v: SnapshotStateMap<String, String>) {
    val ctx = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val root = JSONObject()
                root.put("app", "RainbowStatusBarLyric")
                root.put("schema", 1)
                root.put("savedAt", System.currentTimeMillis())
                val cfg = JSONObject()
                v.forEach { (k, value) -> cfg.put(k, value) }
                root.put("config", cfg)
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(root.toString(2).toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(ctx, "已备份到所选位置", Toast.LENGTH_SHORT).show()
            } catch (t: Throwable) {
                Toast.makeText(ctx, "备份失败：${t.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = ctx.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: ""
                val root = JSONObject(text)
                val cfg = root.optJSONObject("config") ?: root
                var n = 0
                cfg.keys().forEach { k ->
                    val value = cfg.optString(k, null)
                    if (value != null) {
                        v[k] = value
                        n++
                    }
                }
                Toast.makeText(ctx, "已读取 $n 项，点保存生效", Toast.LENGTH_SHORT).show()
            } catch (t: Throwable) {
                Toast.makeText(ctx, "恢复失败：${t.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    SectionLabel("模块")
    CardBox("模块") {
        SwitchRow("启用模块", v.b(Config.KEY_ENABLED), v.setBool(Config.KEY_ENABLED), first = true)

    }
    SectionLabel("支持的软件")
    CardBox("支持的软件") {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Text(
                "已测试：网易云音乐、QQ 音乐、酷狗音乐\n" +
                "未经测试理论适配：酷狗概念版、酷我音乐、酷我车机版、小米音乐、咪咕音乐、\n" +
                "汽水音乐、波点音乐、Apple Music、Poweramp、Spotify\n" +
                "以上未经开发者本人测试，不保证完全可用；如不可用请联系开发者适配",
                color = TextSub, fontSize = 14.sp, lineHeight = 22.sp
            )
        }
    }
    SectionLabel("备份")
    CardBox("备份") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple {
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())
                        .format(Date())
                    exportLauncher.launch("rainbow_config_$stamp.json")
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("备份配置文件", color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        HorizontalDivider(color = DividerColor, thickness = 0.7.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("恢复配置文件", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PageAppearance(v: SnapshotStateMap<String, String>) {
    SectionLabel("颜色")
    CardBox("颜色") {
        ColorsCard(v, first = true)
        TextRow("自定义输入", v.t(Config.KEY_COLORS), { v[Config.KEY_COLORS] = it })
    }
    SectionLabel("字体")
    CardBox("字体") {
        SliderRow("字号", v.n(Config.KEY_FONT_SIZE, 22), 8, 48, " sp",
            v.setInt(Config.KEY_FONT_SIZE), first = true)
        SwitchRow("跟随系统字体", v.b(Config.KEY_FOLLOW_SYSTEM_FONT),
            v.setBool(Config.KEY_FOLLOW_SYSTEM_FONT))
    }
    SectionLabel("翻译字幕")
    CardBox("翻译字幕") {
        SliderRow("翻译字号", v.n(Config.KEY_TRANS_SIZE, 62), 30, 150, " %",
            v.setInt(Config.KEY_TRANS_SIZE), first = true)
        SliderRow("相对主歌词水平偏移", v.n(Config.KEY_TRANS_OFS_X, 0), -300, 300, " dp",
            v.setInt(Config.KEY_TRANS_OFS_X))
        SliderRow("相对主歌词垂直偏移", v.n(Config.KEY_TRANS_OFS_Y, 0), -200, 300, " dp",
            v.setInt(Config.KEY_TRANS_OFS_Y))
    }
    SectionLabel("副歌词")
    CardBox("副歌词") {
        SwitchRow("副歌词（上下句）", v.b(Config.KEY_SUB_LYRIC),
            v.setBool(Config.KEY_SUB_LYRIC), first = true)
        SliderRow("上下句间距", v.n(Config.KEY_SUB_LYRIC_GAP, 5), 0, 40, " dp",
            v.setInt(Config.KEY_SUB_LYRIC_GAP))
        SwitchRow("副歌词也显示翻译", v.b(Config.KEY_SUB_TRANS),
            v.setBool(Config.KEY_SUB_TRANS))
        SliderRow("翻译额外间距", v.n(Config.KEY_SUB_TRANS_GAP, 6), -40, 60, " dp",
            v.setInt(Config.KEY_SUB_TRANS_GAP))
    }
    SectionLabel("显示")
    CardBox("显示") {
        SwitchRow("凝光取色", v.b(Config.KEY_ALBUM_THEME), { on ->
            v[Config.KEY_ALBUM_THEME] = on.toString()
            v[Config.KEY_ALBUM_MODE] = "1"
        }, first = true, sub = "歌词与粒子统一使用封面颜色")
        SwitchRow("边缘渐隐", v.b(Config.KEY_EDGE_FADE), v.setBool(Config.KEY_EDGE_FADE))

        SwitchRow("隐藏原版歌词", v.b(Config.KEY_HIDE_ORIGINAL), v.setBool(Config.KEY_HIDE_ORIGINAL))
    }
    SectionLabel("刷新率")
    CardBox("刷新率") {
        SwitchRow("高刷新率", v.b(Config.KEY_FRAME_RATE_ENABLED),
            v.setBool(Config.KEY_FRAME_RATE_ENABLED), first = true)
        OptionsRow(
            "挡位", v.n(Config.KEY_FRAME_RATE, 120),
            listOf(0 to "不限制", 60 to "60", 90 to "90", 120 to "120"),
            v.setInt(Config.KEY_FRAME_RATE)
        )
    }
    SectionLabel("陀螺仪")
    CardBox("陀螺仪") {
        SwitchRow("歌词随手机摆动", v.b(Config.KEY_TILT_LYRIC),
            v.setBool(Config.KEY_TILT_LYRIC), first = true)
        SliderRow("摆动幅度", v.n(Config.KEY_TILT_AMOUNT, 100), 0, 300, "%",
            v.setInt(Config.KEY_TILT_AMOUNT))
        SliderRow("归位速度", v.n(Config.KEY_TILT_RETURN, 450), 80, 2000, " ms",
            v.setInt(Config.KEY_TILT_RETURN))
        SwitchRow("反转左右方向", v.b(Config.KEY_TILT_INVERT_X),
            v.setBool(Config.KEY_TILT_INVERT_X))
        SwitchRow("反转上下方向", v.b(Config.KEY_TILT_INVERT_Y),
            v.setBool(Config.KEY_TILT_INVERT_Y))
    }
}

@Composable
private fun PageEffects(v: SnapshotStateMap<String, String>) {
    SectionLabel("流光")
    CardBox("流光") {
        SliderRow("流动速度", v.n(Config.KEY_FLOW_SPEED, 60), 0, 300, "",
            v.setInt(Config.KEY_FLOW_SPEED), first = true)
        SliderRow("呼吸幅度", v.n(Config.KEY_BREATH_RANGE, 30), 0, 100, "%",
            v.setInt(Config.KEY_BREATH_RANGE))
        SliderRow("呼吸周期", v.n(Config.KEY_BREATH_PERIOD, 2400), 400, 6000, " ms",
            v.setInt(Config.KEY_BREATH_PERIOD))
    }
    SectionLabel("扭曲")
    CardBox("扭曲") {
        SwitchRow("扭曲效果", v.intSwitch(Config.KEY_WARP_EFFECT, 1),
            v.setIntSwitch(Config.KEY_WARP_EFFECT, 1), first = true)
        SliderRow("振幅", v.n(Config.KEY_WARP_AMP, 20), 0, 100, "",
            v.setInt(Config.KEY_WARP_AMP))
        SliderRow("频率", v.n(Config.KEY_WARP_FREQ, 30), 0, 100, "",
            v.setInt(Config.KEY_WARP_FREQ))
        SliderRow("速度", v.n(Config.KEY_WARP_SPEED, 40), 0, 100, "",
            v.setInt(Config.KEY_WARP_SPEED))
    }

}

@Composable
private fun ConstellationDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    v: SnapshotStateMap<String, String>
) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = show
    if (!visible.currentState && !visible.targetState) {
        return
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(tween(160, easing = EaseOut)) +
                    scaleIn(tween(200, easing = EaseOut), initialScale = 0.94f),
            exit = fadeOut(tween(140)) +
                    scaleOut(tween(160, easing = EaseOut), targetScale = 0.96f)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = CardBg,
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Text("星座设置", color = TextMain, fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Column {
                        SliderRow("扩散范围", v.n(Config.KEY_CONST_SPREAD, 100), 40, 300, "%",
                            v.setInt(Config.KEY_CONST_SPREAD), first = true)
                        SliderRow("连线距离", v.n(Config.KEY_CONST_LINK_DIST, 220), 80, 700, " dp",
                            v.setInt(Config.KEY_CONST_LINK_DIST))
                        SliderRow("每点连线数", v.n(Config.KEY_CONST_LINKS, 2), 1, 3, "",
                            v.setInt(Config.KEY_CONST_LINKS))
                        SliderRow("连线透明度", v.n(Config.KEY_CONST_OPACITY, 70), 0, 100, "%",
                            v.setInt(Config.KEY_CONST_OPACITY))
                        SliderRow("渐隐时间", v.n(Config.KEY_CONST_FADE, 600), 0, 4000, " ms",
                            v.setInt(Config.KEY_CONST_FADE))
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text("完成") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageParticles(v: SnapshotStateMap<String, String>) {
    var showConst by remember { mutableStateOf(false) }
    SectionLabel("粒子开关")
    CardBox("粒子开关") {
        SwitchRow("随进度炸开粒子", v.b(Config.KEY_BURST),
            v.setBool(Config.KEY_BURST), first = true)
        SwitchRow("每整句一炸", v.intSwitch(Config.KEY_BURST_SYNC, 1),
            v.setIntSwitch(Config.KEY_BURST_SYNC, 1))
        SwitchRow(
            "粒子触摸互动",
            v.b(Config.KEY_TOUCH_REACT),
            v.setBool(Config.KEY_TOUCH_REACT),
            sub = "（需要给予本应用 root 权限）"
        )
        SwitchRow("粒子随机小幅旋转", v.b(Config.KEY_PARTICLE_SPIN),
            v.setBool(Config.KEY_PARTICLE_SPIN))
        SwitchRow("粒子 3D 旋转", v.b(Config.KEY_PARTICLE_3D), v.setBool(Config.KEY_PARTICLE_3D))
        SwitchRow("粒子拖尾", v.b(Config.KEY_PARTICLE_TRAIL),
            v.setBool(Config.KEY_PARTICLE_TRAIL))

    }
    SectionLabel("拖尾")
    CardBox("拖尾") {
        SliderRow("拖尾长度", v.n(Config.KEY_TRAIL_LENGTH, 200), 0, 200, "",
            v.setInt(Config.KEY_TRAIL_LENGTH), first = true)
        SliderRow("存在时间", v.n(Config.KEY_TRAIL_DURATION, 800), 0, 800, " ms",
            v.setInt(Config.KEY_TRAIL_DURATION))
        SliderRow("透明度", v.n(Config.KEY_TRAIL_OPACITY, 30), 0, 100, "%",
            v.setInt(Config.KEY_TRAIL_OPACITY))
    }
    SectionLabel("炸开算法")
    CardBox("炸开算法") {
        MultiOptionsRow(
            "炸开算法",
            v.t(Config.KEY_COMBO_LIST).ifEmpty { v.n(Config.KEY_BURST_ALGORITHM, 0).toString() },
            ALGO_OPTIONS,
            { csv -> v[Config.KEY_COMBO_LIST] = csv },
            first = true,
            onLongPress = { picked -> if (picked == 7) showConst = true }
        )
        OptionsRow("组合分配", v.n(Config.KEY_COMBO_MODE, 0),
            listOf(0 to "平分粒子", 1 to "各自足量"),
            v.setInt(Config.KEY_COMBO_MODE))
        ConstellationDialog(show = showConst, onDismiss = { showConst = false }, v = v)
        TenthsRow("粒子密度", Config.KEY_BURST_DENSITY_TENTHS, v, 100, 5, 300, "")
        SliderRow("炸开速度", v.n(Config.KEY_BURST_SPEED, 340), 50, 1000, " px/s",
            v.setInt(Config.KEY_BURST_SPEED))
        TenthsRow("火花寿命", Config.KEY_BURST_LIFE, v, 18, 3, 800, "s")
        TenthsRow("火花大小", Config.KEY_BURST_SIZE, v, 30, 1, 2000, "px")
        SliderRow("下落重力", v.n(Config.KEY_BURST_GRAVITY, 220), 0, 800, " px/s²",
            v.setInt(Config.KEY_BURST_GRAVITY))
        SliderRow("空气阻力", v.n(Config.KEY_BURST_DRAG, 40), 0, 100, "",
            v.setInt(Config.KEY_BURST_DRAG))
        SliderRow("同屏上限", v.n(Config.KEY_MAX_PARTICLES, 1600), 100, 3000, "",
            v.setInt(Config.KEY_MAX_PARTICLES))
    }
    SectionLabel("形状")
    CardBox("形状") {
        OptionsRow(
            "粒子形状", v.n(Config.KEY_PARTICLE_SHAPE, 0),
            listOf(0 to "圆", 1 to "星", 2 to "三角", 3 to "樱花", 4 to "细线",
                5 to "十字", 6 to "雪花", 7 to "随机"),
            v.setInt(Config.KEY_PARTICLE_SHAPE), first = true
        )
    }
}

@Composable
private fun PagePosition(v: SnapshotStateMap<String, String>) {
    SectionLabel("歌词位置")
    CardBox("歌词位置") {
        SliderRow("水平", v.n(Config.KEY_OVERLAY_X, 50), 0, 100, "%",
            v.setInt(Config.KEY_OVERLAY_X), first = true)
        SliderRow("垂直", v.n(Config.KEY_OVERLAY_Y, 50), 0, 100, "%",
            v.setInt(Config.KEY_OVERLAY_Y))
    }
    SectionLabel("粒子位置")
    CardBox("粒子位置") {
        SwitchRow("粒子与歌词分离", v.b(Config.KEY_PARTICLE_SEPARATE),
            v.setBool(Config.KEY_PARTICLE_SEPARATE), first = true)
        SliderRow("粒子水平", v.n(Config.KEY_PARTICLE_PX, 50), 0, 100, "%",
            v.setInt(Config.KEY_PARTICLE_PX))
        SliderRow("粒子垂直", v.n(Config.KEY_PARTICLE_PY, 50), 0, 100, "%",
            v.setInt(Config.KEY_PARTICLE_PY))
        SliderRow("粒子计算线程", v.n(Config.KEY_PARTICLE_CORES, 2), 1, 8, "",
            v.setInt(Config.KEY_PARTICLE_CORES))
    }
    SectionLabel("风")
    CardBox("风") {
        SwitchRow("风力", v.b(Config.KEY_WIND), v.setBool(Config.KEY_WIND), first = true)
        SliderRow("风速", v.n(Config.KEY_WIND_SPEED, 30), 0, 100, "",
            v.setInt(Config.KEY_WIND_SPEED))
        SliderRow("风向", v.n(Config.KEY_WIND_ANGLE, 0), 0, 360, "°",
            v.setInt(Config.KEY_WIND_ANGLE))
    }
}

private val ALGO_OPTIONS = listOf(
                0 to "球形", 1 to "字形", 2 to "爱心", 3 to "圆环", 4 to "螺旋",
                5 to "双层烟花", 6 to "音符", 7 to "星座(可自定义)", 8 to "萤火虫",
                9 to "樱花飘落", 10 to "黑洞吸入", 11 to "引力弹弓", 12 to "流星雨",
                13 to "波纹", 14 to "像素风", 15 to "墨滴", 16 to "闪电", 17 to "心跳脉冲",
                18 to "万花筒", 19 to "星系旋臂", 20 to "龙卷风", 21 to "火焰",
                22 to "磁场线", 23 to "3D球面", 24 to "蜂群", 25 to "数字雨",
                26 to "纸屑", 27 to "冲击波", 28 to "光绘", 29 to "量子云",
                30 to "霓虹灯管", 31 to "水滴", 32 to "时间倒流"
)



/** 从 Compose 的 Context 里找出当前 Activity（PixelCopy 需要 window）。 */
private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
