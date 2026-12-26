package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun animeAnimOn(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

/** Manga timing: it hits hard and settles with one small rebound. */
val AnimeBounce = spring<Float>(dampingRatio = 0.5f, stiffness = 520f)
val AnimeSnappy = spring<Float>(dampingRatio = 0.75f, stiffness = 600f)

/**
 * Manga page: black paper, white ink, screentone dots, speed lines, and one
 * spot color (red) like a magazine's color page.
 */
object AnimeTokens {
    val panelRadius = 14.dp
    val cardRadius = 14.dp
    val dockHeight = 74.dp

    // The names stay from the old palette; the values are manga ink now.
    val neonPink = Color(0xFFFF3B5C)    // spot red
    val neonViolet = Color(0xFFEDE7DA)  // paper white
    val neonGold = Color(0xFFFFD23F)    // highlight yellow
    val neonCyan = Color(0xFF3DD6FF)    // screen-tone blue
    val deepVoid = Color(0xFF0B0B10)
    val panel = Color(0xFF15151C)
    val panelElevated = Color(0xFF1D1D27)
    val ink = Color(0xFFF7F2E8)
    val inkMuted = Color(0xFFB9B4A8)
}

enum class AnimeRarity { N, R, SR, SSR }

fun AnimeRarity.accent(): Color = when (this) {
    AnimeRarity.N -> Color(0xFFB9B4A8)
    AnimeRarity.R -> AnimeTokens.neonCyan
    AnimeRarity.SR -> AnimeTokens.neonPink
    AnimeRarity.SSR -> AnimeTokens.neonGold
}

fun AnimeRarity.label(): String = name

private val PanelShape = CutCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomEnd = 0.dp, bottomStart = 16.dp)

/** Parallelogram, leaning right like a speed-lined panel edge. */
internal fun slant(lean: Float): Shape = GenericShape { size, _ ->
    val d = size.height * lean
    moveTo(d, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - d, size.height)
    lineTo(0f, size.height)
    close()
}

/** A jagged impact star, like the burst behind a manga sound effect. */
private fun burstPath(center: Offset, radius: Float, points: Int = 14, spin: Float = 0f): Path {
    val p = Path()
    val n = points * 2
    for (i in 0 until n) {
        val r = if (i % 2 == 0) radius else radius * 0.52f
        val a = spin + i * (PI.toFloat() * 2f / n)
        val x = center.x + cos(a) * r
        val y = center.y + sin(a) * r
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

/** A burst that plays once each time [trigger] turns true. */
internal fun Modifier.impactBurst(trigger: Boolean, color: Color): Modifier = composed {
    val t = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger && animeAnimOn()) {
            t.snapTo(0f)
            t.animateTo(1f, tween(380))
        }
    }
    drawWithContent {
        drawContent()
        val v = t.value
        if (v < 1f) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.maxDimension * (0.25f + 0.55f * v)
            drawPath(
                burstPath(c, r, spin = v * 0.4f),
                color = color.copy(alpha = 0.55f * (1f - v)),
                style = Stroke(width = 3.dp.toPx() * (1f - v) + 0.5f)
            )
        }
    }
}

// ---------------------------------------------------------------- backdrop

/**
 * Black page with screentone dots fading toward the bottom, and speed lines
 * that turn very slowly around a point at the top. No gradients, no glow:
 * only ink.
 */
@Composable
fun AnimeBackdrop(modifier: Modifier = Modifier) {
    val spin = if (remember { animeAnimOn() }) {
        val inf = rememberInfiniteTransition(label = "speedLines")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(90_000, easing = LinearEasing), RepeatMode.Restart),
            label = "spin"
        )
        v
    } else 0f
    Box(
        modifier
            .fillMaxSize()
            .background(AnimeTokens.deepVoid)
            .drawBehind {
                val w = size.width
                val h = size.height
                // Speed lines.
                val focus = Offset(w * 0.5f, h * 0.18f)
                val lines = 56
                for (i in 0 until lines) {
                    val a = (i.toFloat() / lines + spin) * 2f * PI.toFloat()
                    val thick = if (i % 5 == 0) 2.6f else 1f
                    val inner = h * (0.30f + 0.10f * ((i * 7) % 5) / 4f)
                    val from = Offset(focus.x + cos(a) * inner, focus.y + sin(a) * inner)
                    val to = Offset(focus.x + cos(a) * h * 1.4f, focus.y + sin(a) * h * 1.4f)
                    drawLine(
                        color = Color.White.copy(alpha = if (i % 5 == 0) 0.07f else 0.04f),
                        start = from,
                        end = to,
                        strokeWidth = thick.dp.toPx()
                    )
                }
                // Screentone.
                val step = 13.dp.toPx()
                var y = step / 2f
                var row = 0
                while (y < h) {
                    val fade = ((y / h - 0.35f) / 0.65f).coerceIn(0f, 1f)
                    if (fade > 0f) {
                        var x = if (row % 2 == 0) step / 2f else step
                        while (x < w) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.10f),
                                radius = step * 0.34f * fade,
                                center = Offset(x, y)
                            )
                            x += step
                        }
                    }
                    y += step / 2f
                    row++
                }
            }
    )
}

// ------------------------------------------------------------------ panels

@Composable
fun AnimePanel(
    modifier: Modifier = Modifier,
    accent: Color = AnimeTokens.neonViolet,
    content: @Composable ColumnScope.() -> Unit
) {
    val shadow = 6.dp
    Box(modifier.padding(end = shadow, bottom = shadow)) {
        // Hard shadow: the same panel, moved down and right, filled with the spot color.
        Box(
            Modifier
                .matchParentSize()
                .offset(shadow, shadow)
                .background(AnimeTokens.neonPink.copy(alpha = 0.85f), PanelShape)
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(PanelShape)
                .background(AnimeTokens.panel)
                .border(2.5.dp, accent, PanelShape)
                .drawBehind {
                    // Little hatch marks in the corner, like pen shading.
                    val c = accent.copy(alpha = 0.20f)
                    for (i in 0 until 6) {
                        val o = 8.dp.toPx() * i
                        drawLine(
                            c,
                            Offset(size.width - 30.dp.toPx() + o, size.height),
                            Offset(size.width + o, size.height - 30.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            content = content
        )
    }
}

/**
 * A manga panel that jolts when touched: the whole panel hops toward its shadow
 * and an impact star bursts out of it. Has a label tab, and a rarity stamp.
 */
@Composable
fun AnimeCard(
    modifier: Modifier = Modifier,
    rarity: AnimeRarity = AnimeRarity.R,
    title: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val accent = rarity.accent()
    val shadow = 7.dp
    val sink by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 1f else 0f,
        animationSpec = AnimeBounce,
        label = "cardSink"
    )
    Box(modifier.padding(end = shadow, bottom = shadow, top = if (title != null) 14.dp else 0.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(shadow, shadow)
                .background(accent, PanelShape)
        )
        Column(
            Modifier
                .fillMaxWidth()
                .offset((shadow.value * sink).dp, (shadow.value * sink).dp)
                .clip(PanelShape)
                .background(AnimeTokens.panelElevated)
                .border(2.5.dp, AnimeTokens.ink, PanelShape)
                .impactBurst(pressed && onClick != null, accent)
                .then(
                    if (onClick != null) Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    ) else Modifier
                )
                .padding(start = 16.dp, end = 16.dp, top = if (title != null) 22.dp else 14.dp, bottom = 14.dp),
            content = content
        )
        if (title != null) {
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(14.dp, (-14).dp)
                    .graphicsLayer { rotationZ = -2f }
            ) {
                Text(
                    text = title.uppercase(),
                    color = AnimeTokens.deepVoid,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .clip(slant(0.3f))
                        .background(AnimeTokens.ink)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(Modifier.width(6.dp))
                AnimeBadge(rarity)
            }
        }
    }
}

/** A rank stamp. */
@Composable
fun AnimeBadge(
    rarity: AnimeRarity,
    modifier: Modifier = Modifier
) {
    val accent = rarity.accent()
    Text(
        text = rarity.label(),
        color = AnimeTokens.deepVoid,
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        fontStyle = FontStyle.Italic,
        letterSpacing = 0.8.sp,
        modifier = modifier
            .clip(slant(0.3f))
            .background(accent)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
fun AnimeSectionLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(start = 4.dp, bottom = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 10.dp, height = 18.dp)
                .clip(slant(0.3f))
                .background(AnimeTokens.neonPink)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            color = AnimeTokens.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 1.2.sp
        )
    }
}

// ------------------------------------------------------------------ chrome

/**
 * Chapter heading: huge italic title printed twice (white over red, a little
 * off register like bad printing), with a slash under it.
 */
@Composable
fun AnimeHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Box {
                Text(
                    text = title,
                    color = AnimeTokens.neonPink,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    modifier = Modifier.offset(3.dp, 3.dp)
                )
                Text(
                    text = title,
                    color = AnimeTokens.ink,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .width(96.dp)
                    .height(4.dp)
                    .clip(slant(0.9f))
                    .background(AnimeTokens.ink)
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = AnimeTokens.inkMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (trailing != null) trailing()
    }
}

data class AnimeNavItem(
    val icon: ImageVector,
    val label: String
)

/**
 * Bottom strip of manga panels. The chosen panel turns white, tilts and hops,
 * and an impact star pops out of it.
 */
@Composable
fun AnimeDock(
    items: List<AnimeNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .fillMaxWidth()
            .background(AnimeTokens.deepVoid)
            .drawBehind {
                drawRect(AnimeTokens.ink, size = androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx()))
            }
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(AnimeTokens.dockHeight - 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { index, item ->
                val isSel = index == selected
                val lift by animateFloatAsState(
                    targetValue = if (isSel) -7f else 0f,
                    animationSpec = AnimeBounce,
                    label = "dockLift$index"
                )
                val tilt by animateFloatAsState(
                    targetValue = if (isSel) -3f else 0f,
                    animationSpec = AnimeBounce,
                    label = "dockTilt$index"
                )
                val fill by animateColorAsState(
                    targetValue = if (isSel) AnimeTokens.ink else AnimeTokens.panel,
                    animationSpec = tween(120),
                    label = "dockFill$index"
                )
                val fg = if (isSel) AnimeTokens.deepVoid else AnimeTokens.inkMuted
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = lift.dp.toPx()
                            rotationZ = tilt
                        }
                        .impactBurst(isSel, AnimeTokens.neonPink)
                        .clip(slant(0.12f))
                        .background(fill)
                        .border(
                            if (isSel) 2.5.dp else 1.5.dp,
                            if (isSel) AnimeTokens.neonPink else AnimeTokens.inkMuted.copy(alpha = 0.5f),
                            slant(0.12f)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fg,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- controls

/**
 * Comic button: slanted, thick white border, hard red shadow. Pressing it
 * slams the button into its shadow and an impact star bursts out.
 */
@Composable
fun AnimePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = AnimeTokens.neonPink
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shadow = 6.dp
    val sink by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = AnimeBounce,
        label = "btnSink"
    )
    val shape = slant(0.18f)
    Box(modifier.padding(end = shadow, bottom = shadow).graphicsLayer { alpha = if (enabled) 1f else 0.45f }) {
        Box(
            Modifier
                .matchParentSize()
                .offset(shadow, shadow)
                .background(AnimeTokens.ink, shape)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .offset((shadow.value * sink).dp, (shadow.value * sink).dp)
                .impactBurst(pressed && enabled, AnimeTokens.ink)
                .clip(shape)
                .background(accent)
                .border(2.5.dp, AnimeTokens.ink, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 28.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text.uppercase(),
                color = AnimeTokens.ink,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = 17.sp,
                letterSpacing = 1.sp,
                maxLines = 1
            )
        }
    }
}

/** Switch drawn like a panel with a slanted slider. On = red, off = ink. */
@Composable
fun AnimeSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = AnimeBounce,
        label = "animeSwitch"
    )
    val track by animateColorAsState(
        targetValue = if (checked) AnimeTokens.neonPink else AnimeTokens.panel,
        animationSpec = tween(120),
        label = "animeSwitchTrack"
    )
    Box(
        modifier
            .size(width = 58.dp, height = 30.dp)
            .clip(slant(0.25f))
            .background(track)
            .border(2.dp, AnimeTokens.ink, slant(0.25f))
    ) {
        Box(
            Modifier
                .offset((4f + p * 28f).dp, 3.dp)
                .size(width = 20.dp, height = 20.dp)
                .clip(slant(0.3f))
                .background(AnimeTokens.ink)
        )
    }
}

/** Choices as slanted tags. The picked one fills white with a red edge. */
@Composable
fun <T> AnimeChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val isSel = value == selected
            val lift by animateFloatAsState(
                targetValue = if (isSel) -3f else 0f,
                animationSpec = AnimeBounce,
                label = "chipLift"
            )
            Text(
                text = label,
                color = if (isSel) AnimeTokens.deepVoid else AnimeTokens.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                modifier = Modifier
                    .graphicsLayer {
                        translationY = lift.dp.toPx()
                        rotationZ = if (isSel) -2f else 0f
                    }
                    .impactBurst(isSel, AnimeTokens.neonPink)
                    .clip(slant(0.2f))
                    .background(if (isSel) AnimeTokens.ink else AnimeTokens.panel)
                    .border(
                        2.dp,
                        if (isSel) AnimeTokens.neonPink else AnimeTokens.inkMuted.copy(alpha = 0.55f),
                        slant(0.2f)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(value) }
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }
    }
}

/** Status shown like a speech-bubble tag. */
@Composable
fun AnimePill(text: String, dot: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(slant(0.25f))
            .background(AnimeTokens.ink)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(9.dp)
                .clip(slant(0.3f))
                .background(dot)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = AnimeTokens.deepVoid,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            maxLines = 1
        )
    }
}

/** Panels slam into the page one after another, with a tiny overshoot. */
@Composable
fun Modifier.animeEnter(index: Int, key: Any? = Unit): Modifier {
    if (!remember { animeAnimOn() }) return this
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        kotlinx.coroutines.delay((index.coerceAtMost(10) * 55L))
        progress.animateTo(1f, AnimeBounce)
    }
    return graphicsLayer {
        val v = progress.value
        alpha = v.coerceIn(0f, 1f)
        translationX = (1f - v) * -40f
        rotationZ = (1f - v) * -2f
    }
}

@Composable
fun AnimeRow(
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
    val nudge by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 6f else 0f,
        animationSpec = AnimeSnappy,
        label = "rowNudge"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = nudge.dp.toPx() }
                .drawBehind {
                    if (nudge > 0f) {
                        // Pressed: a white slash marks the row.
                        drawRect(
                            AnimeTokens.neonPink,
                            topLeft = Offset(-6.dp.toPx(), 0f),
                            size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)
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
                .padding(horizontal = 4.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { leading() }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = AnimeTokens.ink,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = AnimeTokens.inkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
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
            // Dashed ink line, like a pen-drawn panel gutter.
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = if (leading != null) 48.dp else 4.dp)
                    .height(2.dp)
                    .drawBehind {
                        var x = 0f
                        val dash = 8.dp.toPx()
                        while (x < size.width) {
                            drawLine(
                                AnimeTokens.inkMuted.copy(alpha = 0.35f),
                                Offset(x, size.height / 2f),
                                Offset((x + dash).coerceAtMost(size.width), size.height / 2f),
                                strokeWidth = 1.dp.toPx()
                            )
                            x += dash * 1.8f
                        }
                    }
            )
        }
    }
}
