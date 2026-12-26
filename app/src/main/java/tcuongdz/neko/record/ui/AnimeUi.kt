package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
 * Manga color-page palette: deep ink paper, warm white ink, and bright spot
 * colors (pink, cyan, gold, violet) like a printed magazine cover.
 */
object AnimeTokens {
    val panelRadius = 14.dp
    val cardRadius = 14.dp
    val dockHeight = 76.dp

    val neonPink = Color(0xFFFF2E63)
    val neonViolet = Color(0xFFA06CFF)
    val neonGold = Color(0xFFFFD23F)
    val neonCyan = Color(0xFF19D3FF)
    val deepVoid = Color(0xFF080814)
    val panel = Color(0xFF15142A)
    val panelElevated = Color(0xFF1C1A36)
    val ink = Color(0xFFFFF8E7)
    val inkMuted = Color(0xFFB8B3C7)
}

enum class AnimeRarity { N, R, SR, SSR }

fun AnimeRarity.accent(): Color = when (this) {
    AnimeRarity.N -> AnimeTokens.inkMuted
    AnimeRarity.R -> AnimeTokens.neonCyan
    AnimeRarity.SR -> AnimeTokens.neonPink
    AnimeRarity.SSR -> AnimeTokens.neonGold
}

fun AnimeRarity.label(): String = name

/** One bright color per section, picked from the title so every group differs. */
fun animeAccent(key: String): Color = when ((key.hashCode() and 0x7fffffff) % 4) {
    0 -> AnimeTokens.neonPink
    1 -> AnimeTokens.neonCyan
    2 -> AnimeTokens.neonGold
    else -> AnimeTokens.neonViolet
}

private val PanelShape = CutCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomEnd = 0.dp, bottomStart = 16.dp)

/** Parallelogram, leaning right like a speed-lined panel edge. */
private fun slant(lean: Float): Shape = GenericShape { size, _ ->
    val d = size.height * lean
    moveTo(d, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - d, size.height)
    lineTo(0f, size.height)
    close()
}

/** Big hero panel with a slanted right edge. */
private val HeroShape = GenericShape { size, _ ->
    val d = size.height * 0.15f
    moveTo(0f, 0f)
    lineTo(size.width - d, 0f)
    lineTo(size.width, size.height)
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
private fun Modifier.impactBurst(trigger: Boolean, color: Color): Modifier = composed {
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
 * Manga cover backdrop: deep ink paper, big color-page sun and beams that
 * drift slowly, rotating speed lines and a screentone of dots.
 */
@Composable
fun AnimeBackdrop(modifier: Modifier = Modifier) {
    val drift = if (remember { animeAnimOn() }) {
        val inf = rememberInfiniteTransition(label = "animeCover")
        val a by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart),
            label = "drift"
        )
        val b by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(140_000, easing = LinearEasing), RepeatMode.Restart),
            label = "spin"
        )
        floatArrayOf(a, b)
    } else floatArrayOf(0f, 0f)
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                val phase = drift[0]
                val spin = drift[1]
                val sway = sin(phase * 2f * PI.toFloat())

                // Deep cover paper.
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF08071A), Color(0xFF120F33), Color(0xFF1E0B2A))
                    )
                )

                // Big pink-orange sun, upper right.
                val sunCx = w * (0.82f + 0.03f * sway)
                val sunCy = h * 0.14f
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to AnimeTokens.neonPink.copy(alpha = 0.85f),
                            0.35f to Color(0xFFFF7A3D).copy(alpha = 0.50f),
                            1f to Color.Transparent
                        ),
                        center = Offset(sunCx, sunCy),
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = Offset(sunCx, sunCy)
                )
                // Hard sun disc and rings, classic manga cover art.
                drawCircle(
                    color = AnimeTokens.neonGold.copy(alpha = 0.13f),
                    radius = w * 0.20f,
                    center = Offset(sunCx, sunCy)
                )
                drawCircle(
                    color = AnimeTokens.neonGold.copy(alpha = 0.35f),
                    radius = w * 0.20f,
                    center = Offset(sunCx, sunCy),
                    style = Stroke(width = 2.dp.toPx())
                )

                // Cyan light mass, lower left.
                val cyCx = w * (0.08f - 0.03f * sway)
                val cyCy = h * 0.72f
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to AnimeTokens.neonCyan.copy(alpha = 0.55f),
                            0.5f to AnimeTokens.neonCyan.copy(alpha = 0.22f),
                            1f to Color.Transparent
                        ),
                        center = Offset(cyCx, cyCy),
                        radius = w * 0.80f
                    ),
                    radius = w * 0.80f,
                    center = Offset(cyCx, cyCy)
                )

                // Violet glow, center right.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(AnimeTokens.neonViolet.copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(w * 0.62f, h * 0.46f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.62f, h * 0.46f)
                )

                // Slanted color pages crossing in the back, like stacked panels.
                val band = Path().apply {
                    moveTo(-w * 0.05f, h * 0.56f)
                    lineTo(w * 0.45f, h * 0.50f)
                    lineTo(w * 0.38f, h * 0.56f)
                    lineTo(-w * 0.12f, h * 0.62f)
                    close()
                }
                drawPath(band, Color.White.copy(alpha = 0.07f))
                val band2 = Path().apply {
                    moveTo(w * 0.62f, h * 0.74f)
                    lineTo(w * 1.08f, h * 0.68f)
                    lineTo(w * 1.12f, h * 0.76f)
                    lineTo(w * 0.66f, h * 0.82f)
                    close()
                }
                drawPath(band2, AnimeTokens.neonPink.copy(alpha = 0.28f))
                val band3 = Path().apply {
                    moveTo(w * 0.58f, h * 0.84f)
                    lineTo(w * 1.06f, h * 0.80f)
                    lineTo(w * 1.08f, h * 0.83f)
                    lineTo(w * 0.60f, h * 0.87f)
                    close()
                }
                drawPath(band3, AnimeTokens.neonCyan.copy(alpha = 0.30f))

                // Speed lines from the upper center.
                val focus = Offset(w * 0.5f, h * 0.20f)
                val lines = 64
                for (i in 0 until lines) {
                    val a = (i.toFloat() / lines + spin) * 2f * PI.toFloat()
                    val thick = if (i % 5 == 0) 3f else 1f
                    val inner = h * (0.26f + 0.11f * ((i * 7) % 5) / 4f)
                    val from = Offset(focus.x + cos(a) * inner, focus.y + sin(a) * inner)
                    val to = Offset(focus.x + cos(a) * h * 1.6f, focus.y + sin(a) * h * 1.6f)
                    drawLine(
                        color = Color.White.copy(alpha = if (i % 5 == 0) 0.11f else 0.055f),
                        start = from,
                        end = to,
                        strokeWidth = thick.dp.toPx()
                    )
                }

                // Screentone dots toward the bottom.
                val step = 13.dp.toPx()
                var y = step / 2f
                var row = 0
                while (y < h) {
                    val fade = ((y / h - 0.40f) / 0.60f).coerceIn(0f, 1f)
                    if (fade > 0f) {
                        var x = if (row % 2 == 0) step / 2f else step
                        while (x < w) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.15f),
                                radius = step * 0.36f * fade,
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

// ------------------------------------------------------------------- hero

/**
 * Page hero: a big angled cover strip with a chapter number, a kicker tag,
 * the page name and a tagline. It is the first thing you see on every tab.
 */
@Composable
fun AnimeHero(
    chapter: String,
    title: String,
    kicker: String,
    subtitle: String? = null,
    accent: Color = AnimeTokens.neonPink,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxWidth().padding(end = 6.dp, bottom = 6.dp)) {
        // Hard offset shadow.
        Box(
            Modifier
                .matchParentSize()
                .offset(6.dp, 6.dp)
                .background(accent, HeroShape)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(HeroShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF201B44), Color(0xFF1A1430), Color(0xFF2A1236))
                    )
                )
                .border(2.5.dp, AnimeTokens.ink, HeroShape)
                .drawBehind {
                    // Halftone in the top right corner.
                    val step = 10.dp.toPx()
                    var yy = 6.dp.toPx()
                    while (yy < 54.dp.toPx()) {
                        var xx = size.width - 72.dp.toPx()
                        while (xx < size.width) {
                            drawCircle(
                                AnimeTokens.ink.copy(alpha = 0.25f),
                                radius = 1.7.dp.toPx(),
                                center = Offset(xx, yy)
                            )
                            xx += step
                        }
                        yy += step
                    }
                    // Accent slash under the title area.
                    val slash = Path().apply {
                        moveTo(0f, size.height - 18.dp.toPx())
                        lineTo(96.dp.toPx(), size.height - 18.dp.toPx())
                        lineTo(84.dp.toPx(), size.height - 8.dp.toPx())
                        lineTo(0f, size.height - 8.dp.toPx())
                        close()
                    }
                    drawPath(slash, accent.copy(alpha = 0.9f))
                }
        ) {
            Row(
                Modifier.fillMaxSize().padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = kicker.uppercase(),
                        color = AnimeTokens.deepVoid,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 1.6.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(slant(0.28f))
                            .background(accent)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Box {
                        Text(
                            text = title,
                            color = accent,
                            fontSize = 29.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            maxLines = 2,
                            lineHeight = 30.sp,
                            modifier = Modifier.offset(2.5.dp, 2.5.dp)
                        )
                        Text(
                            text = title,
                            color = AnimeTokens.ink,
                            fontSize = 29.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            maxLines = 2,
                            lineHeight = 30.sp,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (subtitle != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            color = AnimeTokens.inkMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CH.",
                        color = AnimeTokens.inkMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 2.sp
                    )
                    Box {
                        Text(
                            text = chapter,
                            color = AnimeTokens.ink,
                            fontSize = 50.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            modifier = Modifier.offset(2.5.dp, 2.5.dp)
                        )
                        Text(
                            text = chapter,
                            color = accent,
                            fontSize = 50.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    }
                    Text(
                        text = "NEKO",
                        color = AnimeTokens.inkMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ panels

@Composable
fun AnimePanel(
    modifier: Modifier = Modifier,
    accent: Color = AnimeTokens.neonGold,
    content: @Composable ColumnScope.() -> Unit
) {
    val shadow = 6.dp
    Box(modifier.padding(end = shadow, bottom = shadow)) {
        // Hard shadow in the section color.
        Box(
            Modifier
                .matchParentSize()
                .offset(shadow, shadow)
                .background(accent.copy(alpha = 0.9f), PanelShape)
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(PanelShape)
                .background(
                    Brush.verticalGradient(listOf(AnimeTokens.panelElevated, AnimeTokens.panel))
                )
                .border(2.5.dp, accent, PanelShape)
                .drawBehind {
                    // Hatch marks, like pen shading, in the bottom right corner.
                    val c = accent.copy(alpha = 0.26f)
                    for (i in 0 until 6) {
                        val o = 8.dp.toPx() * i
                        drawLine(
                            c,
                            Offset(size.width - 34.dp.toPx() + o, size.height),
                            Offset(size.width + o, size.height - 34.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    // A small corner tick, top left.
                    drawLine(
                        AnimeTokens.ink.copy(alpha = 0.55f),
                        Offset(0f, 10.dp.toPx()),
                        Offset(10.dp.toPx(), 0f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            content = content
        )
    }
}

/**
 * A hero card: white ink panel with a huge hard shadow in its rarity color,
 * a label tab and a rank stamp. It jolts on press and fires an impact star.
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
                .offset((shadow * sink).value.dp, (shadow * sink).value.dp)
                .clip(PanelShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF24204A), AnimeTokens.panelElevated))
                )
                .border(2.5.dp, AnimeTokens.ink, PanelShape)
                .drawBehind {
                    // Big soft-color tint on the right side, like a reveal card.
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, accent.copy(alpha = 0.16f)),
                            startX = size.width * 0.35f,
                            endX = size.width
                        )
                    )
                }
                .impactBurst(pressed && onClick != null, accent)
                .then(
                    if (onClick != null) Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    ) else Modifier
                )
                .padding(start = 18.dp, end = 18.dp, top = if (title != null) 24.dp else 16.dp, bottom = 16.dp),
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
            .border(1.5.dp, AnimeTokens.ink, slant(0.3f))
            .padding(horizontal = 12.dp, vertical = 3.dp)
    )
}

@Composable
fun AnimeSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = AnimeTokens.neonPink
) {
    Row(
        modifier.padding(start = 2.dp, bottom = 2.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(width = 12.dp, height = 24.dp)
                .clip(slant(0.3f))
                .background(accent)
        )
        Spacer(Modifier.width(3.dp))
        Box(
            Modifier
                .size(width = 5.dp, height = 24.dp)
                .clip(slant(0.3f))
                .background(AnimeTokens.ink.copy(alpha = 0.55f))
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text.uppercase(),
            color = AnimeTokens.ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 1.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .width(18.dp)
                .height(3.dp)
                .background(accent)
        )
    }
}

// ------------------------------------------------------------------ chrome

/**
 * Chapter heading: huge italic title printed twice (white over color, a little
 * off register like bad printing), with a slash under it and a back button.
 */
@Composable
fun AnimeHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = if (onBack != null) 12.dp else 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                Modifier
                    .size(42.dp)
                    .padding(end = 3.dp, bottom = 3.dp)
                    .clip(slant(0.18f))
                    .background(AnimeTokens.ink)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = AnimeTokens.deepVoid,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Box {
                Text(
                    text = title.uppercase(),
                    color = AnimeTokens.neonPink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    modifier = Modifier.offset(2.5.dp, 2.5.dp)
                )
                Text(
                    text = title.uppercase(),
                    color = AnimeTokens.ink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(74.dp)
                        .height(5.dp)
                        .clip(slant(0.9f))
                        .background(AnimeTokens.neonPink)
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .width(18.dp)
                        .height(5.dp)
                        .clip(slant(0.9f))
                        .background(AnimeTokens.ink)
                )
                if (subtitle != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = subtitle,
                        color = AnimeTokens.inkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        maxLines = 1
                    )
                }
            }
        }
        if (trailing != null) trailing()
    }
}

data class AnimeNavItem(
    val icon: ImageVector,
    val label: String
)

private val DockAccents = listOf(
    AnimeTokens.neonPink,
    AnimeTokens.neonCyan,
    AnimeTokens.neonGold,
    AnimeTokens.neonViolet,
    AnimeTokens.neonPink
)

/**
 * Floating game dock: angled ink panel with a hard pink shadow. The chosen
 * item pops up, tilts, turns in its bright color and fires an impact star.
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
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .padding(end = 5.dp, bottom = 5.dp)
            .height(AnimeTokens.dockHeight)
    ) {
        // Hard offset shadow.
        Box(
            Modifier
                .matchParentSize()
                .offset(5.dp, 5.dp)
                .background(AnimeTokens.neonPink.copy(alpha = 0.85f), PanelShape)
        )
        // Ink panel. Drawn as its own layer so the lifted tab is not clipped.
        Box(
            Modifier
                .matchParentSize()
                .clip(PanelShape)
                .background(AnimeTokens.deepVoid)
                .border(2.5.dp, AnimeTokens.ink, PanelShape)
        )
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSel = index == selected
                val accent = DockAccents[index % DockAccents.size]
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val lift by animateFloatAsState(
                    targetValue = if (isSel) -7f else 0f,
                    animationSpec = AnimeBounce,
                    label = "dockLift$index"
                )
                val tilt by animateFloatAsState(
                    targetValue = if (isSel) -2.5f else 0f,
                    animationSpec = AnimeBounce,
                    label = "dockTilt$index"
                )
                val press by animateFloatAsState(
                    targetValue = if (pressed) 0.9f else 1f,
                    animationSpec = AnimeBounce,
                    label = "dockPress$index"
                )
                val fill by animateColorAsState(
                    targetValue = if (isSel) accent else AnimeTokens.panel,
                    animationSpec = tween(140),
                    label = "dockFill$index"
                )
                val fg = if (isSel) AnimeTokens.deepVoid else AnimeTokens.inkMuted
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .zIndex(if (isSel) 2f else 0f)
                        .graphicsLayer {
                            translationY = lift.dp.toPx()
                            rotationZ = tilt
                            scaleX = press
                            scaleY = press
                        }
                        .impactBurst(isSel, accent)
                        .clip(slant(0.14f))
                        .background(fill)
                        .border(
                            if (isSel) 2.5.dp else 1.5.dp,
                            if (isSel) AnimeTokens.deepVoid else AnimeTokens.inkMuted.copy(alpha = 0.35f),
                            slant(0.14f)
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fg,
                            modifier = Modifier.size(23.dp)
                        )
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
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
 * Comic button: slanted, thick ink border, hard offset shadow. Pressing it
 * slams the button into its shadow and an impact star bursts out.
 */
@Composable
fun AnimeActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = AnimeTokens.neonPink,
    filled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shadow = 6.dp
    val sink by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = AnimeBounce,
        label = "btnSink"
    )
    val shape = slant(0.16f)
    val fill = if (filled) accent else AnimeTokens.panelElevated
    val fg = if (filled) AnimeTokens.deepVoid else AnimeTokens.ink
    val shadowColor = if (filled) AnimeTokens.ink else AnimeTokens.neonPink
    CompositionLocalProvider(LocalContentColor provides fg) {
        ProvideTextStyle(
            MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = 0.8.sp
            )
        ) {
            Box(
                modifier
                    .padding(end = shadow, bottom = shadow)
                    .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            ) {
                Box(
                    Modifier
                        .matchParentSize()
                        .offset(shadow, shadow)
                        .background(shadowColor, shape)
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .offset((shadow * sink).value.dp, (shadow * sink).value.dp)
                        .impactBurst(pressed && enabled, AnimeTokens.ink)
                        .clip(shape)
                        .background(fill)
                        .border(2.5.dp, AnimeTokens.ink, shape)
                        .clickable(
                            enabled = enabled,
                            interactionSource = interaction,
                            indication = null,
                            role = androidx.compose.ui.semantics.Role.Button,
                            onClick = onClick
                        )
                        .height(48.dp)
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

/** Comic button with uppercase label. */
@Composable
fun AnimePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = AnimeTokens.neonPink
) {
    AnimeActionButton(onClick = onClick, modifier = modifier, enabled = enabled, accent = accent) {
        Text(
            text = text.uppercase(),
            color = AnimeTokens.deepVoid,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            fontSize = 16.sp,
            letterSpacing = 1.sp,
            maxLines = 1
        )
    }
}

/** Shared Screen filled button for the Anime theme. */
@Composable
fun AnimeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    AnimeActionButton(onClick = onClick, modifier = modifier, enabled = enabled, filled = true, content = content)
}

/** Shared Screen outline button for the Anime theme. */
@Composable
fun AnimeOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    AnimeActionButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        filled = false,
        content = content
    )
}

/** Switch drawn like a panel with a slanted slider. On = pink, off = ink. */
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

/** Choices as slanted tags. The picked one fills pink with an ink edge. */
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
            .padding(vertical = 6.dp, horizontal = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        options.forEach { (value, label) ->
            val isSel = value == selected
            val lift by animateFloatAsState(
                targetValue = if (isSel) -3f else 0f,
                animationSpec = AnimeBounce,
                label = "chipLift"
            )
            val press by animateFloatAsState(
                targetValue = if (isSel) 1.04f else 1f,
                animationSpec = AnimeBounce,
                label = "chipScale"
            )
            Box(
                Modifier
                    .graphicsLayer {
                        translationY = lift.dp.toPx()
                        rotationZ = if (isSel) -2f else 0f
                        scaleX = press
                        scaleY = press
                    }
                    .impactBurst(isSel, AnimeTokens.ink)
                    .clip(slant(0.2f))
                    .background(if (isSel) AnimeTokens.neonPink else AnimeTokens.panelElevated)
                    .border(
                        if (isSel) 2.5.dp else 1.5.dp,
                        if (isSel) AnimeTokens.deepVoid else AnimeTokens.inkMuted.copy(alpha = 0.50f),
                        slant(0.2f)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(value) }
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    color = if (isSel) AnimeTokens.deepVoid else AnimeTokens.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1
                )
            }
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
                        // Pressed: a color slash marks the row.
                        drawRect(
                            AnimeTokens.neonPink,
                            topLeft = Offset(-6.dp.toPx(), 0f),
                            size = Size(3.dp.toPx(), size.height)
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
