package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import tcuongdz.neko.record.service.Phase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// Cute look, like the NekoAutolive web page: cream paper with dots, white
// sticker cards with a soft border, pastel header chips, round pink buttons
// and a floating pill dock at the bottom.

private fun animatorsAllowed(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

// A slow sticker wobble, like the cat that jiggles on the web page. It stops
// when the phone turns animations off.
@Composable
fun Modifier.cuteWiggle(
    amplitude: Float = 4f,
    periodMillis: Int = 900,
    pauseMillis: Long = 1400L
): Modifier {
    if (!remember { animatorsAllowed() }) return this
    val phase = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            phase.animateTo(1f, tween(periodMillis, easing = LinearEasing))
            phase.snapTo(0f)
            delay(pauseMillis)
        }
    }
    return graphicsLayer {
        rotationZ = sin(phase.value * 2f * PI.toFloat()) * amplitude
    }
}

// A quick jiggle when the finger presses a button or a pill. The element
// squashes a little, then springs back with a small shake.
@Composable
private fun Modifier.cutePressJiggle(source: InteractionSource): Modifier {
    if (!remember { animatorsAllowed() }) return this
    val pressed by source.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    val wobble = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed) {
            scale.animateTo(0.94f, tween(90))
        } else {
            scale.animateTo(
                1f,
                spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)
            )
            wobble.snapTo(0f)
            wobble.animateTo(
                0f,
                keyframes {
                    durationMillis = 340
                    -2.6f at 70
                    2.6f at 150
                    -1.4f at 240
                    0f at 340
                }
            )
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        rotationZ = wobble.value
    }
}

@Composable
fun CuteBackground(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val dot = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val blobTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    val blobBottom = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
    Canvas(modifier.fillMaxSize()) {
        drawRect(bg)
        drawCircle(blobTop, radius = size.width * 0.62f, center = Offset(size.width * 1.02f, -size.width * 0.10f))
        drawCircle(blobBottom, radius = size.width * 0.55f, center = Offset(-size.width * 0.08f, size.height * 0.98f))
        // Keep the dots sparse: a dense pattern is slow to draw on weak phones.
        val step = 34.dp.toPx()
        val radius = 2.dp.toPx()
        var y = step / 2f
        var row = 0
        while (y < size.height) {
            var x = step / 2f + if (row % 2 == 1) step / 2f else 0f
            while (x < size.width) {
                drawCircle(dot, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
            row++
        }
    }
}

@Composable
fun CuteHeader(phase: Phase, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .cuteWiggle(amplitude = 5f, periodMillis = 1100, pauseMillis = 1300L)
                .size(46.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape)
                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Pets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "NekoRecord",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Theo dõi TikTok live",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CuteStatusPill(phase)
    }
}

@Composable
fun CuteStatusPill(phase: Phase) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(cutePhaseColor(phase))
            )
            Text(
                cutePhaseText(phase),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

data class CuteNavItem(val icon: ImageVector, val label: String)

@Composable
fun CuteDock(
    items: List<CuteNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(30.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, shape)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, shape)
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
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(
                        interactionSource = pressSource,
                        indication = LocalIndication.current,
                        onClick = { onSelect(index) }
                    )
                    .cutePressJiggle(pressSource)
                    .padding(vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            if (on) MaterialTheme.colorScheme.primary else Color.Transparent,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = if (on) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    item.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    color = if (on) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// A sticker card with a pastel header chip. The tint comes from the title, so
// the page keeps a soft mix of mint, pink and yellow like the web UI.
@Composable
fun CuteSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val tints = listOf(scheme.secondaryContainer, scheme.primaryContainer, scheme.tertiaryContainer)
    val tint = tints[abs(title.hashCode()) % tints.size]
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerLowest, shape)
            .border(2.dp, scheme.outlineVariant, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(tint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(cuteEmoji(title), fontSize = 16.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
fun <T> CutePillRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val pressSource = remember(value) { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = if (on) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    2.dp,
                    if (on) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .cutePressJiggle(pressSource)
                    .clickable(
                        interactionSource = pressSource,
                        indication = LocalIndication.current,
                        onClick = { onSelect(value) }
                    )
            ) {
                Text(
                    label,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        icon?.let {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    it,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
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
                color = MaterialTheme.colorScheme.onSurface
            )
            supporting?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

// Wide round button, like the pink "start" button on the web page.
@Composable
fun CuteBigButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val pressSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(container, shape)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .cutePressJiggle(pressSource)
            .clickable(
                interactionSource = pressSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = content
        )
    }
}

// Big status sticker for the home tab: pastel card, round status dot and the
// start/stop button right inside the card.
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
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.tertiaryContainer, shape)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(cutePhaseColor(phase))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Trạng thái",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    cutePhaseText(phase),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
        if (details.isNotBlank()) {
            Text(
                details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        if (bitrateKbps > 0) {
            Text(
                "Bitrate thật: $bitrateKbps kbps",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        Text(
            if (running) "Đang theo dõi. Bấm nút bên dưới để dừng."
            else "Bấm nút bên dưới để bắt đầu theo dõi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer
        )
        CuteBigButton(
            text = if (running) "Dừng theo dõi" else "Bắt đầu theo dõi",
            icon = if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            onClick = if (running) onStop else onStart,
            container = if (running) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primary,
            content = if (running) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onPrimary
        )
    }
}

private fun cutePhaseText(phase: Phase): String = when (phase) {
    Phase.IDLE -> "Chưa chạy"
    Phase.WAITING -> "Đang chờ"
    Phase.OPENING -> "Đang mở"
    Phase.LIVE -> "Đang live"
    Phase.ENDING -> "Đang dừng"
    Phase.REBOOT -> "Đang restart"
}

private fun cutePhaseColor(phase: Phase): Color = when (phase) {
    Phase.LIVE -> Color(0xFF1B873B)
    Phase.REBOOT, Phase.ENDING -> Color(0xFFB25300)
    Phase.OPENING -> Color(0xFF0A6FEB)
    else -> Color(0xFFD9558A)
}

// A small picture for each card header, like the emoji stickers on the web UI.
private fun cuteEmoji(title: String): String = when {
    title.contains("Quyền", true) -> "🔒"
    title.contains("Nguồn", true) -> "🎯"
    title.contains("Cập nhật", true) -> "✨"
    title.contains("Cách phát", true) -> "📺"
    title.contains("RTMP", true) -> "🔗"
    title.contains("YouTube", true) -> "▶️"
    title.contains("Cách biết", true) -> "🏁"
    title.contains("Sau khi", true) -> "🔁"
    title.contains("Chất lượng", true) -> "🎚️"
    title.contains("Vị trí", true) -> "📁"
    title.contains("Bóng nổi", true) -> "🫧"
    title.contains("Giao diện", true) -> "🎨"
    title.contains("Theme", true) -> "🧸"
    title.contains("Chế độ", true) -> "🌗"
    title.contains("Chức năng", true) -> "🧩"
    title.contains("Hướng dẫn", true) -> "📖"
    title.contains("Âm thanh", true) -> "🔊"
    title.contains("Nội dung", true) -> "📝"
    title.contains("Tự nhập", true) -> "🔑"
    title.contains("Đăng nhập", true) -> "🔐"
    title.contains("Log", true) -> "📜"
    else -> "🐾"
}
