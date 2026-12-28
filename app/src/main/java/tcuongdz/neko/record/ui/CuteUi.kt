package tcuongdz.neko.record.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tcuongdz.neko.record.R
import tcuongdz.neko.record.data.CuteColorTheme
import tcuongdz.neko.record.data.CutePattern
import tcuongdz.neko.record.service.Phase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// Exact 1:1 port of the NekoAutolive "Cute Pastel Bento & Kawaii Jelly" web UI.

val CuteJellyEase = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
val CutePlushEase = CubicBezierEasing(0.22f, 1.38f, 0.36f, 1f)
val CuteSilkEase = CubicBezierEasing(0.25f, 0.8f, 0.25f, 1f)

private val SparkOutEase = CubicBezierEasing(0.2f, 0.8f, 0.3f, 1f)

private fun animatorsAllowed(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

enum class CuteTone { NEUTRAL, PINK, MINT, BUTTER, TARO, ERROR }

@Composable
private fun toneColors(tone: CuteTone): Triple<Color, Color, Color> {
    val p = LocalCutePalette.current
    return when (tone) {
        CuteTone.PINK -> Triple(p.pk, p.pkLine, p.pkJelly)
        CuteTone.MINT -> Triple(p.mt, p.mtLine, p.mtJelly)
        CuteTone.BUTTER -> Triple(p.bt, p.btLine, p.btJelly)
        CuteTone.TARO -> Triple(p.tr, p.trLine, p.trJelly)
        CuteTone.ERROR -> Triple(p.er, p.erLine, p.erJelly)
        CuteTone.NEUTRAL -> Triple(p.card, p.line, p.jelly)
    }
}

@Composable
private fun toneInk(tone: CuteTone): Color {
    val p = LocalCutePalette.current
    return when (tone) {
        CuteTone.PINK -> p.pkInk
        CuteTone.MINT -> p.mtInk
        CuteTone.BUTTER -> p.btInk
        CuteTone.TARO -> p.trInk
        CuteTone.ERROR -> p.erInk
        CuteTone.NEUTRAL -> p.tx
    }
}

// ------------------------------- sparkle burst & jelly toast overlay

data class SparkleParticle(
    val id: Long,
    val glyph: String,
    val originX: Float,
    val originY: Float,
    val dx: Float,
    val dy: Float,
    val rot: Float,
    val durationMs: Int
)

class CuteFxController internal constructor(private val scope: CoroutineScope) {
    private var nextId = 0L
    val particles = mutableStateListOf<SparkleParticle>()

    var toastMessage by mutableStateOf<String?>(null)
        private set
    var toastVisible by mutableStateOf(false)
        private set
    private var toastJob: Job? = null

    fun sparkleBurst(
        origin: Offset,
        glyphs: List<String> = listOf("✨", "💖", "🌸", "⭐", "🐾")
    ) {
        if (!animatorsAllowed()) return
        repeat(6) { i ->
            val ang = (-PI / 2.0) + (Random.nextFloat() - 0.5f) * 2.3
            val dist = 36f + Random.nextFloat() * 44f
            val dx = (cos(ang) * dist).toFloat()
            val dy = (sin(ang) * dist - 14.0).toFloat()
            val rot = (Random.nextFloat() - 0.5f) * 90f
            val dur = 720 + Random.nextInt(200)
            val id = nextId++
            particles.add(
                SparkleParticle(
                    id = id,
                    glyph = glyphs[i % glyphs.size],
                    originX = origin.x,
                    originY = origin.y,
                    dx = dx,
                    dy = dy,
                    rot = rot,
                    durationMs = dur
                )
            )
            scope.launch {
                delay(dur.toLong() + 60L)
                particles.removeAll { it.id == id }
            }
        }
    }

    fun toast(message: String, durationMs: Long = 2600L) {
        toastJob?.cancel()
        toastMessage = message
        toastVisible = true
        toastJob = scope.launch {
            delay(durationMs)
            toastVisible = false
            delay(320L)
            if (!toastVisible) toastMessage = null
        }
    }
}

val LocalCuteFx = compositionLocalOf<CuteFxController?> { null }

@Composable
fun rememberCuteFxController(): CuteFxController {
    val scope = rememberCoroutineScope()
    return remember(scope) { CuteFxController(scope) }
}

@Composable
fun CuteFxOverlay(controller: CuteFxController, modifier: Modifier = Modifier) {
    val p = LocalCutePalette.current
    val density = LocalDensity.current
    Box(modifier = modifier.fillMaxSize()) {
        // Sparkle burst particles
        controller.particles.forEach { sp ->
            val progress = remember(sp.id) { Animatable(0f) }
            LaunchedEffect(sp.id) {
                progress.animateTo(1f, tween(sp.durationMs, easing = SparkOutEase))
            }
            val t = progress.value
            val pxDx = with(density) { sp.dx.dp.toPx() }
            val pxDy = with(density) { sp.dy.dp.toPx() }
            val sc = if (t < 0.45f) {
                0.3f + (1.15f - 0.3f) * (t / 0.45f)
            } else {
                1.15f + (0.5f - 1.15f) * ((t - 0.45f) / 0.55f)
            }
            val alpha = if (t < 0.45f) 1f else 1f - ((t - 0.45f) / 0.55f)
            val rot = sp.rot * t
            val curX = sp.originX + pxDx * t
            val curY = sp.originY + pxDy * t
            Text(
                text = sp.glyph,
                fontSize = 16.sp,
                modifier = Modifier
                    .offset { IntOffset((curX - 18f).roundToInt(), (curY - 18f).roundToInt()) }
                    .graphicsLayer {
                        scaleX = sc
                        scaleY = sc
                        rotationZ = rot
                        this.alpha = alpha.coerceIn(0f, 1f)
                    }
            )
        }

        // Floating jelly toast pill at top center
        val msg = controller.toastMessage
        if (msg != null) {
            val anim = remember { Animatable(0f) }
            LaunchedEffect(controller.toastVisible, msg) {
                if (controller.toastVisible) {
                    anim.snapTo(0f)
                    anim.animateTo(1f, tween(440, easing = CuteJellyEase))
                } else {
                    anim.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
                }
            }
            val v = anim.value
            val risePx = with(density) { 36.dp.toPx() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp, start = 16.dp, end = 16.dp)
                    .graphicsLayer {
                        translationY = (1f - v) * -risePx
                        scaleX = 0.7f + 0.3f * v
                        scaleY = 0.7f + 0.3f * v
                        alpha = v.coerceIn(0f, 1f)
                    }
                    .shadow(10.dp, RoundedCornerShape(99.dp), clip = false, ambientColor = Color(0x1F785A3C), spotColor = Color(0x1F785A3C))
                    .cuteJelly(
                        radius = 99.dp,
                        fill = p.bt,
                        borderColor = p.btLine,
                        shadowColor = p.btJelly,
                        borderWidth = 2.dp,
                        shadow = 4.dp
                    )
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                    color = p.btInk,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ------------------------------- motion helpers

// kawaiiFloat: 3.6s ease-in-out bobbing & tilting sticker.
@Composable
fun Modifier.cuteFloat(enabled: Boolean = true): Modifier {
    if (!enabled || !remember { animatorsAllowed() }) return this
    val inf = rememberInfiniteTransition(label = "kawaiiFloat")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kawaiiFloatT"
    )
    val rise = with(LocalDensity.current) { 6.dp.toPx() }
    return graphicsLayer {
        translationY = -rise * t
        rotationZ = -6f + 4f * t
    }
}

// chipFloatA (5.2s, -1.2deg) & chipFloatB (5.8s, +1.2deg)
@Composable
fun Modifier.cuteChipFloat(variant: Int = 0): Modifier {
    if (!remember { animatorsAllowed() }) return this
    val inf = rememberInfiniteTransition(label = "chipFloat$variant")
    val duration = if (variant % 2 == 0) 2600 else 2900
    val tilt = if (variant % 2 == 0) -1.2f else 1.2f
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chipFloatT$variant"
    )
    val rise = with(LocalDensity.current) { 4.dp.toPx() }
    return graphicsLayer {
        translationY = -rise * t
        rotationZ = tilt * t
    }
}

// staggerIn: translateY(22px) scale(.9) -> none, 520ms JELLY ease, delayed by index * 48ms
@Composable
fun Modifier.cuteStaggerIn(index: Int, key: Any? = Unit, stepMs: Int = 48): Modifier {
    if (!remember { animatorsAllowed() }) return this
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        delay((index.coerceAtMost(10) * stepMs).toLong())
        progress.animateTo(1f, tween(520, easing = CuteJellyEase))
    }
    val drop = with(LocalDensity.current) { 22.dp.toPx() }
    return graphicsLayer {
        val v = progress.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * drop
        val sc = 0.9f + 0.1f * v
        scaleX = sc
        scaleY = sc
    }
}

// liveGlow: 2.4s pulsing pink halo ring around live cards.
@Composable
fun Modifier.cuteLiveGlow(active: Boolean, radius: Dp, ringColor: Color): Modifier {
    if (!active || !remember { animatorsAllowed() }) return this
    val inf = rememberInfiniteTransition(label = "liveGlow")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveGlowT"
    )
    return this.drawBehind {
        val spread = 7.dp.toPx() * t
        val r = radius.toPx() + spread
        val alpha = 0.22f * (1f - t)
        if (alpha > 0.005f) {
            drawRoundRect(
                color = ringColor.copy(alpha = alpha),
                topLeft = Offset(-spread, -spread),
                size = Size(size.width + spread * 2f, size.height + spread * 2f),
                cornerRadius = CornerRadius(r)
            )
        }
    }
}

// liveBadgeWiggle: 2.8s periodic wiggle on the LIVE badge.
@Composable
fun Modifier.cuteBadgeWiggle(active: Boolean): Modifier {
    if (!active || !remember { animatorsAllowed() }) return this
    val inf = rememberInfiniteTransition(label = "liveBadgeWiggle")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wiggleT"
    )
    val rot = when {
        t < 0.15f -> -4f * (t / 0.15f)
        t < 0.30f -> -4f + 7f * ((t - 0.15f) / 0.15f)
        t < 0.45f -> 3f * (1f - (t - 0.30f) / 0.15f)
        else -> 0f
    }
    val sc = when {
        t < 0.15f -> 1f + 0.04f * (t / 0.15f)
        t < 0.30f -> 1.04f
        t < 0.45f -> 1.04f - 0.04f * ((t - 0.30f) / 0.15f)
        else -> 1f
    }
    return graphicsLayer {
        rotationZ = rot
        scaleX = sc
        scaleY = sc
    }
}

// liveWave: 1.4s gentle pulse + opacity fade.
@Composable
fun Modifier.cuteLiveWave(active: Boolean = true): Modifier {
    if (!active || !remember { animatorsAllowed() }) return this
    val inf = rememberInfiniteTransition(label = "liveWave")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveWaveT"
    )
    return graphicsLayer {
        val s = 0.92f + 0.18f * t
        scaleX = s
        scaleY = s
        alpha = 0.75f + 0.25f * t
    }
}

// nekoJump: exact 720ms squash-and-stretch jump for the mascot.
class CuteHopper internal constructor(
    private val enabled: Boolean,
    private val liftAnim: Animatable<Float, AnimationVector1D>,
    private val sxAnim: Animatable<Float, AnimationVector1D>,
    private val syAnim: Animatable<Float, AnimationVector1D>,
    private val tiltAnim: Animatable<Float, AnimationVector1D>,
    private val upPx: Float,
    private val downPx: Float,
    private val scope: CoroutineScope
) {
    val modifier: Modifier = Modifier.graphicsLayer {
        translationY = liftAnim.value
        scaleX = sxAnim.value
        scaleY = syAnim.value
        rotationZ = tiltAnim.value
        transformOrigin = TransformOrigin(0.5f, 1f)
    }

    fun play() {
        if (!enabled) return
        scope.launch {
            coroutineScope {
                launch { liftAnim.animateTo(0f, jumpLift()) }
                launch { sxAnim.animateTo(1f, jumpScaleX()) }
                launch { syAnim.animateTo(1f, jumpScaleY()) }
                launch { tiltAnim.animateTo(0f, jumpTilt()) }
            }
        }
    }

    private fun jumpLift() = keyframes<Float> {
        durationMillis = 720
        0f at 0 using CuteJellyEase
        downPx at 144 using CuteJellyEase
        -upPx at 345 using CuteJellyEase
        1f at 518 using CuteJellyEase
        (-3f * downPx / 4f) at 633 using CuteJellyEase
        0f at 720
    }

    private fun jumpScaleX() = keyframes<Float> {
        durationMillis = 720
        1f at 0 using CuteJellyEase
        1.14f at 144 using CuteJellyEase
        0.92f at 345 using CuteJellyEase
        1.06f at 518 using CuteJellyEase
        0.98f at 633 using CuteJellyEase
        1f at 720
    }

    private fun jumpScaleY() = keyframes<Float> {
        durationMillis = 720
        1f at 0 using CuteJellyEase
        0.84f at 144 using CuteJellyEase
        1.12f at 345 using CuteJellyEase
        0.94f at 518 using CuteJellyEase
        1.02f at 633 using CuteJellyEase
        1f at 720
    }

    private fun jumpTilt() = keyframes<Float> {
        durationMillis = 720
        0f at 0 using CuteJellyEase
        (-4f) at 345 using CuteJellyEase
        3f at 518 using CuteJellyEase
        0f at 720
    }
}

@Composable
fun rememberCuteHopper(): CuteHopper {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val enabled = remember { animatorsAllowed() }
    val lift = remember { Animatable(0f) }
    val sx = remember { Animatable(1f) }
    val sy = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    val up = with(density) { 18.dp.toPx() }
    val down = with(density) { 4.dp.toPx() }
    return remember(enabled, up, down) {
        CuteHopper(enabled, lift, sx, sy, tilt, up, down, scope)
    }
}

// dockHop: exact 5-keyframe 620ms squash-and-stretch hop for the tapped dock icon.
@Composable
private fun Modifier.cuteDockHop(trigger: Int): Modifier {
    if (!remember { animatorsAllowed() }) return this
    val sx = remember { Animatable(1f) }
    val sy = remember { Animatable(1f) }
    val ty = remember { Animatable(0f) }
    val rot = remember { Animatable(0f) }
    val h = with(LocalDensity.current) { 7.dp.toPx() }
    val down = with(LocalDensity.current) { 1.dp.toPx() }
    val bounce = with(LocalDensity.current) { 2.dp.toPx() }

    LaunchedEffect(trigger) {
        if (trigger == 0) {
            // Another tab was tapped: this icon's hop was cancelled halfway, so
            // settle it back to rest instead of leaving it squashed or tilted.
            coroutineScope {
                launch { sx.animateTo(1f, tween(140, easing = CuteSilkEase)) }
                launch { sy.animateTo(1f, tween(140, easing = CuteSilkEase)) }
                launch { ty.animateTo(0f, tween(140, easing = CuteSilkEase)) }
                launch { rot.animateTo(0f, tween(140, easing = CuteSilkEase)) }
            }
            return@LaunchedEffect
        }
        coroutineScope {
            launch {
                sx.snapTo(1f)
                sx.animateTo(1f, keyframes {
                    durationMillis = 620
                    1f at 0 using CuteJellyEase
                    0.78f at 155 using CuteJellyEase
                    1.18f at 341 using CuteJellyEase
                    0.95f at 484 using CuteJellyEase
                    1f at 620
                })
            }
            launch {
                sy.snapTo(1f)
                sy.animateTo(1f, keyframes {
                    durationMillis = 620
                    1f at 0 using CuteJellyEase
                    1.24f at 155 using CuteJellyEase
                    0.84f at 341 using CuteJellyEase
                    1.06f at 484 using CuteJellyEase
                    1f at 620
                })
            }
            launch {
                ty.snapTo(0f)
                ty.animateTo(0f, keyframes {
                    durationMillis = 620
                    0f at 0 using CuteJellyEase
                    -h at 155 using CuteJellyEase
                    down at 341 using CuteJellyEase
                    -bounce at 484 using CuteJellyEase
                    0f at 620
                })
            }
            launch {
                rot.snapTo(0f)
                rot.animateTo(0f, keyframes {
                    durationMillis = 620
                    0f at 0 using CuteJellyEase
                    -6f at 155 using CuteJellyEase
                    4f at 341 using CuteJellyEase
                    0f at 484
                    0f at 620
                })
            }
        }
    }
    return graphicsLayer {
        translationY = ty.value
        scaleX = sx.value
        scaleY = sy.value
        rotationZ = rot.value
    }
}

// numPop: 450ms pop when a stat value changes.
@Composable
private fun CutePopNumber(
    text: String,
    color: Color,
    fontSizeSp: Float = 32f
) {
    val sc = remember { Animatable(1f) }
    val rot = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(text) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        if (!animatorsAllowed()) return@LaunchedEffect
        coroutineScope {
            launch {
                sc.snapTo(1f)
                sc.animateTo(1f, keyframes {
                    durationMillis = 450
                    1f at 0 using CuteJellyEase
                    1.26f at 180 using CuteJellyEase
                    1f at 450
                })
            }
            launch {
                rot.snapTo(0f)
                rot.animateTo(0f, keyframes {
                    durationMillis = 450
                    0f at 0 using CuteJellyEase
                    -3f at 180 using CuteJellyEase
                    0f at 450
                })
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge.copy(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.08f).sp
        ),
        color = color,
        maxLines = 1,
        modifier = Modifier.graphicsLayer {
            scaleX = sc.value
            scaleY = sc.value
            rotationZ = rot.value
        }
    )
}

// Jelly card with distinct border color (--line) and hard shadow (--jelly).
@Composable
fun Modifier.cuteJelly(
    radius: Dp,
    fill: Color,
    borderColor: Color = LocalCutePalette.current.line,
    shadowColor: Color = LocalCutePalette.current.jelly,
    borderWidth: Dp = 2.dp,
    shadow: Dp = 4.dp
): Modifier = this.drawBehind {
    val corner = CornerRadius(radius.toPx())
    val s = shadow.toPx()
    if (s > 0.1f) {
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(0f, s),
            size = size,
            cornerRadius = corner
        )
    }
    drawRoundRect(color = fill, size = size, cornerRadius = corner)
    if (borderWidth > 0.dp) {
        drawRoundRect(
            color = borderColor,
            size = size,
            cornerRadius = corner,
            style = Stroke(width = borderWidth.toPx())
        )
    }
}

// True tactile candy button press: sinks down AND shrinks its hard shadow to 0!
@Composable
fun Modifier.cuteJellyPress(
    source: InteractionSource,
    radius: Dp,
    fill: Color,
    borderColor: Color,
    shadowColor: Color,
    borderWidth: Dp = 2.dp,
    baseShadow: Dp = 4.dp,
    pressedShadow: Dp = 0.dp,
    pressedScale: Float = 0.97f
): Modifier {
    val allowed = remember { animatorsAllowed() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed && allowed) 1f else 0f,
        animationSpec = if (pressed) tween(90) else tween(240, easing = CuteJellyEase),
        label = "jellyPress"
    )
    val sinkPx = with(LocalDensity.current) { (baseShadow - pressedShadow).toPx() }
    return this
        .graphicsLayer {
            translationY = sinkPx * press
            val s = 1f - (1f - pressedScale) * press
            scaleX = s
            scaleY = s
        }
        .drawBehind {
            val corner = CornerRadius(radius.toPx())
            val curShadow = ((baseShadow.toPx() * (1f - press)) + (pressedShadow.toPx() * press)).coerceAtLeast(0f)
            if (curShadow > 0.2f) {
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(0f, curShadow),
                    size = size,
                    cornerRadius = corner
                )
            }
            drawRoundRect(color = fill, size = size, cornerRadius = corner)
            if (borderWidth > 0.dp) {
                drawRoundRect(
                    color = borderColor,
                    size = size,
                    cornerRadius = corner,
                    style = Stroke(width = borderWidth.toPx())
                )
            }
        }
}

// ------------------------------- animated SVG mascot (exact 1:1 from MASCOT)

@Composable
fun CuteMascot(
    modifier: Modifier = Modifier,
    hopper: CuteHopper? = null
) {
    val allowed = remember { animatorsAllowed() }
    val inf = rememberInfiniteTransition(label = "mascot")

    // nekoBreathe: 4.2s
    val breathe by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    ) else remember { mutableStateOf(0f) }

    // nekoEarL: 6.5s
    val earLT by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Restart),
        label = "earL"
    ) else remember { mutableStateOf(0f) }
    val earLRot = when {
        earLT < 0.80f -> 0f
        earLT < 0.85f -> -8f * ((earLT - 0.80f) / 0.05f)
        earLT < 0.90f -> -8f + 11f * ((earLT - 0.85f) / 0.05f)
        earLT < 0.94f -> 3f - 8f * ((earLT - 0.90f) / 0.04f)
        else -> -5f * (1f - (earLT - 0.94f) / 0.06f)
    }

    // nekoEarR: 7.2s
    val earRT by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
        label = "earR"
    ) else remember { mutableStateOf(0f) }
    val earRRot = when {
        earRT < 0.72f -> 0f
        earRT < 0.77f -> 8f * ((earRT - 0.72f) / 0.05f)
        earRT < 0.82f -> 8f - 11f * ((earRT - 0.77f) / 0.05f)
        earRT < 0.86f -> -3f + 8f * ((earRT - 0.82f) / 0.04f)
        else -> 5f * (1f - (earRT - 0.86f) / 0.14f)
    }

    // nekoBlink: 5.4s
    val blinkT by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5400, easing = LinearEasing), RepeatMode.Restart),
        label = "blink"
    ) else remember { mutableStateOf(0f) }
    val eyeScaleY = when {
        blinkT in 0.44f..0.46f -> 1f - 0.92f * ((blinkT - 0.44f) / 0.02f)
        blinkT in 0.46f..0.48f -> 0.08f + 0.92f * ((blinkT - 0.46f) / 0.02f)
        blinkT in 0.90f..0.92f -> 1f - 0.92f * ((blinkT - 0.90f) / 0.02f)
        blinkT in 0.92f..0.94f -> 0.08f + 0.92f * ((blinkT - 0.92f) / 0.02f)
        else -> 1f
    }

    // nekoBlush: 3.2s
    val blushT by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "blush"
    ) else remember { mutableStateOf(0.5f) }

    // heartFlutter: 1.4s
    val heartT by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "heart"
    ) else remember { mutableStateOf(0f) }
    val heartScale = when {
        heartT < 0.18f -> 1f + 0.22f * (heartT / 0.18f)
        heartT < 0.34f -> 1.22f - 0.26f * ((heartT - 0.18f) / 0.16f)
        heartT < 0.52f -> 0.96f + 0.19f * ((heartT - 0.34f) / 0.18f)
        else -> 1.15f - 0.15f * ((heartT - 0.52f) / 0.48f)
    }
    val heartRot = when {
        heartT < 0.18f -> -6f * (heartT / 0.18f)
        heartT < 0.34f -> -6f + 10f * ((heartT - 0.18f) / 0.16f)
        heartT < 0.52f -> 4f - 7f * ((heartT - 0.34f) / 0.18f)
        else -> -3f * (1f - (heartT - 0.52f) / 0.48f)
    }

    // nekoSparkle: 2.6s (spark B delayed 1.25s)
    val sparkAT by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sparkA"
    ) else remember { mutableStateOf(0.5f) }
    val sparkBPhase by if (allowed) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "sparkB"
    ) else remember { mutableStateOf(0.25f) }
    val sparkBShifted = (sparkBPhase + 1.25f / 2.6f) % 1f
    val sparkBT = if (sparkBShifted < 0.5f) sparkBShifted * 2f else (1f - sparkBShifted) * 2f

    val sinkPx = with(LocalDensity.current) { 2.dp.toPx() }
    val combined = modifier
        .then(hopper?.modifier ?: Modifier)
        .graphicsLayer {
            scaleX = 1f + 0.025f * breathe
            scaleY = 1f - 0.025f * breathe
            translationY = sinkPx * breathe
            transformOrigin = TransformOrigin(0.5f, 0.85f)
        }

    Canvas(modifier = combined) {
        val sx = size.width / 120f
        val sy = size.height / 104f
        val s = minOf(sx, sy)
        val ox = (size.width - 120f * s) / 2f
        val oy = (size.height - 104f * s) / 2f

        translate(left = ox, top = oy) {
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                val earStroke = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val furFill = Color(0xFFFFD9B8)
                val furStroke = Color(0xFFD9A576)
                val earInner = Color(0xFFFFB3C1)
                val headFill = Color(0xFFFFE8CF)
                val eyeDark = Color(0xFF4B3B31)
                val blushPink = Color(0xFFFFAFC0)

                // Ear Left (pivot near base 43.25, 39.5)
                rotate(degrees = earLRot, pivot = Offset(43.25f, 39.5f)) {
                    val outer = Path().apply {
                        moveTo(26f, 44f); lineTo(29f, 14f); lineTo(49f, 28f); close()
                    }
                    drawPath(outer, furFill)
                    drawPath(outer, furStroke, style = earStroke)
                    val inner = Path().apply {
                        moveTo(32f, 36f); lineTo(33.6f, 24f); lineTo(42.6f, 30.4f); close()
                    }
                    drawPath(inner, earInner)
                }

                // Ear Right (pivot near base 76.75, 39.5)
                rotate(degrees = earRRot, pivot = Offset(76.75f, 39.5f)) {
                    val outer = Path().apply {
                        moveTo(94f, 44f); lineTo(91f, 14f); lineTo(71f, 28f); close()
                    }
                    drawPath(outer, furFill)
                    drawPath(outer, furStroke, style = earStroke)
                    val inner = Path().apply {
                        moveTo(88f, 36f); lineTo(86.4f, 24f); lineTo(77.4f, 30.4f); close()
                    }
                    drawPath(inner, earInner)
                }

                // Head ellipse cx=60 cy=46 rx=36 ry=29
                drawOval(
                    color = headFill,
                    topLeft = Offset(24f, 17f),
                    size = Size(72f, 58f)
                )
                drawOval(
                    color = furStroke,
                    topLeft = Offset(24f, 17f),
                    size = Size(72f, 58f),
                    style = Stroke(2.6f)
                )

                // Eyes with blink
                withTransform({
                    scale(scaleX = 1f, scaleY = eyeScaleY, pivot = Offset(46f, 46f))
                }) {
                    drawOval(eyeDark, Offset(42.2f, 41.2f), Size(7.6f, 9.6f))
                    drawCircle(Color.White, 1.2f, Offset(47.4f, 44.2f))
                }
                withTransform({
                    scale(scaleX = 1f, scaleY = eyeScaleY, pivot = Offset(74f, 46f))
                }) {
                    drawOval(eyeDark, Offset(70.2f, 41.2f), Size(7.6f, 9.6f))
                    drawCircle(Color.White, 1.2f, Offset(75.4f, 44.2f))
                }

                // Blush cheeks
                val blushAlpha = 0.65f + 0.30f * blushT
                val blushScale = 1f + 0.10f * blushT
                withTransform({
                    scale(blushScale, blushScale, pivot = Offset(35f, 55f))
                }) {
                    drawOval(blushPink.copy(alpha = blushAlpha), Offset(28.5f, 51.2f), Size(13f, 7.6f))
                }
                withTransform({
                    scale(blushScale, blushScale, pivot = Offset(85f, 55f))
                }) {
                    drawOval(blushPink.copy(alpha = blushAlpha), Offset(78.5f, 51.2f), Size(13f, 7.6f))
                }

                // Nose and mouth
                val nose = Path().apply {
                    moveTo(57f, 52.5f); lineTo(63f, 52.5f); lineTo(60f, 55.7f); close()
                }
                drawPath(nose, Color(0xFFE88CA0))
                drawPath(nose, Color(0xFFE88CA0), style = Stroke(1.5f, join = StrokeJoin.Round))
                val mouth = Path().apply {
                    moveTo(60f, 55.7f); lineTo(60f, 57.2f)
                    moveTo(60f, 57.2f); quadraticTo(56.5f, 60.8f, 53.4f, 57.8f)
                    moveTo(60f, 57.2f); quadraticTo(63.5f, 60.8f, 66.6f, 57.8f)
                }
                drawPath(mouth, eyeDark, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                // Whiskers
                drawLine(furStroke, Offset(22f, 50f), Offset(13f, 48f), 2f, StrokeCap.Round)
                drawLine(furStroke, Offset(22f, 55f), Offset(13f, 57f), 2f, StrokeCap.Round)
                drawLine(furStroke, Offset(98f, 50f), Offset(107f, 48f), 2f, StrokeCap.Round)
                drawLine(furStroke, Offset(98f, 55f), Offset(107f, 57f), 2f, StrokeCap.Round)

                // Laptop lid
                drawRoundRect(Color(0xFFF3EFFE), Offset(22f, 66f), Size(76f, 30f), CornerRadius(8f))
                drawRoundRect(Color(0xFFBFB0EA), Offset(22f, 66f), Size(76f, 30f), CornerRadius(8f), style = Stroke(2.6f))
                drawRoundRect(Color.White, Offset(28f, 71f), Size(64f, 20f), CornerRadius(5f))
                drawRoundRect(Color(0xFFDDD3F7), Offset(28f, 71f), Size(64f, 20f), CornerRadius(5f), style = Stroke(2f))

                // Fluttering heart on laptop screen
                withTransform({
                    rotate(heartRot, pivot = Offset(60f, 80.5f))
                    scale(heartScale, heartScale, pivot = Offset(60f, 80.5f))
                }) {
                    val heart = Path().apply {
                        moveTo(60f, 87f)
                        cubicTo(52f, 82.6f, 52f, 77.4f, 52f, 77.4f)
                        cubicTo(52f, 73.5f, 57.5f, 72.5f, 60f, 75.6f)
                        cubicTo(62.5f, 72.5f, 68f, 73.5f, 68f, 77.4f)
                        cubicTo(68f, 82.6f, 60f, 87f, 60f, 87f)
                        close()
                    }
                    drawPath(heart, Color(0xFFFF8FA3))
                }

                // Laptop base
                drawRoundRect(Color(0xFFE9E2F7), Offset(14f, 94f), Size(92f, 8f), CornerRadius(4f))
                drawRoundRect(Color(0xFFBFB0EA), Offset(14f, 94f), Size(92f, 8f), CornerRadius(4f), style = Stroke(2.4f))

                // Paws
                drawOval(headFill, Offset(28f, 61.6f), Size(20f, 12.8f))
                drawOval(furStroke, Offset(28f, 61.6f), Size(20f, 12.8f), style = Stroke(2.4f))
                drawOval(headFill, Offset(72f, 61.6f), Size(20f, 12.8f))
                drawOval(furStroke, Offset(72f, 61.6f), Size(20f, 12.8f), style = Stroke(2.4f))

                // Sparkle A (gold, top-right)
                drawSparkle(
                    cx = 104f, cy = 27f, r = 7f,
                    color = Color(0xFFFFD76B).copy(alpha = 0.45f + 0.55f * sparkAT),
                    scale = 0.65f + 0.50f * sparkAT,
                    rot = 28f * sparkAT
                )
                // Sparkle B (pink, left)
                drawSparkle(
                    cx = 10f, cy = 35.6f, r = 5.6f,
                    color = Color(0xFFFFB3C1).copy(alpha = 0.45f + 0.55f * sparkBT),
                    scale = 0.65f + 0.50f * sparkBT,
                    rot = 28f * sparkBT
                )
            }
        }
    }
}

private fun DrawScope.drawSparkle(cx: Float, cy: Float, r: Float, color: Color, scale: Float, rot: Float) {
    withTransform({
        rotate(rot, pivot = Offset(cx, cy))
        scale(scale, scale, pivot = Offset(cx, cy))
    }) {
        val inner = r * 0.28f
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + r, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + r)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - r, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
        drawPath(p, color)
    }
}

// ------------------------------- sticker, switch, divider, pill

@Composable
fun CuteSticker(
    iconRes: Int,
    tone: CuteTone = CuteTone.BUTTER,
    boxSize: Dp = 48.dp,
    iconSize: Dp = 28.dp,
    modifier: Modifier = Modifier,
    floating: Boolean = true
) {
    val (bg, line, _) = toneColors(tone)
    val ink = toneInk(tone)
    Box(
        modifier = modifier
            .cuteFloat(floating)
            .size(boxSize)
            .cuteJelly(
                radius = boxSize * 0.354f,
                fill = bg,
                borderColor = line,
                shadow = 0.dp,
                borderWidth = 2.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = if (iconRes == R.drawable.cute_ic_bolt ||
                iconRes == R.drawable.cute_ic_live ||
                iconRes == R.drawable.cute_ic_heart_fill ||
                iconRes == R.drawable.cute_ic_star ||
                iconRes == R.drawable.cute_ic_warn
            ) Color.Unspecified else ink,
            modifier = Modifier.size(iconSize)
        )
        // Rotated top-left glossy highlight (.stk::after)
        Canvas(Modifier.fillMaxSize()) {
            rotate(degrees = -18f, pivot = Offset(size.width * 0.25f, size.height * 0.14f)) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(size.width * 0.125f, size.height * 0.085f),
                    size = Size(size.width * 0.25f, size.height * 0.105f),
                    cornerRadius = CornerRadius(size.height * 0.06f)
                )
            }
        }
    }
}

@Composable
fun CuteSticker(
    iconRes: Int,
    tint: Color,
    boxSize: Dp = 44.dp,
    iconSize: Dp = 26.dp,
    modifier: Modifier = Modifier,
    floating: Boolean = true
) {
    val p = LocalCutePalette.current
    Box(
        modifier = modifier
            .cuteFloat(floating)
            .size(boxSize)
            .cuteJelly(
                radius = boxSize * 0.354f,
                fill = tint,
                borderColor = p.line,
                shadow = 0.dp,
                borderWidth = 2.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(iconSize)
        )
        Canvas(Modifier.fillMaxSize()) {
            rotate(degrees = -18f, pivot = Offset(size.width * 0.25f, size.height * 0.14f)) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(size.width * 0.125f, size.height * 0.085f),
                    size = Size(size.width * 0.25f, size.height * 0.105f),
                    cornerRadius = CornerRadius(size.height * 0.06f)
                )
            }
        }
    }
}

// Page header (.ph): big 34sp ExtraBold title + floating 48dp glossy sticker + optional subtitle
@Composable
fun CutePageHeader(
    title: String,
    iconRes: Int,
    tone: CuteTone = CuteTone.BUTTER,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalCutePalette.current
    val stagger = LocalCuteStagger.current
    val order = remember { stagger.next++ }
    Column(modifier = modifier.fillMaxWidth().cuteStaggerIn(order)) {
        Row(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                    letterSpacing = 0.2.sp
                ),
                color = p.tx,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            CuteSticker(iconRes = iconRes, tone = tone, boxSize = 48.dp, iconSize = 28.dp)
        }
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = p.tx2,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

// Section header (.sec): white-ringed colored dot (.sd.c0..c3) + UPPERCASE 14sp ExtraBold label
@Composable
fun CuteSectionHeader(
    title: String,
    colorIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val p = LocalCutePalette.current
    val (dotBg, dotRing) = when (abs(colorIndex) % 4) {
        0 -> p.pkInk to p.pkJelly
        1 -> p.mtInk to p.mtJelly
        2 -> p.btInk to p.btJelly
        else -> p.trInk to p.trJelly
    }
    Row(
        modifier = modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .border(2.dp, dotRing, CircleShape)
                .padding(2.dp)
                .background(Color.White, CircleShape)
                .padding(1.dp)
                .background(dotBg, CircleShape)
        )
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                letterSpacing = 0.4.sp
            ),
            color = p.tx2
        )
    }
}

// Dashed divider (.frow+.frow{border-top:2px dashed var(--line)})
@Composable
fun CuteDashedDivider(
    color: Color = LocalCutePalette.current.line,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        )
    }
}

// Exact web switch (.sw): 62x34dp, thumb stretches while pressed, heart pops on check!
@Composable
fun CuteSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalCutePalette.current
    val fx = LocalCuteFx.current
    val view = LocalView.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    var centerInRoot by remember { mutableStateOf(Offset.Zero) }

    val width = 62.dp
    val height = 34.dp
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed) 34.dp else 26.dp,
        animationSpec = tween(220, easing = CuteJellyEase),
        label = "swThumbW"
    )
    val thumbOffset by animateDpAsState(
        targetValue = when {
            checked && pressed -> 22.dp
            checked -> 30.dp
            else -> 2.dp
        },
        animationSpec = tween(420, easing = CuteJellyEase),
        label = "swThumbX"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) p.on else p.off,
        animationSpec = tween(280),
        label = "swTrack"
    )
    val lineColor by animateColorAsState(
        targetValue = if (checked) p.mtInk else p.line,
        animationSpec = tween(280),
        label = "swLine"
    )

    val heartScale = remember { Animatable(if (checked) 1f else 0f) }
    val heartRot = remember { Animatable(0f) }
    LaunchedEffect(checked) {
        if (checked) {
            coroutineScope {
                launch {
                    heartScale.snapTo(0.4f)
                    heartScale.animateTo(1f, keyframes {
                        durationMillis = 420
                        0.4f at 0 using CuteJellyEase
                        1.25f at 273 using CuteJellyEase
                        1f at 420
                    })
                }
                launch {
                    heartRot.snapTo(-25f)
                    heartRot.animateTo(0f, keyframes {
                        durationMillis = 420
                        -25f at 0 using CuteJellyEase
                        8f at 273 using CuteJellyEase
                        0f at 420
                    })
                }
            }
        } else {
            heartScale.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { centerInRoot = it.boundsInRoot().center }
            .size(width, height)
            .cuteJelly(
                radius = height / 2,
                fill = trackColor,
                borderColor = lineColor,
                shadowColor = p.jelly,
                borderWidth = 2.dp,
                shadow = 3.dp
            )
            .clickable(
                interactionSource = source,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    val next = !checked
                    if (next) fx?.sparkleBurst(centerInRoot, listOf("♥", "🌟", "✨"))
                    onChange(next)
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(width = thumbWidth, height = 26.dp)
                .background(Color.White, CircleShape)
                .border(2.dp, lineColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Text(
                    "♥",
                    fontSize = 12.sp,
                    color = p.mtInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                        rotationZ = heartRot.value
                        alpha = heartScale.value.coerceIn(0f, 1f)
                    }
                )
            }
        }
    }
}

// ------------------------------- page chrome: background, top bar, dock

@Composable
fun CuteBackground(modifier: Modifier = Modifier) {
    val p = LocalCutePalette.current
    val pat = LocalCutePattern.current
    val bg by animateColorAsState(
        targetValue = p.bg,
        animationSpec = tween(450, easing = CuteSilkEase),
        label = "cuteBg"
    )
    val dot by animateColorAsState(
        targetValue = p.dot,
        animationSpec = tween(450, easing = CuteSilkEase),
        label = "cuteDot"
    )
    Canvas(modifier.fillMaxSize()) {
        drawRect(bg)
        when (pat) {
            CutePattern.DOTS -> {
                val step = 24.dp.toPx()
                val radius = 1.8.dp.toPx()
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(dot, radius = radius, center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
            CutePattern.GRID -> {
                val step = 26.dp.toPx()
                val stroke = 1.dp.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(dot, Offset(x, 0f), Offset(x, size.height), stroke)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(dot, Offset(0f, y), Offset(size.width, y), stroke)
                    y += step
                }
            }
            CutePattern.NONE -> Unit
        }
    }
}

// Round pill button for the top bar (.gbtn)
@Composable
fun CuteTopIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val p = LocalCutePalette.current
    val source = remember { MutableInteractionSource() }
    val view = LocalView.current
    Box(
        modifier = modifier
            .height(42.dp)
            .heightIn(min = 42.dp)
            .cuteJellyPress(
                source = source,
                radius = 99.dp,
                fill = p.card,
                borderColor = p.line,
                shadowColor = p.jelly,
                borderWidth = 2.dp,
                baseShadow = 4.dp,
                pressedShadow = 1.dp,
                pressedScale = 0.95f
            )
            .clickable(
                interactionSource = source,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                }
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

// Fixed top bar (#top): frosted --bg when scrolled + 2dp bottom --line border
@Composable
fun CuteTopBar(
    title: String,
    phase: Phase,
    scrolled: Boolean,
    showBack: Boolean = false,
    backLabel: String = "Cài đặt",
    onBack: (() -> Unit)? = null,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    pageKey: Any = Unit
) {
    val p = LocalCutePalette.current
    val fx = LocalCuteFx.current
    // setBar(): #top fades in and drops 12px, 380ms PLUSH, on every page change.
    val enter = remember { Animatable(1f) }
    LaunchedEffect(pageKey) {
        if (!animatorsAllowed()) return@LaunchedEffect
        enter.snapTo(0f)
        enter.animateTo(1f, tween(380, easing = CutePlushEase))
    }
    val enterDrop = with(LocalDensity.current) { 12.dp.toPx() }
    var palCenter by remember { mutableStateOf(Offset.Zero) }
    val showTitle = showBack || scrolled
    val titleAlpha by animateFloatAsState(
        targetValue = if (showTitle) 1f else 0f,
        animationSpec = tween(250),
        label = "ttAlpha"
    )
    val titleOffset by animateDpAsState(
        targetValue = if (showTitle) 0.dp else 8.dp,
        animationSpec = tween(420, easing = CuteJellyEase),
        label = "ttY"
    )
    val barBg by animateColorAsState(
        targetValue = if (scrolled) p.bg.copy(alpha = 0.92f) else Color.Transparent,
        animationSpec = tween(300),
        label = "barBg"
    )
    val barLine by animateColorAsState(
        targetValue = if (scrolled) p.line else Color.Transparent,
        animationSpec = tween(300),
        label = "barLine"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = enter.value.coerceIn(0f, 1f)
                translationY = (enter.value - 1f) * enterDrop
            }
            .fillMaxWidth()
            .background(barBg)
            .drawBehind {
                if (barLine.alpha > 0.01f) {
                    drawRect(
                        color = barLine,
                        topLeft = Offset(0f, size.height - 2.dp.toPx()),
                        size = Size(size.width, 2.dp.toPx())
                    )
                }
            }
            .statusBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 10.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(42.dp)) {
            // Left: back button or status pill
            if (showBack && onBack != null) {
                CuteTopIconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = p.tx,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            backLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                            color = p.tx
                        )
                    }
                }
            } else {
                CuteStatusPill(
                    phase = phase,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }

            // Center title (#tt)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                color = p.tx,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        alpha = titleAlpha
                        translationY = titleOffset.toPx()
                    }
            )

            // Right: palette button (cycles 7 themes with sparkle burst!)
            CuteTopIconButton(
                onClick = {
                    fx?.sparkleBurst(palCenter, listOf("🎨", "✨", "🌸"))
                    onCycleTheme()
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .onGloballyPositioned { palCenter = it.boundsInRoot().center }
            ) {
                Icon(
                    painterResource(R.drawable.cute_ic_pal),
                    contentDescription = "Đổi màu chủ đề",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun CuteStatusPill(phase: Phase, modifier: Modifier = Modifier) {
    val p = LocalCutePalette.current
    val isLive = phase == Phase.LIVE
    val (bg, line, _) = when (phase) {
        Phase.LIVE -> Triple(p.card, p.pkJelly, p.pkJelly)
        Phase.OPENING, Phase.ENDING, Phase.REBOOT -> Triple(p.bt, p.btLine, p.btJelly)
        Phase.WAITING -> Triple(p.mt, p.mtLine, p.mtJelly)
        Phase.IDLE -> Triple(p.off, p.line, p.jelly)
    }
    val ink = when (phase) {
        Phase.LIVE -> p.pkInk
        Phase.OPENING, Phase.ENDING, Phase.REBOOT -> p.btInk
        Phase.WAITING -> p.mtInk
        Phase.IDLE -> p.tx2
    }
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(2.dp, line),
        modifier = modifier.cuteBadgeWiggle(isLive)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CuteLiveDot(phase = phase, color = ink, size = 8.dp)
            Text(
                cutePhaseText(phase),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = ink
            )
        }
    }
}

// liveDot: dot scales 1 -> 0.75 AND casts an expanding fading ring outward!
@Composable
private fun CuteLiveDot(phase: Phase, color: Color, size: Dp) {
    val active = phase == Phase.LIVE && remember { animatorsAllowed() }
    val inf = rememberInfiniteTransition(label = "liveDot")
    val t by if (active) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "liveDotT"
    ) else remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .size(size)
            .drawBehind {
                if (active) {
                    val ringRadius = (this.size.width / 2f) + 5.dp.toPx() * t
                    drawCircle(
                        color = color.copy(alpha = (1f - t) * 0.7f),
                        radius = ringRadius
                    )
                }
            }
            .graphicsLayer {
                if (active) {
                    val s = if (t < 0.5f) 1f - 0.25f * (t * 2f) else 0.75f + 0.25f * ((t - 0.5f) * 2f)
                    scaleX = s
                    scaleY = s
                }
            }
            .clip(CircleShape)
            .background(color)
    )
}

data class CuteNavItem(val iconRes: Int, val label: String)

// Floating pill dock (#dock)
@Composable
fun CuteDock(
    items: List<CuteNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalCutePalette.current
    var hopIndex by remember { mutableIntStateOf(-1) }
    var hopTick by remember { mutableIntStateOf(0) }
    val view = LocalView.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp, top = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(99.dp),
                    clip = false,
                    ambientColor = Color(0x1A785A3C),
                    spotColor = Color(0x1A785A3C)
                )
                .cuteJelly(
                    radius = 99.dp,
                    fill = p.card.copy(alpha = 0.94f),
                    borderColor = p.line,
                    shadowColor = p.jelly,
                    borderWidth = 2.dp,
                    shadow = 5.dp
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val on = index == selected
                val bg by animateColorAsState(
                    targetValue = if (on) p.acs else Color.Transparent,
                    animationSpec = tween(280, easing = CuteSilkEase),
                    label = "dockBg$index"
                )
                val fg by animateColorAsState(
                    targetValue = if (on) p.ac else p.tx2,
                    animationSpec = tween(250),
                    label = "dockFg$index"
                )
                val raise by animateDpAsState(
                    targetValue = if (on) (-1).dp else 0.dp,
                    animationSpec = tween(250, easing = CuteJellyEase),
                    label = "dockY$index"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (on) 1.06f else 1f,
                    animationSpec = tween(250, easing = CuteJellyEase),
                    label = "dockIcS$index"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .graphicsLayer { translationY = raise.toPx() }
                        .clip(RoundedCornerShape(99.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                hopIndex = index
                                hopTick++
                                onSelect(index)
                            }
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painterResource(item.iconRes),
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier
                            .size(25.dp)
                            .cuteDockHop(if (index == hopIndex) hopTick else 0)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        color = fg
                    )
                }
            }
        }
    }
}

// Section with colored-dot header OUTSIDE above a clean white .grp card!
@Composable
fun CuteSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    colorIndex: Int = abs(title.hashCode()) % 4,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalCutePalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        CuteSectionHeader(title = title, colorIndex = colorIndex)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .cuteJelly(
                    radius = 24.dp,
                    fill = p.card,
                    borderColor = p.line,
                    shadowColor = p.jelly,
                    borderWidth = 2.dp,
                    shadow = 4.dp
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = p.tx2
                )
            }
            content()
        }
    }
}

@Composable
fun <T> CutePillRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val p = LocalCutePalette.current
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val source = remember(value) { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .cuteJellyPress(
                        source = source,
                        radius = 99.dp,
                        fill = if (on) p.tr else p.card,
                        borderColor = if (on) p.trLine else p.line,
                        shadowColor = if (on) p.trJelly else p.jelly,
                        borderWidth = 2.dp,
                        baseShadow = 3.dp,
                        pressedShadow = 0.dp,
                        pressedScale = 0.96f
                    )
                    .clickable(
                        interactionSource = source,
                        indication = null,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(value)
                        }
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (on) p.trInk else p.tx2
                )
            }
        }
    }
}

@Composable
fun CuteListRow(
    title: String,
    supporting: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalCutePalette.current
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.cuteArowPress(source, 16.dp) else Modifier)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = source, indication = null, onClick = onClick
                ) else Modifier
            )
            .heightIn(min = 52.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        icon?.let {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .cuteJelly(
                        radius = 14.dp,
                        fill = p.field,
                        borderColor = p.line,
                        shadowColor = p.jelly,
                        borderWidth = 2.dp,
                        shadow = 2.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    it,
                    contentDescription = null,
                    tint = p.ac,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                color = p.tx
            )
            supporting?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = p.tx2
                )
            }
        }
        trailing?.invoke()
    }
}

// Round candy button (.btn) with true press-into-shadow physics!
@Composable
fun CuteBigButton(
    text: String,
    iconRes: Int,
    onClick: () -> Unit,
    tint: Color = LocalCutePalette.current.mt,
    borderColor: Color = LocalCutePalette.current.mtLine,
    shadowColor: Color = LocalCutePalette.current.mtJelly,
    content: Color = LocalCutePalette.current.mtInk,
    burstGlyphs: List<String>? = null,
    modifier: Modifier = Modifier
) {
    val source = remember { MutableInteractionSource() }
    val fx = LocalCuteFx.current
    val view = LocalView.current
    var centerInRoot by remember { mutableStateOf(Offset.Zero) }
    Row(
        modifier = modifier
            .onGloballyPositioned { centerInRoot = it.boundsInRoot().center }
            .height(48.dp)
            .cuteJellyPress(
                source = source,
                radius = 99.dp,
                fill = tint,
                borderColor = borderColor,
                shadowColor = shadowColor,
                borderWidth = 2.dp,
                baseShadow = 4.dp,
                pressedShadow = 0.dp,
                pressedScale = 0.97f
            )
            .clickable(
                interactionSource = source,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    if (burstGlyphs != null) fx?.sparkleBurst(centerInRoot, burstGlyphs)
                    onClick()
                }
            )
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
            color = content,
            maxLines = 1
        )
    }
}

private val CUTE_CHEERS = listOf(
    "Meo~ cố lên nha! 🐾",
    "Bé đang canh live giúp bạn nè 👀",
    "Nhớ uống nước nhé 💧",
    "Hôm nay live thật nhiều nha ✨",
    "Ăn nhẹ chút rồi làm tiếp nè 🍪",
    "Thả tim cho bạn nè 💖"
)

// Exact Bento Dashboard from NekoAutolive: Hero cat + speech bubble + 2 floating chips + 2 candy buttons
@Composable
fun CuteStatusCard(
    phase: Phase,
    details: String,
    bitrateKbps: Int,
    running: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalCutePalette.current
    val fx = LocalCuteFx.current
    val hopper = rememberCuteHopper()
    val staggerCtr = LocalCuteStagger.current
    val ord0 = remember { staggerCtr.next++ }
    val ord1 = remember { staggerCtr.next++ }
    val ord2 = remember { staggerCtr.next++ }
    var cheer by remember { mutableStateOf("Chạm bé mèo để nhận lời chúc nè") }
    var bubbleTick by remember { mutableIntStateOf(0) }
    var mascotCenter by remember { mutableStateOf(Offset.Zero) }
    val isLive = phase == Phase.LIVE

    // bubblePop animation on mascot tap
    val bubbleScale = remember { Animatable(1f) }
    val bubbleAlpha = remember { Animatable(1f) }
    LaunchedEffect(bubbleTick) {
        if (bubbleTick == 0 || !animatorsAllowed()) return@LaunchedEffect
        coroutineScope {
            launch {
                bubbleScale.snapTo(0.92f)
                bubbleScale.animateTo(1f, keyframes {
                    durationMillis = 420
                    0.92f at 0 using CuteJellyEase
                    1.04f at 231 using CuteJellyEase
                    1f at 420
                })
            }
            launch {
                bubbleAlpha.snapTo(0.7f)
                bubbleAlpha.animateTo(1f, tween(231))
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // .hero.card.bt
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cuteStaggerIn(ord0)
                .cuteLiveGlow(isLive, 28.dp, p.pkInk)
                .cuteJelly(
                    radius = 28.dp,
                    fill = p.bt,
                    borderColor = p.btLine,
                    shadowColor = p.btJelly,
                    borderWidth = 2.dp,
                    shadow = 4.dp
                )
                .padding(start = 10.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CuteMascot(
                hopper = hopper,
                modifier = Modifier
                    .size(width = 108.dp, height = 94.dp)
                    .onGloballyPositioned {
                        val b = it.boundsInRoot()
                        mascotCenter = Offset(b.center.x, b.top + 22f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        hopper.play()
                        bubbleTick++
                        cheer = CUTE_CHEERS[Random.nextInt(CUTE_CHEERS.size)]
                        fx?.sparkleBurst(mascotCenter, listOf("💖", "🐾", "✨", "🌸"))
                    }
            )
            // Speech bubble (.say) with left-pointing triangle arrow!
            Box(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = bubbleScale.value
                        scaleY = bubbleScale.value
                        alpha = bubbleAlpha.value
                    }
                    .drawBehind {
                        val arrowHalf = 8.dp.toPx()
                        val cy = size.height / 2f
                        val tri = Path().apply {
                            moveTo(-arrowHalf, cy)
                            lineTo(2.dp.toPx(), cy - arrowHalf)
                            lineTo(2.dp.toPx(), cy + arrowHalf)
                            close()
                        }
                        drawPath(tri, p.card)
                        drawLine(
                            p.btLine,
                            Offset(-arrowHalf, cy),
                            Offset(1.dp.toPx(), cy - arrowHalf),
                            strokeWidth = 2.dp.toPx()
                        )
                        drawLine(
                            p.btLine,
                            Offset(-arrowHalf, cy),
                            Offset(1.dp.toPx(), cy + arrowHalf),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    .background(p.card, RoundedCornerShape(20.dp))
                    .border(2.dp, p.btLine, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        cuteStatusLine(phase),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        color = p.btInk
                    )
                    Text(
                        if (details.isNotBlank()) details else cheer,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = p.tx2
                    )
                }
            }
        }

        // One status box, like the Material theme. Idle is gray, running is
        // green, live is red.
        val statFill: Color
        val statLine: Color
        val statInk: Color
        val statShadow: Color
        when (phase) {
            Phase.LIVE -> {
                statFill = p.pk
                statLine = p.pkLine
                statInk = p.pkInk
                statShadow = p.pkJelly
            }
            Phase.IDLE -> {
                statFill = p.jelly
                statLine = p.line
                statInk = p.tx2
                statShadow = p.line
            }
            else -> {
                statFill = p.mt
                statLine = p.mtLine
                statInk = p.mtInk
                statShadow = p.mtJelly
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .cuteStaggerIn(ord1)
                .cuteJelly(
                    radius = 26.dp,
                    fill = statFill,
                    borderColor = statLine,
                    shadowColor = statShadow,
                    borderWidth = 2.dp,
                    shadow = 4.dp
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CuteLiveDot(phase = phase, color = statInk, size = 9.dp)
                Text(
                    "Trạng thái",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                    color = statInk.copy(alpha = 0.9f)
                )
            }
            CutePopNumber(
                text = cutePhaseText(phase),
                color = statInk
            )
            Text(
                if (details.isNotBlank()) details
                else if (running) "Đang theo dõi. Bấm Dừng khi muốn nghỉ."
                else "Bấm Bắt đầu để theo dõi.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = statInk.copy(alpha = 0.85f)
            )
            if (bitrateKbps > 0) {
                Text(
                    "Bitrate thật: $bitrateKbps kbps",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = statInk.copy(alpha = 0.85f)
                )
            }
        }

        // .row2 action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cuteStaggerIn(ord2),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CuteBigButton(
                text = "Bắt đầu",
                iconRes = R.drawable.cute_ic_play,
                onClick = {
                    onStart()
                    fx?.toast("Đang bắt đầu theo dõi… 🚀")
                },
                tint = p.mt,
                borderColor = p.mtLine,
                shadowColor = p.mtJelly,
                content = p.mtInk,
                burstGlyphs = listOf("🚀", "✨", "⭐"),
                modifier = Modifier.weight(1f)
            )
            CuteBigButton(
                text = "Dừng",
                iconRes = R.drawable.cute_ic_stop,
                onClick = {
                    onStop()
                    fx?.toast("Đang dừng… 💤")
                },
                tint = p.pk,
                borderColor = p.pkLine,
                shadowColor = p.pkJelly,
                content = p.pkInk,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ------------------------------- notebook log (.notebook)

@Composable
fun CuteNotebookContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalCutePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cuteJelly(
                radius = 22.dp,
                fill = p.note,
                borderColor = p.noteLine,
                shadowColor = p.noteLine,
                borderWidth = 2.dp,
                shadow = 4.dp
            )
            .clip(RoundedCornerShape(22.dp))
            .drawBehind {
                // Ruled horizontal lines every 26dp
                val lineStep = 26.dp.toPx()
                var y = 12.dp.toPx() + lineStep
                while (y < size.height) {
                    drawLine(
                        color = p.ruled,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += lineStep
                }
                // Pink vertical margin line at 38dp
                val marginX = 38.dp.toPx()
                drawLine(
                    color = p.margin.copy(alpha = 0.75f),
                    start = Offset(marginX, 0f),
                    end = Offset(marginX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
                // Spiral binder holes along left edge
                val holeX = 14.dp.toPx()
                val holeStep = 52.dp.toPx()
                var hy = 22.dp.toPx()
                while (hy < size.height) {
                    drawCircle(color = p.noteLine, radius = 6.dp.toPx(), center = Offset(holeX, hy))
                    drawCircle(color = p.bg, radius = 5.dp.toPx(), center = Offset(holeX, hy))
                    hy += holeStep
                }
            }
            .padding(start = 50.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        content = content
    )
}

// logSlide: new log line slides in from left + color-coded level pill
@Composable
fun CuteLogLine(text: String) {
    val p = LocalCutePalette.current
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(280, easing = CuteSilkEase)) }

    val lower = text.lowercase()
    val (bg, fg) = when {
        lower.contains("error") || lower.contains("lỗi") || lower.contains("fail") || lower.contains("denied") ->
            p.pk to p.pkInk
        lower.contains("warn") || lower.contains("cảnh báo") || lower.contains("retry") ->
            p.bt to p.btInk
        lower.contains("connected") || lower.contains("started") || lower.contains("live") || lower.contains("ok") ->
            p.mt to p.mtInk
        else -> Color.Transparent to p.tx
    }

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 12.5.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold
        ),
        fontFamily = FontFamily.Monospace,
        color = fg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .graphicsLayer {
                alpha = t.value
                translationX = (1f - t.value) * -10.dp.toPx()
            }
            .then(
                if (bg != Color.Transparent) Modifier
                    .background(bg, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                else Modifier.padding(vertical = 2.dp)
            )
    )
}

// ------------------------------- color palette & pattern picker (.pal / .pw / .pb / .pats)

@Composable
fun CuteColorPalettePicker(
    selectedTheme: CuteColorTheme,
    onSelectTheme: (CuteColorTheme) -> Unit,
    selectedPattern: CutePattern,
    onSelectPattern: (CutePattern) -> Unit,
    onReset: () -> Unit
) {
    val p = LocalCutePalette.current
    val fx = LocalCuteFx.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Màu chủ đề", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp), color = p.tx)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CuteColorTheme.entries.forEach { theme ->
                val on = theme == selectedTheme
                val source = remember(theme) { MutableInteractionSource() }
                val bounce = remember { Animatable(1f) }
                val swatchDown by source.collectIsPressedAsState()
                val downScale by animateFloatAsState(
                    if (swatchDown) 0.88f else 1f, tween(160, easing = CuteJellyEase), label = "swDown$theme"
                )
                LaunchedEffect(on) {
                    if (on && animatorsAllowed()) {
                        bounce.snapTo(0.75f)
                        bounce.animateTo(1.08f, keyframes {
                            durationMillis = 480
                            0.75f at 0 using CuteJellyEase
                            1.2f at 240 using CuteJellyEase
                            1.08f at 480
                        })
                    } else {
                        bounce.animateTo(if (on) 1.08f else 1f, tween(250, easing = CuteJellyEase))
                    }
                }
                val checkScale by animateFloatAsState(
                    targetValue = if (on) 1f else 0.3f,
                    animationSpec = tween(320, easing = CuteJellyEase),
                    label = "chkS$theme"
                )
                val checkAlpha by animateFloatAsState(
                    targetValue = if (on) 1f else 0f,
                    animationSpec = tween(220),
                    label = "chkA$theme"
                )
                Column(
                    modifier = Modifier
                        .width(70.dp)
                        .clickable(
                            interactionSource = source,
                            indication = null,
                            onClick = { onSelectTheme(theme) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .graphicsLayer {
                                scaleX = bounce.value * downScale
                                scaleY = bounce.value * downScale
                            }
                            .border(
                                width = if (on) 3.dp else 2.dp,
                                color = if (on) p.ac else p.line,
                                shape = CircleShape
                            )
                            .padding(3.dp)
                            .background(Color(theme.swatchHex), CircleShape)
                            .drawBehind {
                                // Glossy oval highlight (.pb::before)
                                rotate(degrees = -30f, pivot = Offset(size.width * 0.28f, size.height * 0.22f)) {
                                    drawOval(
                                        color = Color.White.copy(alpha = 0.75f),
                                        topLeft = Offset(size.width * 0.14f, size.height * 0.13f),
                                        size = Size(size.width * 0.26f, size.height * 0.16f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = checkScale
                                    scaleY = checkScale
                                    alpha = checkAlpha
                                }
                        )
                    }
                    Text(
                        theme.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (on) p.tx else p.tx2,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }

        CuteDashedDivider()

        Text("Họa tiết nền", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp), color = p.tx)
        CutePillRow(
            options = CutePattern.entries.map { it to it.label },
            selected = selectedPattern,
            onSelect = onSelectPattern
        )

        CuteDashedDivider()

        val resetSource = remember { MutableInteractionSource() }
        Text(
            "Đặt lại giao diện",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = p.ac,
            modifier = Modifier
                .fillMaxWidth()
                .cuteArowPress(resetSource, 14.dp)
                .clickable(interactionSource = resetSource, indication = null) {
                    onReset()
                    fx?.toast("Đã đặt lại giao diện 🌈")
                }
                .padding(vertical = 10.dp, horizontal = 4.dp)
        )
    }
}

// ------------------------------- helpers

private fun cuteStatusLine(phase: Phase): String = when (phase) {
    Phase.IDLE -> "Bé đang chờ bạn nè 🌼"
    Phase.WAITING -> "Hệ thống đang chạy ngoan ngoãn nè ✨"
    Phase.OPENING -> "Bé đang mở TikTok nè 👀"
    Phase.LIVE -> "Đang LIVE rực rỡ nè 🎉"
    Phase.ENDING -> "Bé đang dừng nè 💤"
    Phase.REBOOT -> "Bé đang restart máy nè 🔄"
}

private fun cutePhaseText(phase: Phase): String = when (phase) {
    Phase.IDLE -> "Chưa chạy"
    Phase.WAITING -> "Đang chờ"
    Phase.OPENING -> "Đang mở"
    Phase.LIVE -> "ĐANG LIVE"
    Phase.ENDING -> "Đang dừng"
    Phase.REBOOT -> "Restart"
}
