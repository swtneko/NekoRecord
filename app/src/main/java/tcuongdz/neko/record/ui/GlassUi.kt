package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Soft iOS-like spring. */
val GlassSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

val GlassSpringBouncy = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 380f
)

private fun glassAnimatorsOn(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

/**
 * One slow clock for all the light in the Liquid Glass theme: the colored
 * lights behind the glass drift, and the bright rim on every surface turns
 * with it, like light sliding over real glass. 0..1, loops every 16 seconds.
 */
object GlassLight {
    var phase by mutableFloatStateOf(0f)
}

object GlassTokens {
    val cardRadius = 26.dp
    val groupRadius = 26.dp
    val tabBarHeight = 68.dp
    val iosGreen = Color(0xFF34C759)

    @Composable
    fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

    @Composable
    fun hairline(): Color =
        if (isDark()) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)

    @Composable
    fun secondaryLabel(): Color =
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f)

    @Composable
    fun systemBlue(): Color = MaterialTheme.colorScheme.primary
}

// ---------------------------------------------------------------- the glass

/**
 * Liquid glass surface: a translucent body, a soft bright sheen on the top,
 * a colored glow underneath and a thin bright rim whose light slowly moves
 * around the edge. The rim is drawn above the content, like the polished
 * edge of a glass plate.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    tint: Color = Color.Unspecified,
    shadow: Dp = 14.dp
): Modifier {
    val dark = GlassTokens.isDark()
    val accent = if (tint == Color.Unspecified) MaterialTheme.colorScheme.primary else tint
    val clear = Color.White.copy(alpha = 0f)
    return this
        .shadow(
            elevation = shadow,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.08f),
            spotColor = accent.copy(alpha = 0.35f)
        )
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val body = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (dark) 0.18f else 0.52f),
                    Color.White.copy(alpha = if (dark) 0.06f else 0.20f)
                )
            )
            val wash = Brush.linearGradient(
                listOf(accent.copy(alpha = 0.14f), clear, accent.copy(alpha = 0.08f))
            )
            val sheen = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = if (dark) 0.20f else 0.55f), clear),
                endY = size.height * 0.5f
            )
            val stroke = Stroke(width = 1.3.dp.toPx())
            val rimHi = Color.White.copy(alpha = if (dark) 0.80f else 0.98f)
            val rimLo = Color.White.copy(alpha = if (dark) 0.40f else 0.65f)
            onDrawWithContent {
                drawOutline(outline, body)
                drawOutline(outline, wash)
                drawOutline(outline, sheen)
                drawContent()
                val a = GlassLight.phase * 2f * PI.toFloat()
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = max(size.width, size.height) / 2f
                val d = Offset(cos(a) * r, sin(a) * r)
                drawOutline(
                    outline,
                    Brush.linearGradient(
                        0f to rimHi,
                        0.34f to clear,
                        0.66f to clear,
                        1f to rimLo,
                        start = c + d,
                        end = c - d
                    ),
                    style = stroke
                )
            }
        }
}

/**
 * A pool of light that follows the finger on the glass and fades away when
 * it lets go. Place it after `clip`, so the light stays inside the shape.
 */
fun Modifier.glassTouchLight(radius: Dp = 120.dp): Modifier = composed {
    val pos = remember { mutableStateOf(Offset.Zero) }
    val glow = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val dark = GlassTokens.isDark()
    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pos.value = down.position
                scope.launch { glow.animateTo(1f, tween(110)) }
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.firstOrNull()?.let { pos.value = it.position }
                } while (event.changes.any { it.pressed })
                scope.launch { glow.animateTo(0f, tween(520)) }
            }
        }
        .drawWithCache {
            val r = radius.toPx()
            onDrawWithContent {
                drawContent()
                val g = glow.value
                if (g > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (if (dark) 0.30f else 0.70f) * g),
                                Color.White.copy(alpha = 0f)
                            ),
                            center = pos.value,
                            radius = r
                        ),
                        radius = r,
                        center = pos.value
                    )
                }
            }
        }
}

/**
 * Colored lights drifting behind the glass. Without anything behind it,
 * glass has nothing to bend, so the lights are what make it look wet.
 */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val dark = GlassTokens.isDark()
    val animated = remember { glassAnimatorsOn() }
    LaunchedEffect(animated) {
        if (animated) {
            while (true) {
                androidx.compose.runtime.withFrameNanos { t ->
                    GlassLight.phase = ((t / 1_000_000L) % 16_000L) / 16_000f
                }
            }
        }
    }
    val lights = listOf(
        cs.primary,
        cs.tertiary,
        Color(0xFF5AC8FA),
        Color(0xFFFF7AB6)
    )
    val alpha = if (dark) 0.42f else 0.40f
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            cs.background,
                            cs.primaryContainer.copy(alpha = if (dark) 0.25f else 0.35f),
                            cs.background
                        )
                    )
                )
                val p = GlassLight.phase
                val w = size.width
                val h = size.height
                val spec = listOf(
                    floatArrayOf(0.18f, 0.12f, 0.75f, 1f, 0.00f),
                    floatArrayOf(0.88f, 0.34f, 0.70f, 2f, 0.30f),
                    floatArrayOf(0.20f, 0.66f, 0.80f, 1f, 0.55f),
                    floatArrayOf(0.86f, 0.90f, 0.72f, 2f, 0.80f)
                )
                spec.forEachIndexed { i, s ->
                    val t = 2f * PI.toFloat() * (p * s[3] + s[4])
                    val cx = w * (s[0] + 0.10f * sin(t))
                    val cy = h * (s[1] + 0.07f * cos(t * 1.3f))
                    val r = w * s[2]
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(lights[i].copy(alpha = alpha), lights[i].copy(alpha = 0f)),
                            center = Offset(cx, cy),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
            }
    )
}

// ------------------------------------------------------------------ lists

/** iOS Settings group: one big glass plate with hairlines between the rows. */
@Composable
fun GlassGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (header != null) {
            Text(
                text = header.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = GlassTokens.secondaryLabel(),
                modifier = Modifier.padding(start = 22.dp, end = 20.dp, bottom = 8.dp, top = 4.dp)
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .liquidGlass(RoundedCornerShape(GlassTokens.groupRadius), shadow = 12.dp)
                .padding(vertical = 4.dp)
        ) {
            content()
        }
        if (footer != null) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = GlassTokens.secondaryLabel(),
                modifier = Modifier.padding(start = 22.dp, end = 20.dp, top = 8.dp)
            )
        }
    }
}

@Composable
fun GlassRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlight by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 1f else 0f,
        animationSpec = tween(if (pressed) 60 else 380),
        label = "glassRowLight"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clipToBounds()
                .then(
                    if (onClick != null) {
                        Modifier
                            .glassTouchLight(radius = 150.dp)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = onClick
                            )
                    } else Modifier
                )
                .drawBehind {
                    if (highlight > 0f) {
                        drawRect(Color.White.copy(alpha = 0.10f * highlight))
                    }
                }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) { leading() }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = GlassTokens.secondaryLabel(),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = if (leading != null) 60.dp else 18.dp, end = 0.dp)
                    .height(0.5.dp)
                    .background(GlassTokens.hairline())
            )
        }
    }
}

/** A floating glass card. Presses like a water drop: it swells and the light runs to the finger. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val on = onClick != null && glassAnimatorsOn()
    val scale by animateFloatAsState(
        targetValue = if (pressed && on) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 320f),
        label = "glassCard"
    )
    Column(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(RoundedCornerShape(GlassTokens.cardRadius), shadow = 16.dp)
            .glassTouchLight()
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(20.dp),
        content = content
    )
}

// ---------------------------------------------------------------- nav bar

/** Large title that shrinks into the bar when the list scrolls, like iOS. */
@Composable
fun GlassLargeTitle(
    title: String,
    scrolled: Boolean,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val shrink by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "glassTitle"
    )
    val bg = MaterialTheme.colorScheme.background
    val hair = GlassTokens.hairline()
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (shrink > 0.01f) {
                    drawRect(bg.copy(alpha = 0.78f * shrink))
                    drawRect(
                        hair.copy(alpha = hair.alpha * shrink),
                        topLeft = Offset(0f, size.height - 0.5.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(size.width, 0.5.dp.toPx())
                    )
                }
            }
            .statusBarsPadding()
            .padding(horizontal = 22.dp, vertical = (14 - 6 * shrink).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = (34f - 17f * shrink).sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

data class GlassNavItem(
    val icon: ImageVector,
    val label: String
)

/**
 * Floating glass tab bar. The selected tab is a glass lens that slides to the
 * new tab with a springy overshoot, stretching while it moves. Hold it and
 * drag along the bar and the lens grows and follows the finger.
 */
@Composable
fun GlassTabBar(
    items: List<GlassNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val n = items.size
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var barW by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val pos = remember { Animatable(selected.toFloat()) }
    val padPx = with(density) { 6.dp.toPx() }
    val itemW = if (barW > 0) (barW - 2 * padPx) / n else 0f
    val primary = MaterialTheme.colorScheme.primary

    LaunchedEffect(selected) {
        pos.animateTo(selected.toFloat(), spring(dampingRatio = 0.58f, stiffness = 300f))
    }
    val grow by animateFloatAsState(
        targetValue = if (dragging) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f),
        label = "lensGrow"
    )

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(GlassTokens.tabBarHeight)
                .onSizeChanged { barW = it.width }
                .liquidGlass(CircleShape, shadow = 20.dp)
                .pointerInput(n, barW) {
                    if (barW == 0) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = {
                            dragging = false
                            val idx = pos.value.roundToInt().coerceIn(0, n - 1)
                            if (idx != selected) onSelect(idx)
                            scope.launch {
                                pos.animateTo(idx.toFloat(), spring(dampingRatio = 0.58f, stiffness = 300f))
                            }
                        },
                        onDragCancel = {
                            dragging = false
                            scope.launch {
                                pos.animateTo(selected.toFloat(), spring(dampingRatio = 0.58f, stiffness = 300f))
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val target = ((change.position.x - padPx) / itemW - 0.5f)
                                .coerceIn(0f, (n - 1).toFloat())
                            scope.launch { pos.snapTo(target) }
                        }
                    )
                }
        ) {
            if (itemW > 0f) {
                // The lens.
                Box(
                    Modifier
                        .padding(vertical = 6.dp)
                        .width(with(density) { itemW.toDp() })
                        .fillMaxHeight()
                        .offset(x = 6.dp)
                        .graphicsLayer {
                            translationX = pos.value * itemW
                            val speed = abs(pos.velocity)
                            val stretch = (speed * 0.045f).coerceAtMost(0.32f)
                            scaleX = (1f + stretch) * grow
                            scaleY = (1f - stretch * 0.55f) * grow
                        }
                        .liquidGlass(CircleShape, tint = primary, shadow = 0.dp)
                        .background(primary.copy(alpha = 0.16f), CircleShape)
                )
            }
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp)
            ) {
                items.forEachIndexed { index, item ->
                    val isSel = index == selected
                    val tint by animateColorAsState(
                        targetValue = if (isSel) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(220),
                        label = "tabTint$index"
                    )
                    val bounce by animateFloatAsState(
                        targetValue = if (isSel) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f),
                        label = "tabBounce$index"
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(25.dp)
                                    .graphicsLayer {
                                        scaleX = bounce
                                        scaleY = bounce
                                    }
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- controls

/**
 * Glass button. It swells when pressed, the light runs to the finger and a
 * ring of water spreads from it. Pass [tint] to color it (for example red to stop).
 */
@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    icon: ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val animated = glassAnimatorsOn()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && animated) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 360f),
        label = "glassBtn"
    )
    val ring = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed && enabled && animated) {
            ring.snapTo(0f)
            ring.animateTo(1f, tween(520))
        }
    }
    val color = tint ?: MaterialTheme.colorScheme.primary
    val fg = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .liquidGlass(CircleShape, tint = color, shadow = 18.dp)
            .background(
                Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.92f), color.copy(alpha = 0.66f))
                ),
                CircleShape
            )
            .glassTouchLight(radius = 110.dp)
            .drawBehind {
                val p = ring.value
                if (p > 0f && p < 1f) {
                    val r = size.minDimension * (0.3f + 0.9f * p)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f * (1f - p)),
                        radius = r,
                        style = Stroke(width = 2.dp.toPx() * (1f - p) + 0.5f)
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * iOS switch. The glass thumb stretches like a drop of water while it travels,
 * and wobbles when it lands.
 */
@Composable
fun GlassSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val dark = GlassTokens.isDark()
    val p by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f),
        label = "glassSwitch"
    )
    val track by animateColorAsState(
        targetValue = if (checked) GlassTokens.iosGreen
        else if (dark) Color.White.copy(alpha = 0.22f) else Color(0x33787880),
        animationSpec = tween(260),
        label = "glassSwitchTrack"
    )
    val extra = (14f * sin(PI.toFloat() * p.coerceIn(0f, 1f))).coerceAtLeast(0f)
    Box(
        modifier
            .size(width = 56.dp, height = 34.dp)
            .clip(CircleShape)
            .background(track)
    ) {
        Box(
            Modifier
                .offset(x = (3f + p * 22f - extra * p).dp, y = 3.dp)
                .size(width = (28f + extra).dp, height = 28.dp)
                .shadow(4.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.10f), CircleShape)
        )
    }
}

/** Capsule choices. The picked one is a glass pill tinted with the accent. */
@Composable
fun <T> GlassChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { (value, label) ->
            val isSel = value == selected
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 1.08f else 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
                label = "chip"
            )
            val primary = MaterialTheme.colorScheme.primary
            val dark = GlassTokens.isDark()
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .then(
                        if (isSel) Modifier
                            .liquidGlass(CircleShape, tint = primary, shadow = 8.dp)
                            .background(primary.copy(alpha = 0.22f), CircleShape)
                        else Modifier
                            .clip(CircleShape)
                            .background(
                                if (dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.55f)
                            )
                            .border(0.5.dp, GlassTokens.hairline(), CircleShape)
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) { onSelect(value) }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSel) primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

/** Small status capsule for the title bar. */
@Composable
fun GlassPill(text: String, dot: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .liquidGlass(CircleShape, tint = dot, shadow = 6.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/** Staggered fade and rise for list groups. */
@Composable
fun Modifier.glassEnter(index: Int, key: Any? = Unit): Modifier {
    if (!remember { glassAnimatorsOn() }) return this
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        kotlinx.coroutines.delay((index.coerceAtMost(8) * 40L))
        progress.animateTo(1f, GlassSpring)
    }
    return graphicsLayer {
        val v = progress.value
        alpha = v
        translationY = (1f - v) * 16f
    }
}
