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
import androidx.compose.foundation.layout.widthIn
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

/**
 * Hosts the wallpaper for the whole screen and records it in both backdrop
 * layers. Bars, cards and buttons sit outside these layers, so they sample a
 * finished picture of the wallpaper and never sample themselves.
 */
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
    // Clear glass: most of the look comes from blur, refraction and highlight.
    // Without blur the surface has to carry more of the tint itself.
    return if (dark) Color(0xFF18202E).copy(alpha = if (hasBlur) 0.30f else 0.72f)
    else Color.White.copy(alpha = if (hasBlur) 0.26f else 0.74f)
}

/**
 * The basic glass plate: blur + vibrancy of what is behind, an optional lens
 * at the edge, a bright rim, a soft shadow.
 */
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

/**
 * Colored lights drifting behind the glass. Without anything behind it,
 * glass has nothing to bend, so the lights are what make it look wet.
 */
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
    // iOS-style wallpaper: a deep base and bright color masses that the glass
    // can blur, bend and light up. Details matter: a flat fill looks dead.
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
                // Bright center light and long wet-looking curves add detail for
                // the lens to refract, even on the plain parts of the page.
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
                blurRadius = 16.dp,
                lensHeight = 16.dp,
                lensAmount = 28.dp,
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

/**
 * Floating glass tab bar. The picked tab sits in a tinted glass capsule that
 * slides with a spring. Each tab shrinks under the finger and pops back.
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
    val unselected = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
    val containerColor =
        if (dark) Color(0xFF0D1422).copy(alpha = 0.46f)
        else Color.White.copy(alpha = 0.30f)
    val thumbColor = accent.copy(alpha = if (dark) 0.42f else 0.26f)
    val tabsCount = items.size.coerceAtLeast(1)
    val indicator = remember { Animatable(selected.toFloat()) }
    LaunchedEffect(selected) {
        indicator.animateTo(
            selected.toFloat(),
            spring(dampingRatio = 0.78f, stiffness = 380f)
        )
    }
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(66.dp)) {
            val pad = 4.dp
            val itemWidth = (maxWidth - pad * 2) / tabsCount
            val thumbX = pad + itemWidth * indicator.value

            // The bar.
            Box(
                Modifier
                    .matchParentSize()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(18.dp.toPx())
                            lens(22.dp.toPx(), 22.dp.toPx())
                        },
                        highlight = { Highlight.Default.copy(alpha = if (dark) 0.85f else 1f) },
                        shadow = { Shadow(radius = 26.dp, alpha = if (dark) 0.55f else 0.22f) },
                        onDrawSurface = { drawRect(containerColor) }
                    )
            )

            // Sliding tinted glass thumb.
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbX)
                    .size(width = itemWidth, height = 58.dp)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(8.dp.toPx())
                            lens(12.dp.toPx(), 22.dp.toPx())
                        },
                        highlight = { Highlight.Default.copy(alpha = 0.95f) },
                        shadow = { Shadow(radius = 12.dp, alpha = if (dark) 0.4f else 0.16f) },
                        onDrawSurface = {
                            drawRect(thumbColor)
                            drawRect(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                )
                            )
                        }
                    )
            )

            Row(
                Modifier.fillMaxSize().padding(pad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSel = index == selected
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.88f else 1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = 520f),
                        label = "glassTabScale$index"
                    )
                    val pop by animateFloatAsState(
                        targetValue = if (isSel) 1f else 0.9f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = 460f),
                        label = "glassTabPop$index"
                    )
                    val fg = if (isSel) accent else unselected
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(Capsule())
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) }
                            )
                            .graphicsLayer {
                                val s = scale * (if (isSel) 0.88f + 0.12f * pop else pop)
                                scaleX = s
                                scaleY = s
                            },
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            tint = fg,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            item.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = spring(0.5f, 400f),
        label = "glassBtn"
    )
    val accent = tint ?: MaterialTheme.colorScheme.primary
    val dark = GlassTokens.isDark()
    val fill = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
        filled -> accent.copy(alpha = if (hasBlur) 0.66f else 0.90f)
        else -> Color.White.copy(alpha = if (dark) 0.10f else 0.34f)
    }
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
                        blur(4.dp.toPx())
                        lens(14.dp.toPx(), 26.dp.toPx())
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.95f) },
                    shadow = { Shadow(radius = 14.dp, alpha = if (filled) 0.24f else 0.12f) },
                    layerBlock = {
                        val sc = 1f + 0.05f * press
                        scaleX = sc
                        scaleY = sc
                    },
                    onDrawSurface = {
                        drawRect(fill)
                        if (filled) {
                            drawRect(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.28f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.10f)
                                    )
                                )
                            )
                        } else {
                            drawRect(accent.copy(alpha = 0.10f))
                        }
                    }
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .height(50.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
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
                        blur(2f.dp.toPx())
                        lens(4f.dp.toPx() * p, 8f.dp.toPx() * p)
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.9f) },
                    shadow = { Shadow(radius = 8.dp, alpha = 0.30f) },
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
            val dark = GlassTokens.isDark()
            Box(
                Modifier
                    .glassPlate(
                        Capsule(),
                        blurRadius = 6.dp,
                        lensHeight = if (isSel) 10.dp else 4.dp,
                        lensAmount = if (isSel) 20.dp else 8.dp,
                        tint = if (isSel) primary.copy(alpha = if (dark) 0.78f else 0.72f)
                        else if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.18f),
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
