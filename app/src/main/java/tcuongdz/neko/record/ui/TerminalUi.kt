package tcuongdz.neko.record.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Terminal theme: a green phosphor CRT. Flat, square, monospace. Pages are
 * logs with framed blocks, controls are text ([x], [ OK ], (*)), the tab bar
 * is a command line along the bottom. No shadows, no round corners.
 */

object TerminalTokens {
    val bg = Color(0xFF040904)
    val panel = Color(0xFF08120A)
    val fg = Color(0xFF3DFF8A)
    val dim = Color(0xFF1F8F4C)
    val faint = Color(0xFF123D22)
    val amber = Color(0xFFFFB000)
    val red = Color(0xFFFF5252)
    val mono = FontFamily.Monospace
}

/** Black screen with fine scan lines and a soft glow in the middle. */
@Composable
fun TerminalBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(TerminalTokens.bg)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(TerminalTokens.fg.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.4f),
                        radius = size.maxDimension * 0.7f
                    )
                )
                val step = 3.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawRect(Color.Black.copy(alpha = 0.22f), Offset(0f, y), Size(size.width, 1.dp.toPx()))
                    y += step
                }
            }
    )
}

@Composable
private fun blink(): Float {
    val t = rememberInfiniteTransition(label = "termBlink")
    val v by t.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "cursor"
    )
    return if (v > 0.5f) 1f else 0f
}

/** Prompt line: `neko@rec:~$ title█` with the status on the right and a rule under it. */
@Composable
fun TerminalHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val cursor = blink()
    Column(
        modifier
            .fillMaxWidth()
            .background(TerminalTokens.bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "neko@rec:~$ ",
                color = TerminalTokens.dim,
                fontFamily = TerminalTokens.mono,
                fontSize = 14.sp,
                maxLines = 1
            )
            Text(
                title.lowercase(),
                color = TerminalTokens.fg,
                fontFamily = TerminalTokens.mono,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                Modifier
                    .padding(start = 3.dp)
                    .width(9.dp)
                    .height(16.dp)
                    .background(TerminalTokens.fg.copy(alpha = cursor))
            )
            Spacer(Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(TerminalTokens.dim))
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(TerminalTokens.faint))
    }
}

/** Command line at the bottom: `1:home 2:phat ...`. The current one is inverted. */
@Composable
fun TerminalDock(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(TerminalTokens.bg)
            .navigationBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(TerminalTokens.dim))
        Row(Modifier.fillMaxWidth().height(52.dp)) {
            labels.forEachIndexed { i, label ->
                val sel = i == selected
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(if (sel) TerminalTokens.fg else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${i + 1}",
                            color = if (sel) TerminalTokens.bg else TerminalTokens.dim,
                            fontFamily = TerminalTokens.mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            label.lowercase(),
                            color = if (sel) TerminalTokens.bg else TerminalTokens.fg,
                            fontFamily = TerminalTokens.mono,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/** Framed block with the title cut into the top border. */
@Composable
fun TerminalPanel(
    modifier: Modifier = Modifier,
    title: String? = null,
    accent: Color = TerminalTokens.dim,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxWidth().padding(top = if (title != null) 9.dp else 0.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(TerminalTokens.panel)
                .border(1.dp, accent)
                .padding(horizontal = 12.dp)
                .padding(top = if (title != null) 14.dp else 8.dp, bottom = 8.dp),
            content = content
        )
        if (title != null) {
            Text(
                "┤ ${title.uppercase()} ├",
                color = TerminalTokens.fg,
                fontFamily = TerminalTokens.mono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                modifier = Modifier
                    .offset(x = 10.dp, y = (-9).dp)
                    .background(TerminalTokens.bg)
                    .padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
fun TerminalSectionLabel(title: String, modifier: Modifier = Modifier) {
    Text(
        "## ${title.lowercase()}",
        color = TerminalTokens.amber,
        fontFamily = TerminalTokens.mono,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = modifier.padding(start = 2.dp, top = 6.dp)
    )
}

@Composable
fun TerminalRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier
            .fillMaxWidth()
            .background(if (pressed) TerminalTokens.fg.copy(alpha = 0.18f) else Color.Transparent)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (onClick != null) "> " else "  ",
            color = TerminalTokens.amber,
            fontFamily = TerminalTokens.mono,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        if (leading != null) {
            leading()
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = TerminalTokens.fg,
                fontFamily = TerminalTokens.mono,
                fontSize = 14.sp
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = TerminalTokens.dim,
                    fontFamily = TerminalTokens.mono,
                    fontSize = 12.sp
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun TerminalSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    Text(
        if (checked) "[x] on " else "[ ] off",
        color = if (checked) TerminalTokens.fg else TerminalTokens.dim,
        fontFamily = TerminalTokens.mono,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

@Composable
fun <T> TerminalChipRow(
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
            val sel = value == selected
            Text(
                (if (sel) "(*) " else "( ) ") + label,
                color = if (sel) TerminalTokens.bg else TerminalTokens.fg,
                fontFamily = TerminalTokens.mono,
                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .background(if (sel) TerminalTokens.fg else Color.Transparent)
                    .border(1.dp, if (sel) TerminalTokens.fg else TerminalTokens.dim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(value) }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
fun TerminalPill(text: String, dot: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .border(1.dp, dot)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("● ", color = dot, fontFamily = TerminalTokens.mono, fontSize = 12.sp)
        Text(
            text.lowercase(),
            color = TerminalTokens.fg,
            fontFamily = TerminalTokens.mono,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

/** Text button: `[ label ]`. Filled one is solid green; both invert when pressed. */
@Composable
fun TerminalButtonBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val solid = filled != pressed
    val bg = if (solid) TerminalTokens.fg else Color.Transparent
    Row(
        modifier
            .background(bg)
            .border(1.dp, if (enabled) TerminalTokens.fg else TerminalTokens.dim)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .height(44.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides
                (if (!enabled) TerminalTokens.dim else if (solid) TerminalTokens.bg else TerminalTokens.fg),
            androidx.compose.material3.LocalTextStyle provides
                androidx.compose.material3.LocalTextStyle.current.copy(
                    fontFamily = TerminalTokens.mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
        ) { content() }
    }
}

/** Block slider: `[██████░░░░░░]`. Tap or drag. */
@Composable
fun TerminalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    var width = 1f
    val frac = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    fun set(x: Float) {
        val f = (x / width).coerceIn(0f, 1f)
        onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(vertical = 6.dp)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) { detectTapGestures { set(it.x) } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> set(change.position.x) } }
    ) {
        val n = 28
        val gap = 2.dp.toPx()
        val w = (size.width - gap * (n - 1)) / n
        for (i in 0 until n) {
            val on = (i + 0.5f) / n <= frac
            val x = i * (w + gap)
            if (on) drawRect(TerminalTokens.fg, Offset(x, 0f), Size(w, size.height))
            else drawRect(TerminalTokens.dim, Offset(x, size.height * 0.35f), Size(w, size.height * 0.3f))
        }
    }
}

@Composable
fun TerminalProgress(progress: Float, modifier: Modifier = Modifier) {
    val f = progress.coerceIn(0f, 1f)
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        val n = 32
        val gap = 2.dp.toPx()
        val w = (size.width - gap * (n - 1)) / n
        for (i in 0 until n) {
            val on = (i + 0.5f) / n <= f
            drawRect(
                if (on) TerminalTokens.fg else TerminalTokens.faint,
                Offset(i * (w + gap), 0f),
                Size(w, size.height)
            )
        }
    }
}

/** Dp used by the ListRow dividers. */
@Composable
fun TerminalDivider(modifier: Modifier = Modifier, inset: Dp = 0.dp) {
    Text(
        "─".repeat(60),
        color = TerminalTokens.faint,
        fontFamily = TerminalTokens.mono,
        fontSize = 12.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = modifier.fillMaxWidth().padding(start = inset)
    )
}
