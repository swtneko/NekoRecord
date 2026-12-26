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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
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
import com.kyant.backdrop.backdrops.rememberBackdrop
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tanh

/*
 * Liquid Glass theme, built on io.github.kyant0:backdrop 2.x.
 *
 * The animations follow the reference components in Kyant0/AndroidLiquidGlass
 * (LiquidButton, LiquidToggle, LiquidBottomTabs, LiquidSlider):
 *  - press: the glass swells a little, follows the finger and lights up under it
 *  - toggle / tab bar: the thumb is a liquid drop that stretches with speed,
 *    shows a lens refraction and snaps with a damped spring
 *
 * Every glass surface samples a recorded copy of what is behind it:
 *  - [GlassBackdrops.content]: the colored wallpaper. Cards, rows, buttons and
 *    switches inside the page sample this one.
 *  - [GlassBackdrops.scene]: the wallpaper plus the scrolling page. The title
 *    bar and the floating tab bar sample it, so the page frosts under them.
 */

private fun glassAnimatorsOn(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

private val hasBlur: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** One slow clock for the drifting colored lights. 0..1, loops every 18 seconds. */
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

@Composable
fun GlassScene(
    backdrops: GlassBackdrops,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier.fillMaxSize()) {
        GlassBackdropHost(backdrops)
        content()
    }
}

/** Records the animated wallpaper in [GlassBackdrops.content] and [GlassBackdrops.scene]. */
@Composable
fun GlassBackdropHost(backdrops: GlassBackdrops) {
    Box(Modifier.fillMaxSize().layerBackdrop(backdrops.scene)) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrops.content)) {
            GlassBackdrop()
        }
    }
}

@Composable
private fun contentBackdrop(): Backdrop = LocalGlass.current?.content ?: rememberLayerBackdrop()

@Composable
private fun sceneBackdrop(): Backdrop = LocalGlass.current?.scene ?: rememberLayerBackdrop()

@Composable
private fun glassFill(): Color {
    val dark = GlassTokens.isDark()
    return if (dark) Color(0xFF18202E).copy(alpha = if (hasBlur) 0.30f else 0.72f)
    else Color.White.copy(alpha = if (hasBlur) 0.26f else 0.74f)
}

/** The basic glass plate: blur + vibrancy of what is behind, a lens edge, a bright rim, a shadow. */
@Composable
fun Modifier.glassPlate(
    shape: Shape,
    backdrop: Backdrop = contentBackdrop(),
    blurRadius: Dp = 16.dp,
    lensHeight: Dp = 10.dp,
    lensAmount: Dp = 16.dp,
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
        highlight = { Highlight.Default.copy(alpha = if (dark) 0.85f else 1f) },
        shadow = if (shadow) {
            { Shadow(radius = 22.dp, alpha = if (dark) 0.42f else 0.16f) }
        } else null,
        layerBlock = layerBlock,
        onDrawSurface = {
            drawRect(fill)
            if (tint != null) drawRect(tint)
        }
    )
}

// ----------------------------------------------------------- wallpaper

@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val dark = GlassTokens.isDark()
    val animated = remember { glassAnimatorsOn() }
    LaunchedEffect(animated) {
        if (animated) {
            while (true) {
                androidx.compose.runtime.withFrameNanos { t ->
                    GlassLight.phase = ((t / 1_000_000L) % 18_000L) / 18_000f
                }
            }
        }
    }
    val base = if (dark) listOf(Color(0xFF050912), Color(0xFF0B1530), Color(0xFF180E2C))
    else listOf(Color(0xFFD9E9FF), Color(0xFFEAF4FF), Color(0xFFFFE8F2))
    val lights = if (dark) listOf(
        Color(0xFF0A84FF), Color(0xFFBF5AF2), Color(0xFF30D5C8),
        Color(0xFFFF375F), Color(0xFFFFD60A)
    ) else listOf(
        Color(0xFF1E7BFF), Color(0xFF8A6CFF), Color(0xFF2BD9E8),
        Color(0xFFFF6FA8), Color(0xFFFFC24D)
    )
    val spec = listOf(
        floatArrayOf(0.14f, 0.16f, 0.86f, 1f, 0.00f),
        floatArrayOf(0.88f, 0.28f, 0.74f, 2f, 0.30f),
        floatArrayOf(0.20f, 0.72f, 0.82f, 1f, 0.55f),
        floatArrayOf(0.86f, 0.86f, 0.74f, 2f, 0.80f),
        floatArrayOf(0.56f, 0.46f, 0.44f, 1f, 0.42f)
    )
    val alpha = if (dark) 0.92f else 0.86f
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(base))
                val p = GlassLight.phase
                val w = size.width
                val h = size.height
                spec.forEachIndexed { i, s ->
                    val t = 2f * PI.toFloat() * (p * s[3] + s[4])
                    val cx = w * (s[0] + 0.11f * sin(t))
                    val cy = h * (s[1] + 0.08f * cos(t * 1.3f))
                    val r = w * s[2]
                    val c = lights[i]
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to c.copy(alpha = alpha),
                                0.45f to c.copy(alpha = alpha * 0.62f),
                                1f to c.copy(alpha = 0f)
                            ),
                            center = Offset(cx, cy),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = if (dark) 0.16f else 0.44f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.42f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.50f, h * 0.42f)
                )
                val wobble = sin(p * 2f * PI.toFloat()) * h * 0.025f
                val curve = androidx.compose.ui.graphics.Path().apply {
                    moveTo(-w * 0.1f, h * 0.30f + wobble)
                    cubicTo(w * 0.30f, h * 0.12f, w * 0.62f, h * 0.50f, w * 1.1f, h * 0.24f)
                }
                drawPath(
                    curve,
                    Color.White.copy(alpha = if (dark) 0.13f else 0.34f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 18.dp.toPx())
                )
                val curve2 = androidx.compose.ui.graphics.Path().apply {
                    moveTo(-w * 0.1f, h * 0.78f - wobble)
                    cubicTo(w * 0.34f, h * 0.60f, w * 0.66f, h * 0.96f, w * 1.1f, h * 0.70f)
                }
                drawPath(
                    curve2,
                    Color.White.copy(alpha = if (dark) 0.07f else 0.20f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 34.dp.toPx())
                )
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
                .glassPlate(RoundedRectangle(GlassTokens.groupRadius), blurRadius = 18.dp, lensHeight = 12.dp, lensAmount = 20.dp)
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
    val animationScope = rememberCoroutineScope()
    val highlight = remember(animationScope) { InteractiveHighlight(animationScope) }
    val interactive = onClick != null && glassAnimatorsOn()
    val hair = GlassTokens.hairline()
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .then(
                if (interactive) Modifier
                    .then(highlight.modifier)
                    .then(highlight.gestureModifier)
                else Modifier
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

/** A floating glass card. It swells slightly under the finger and lights up where it is pressed. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val animationScope = rememberCoroutineScope()
    val highlight = remember(animationScope) { InteractiveHighlight(animationScope) }
    val interactive = onClick != null && glassAnimatorsOn()
    Column(
        modifier
            .glassPlate(
                RoundedRectangle(GlassTokens.cardRadius),
                blurRadius = 16.dp,
                lensHeight = 16.dp,
                lensAmount = 28.dp,
                layerBlock = if (interactive) {
                    {
                        val progress = highlight.pressProgress
                        val scale = lerp(1f, 1f - 0.025f, progress)
                        scaleX = scale
                        scaleY = scale
                    }
                } else null
            )
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = true,
                    role = Role.Button,
                    onClick = onClick
                ) else Modifier
            )
            .then(
                if (interactive) Modifier
                    .then(highlight.modifier)
                    .then(highlight.gestureModifier)
                else Modifier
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
    onBack: (() -> Unit)? = null,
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
                        blur(22.dp.toPx())
                    },
                    highlight = null,
                    shadow = null,
                    layerBlock = { alpha = 0.45f + 0.55f * shrink },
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
                .padding(start = if (onBack != null) 12.dp else 22.dp, end = 18.dp, top = (14 - 4 * shrink).dp, bottom = (14 - 4 * shrink).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                Box(
                    Modifier
                        .size(40.dp)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                vibrancy()
                                blur(10.dp.toPx())
                                lens(8.dp.toPx(), 14.dp.toPx())
                            },
                            highlight = { Highlight.Default.copy(alpha = 0.9f) },
                            shadow = { Shadow(radius = 10.dp, alpha = 0.18f) },
                            onDrawSurface = { drawRect(fill) }
                        )
                        .clip(Capsule())
                        .clickable(onClick = onBack, role = Role.Button, indication = null, interactionSource = remember { MutableInteractionSource() }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = title,
                fontSize = (33f - 10f * shrink).sp,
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

private val LocalGlassTabScale = staticCompositionLocalOf { { 1f } }

@Composable
private fun RowScope.GlassTabItem(
    item: GlassNavItem,
    isSelected: Boolean,
    contentColor: Color,
    onClick: () -> Unit
) {
    val scale = LocalGlassTabScale.current
    Column(
        Modifier
            .clip(Capsule())
            .clickable(
                interactionSource = null,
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
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            item.icon,
            contentDescription = item.label,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            item.label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Floating glass tab bar, same behaviour as LiquidBottomTabs in the
 * AndroidLiquidGlass catalog:
 *  - the thumb is a liquid drop: pressed scale, lens with chromatic
 *    aberration, inner shadow, and a squash/stretch driven by drag velocity
 *  - drag horizontally to move it; release snaps to the nearest tab
 *  - the selected icon turns accent-colored where the thumb covers it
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
    val light = !dark
    val accentColor = if (light) Color(0xFF0088FF) else Color(0xFF0091FF)
    val containerColor = if (light) Color(0xFFFAFAFA).copy(0.4f) else Color(0xFF121212).copy(0.4f)
    val contentColor = if (light) Color.Black else Color.White
    val tabsCount = items.size.coerceAtLeast(1)
    val tabsBackdrop = rememberLayerBackdrop()

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(64.dp),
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
            var currentIndex by remember(selected) { mutableIntStateOf(selected) }
            val dampedDragAnimation = remember(animationScope, tabsCount) {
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
            LaunchedEffect(selected) {
                snapshotFlow { selected }
                    .collectLatest { index ->
                        currentIndex = index
                    }
            }
            LaunchedEffect(dampedDragAnimation) {
                snapshotFlow { currentIndex }
                    .drop(1)
                    .collectLatest { index ->
                        dampedDragAnimation.animateToValue(index.toFloat())
                        onSelect(index)
                    }
            }
            // Keep the thumb in sync when the screen changes the tab from outside.
            LaunchedEffect(selected) {
                snapshotFlow { selected }
                    .collectLatest { index ->
                        if (dampedDragAnimation.targetValue != index.toFloat()) {
                            dampedDragAnimation.animateToValue(index.toFloat())
                        }
                    }
            }

            val interactiveHighlight = remember(animationScope) {
                InteractiveHighlight(
                    animationScope = animationScope,
                    position = { size, _ ->
                        Offset(
                            if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                            else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                            size.height / 2f
                        )
                    }
                )
            }

            // The bar.
            Row(
                Modifier
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(8.dp.toPx())
                            lens(24.dp.toPx(), 24.dp.toPx())
                        },
                        layerBlock = {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                            scaleX = scale
                            scaleY = scale
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .then(interactiveHighlight.modifier)
                    .height(64.dp)
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSel = index == selected
                    GlassTabItem(
                        item = item,
                        isSelected = isSel,
                        contentColor = if (isSel) accentColor else contentColor.copy(alpha = 0.62f),
                        onClick = { currentIndex = index }
                    )
                }
            }

            // Hidden tinted copy. It is recorded into tabsBackdrop so the thumb
            // shows the selected icon in accent color through the lens.
            CompositionLocalProvider(
                LocalGlassTabScale provides { lerp(1f, 1.2f, dampedDragAnimation.pressProgress) }
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .graphicsLayer {
                            alpha = 0f
                            translationX = panelOffset
                        }
                        .layerBackdrop(tabsBackdrop)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                vibrancy()
                                blur(8.dp.toPx())
                                lens(
                                    24.dp.toPx() * progress,
                                    24.dp.toPx() * progress
                                )
                            },
                            highlight = {
                                val progress = dampedDragAnimation.pressProgress
                                Highlight.Default.copy(alpha = progress)
                            },
                            onDrawSurface = { drawRect(containerColor) }
                        )
                        .then(interactiveHighlight.modifier)
                        .height(56.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        GlassTabItem(
                            item = item,
                            isSelected = index == selected,
                            contentColor = contentColor,
                            onClick = { currentIndex = index }
                        )
                    }
                }
            }

            // Liquid glass thumb.
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .graphicsLayer {
                        translationX =
                            if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                            else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                    }
                    .then(interactiveHighlight.gestureModifier)
                    .then(dampedDragAnimation.modifier)
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                        shape = { Capsule() },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            lens(
                                10.dp.toPx() * progress,
                                14.dp.toPx() * progress,
                                chromaticAberration = true
                            )
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress)
                        },
                        shadow = {
                            val progress = dampedDragAnimation.pressProgress
                            Shadow(alpha = progress)
                        },
                        innerShadow = {
                            val progress = dampedDragAnimation.pressProgress
                            InnerShadow(
                                radius = 8.dp * progress,
                                alpha = progress
                            )
                        },
                        layerBlock = {
                            scaleX = dampedDragAnimation.scaleX
                            scaleY = dampedDragAnimation.scaleY
                            val velocity = dampedDragAnimation.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = dampedDragAnimation.pressProgress
                            drawRect(
                                if (light) Color.Black.copy(0.1f) else Color.White.copy(0.1f),
                                alpha = 1f - progress
                            )
                            drawRect(Color.Black.copy(alpha = 0.03f * progress))
                        }
                    )
                    .height(56.dp)
                    .fillMaxWidth(1f / tabsCount)
            )
        }
    }
}

// ---------------------------------------------------------------- controls

/** Glass button: a capsule that refracts the page, swells under the finger and lights up where it is pressed. */
@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    icon: ImageVector? = null
) {
    GlassCapsuleButton(onClick = onClick, modifier = modifier, enabled = enabled, tint = tint) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Filled tinted glass capsule with any row content (shared Screen buttons). */
@Composable
fun GlassActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    GlassCapsuleButton(onClick = onClick, modifier = modifier, enabled = enabled, tint = null, content = content)
}

/** Clear glass capsule with accent text (shared Screen outline buttons). */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    GlassCapsuleButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        tint = null,
        filled = false,
        content = content
    )
}

@Composable
private fun GlassCapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    filled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val backdrop = contentBackdrop()
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }
    val accent = tint ?: MaterialTheme.colorScheme.primary
    val dark = GlassTokens.isDark()
    val disabledFill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val interactive = enabled && glassAnimatorsOn()
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        filled -> Color.White
        else -> MaterialTheme.colorScheme.primary
    }
    CompositionLocalProvider(LocalContentColor provides fg) {
        Row(
            modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(2.dp.toPx())
                        lens(12.dp.toPx(), 24.dp.toPx())
                    },
                    layerBlock = if (interactive) {
                        {
                            val width = size.width
                            val height = size.height
                            val progress = interactiveHighlight.pressProgress
                            val scale = lerp(1f, 1f + 4.dp.toPx() / size.height, progress)

                            val maxOffset = size.minDimension
                            val initialDerivative = 0.05f
                            val offset = interactiveHighlight.offset
                            translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
                            translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

                            val maxDragScale = 4.dp.toPx() / size.height
                            val offsetAngle = atan2(offset.y, offset.x)
                            scaleX =
                                scale +
                                    maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
                                    (width / height).fastCoerceIn(0f, 1f)
                            scaleY =
                                scale +
                                    maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
                                    (height / width).fastCoerceIn(0f, 1f)
                        }
                    } else null,
                    highlight = { Highlight.Default.copy(alpha = if (dark) 0.85f else 1f) },
                    shadow = if (filled) {
                        { Shadow(radius = 12.dp, alpha = 0.22f) }
                    } else null,
                    onDrawSurface = {
                        if (!enabled) {
                            drawRect(disabledFill)
                        } else if (filled) {
                            drawRect(accent, blendMode = BlendMode.Hue)
                            drawRect(accent.copy(alpha = 0.75f))
                        } else {
                            drawRect(Color.White.copy(alpha = if (dark) 0.10f else 0.30f))
                            drawRect(accent.copy(alpha = 0.10f))
                        }
                    }
                )
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .then(
                    if (interactive) Modifier
                        .then(interactiveHighlight.modifier)
                        .then(interactiveHighlight.gestureModifier)
                    else Modifier
                )
                .height(48.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Liquid glass switch, same behaviour as LiquidToggle in the AndroidLiquidGlass
 * catalog: the thumb stretches like a drop with speed, shows a lens refraction
 * with chromatic aberration, an ambient highlight and an inner shadow.
 * Taps are handled by the row around it, so the switch follows [checked].
 */
@Composable
fun GlassSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val backdrop = contentBackdrop()
    val dark = GlassTokens.isDark()
    val isLightTheme = !dark
    val accentColor = if (isLightTheme) Color(0xFF34C759) else Color(0xFF30D158)
    val trackColor =
        if (isLightTheme) Color(0xFF787878).copy(alpha = 0.2f)
        else Color(0xFF787880).copy(alpha = 0.36f)

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val dragWidth = with(density) { 20f.dp.toPx() }
    val animationScope = rememberCoroutineScope()
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }
    val dampedDragAnimation = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = fraction,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.5f,
            onDragStarted = {},
            onDragStopped = {},
            onDrag = { _, _ -> }
        )
    }
    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { fraction }
            .collectLatest { f -> dampedDragAnimation.updateValue(f) }
    }
    LaunchedEffect(checked) {
        snapshotFlow { checked }
            .collectLatest { isSelected ->
                val target = if (isSelected) 1f else 0f
                if (target != fraction) {
                    fraction = target
                    dampedDragAnimation.animateToValue(target)
                }
            }
    }

    val trackBackdrop = rememberLayerBackdrop()
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .layerBackdrop(trackBackdrop)
                .clip(Capsule())
                .drawBehind {
                    val f = dampedDragAnimation.value
                    drawRect(lerpColor(trackColor, accentColor, f))
                }
                .size(64.dp, 28.dp)
        )
        Box(
            Modifier
                .graphicsLayer {
                    val f = dampedDragAnimation.value
                    val padding = 2.dp.toPx()
                    translationX =
                        if (isLtr) lerp(padding, padding + dragWidth, f)
                        else lerp(-padding, -(padding + dragWidth), f)
                }
                .semantics { role = Role.Switch }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val progress = dampedDragAnimation.pressProgress
                            val scaleX = lerp(2f / 3f, 0.75f, progress)
                            val scaleY = lerp(0f, 0.75f, progress)
                            scale(scaleX, scaleY) {
                                drawBackdrop()
                            }
                        }
                    ),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur(8.dp.toPx() * (1f - progress))
                        lens(
                            5.dp.toPx() * progress,
                            10.dp.toPx() * progress,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 4.dp,
                            color = Color.Black.copy(alpha = 0.05f)
                        )
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 4.dp * progress,
                            alpha = progress
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 50f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(Color.White.copy(alpha = 1f - progress))
                    }
                )
                .size(40.dp, 24.dp)
        )
    }
}

/** Liquid glass slider, same behaviour as LiquidSlider in the AndroidLiquidGlass catalog. */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    val backdrop = contentBackdrop()
    val dark = GlassTokens.isDark()
    val isLightTheme = !dark
    val accentColor = if (isLightTheme) Color(0xFF0088FF) else Color(0xFF0091FF)
    val trackColor =
        if (isLightTheme) Color(0xFF787878).copy(alpha = 0.2f)
        else Color(0xFF787880).copy(alpha = 0.36f)

    val trackBackdrop = rememberLayerBackdrop()
    BoxWithConstraints(
        modifier.fillMaxWidth().height(40.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidth = constraints.maxWidth
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        val dampedDragAnimation = remember(animationScope) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = value,
                valueRange = valueRange,
                visibilityThreshold = (valueRange.endInclusive - valueRange.start) / 100f,
                initialScale = 1f,
                pressedScale = 1.5f,
                onDragStarted = {},
                onDragStopped = {
                    onValueChange(targetValue)
                },
                onDrag = { _, dragAmount ->
                    val delta = (valueRange.endInclusive - valueRange.start) * (dragAmount.x / trackWidth)
                    onValueChange(
                        if (isLtr) (targetValue + delta).coerceIn(valueRange)
                        else (targetValue - delta).coerceIn(valueRange)
                    )
                }
            )
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { value }
                .collectLatest { v ->
                    if (dampedDragAnimation.targetValue != v) {
                        dampedDragAnimation.updateValue(v)
                    }
                }
        }

        Box(Modifier.layerBackdrop(trackBackdrop)) {
            Box(
                Modifier
                    .clip(Capsule())
                    .background(trackColor)
                    .pointerInput(animationScope) {
                        detectTapGestures { position ->
                            val delta = (valueRange.endInclusive - valueRange.start) * (position.x / trackWidth)
                            val targetValue =
                                (if (isLtr) valueRange.start + delta
                                else valueRange.endInclusive - delta)
                                    .coerceIn(valueRange)
                            dampedDragAnimation.animateToValue(targetValue)
                            onValueChange(targetValue)
                        }
                    }
                    .height(6.dp)
                    .fillMaxWidth()
            )
            Box(
                Modifier
                    .clip(Capsule())
                    .background(accentColor)
                    .height(6.dp)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val width = (constraints.maxWidth * dampedDragAnimation.progress).fastRoundToInt()
                        layout(width, placeable.height) {
                            placeable.place(0, 0)
                        }
                    }
            )
        }

        Box(
            Modifier
                .graphicsLayer {
                    translationX =
                        (trackWidth * dampedDragAnimation.progress - size.width / 2f)
                            .fastCoerceIn(-size.width / 4f, trackWidth - size.width * 3f / 4f) *
                            if (isLtr) 1f else -1f
                }
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val progress = dampedDragAnimation.pressProgress
                            val scaleX = lerp(2f / 3f, 1f, progress)
                            val scaleY = lerp(0f, 1f, progress)
                            scale(scaleX, scaleY) {
                                drawBackdrop()
                            }
                        }
                    ),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur(8.dp.toPx() * (1f - progress))
                        lens(
                            10.dp.toPx() * progress,
                            14.dp.toPx() * progress,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 4.dp,
                            color = Color.Black.copy(alpha = 0.05f)
                        )
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 4.dp * progress,
                            alpha = progress
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(Color.White.copy(alpha = 1f - progress))
                    }
                )
                .size(40.dp, 24.dp)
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
            val animationScope = rememberCoroutineScope()
            val highlight = remember(animationScope) { InteractiveHighlight(animationScope) }
            val primary = MaterialTheme.colorScheme.primary
            val dark = GlassTokens.isDark()
            Box(
                Modifier
                    .glassPlate(
                        Capsule(),
                        blurRadius = 6.dp,
                        lensHeight = if (isSel) 12.dp else 4.dp,
                        lensAmount = if (isSel) 20.dp else 8.dp,
                        tint = if (isSel) primary.copy(alpha = if (dark) 0.78f else 0.72f)
                        else if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.18f),
                        shadow = isSel,
                        layerBlock = {
                            val progress = highlight.pressProgress
                            val scale = lerp(1f, 1f + 4.dp.toPx() / size.height, progress)
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.RadioButton
                    ) { onSelect(value) }
                    .then(highlight.modifier)
                    .then(highlight.gestureModifier)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSel) Color.White
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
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
