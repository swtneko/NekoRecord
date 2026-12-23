package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tcuongdz.neko.record.R
import tcuongdz.neko.record.service.Phase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// Cute look copied from the NekoAutolive web page: cream paper with small dots,
// white candy cards with a thick pastel border and a hard "jelly" shadow under
// them, rounded stickers that float, a breathing cat mascot and a pill dock.

private fun animatorsAllowed(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

// ------------------------------- motion helpers

// kawaiiFloat: the sticker bobs up and down while it tilts a little.
@Composable
fun Modifier.cuteFloat(enabled: Boolean = true): Modifier {
    if (!enabled || !remember { animatorsAllowed() }) return this
    val rise = with(LocalDensity.current) { 6.dp.toPx() }
    val phase = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            phase.animateTo(1f, tween(3600, easing = LinearEasing))
            phase.snapTo(0f)
        }
    }
    return graphicsLayer {
        val t = sin(phase.value * PI.toFloat())
        translationY = -rise * t
        rotationZ = -6f + 4f * t
    }
}

// nekoBreathe: the mascot slowly squashes and lifts, like it is breathing.
@Composable
fun Modifier.cuteBreathe(enabled: Boolean = true): Modifier {
    if (!enabled || !remember { animatorsAllowed() }) return this
    val sink = with(LocalDensity.current) { 2.dp.toPx() }
    val phase = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            phase.animateTo(1f, tween(4200, easing = LinearEasing))
            phase.snapTo(0f)
        }
    }
    return graphicsLayer {
        val t = sin(phase.value * PI.toFloat())
        scaleX = 1f + 0.025f * t
        scaleY = 1f - 0.025f * t
        translationY = sink * t
        transformOrigin = TransformOrigin(0.5f, 0.85f)
    }
}

// nekoJump: one happy squash-and-stretch jump for the mascot.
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
        0f at 0
        downPx at 144
        -upPx at 345
        1f at 518
        (-3f * downPx / 4f) at 633
        0f at 720
    }

    private fun jumpScaleX() = keyframes<Float> {
        durationMillis = 720
        1f at 0
        1.14f at 144
        0.92f at 345
        1.06f at 518
        0.98f at 633
        1f at 720
    }

    private fun jumpScaleY() = keyframes<Float> {
        durationMillis = 720
        1f at 0
        0.84f at 144
        1.12f at 345
        0.94f at 518
        1.02f at 633
        1f at 720
    }

    private fun jumpTilt() = keyframes<Float> {
        durationMillis = 720
        0f at 0
        (-4f) at 345
        3f at 518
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

// A soft press: the element sinks 3dp and shrinks, then bounces back.
@Composable
private fun Modifier.cutePressSink(source: InteractionSource): Modifier {
    if (!remember { animatorsAllowed() }) return this
    val pressed by source.collectIsPressedAsState()
    val press = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed) press.animateTo(1f, tween(90))
        else press.animateTo(
            0f,
            spring(dampingRatio = 0.34f, stiffness = Spring.StiffnessMediumLow)
        )
    }
    val sink = with(LocalDensity.current) { 3.dp.toPx() }
    return graphicsLayer {
        val v = press.value
        translationY = sink * v
        scaleX = 1f - 0.04f * v
        scaleY = 1f - 0.04f * v
    }
}

// dockHop: a quick hop for the tapped dock icon.
@Composable
private fun Modifier.cuteDockHop(trigger: Int): Modifier {
    if (!remember { animatorsAllowed() }) return this
    val t = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        t.snapTo(0f)
        t.animateTo(1f, tween(620, easing = LinearEasing))
    }
    val h = with(LocalDensity.current) { 7.dp.toPx() }
    return graphicsLayer {
        val p = t.value
        val hop = sin(p * PI.toFloat())
        translationY = -h * hop
        scaleX = 1f + 0.12f * (1f - hop) * hop * 3f
        scaleY = 1f - 0.10f * (1f - hop) * hop * 3f
        rotationZ = -6f * hop
    }
}

// ------------------------------- card, sticker, switch

// White candy card: 2dp pastel border and a 4dp hard shadow under it.
@Composable
fun Modifier.cuteJelly(
    radius: Dp,
    fill: Color,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    shadowColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderWidth: Dp = 2.dp,
    shadow: Dp = 4.dp
): Modifier {
    val r = radius
    val b = borderWidth
    val s = shadow
    return this.drawBehind {
        val corner = CornerRadius(r.toPx())
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(0f, s.toPx()),
            size = size,
            cornerRadius = corner
        )
        drawRoundRect(color = fill, size = size, cornerRadius = corner)
        drawRoundRect(
            color = borderColor,
            size = size,
            cornerRadius = corner,
            style = Stroke(width = b.toPx())
        )
    }
}

// A rounded pastel tile with a glossy line, like the web stickers.
@Composable
fun CuteSticker(
    iconRes: Int,
    tint: Color,
    boxSize: Dp = 44.dp,
    iconSize: Dp = 26.dp,
    modifier: Modifier = Modifier,
    floating: Boolean = true
) {
    Box(
        modifier = modifier
            .cuteFloat(floating)
            .size(boxSize)
            .cuteJelly(
                radius = boxSize * 0.36f,
                fill = tint,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                shadow = 3.dp,
                borderWidth = 2.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(iconSize)
        )
        // Gloss line, top left.
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(size.width * 0.14f, size.height * 0.10f),
                size = androidx.compose.ui.geometry.Size(
                    size.width * 0.26f,
                    size.height * 0.10f
                ),
                cornerRadius = CornerRadius(size.height * 0.05f)
            )
        }
    }
}

// The web switch: mint track, white thumb that slides right and pops a heart.
@Composable
fun CuteSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val width = 58.dp
    val height = 32.dp
    val thumb = 26.dp
    val maxOffset = width - thumb - 4.dp
    val offset by animateDpAsState(
        targetValue = if (checked) maxOffset else 0.dp,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "cuteSwitchThumb"
    )
    val track = if (checked) scheme.secondary else scheme.surfaceVariant
    val line = if (checked) scheme.secondary else scheme.outlineVariant
    Box(
        modifier = modifier
            .size(width, height)
            .cuteJelly(radius = height / 2, fill = track, borderColor = line, shadow = 3.dp)
            .clickable { onChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = 2.dp)
                .offset(x = offset)
                .size(thumb)
                .cuteJelly(
                    radius = thumb / 2,
                    fill = Color.White,
                    borderColor = line,
                    shadow = 0.dp,
                    borderWidth = 2.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Text(
                    "♥",
                    fontSize = 12.sp,
                    color = scheme.secondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ------------------------------- page chrome

@Composable
fun CuteBackground(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val dot = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxSize()) {
        drawRect(bg)
        // Small dots on a 24dp grid, like the paper of the web page.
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
}

@Composable
fun CuteHeader(phase: Phase, modifier: Modifier = Modifier) {
    val hopper = rememberCuteHopper()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painterResource(R.drawable.cute_mascot),
            contentDescription = null,
            modifier = Modifier
                .size(44.dp)
                .cuteBreathe()
                .then(hopper.modifier)
                .clickable { hopper.play() }
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "NekoRecord",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Theo dõi TikTok live",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CuteStatusPill(phase)
    }
}

@Composable
fun CuteStatusPill(phase: Phase) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = scheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(2.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CuteDot(phase, size = 10.dp)
            Text(
                cutePhaseText(phase),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurface
            )
        }
    }
}

// Status dot. It pulses while the app is live.
@Composable
private fun CuteDot(phase: Phase, size: Dp) {
    val color = cutePhaseColor(phase)
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(phase) {
        if (phase != Phase.LIVE || !animatorsAllowed()) return@LaunchedEffect
        while (true) {
            pulse.animateTo(0.75f, tween(650, easing = FastOutSlowInEasing))
            pulse.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
    }
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            }
            .clip(CircleShape)
            .background(color)
    )
}

data class CuteNavItem(val iconRes: Int, val label: String)

@Composable
fun CuteDock(
    items: List<CuteNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(32.dp)
    // Only the icon that was tapped should hop, so the trigger carries its index.
    var hopIndex by remember { mutableIntStateOf(-1) }
    var hopTick by remember { mutableIntStateOf(0) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .cuteJelly(
                radius = 32.dp,
                fill = scheme.surfaceContainerLowest,
                borderColor = scheme.outlineVariant,
                shadow = 5.dp
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val on = index == selected
            val pressSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (on) scheme.primaryContainer else Color.Transparent)
                                            .clickable(
                        interactionSource = pressSource,
                        indication = LocalIndication.current,
                        onClick = {
                            hopIndex = index
                            hopTick++
                            onSelect(index)
                        }
                    )
                    .cutePressSink(pressSource)
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painterResource(item.iconRes),
                    contentDescription = null,
                    tint = if (on) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(26.dp)
                        .cuteDockHop(if (index == hopIndex) hopTick else 0)
                )
                Text(
                    item.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    color = if (on) scheme.primary else scheme.onSurfaceVariant
                )
            }
        }
    }
}

// A white candy card with a sticker title.
@Composable
fun CuteSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val sticker = cuteSticker(title)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cuteJelly(radius = 24.dp, fill = scheme.surfaceContainerLowest)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CuteSticker(sticker.iconRes, sticker.tint, boxSize = 40.dp, iconSize = 24.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface
                )
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun <T> CutePillRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val pressSource = remember(value) { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .cutePressSink(pressSource)
                    .cuteJelly(
                        radius = 99.dp,
                        fill = if (on) scheme.primaryContainer else scheme.surfaceContainerLowest,
                        borderColor = if (on) scheme.primaryContainer else scheme.outlineVariant,
                        shadow = 3.dp
                    )
                    .clickable(
                        interactionSource = pressSource,
                        indication = LocalIndication.current,
                        onClick = { onSelect(value) }
                    )
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) scheme.primary else scheme.onSurfaceVariant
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
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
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
                        fill = scheme.surfaceContainerLowest,
                        borderColor = scheme.outlineVariant,
                        shadow = 2.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    it,
                    contentDescription = null,
                    tint = scheme.secondary,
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
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface
            )
            supporting?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

// Round candy button, like "Chạy tất cả" on the web page.
@Composable
fun CuteBigButton(
    text: String,
    iconRes: Int,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val pressSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .cutePressSink(pressSource)
            .cuteJelly(
                radius = 99.dp,
                fill = tint,
                borderColor = scheme.outlineVariant,
                shadow = 4.dp
            )
            .clickable(
                interactionSource = pressSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = content
        )
    }
}

// Home hero: the cat says how the system is doing, with the two big buttons.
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
    val scheme = MaterialTheme.colorScheme
    val hopper = rememberCuteHopper()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cuteJelly(radius = 26.dp, fill = scheme.tertiaryContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painterResource(R.drawable.cute_mascot),
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .cuteBreathe()
                    .then(hopper.modifier)
                    .clickable { hopper.play() }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .cuteJelly(
                        radius = 20.dp,
                        fill = scheme.surfaceContainerLowest,
                        borderColor = scheme.outlineVariant,
                        shadow = 3.dp
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        cuteStatusLine(phase),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onTertiaryContainer
                    )
                    Text(
                        "Chạm bé mèo để nhận lời chúc nè",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
        if (details.isNotBlank()) {
            Text(
                details,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onTertiaryContainer
            )
        }
        if (bitrateKbps > 0) {
            Text(
                "Bitrate thật: $bitrateKbps kbps",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onTertiaryContainer
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CuteBigButton(
                text = "Bắt đầu",
                iconRes = R.drawable.cute_ic_play,
                onClick = onStart,
                tint = scheme.secondaryContainer,
                content = scheme.secondary,
                modifier = Modifier.weight(1f)
            )
            CuteBigButton(
                text = "Dừng",
                iconRes = R.drawable.cute_ic_stop,
                onClick = onStop,
                tint = scheme.errorContainer,
                content = scheme.error,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            if (running) "Đang theo dõi. Bấm Dừng khi muốn nghỉ."
            else "Bấm Bắt đầu để theo dõi.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onTertiaryContainer
        )
    }
}

// logSlide: a new log line fades in and slides from the left, like the web log.
@Composable
fun CuteLogLine(text: String) {
    val scheme = MaterialTheme.colorScheme
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        color = scheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .graphicsLayer {
                alpha = t.value
                translationX = (1f - t.value) * -10.dp.toPx()
            }
            .background(scheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

private fun cuteStatusLine(phase: Phase): String = when (phase) {
    Phase.IDLE -> "Bé đang chờ bạn nè"
    Phase.WAITING -> "Bé đang canh live nè"
    Phase.OPENING -> "Bé đang mở TikTok nè"
    Phase.LIVE -> "Đang LIVE nè"
    Phase.ENDING -> "Bé đang dừng nè"
    Phase.REBOOT -> "Bé đang restart máy nè"
}

private fun cutePhaseText(phase: Phase): String = when (phase) {
    Phase.IDLE -> "Chưa chạy"
    Phase.WAITING -> "Đang chờ"
    Phase.OPENING -> "Đang mở"
    Phase.LIVE -> "Đang live"
    Phase.ENDING -> "Đang dừng"
    Phase.REBOOT -> "Đang restart"
}

@Composable
private fun cutePhaseColor(phase: Phase): Color = when (phase) {
    Phase.LIVE -> Color(0xFF1E825C)
    Phase.REBOOT, Phase.ENDING -> Color(0xFFC86D1F)
    Phase.OPENING -> Color(0xFF7A58C9)
    else -> MaterialTheme.colorScheme.outline
}

// Each card header gets a sticker from the web set, not an emoji.
private data class CuteStickerSpec(val iconRes: Int, val tint: Color)

@Composable
private fun cuteSticker(title: String): CuteStickerSpec {
    val scheme = MaterialTheme.colorScheme
    val pink = scheme.errorContainer
    val mint = scheme.secondaryContainer
    val butter = scheme.tertiaryContainer
    val taro = scheme.primaryContainer
    val icon = when {
        title.contains("Quyền", true) -> R.drawable.cute_ic_star
        title.contains("Nguồn", true) -> R.drawable.cute_ic_tv
        title.contains("Cập nhật", true) -> R.drawable.cute_ic_bolt
        title.contains("Cách phát", true) -> R.drawable.cute_ic_tv
        title.contains("RTMP", true) -> R.drawable.cute_ic_folder
        title.contains("YouTube", true) -> R.drawable.cute_ic_tv
        title.contains("Cách biết", true) -> R.drawable.cute_ic_live
        title.contains("Sau khi", true) -> R.drawable.cute_ic_live
        title.contains("Chất lượng", true) -> R.drawable.cute_ic_pal
        title.contains("Vị trí", true) -> R.drawable.cute_ic_folder
        title.contains("Bóng nổi", true) -> R.drawable.cute_ic_star
        title.contains("Giao diện", true) -> R.drawable.cute_ic_pal
        title.contains("Theme", true) -> R.drawable.cute_ic_heart_fill
        title.contains("Chế độ", true) -> R.drawable.cute_ic_pal
        title.contains("Chức năng", true) -> R.drawable.cute_ic_book_out
        title.contains("Hướng dẫn", true) -> R.drawable.cute_ic_book_out
        title.contains("Âm thanh", true) -> R.drawable.cute_ic_live
        title.contains("Nội dung", true) -> R.drawable.cute_ic_book_out
        title.contains("Tự nhập", true) -> R.drawable.cute_ic_folder
        title.contains("Đăng nhập", true) -> R.drawable.cute_ic_warn
        title.contains("Log", true) -> R.drawable.cute_ic_book_out
        else -> R.drawable.cute_ic_star
    }
    val tints = listOf(pink, mint, butter, taro)
    return CuteStickerSpec(icon, tints[abs(title.hashCode()) % tints.size])
}
