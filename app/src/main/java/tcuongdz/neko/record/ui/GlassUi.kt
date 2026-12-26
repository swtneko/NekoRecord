package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import tcuongdz.neko.record.ui.glassutil.DampedDragAnimation
import tcuongdz.neko.record.ui.glassutil.InteractiveHighlight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin

/*
 * Liquid Glass theme, built on io.github.kyant0:backdrop.
 *
 * Every glass surface samples a recorded copy of what is behind it, then
 * blurs it, bends it (lens refraction) and lights its edge. The blur and the
 * lens need Android 12 / 13; older phones get a frosted tint instead.
 *
 * Two recorded layers avoid a surface sampling itself:
 *  - [GlassBackdrops.content]: only the colored wallpaper. Cards, rows, buttons
 *    and switches inside the page sample this one.
 *  - [GlassBackdrops.scene]: the wallpaper plus the scrolling page. The title
 *    bar and the floating tab bar sit outside it and sample it, so the page
 *    frosts under them.
 */

private fun glassAnimatorsOn(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

private val hasBlur: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** One slow clock for the drifting colored lights. 0..1, loops every 16 seconds. */
object GlassLight {
    var phase by mutableFloatStateOf(0f)
}

object GlassTokens {
    val cardRadius = 28.dp
    val groupRadius = 28.dp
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

// ------------------------------------------------------------ backdrops

@Immutable
class GlassBackdrops(val content: LayerBackdrop, val scene: LayerBackdrop)

val LocalGlass = staticCompositionLocalOf<GlassBackdrops?> { null }

@Composable
fun rememberGlassBackdrops(): GlassBackdrops {
    val content = rememberLayerBackdrop()
    val scene = rememberLayerBackdrop()
    return remember(content, scene) { GlassBackdrops(content, scene) }
}

/** Hosts the page: wallpaper first, then the page above it. */
@Composable
fun GlassScene(
    backdrops: GlassBackdrops,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier.fillMaxSize().layerBackdrop(backdrops.scene)) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrops.content)) {
            GlassBackdrop()
        }
        content()
    }
}

@Composable
private fun contentBackdrop(): Backdrop = LocalGlass.current?.content ?: rememberLayerBackdrop()

@Composable
private fun sceneBackdrop(): Backdrop = LocalGlass.current?.scene ?: rememberLayerBackdrop()

@Composable
private fun glassFill(): Color {
    val dark = GlassTokens.isDark()
    // Without blur the surface has to carry more of the look itself.
    return if (dark) Color(0xFF20242E).copy(alpha = if (hasBlur) 0.42f else 0.72f)
    else Color.White.copy(alpha = if (hasBlur) 0.46f else 0.78f)
}

/**
 * The basic glass plate: blur + vibrancy of what is behind, an optional lens
 * at the edge, a bright rim, a soft shadow.
 */
@Composable
fun Modifier.glassPlate(
    shape: Shape,
    backdrop: Backdrop = contentBackdrop(),
    blurRadius: Dp = 10.dp,
    lensHeight: Dp = 0.dp,
    lensAmount: Dp = 0.dp,
    tint: Color? = null,
    shadow: Boolean = true,
    layerBlock: (androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit)? = null
): Modifier {
    val fill = glassFill()
    val dark = GlassTokens.isDark()
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            if (lensHeight > 0.dp) lens(lensHeight.toPx(), lensAmount.toPx())
        },
        highlight = { Highlight.Default.copy(alpha = if (dark) 0.75f else 1f) },
        shadow = if (shadow) {
            { Shadow(radius = 18.dp, alpha = if (dark) 0.35f else 0.14f) }
        } else null,
        layerBlock = layerBlock,
        onDrawSurface = {
            drawRect(fill)
            if (tint != null) drawRect(tint)
        }
    )
}

// ----------------------------------------------------------- wallpaper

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

/** A group of rows on one big glass plate, with a small caption above. */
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
                .glassPlate(RoundedRectangle(GlassTokens.groupRadius), blurRadius = 12.dp)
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
    val press by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 1f else 0f,
        animationSpec = tween(140),
        label = "glassRow"
    )
    val dark = GlassTokens.isDark()
    val hair = GlassTokens.hairline()
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (press > 0.01f) {
                    drawRect(
                        (if (dark) Color.White else Color.Black).copy(alpha = 0.10f * press)
                    )
                }
            }
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = GlassTokens.secondaryLabel(),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .padding(start = 18.dp)
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(hair)
            )
        }
    }
}

/** A floating glass card. It dips under the finger and springs back with a light wobble. */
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
        targetValue = if (pressed && on) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 320f),
        label = "glassCard"
    )
    Column(
        modifier
            .glassPlate(
                RoundedRectangle(GlassTokens.cardRadius),
                blurRadius = 8.dp,
                lensHeight = 12.dp,
                lensAmount = 22.dp,
                layerBlock = {
                    scaleX = scale
                    scaleY = scale
                }
            )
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

/** Large title that shrinks and frosts the page under it once the list scrolls. */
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
    val backdrop = sceneBackdrop()
    val fill = glassFill()
    val hair = GlassTokens.hairline()
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RectangleShape },
                    effects = {
                        vibrancy()
                        blur(16.dp.toPx())
                    },
                    highlight = null,
                    shadow = null,
                    layerBlock = { alpha = shrink },
                    onDrawSurface = {
                        drawRect(fill)
                        drawRect(
                            hair,
                            topLeft = Offset(0f, size.height - 0.5.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(size.width, 0.5.dp.toPx())
                        )
                    }
                )
        )
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = (14 - 6 * shrink).dp),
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
}

data class GlassNavItem(
    val icon: ImageVector,
    val label: String
)

/**
 * Floating glass tab bar. The picked tab sits in a glass lens. Press and hold
 * it and it swells into a real magnifying lens you can drag along the bar.
 */
@Composable
fun GlassTabBar(
    items: List<GlassNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val backdrop = sceneBackdrop()
    val dark = GlassTokens.isDark()
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    val containerColor =
        if (dark) Color(0xFF121218).copy(alpha = if (hasBlur) 0.40f else 0.80f)
        else Color(0xFFFAFAFA).copy(alpha = if (hasBlur) 0.40f else 0.82f)
    val tabsCount = items.size
    val tabsBackdrop = rememberLayerBackdrop()
    val currentSelected by androidx.compose.runtime.rememberUpdatedState(selected)

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
        }
        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember { mutableIntStateOf(selected) }
        val drag = remember(animationScope, tabsCount) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selected.toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            )
        }
        LaunchedEffect(Unit) {
            snapshotFlow { currentSelected }.collectLatest { index -> currentIndex = index }
        }
        LaunchedEffect(drag) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    drag.animateToValue(index.toFloat())
                    onSelect(index)
                }
        }
        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) (drag.value + 0.5f) * tabWidth + panelOffset
                        else size.width - (drag.value + 0.5f) * tabWidth + panelOffset,
                        size.height / 2f
                    )
                }
            )
        }

        // The bar itself.
        Row(
            Modifier
                .graphicsLayer { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(8f.dp.toPx())
                        lens(24f.dp.toPx(), 24f.dp.toPx())
                    },
                    layerBlock = {
                        val progress = drag.pressProgress
                        val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .then(interactiveHighlight.modifier)
                .height(64f.dp)
                .fillMaxWidth()
                .padding(4f.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { i, item ->
                GlassTab(onClick = { currentIndex = i }, scale = { lerp(1f, 1.2f, drag.pressProgress) }) {
                    Icon(item.icon, contentDescription = item.label, tint = ink, modifier = Modifier.size(24.dp))
                    Text(item.label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = ink, maxLines = 1, softWrap = false)
                }
            }
        }

        // Invisible accent-colored copy, recorded so the lens shows it magnified.
        Row(
            Modifier
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(tabsBackdrop)
                .graphicsLayer { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        val progress = drag.pressProgress
                        vibrancy()
                        blur(8f.dp.toPx())
                        lens(24f.dp.toPx() * progress, 24f.dp.toPx() * progress)
                    },
                    highlight = { Highlight.Default.copy(alpha = drag.pressProgress) },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .then(interactiveHighlight.modifier)
                .height(56f.dp)
                .fillMaxWidth()
                .padding(horizontal = 4f.dp)
                .graphicsLayer(colorFilter = ColorFilter.tint(accent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                GlassTab(onClick = {}, scale = { lerp(1f, 1.2f, drag.pressProgress) }) {
                    Icon(item.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    Text(item.label, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                }
            }
        }

        // The lens.
        Box(
            Modifier
                .padding(horizontal = 4f.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) drag.value * tabWidth + panelOffset
                        else size.width - (drag.value + 1f) * tabWidth + panelOffset
                }
                .then(interactiveHighlight.gestureModifier)
                .then(drag.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { Capsule() },
                    effects = {
                        val progress = drag.pressProgress
                        lens(
                            10f.dp.toPx() * progress,
                            14f.dp.toPx() * progress,
                            chromaticAberration = true
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = drag.pressProgress) },
                    shadow = { Shadow(alpha = drag.pressProgress) },
                    innerShadow = {
                        val progress = drag.pressProgress
                        InnerShadow(radius = 8f.dp * progress, alpha = progress)
                    },
                    layerBlock = {
                        scaleX = drag.scaleX
                        scaleY = drag.scaleY
                        val velocity = drag.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = drag.pressProgress
                        drawRect(
                            if (dark) Color.White.copy(0.12f) else Color.Black.copy(0.08f),
                            alpha = 1f - progress
                        )
                        drawRect(Color.Black.copy(alpha = 0.03f * progress))
                    }
                )
                .height(56f.dp)
                .fillMaxWidth(1f / tabsCount)
        )
    }
}

@Composable
private fun RowScope.GlassTab(
    onClick: () -> Unit,
    scale: () -> Float,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .clip(Capsule())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .fillMaxHeight()
            .weight(1f)
            .graphicsLayer {
                val s = scale()
                scaleX = s
                scaleY = s
            },
        verticalArrangement = Arrangement.spacedBy(2f.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

// ---------------------------------------------------------------- controls

/**
 * Glass button: a capsule that refracts the page, swells under the finger and
 * lights up where it is pressed. Pass [tint] to color it (red to stop).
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
    val backdrop = contentBackdrop()
    val animationScope = rememberCoroutineScope()
    val highlight = remember(animationScope) { InteractiveHighlight(animationScope) }
    val color = tint ?: MaterialTheme.colorScheme.primary
    val fg = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val fill = if (enabled) color.copy(alpha = if (hasBlur) 0.78f else 0.92f)
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Row(
        modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(2f.dp.toPx())
                    lens(12f.dp.toPx(), 24f.dp.toPx())
                },
                layerBlock = {
                    val width = size.width
                    val height = size.height
                    val progress = highlight.pressProgress
                    val scale = lerp(1f, 1f + 4f.dp.toPx() / size.height, progress)
                    val maxOffset = size.minDimension
                    val initialDerivative = 0.05f
                    val offset = highlight.offset
                    translationX = maxOffset * kotlin.math.tanh(initialDerivative * offset.x / maxOffset)
                    translationY = maxOffset * kotlin.math.tanh(initialDerivative * offset.y / maxOffset)
                    val maxDragScale = 4f.dp.toPx() / size.height
                    val offsetAngle = kotlin.math.atan2(offset.y, offset.x)
                    scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
                        (width / height).fastCoerceIn(0f, 1f)
                    scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
                        (height / width).fastCoerceIn(0f, 1f)
                },
                onDrawSurface = { drawRect(fill) }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .then(if (enabled) highlight.modifier else Modifier)
            .then(if (enabled) highlight.gestureModifier else Modifier)
            .height(52.dp)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Text(text, color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Switch with a glass thumb. The thumb stretches like a drop while it
 * travels, and swells when it lands. Taps are handled by the row around it.
 */
@Composable
fun GlassSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val backdrop = contentBackdrop()
    val dark = GlassTokens.isDark()
    val p by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "glassSwitch"
    )
    val track by animateColorAsState(
        targetValue = if (checked) GlassTokens.iosGreen
        else if (dark) Color.White.copy(alpha = 0.20f) else Color(0x33787880),
        animationSpec = tween(240),
        label = "glassSwitchTrack"
    )
    val stretch = (10f * sin(PI.toFloat() * p.coerceIn(0f, 1f))).coerceAtLeast(0f)
    Box(modifier.size(width = 64.dp, height = 30.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .clip(Capsule())
                .background(track)
        )
        Box(
            Modifier
                .offset(x = (2f + p * 22f).dp, y = 2.dp)
                .size(width = (38f + stretch).dp, height = 26.dp)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(1f.dp.toPx())
                    },
                    shadow = { Shadow(radius = 6.dp, alpha = 0.28f) },
                    onDrawSurface = { drawRect(Color.White.copy(alpha = 0.94f)) }
                )
        )
    }
}

/** Capsule choices. The picked one is a tinted glass capsule that refracts the page. */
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
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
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
            Box(
                Modifier
                    .glassPlate(
                        Capsule(),
                        blurRadius = 4.dp,
                        lensHeight = if (isSel) 8.dp else 0.dp,
                        lensAmount = if (isSel) 16.dp else 0.dp,
                        tint = if (isSel) primary.copy(alpha = 0.38f) else null,
                        shadow = isSel,
                        layerBlock = {
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.RadioButton
                    ) { onSelect(value) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSel) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}

/** Small status capsule. */
@Composable
fun GlassPill(text: String, dot: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .glassPlate(Capsule(), blurRadius = 6.dp, tint = dot.copy(alpha = 0.18f), shadow = false)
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
        progress.animateTo(1f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow))
    }
    return graphicsLayer {
        val v = progress.value
        alpha = v
        translationY = (1f - v) * 16f
    }
}
