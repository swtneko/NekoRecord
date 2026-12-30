package tcuongdz.neko.record.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import tcuongdz.neko.record.service.Phase

// Material 3 Expressive design system & motion tokens for NekoRecord.
// Strictly used when the Material 3 theme is active (!LocalCuteTheme.current).

private fun m3AnimatorsEnabled(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

/** Official Material 3 Expressive spatial & effects motion curves. */
object M3Motion {
    val EmphasizedDecel = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccel = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val StandardDecel = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> spatialFast() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = 620f
    )

    fun <T> spatialDefault() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 420f
    )

    fun <T> spatialSlow() = spring<T>(
        dampingRatio = 0.84f,
        stiffness = 280f
    )

    fun <T> effectsFast() = tween<T>(180, easing = StandardDecel)
    fun <T> effectsDefault() = tween<T>(280, easing = EmphasizedDecel)
}

/** Tactile spring press scale feedback for interactive M3 Expressive controls. */
@Composable
fun Modifier.m3PressScale(
    source: InteractionSource,
    pressedScale: Float = 0.97f
): Modifier {
    if (!remember { m3AnimatorsEnabled() }) return this
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = M3Motion.spatialFast(),
        label = "m3PressScale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Gentle staggered entrance glide for M3 Expressive sections & hero cards. */
@Composable
fun Modifier.m3Enter(index: Int = 0, key: Any? = Unit): Modifier {
    if (!remember { m3AnimatorsEnabled() }) return this
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        if (index > 0) delay((index.coerceAtMost(6) * 45).toLong())
        progress.animateTo(1f, tween(340, easing = M3Motion.EmphasizedDecel))
    }
    val slidePx = with(LocalDensity.current) { 14.dp.toPx() }
    return graphicsLayer {
        val v = progress.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * slidePx
        val s = 0.985f + 0.015f * v
        scaleX = s
        scaleY = s
    }
}

/** M3 Expressive grouped card shape helper (outer 24dp / inner 6dp). */
fun m3GroupShape(
    index: Int,
    count: Int,
    outer: Dp = 24.dp,
    inner: Dp = 6.dp
): Shape = when {
    count <= 1 -> RoundedCornerShape(outer)
    index == 0 -> RoundedCornerShape(
        topStart = outer, topEnd = outer,
        bottomStart = inner, bottomEnd = inner
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = inner, topEnd = inner,
        bottomStart = outer, bottomEnd = outer
    )
    else -> RoundedCornerShape(inner)
}

/** Semantic pulsing indicator dot with expanding ring while LIVE. */
@Composable
fun M3LivePulseDot(
    phase: Phase,
    color: Color,
    size: Dp = 9.dp
) {
    val active = phase == Phase.LIVE && remember { m3AnimatorsEnabled() }
    val inf = rememberInfiniteTransition(label = "m3LiveDot")
    val pulse by if (active) inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "m3Pulse"
    ) else remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .size(size)
            .drawBehind {
                if (active) {
                    val baseR = this.size.minDimension / 2f
                    val ringR = baseR + 5.dp.toPx() * pulse
                    drawCircle(
                        color = color.copy(alpha = (1f - pulse) * 0.45f),
                        radius = ringR
                    )
                }
            }
            .clip(CircleShape)
            .background(color)
    )
}

/** Expressive status pill for the Material 3 top app bar. */
@Composable
fun M3StatusBadge(
    phase: Phase,
    label: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val targetBg = when (phase) {
        Phase.LIVE -> Color(0xFF146C2E).copy(alpha = 0.14f)
        Phase.OPENING -> scheme.primaryContainer
        Phase.ENDING, Phase.REBOOT -> Color(0xFFB25300).copy(alpha = 0.14f)
        Phase.WAITING -> scheme.secondaryContainer
        Phase.IDLE -> scheme.surfaceContainerHigh
    }
    val targetInk = when (phase) {
        Phase.LIVE -> Color(0xFF146C2E)
        Phase.OPENING -> scheme.onPrimaryContainer
        Phase.ENDING, Phase.REBOOT -> Color(0xFF9A4400)
        Phase.WAITING -> scheme.onSecondaryContainer
        Phase.IDLE -> scheme.onSurfaceVariant
    }
    val bg by animateColorAsState(targetBg, M3Motion.effectsDefault(), label = "m3BadgeBg")
    val ink by animateColorAsState(targetInk, M3Motion.effectsDefault(), label = "m3BadgeInk")

    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            M3LivePulseDot(phase = phase, color = ink, size = 8.dp)
            AnimatedContent(
                targetState = label,
                transitionSpec = {
                    (slideInVertically(M3Motion.spatialFast()) { it / 2 } + fadeIn(M3Motion.effectsFast()))
                        .togetherWith(
                            slideOutVertically(M3Motion.spatialFast()) { -it / 2 } + fadeOut(M3Motion.effectsFast())
                        )
                },
                label = "m3BadgeText"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = ink
                )
            }
        }
    }
}

/**
 * Unified Material 3 Expressive Hero Status Card.
 * Combines running state, live state, details, and real-time bitrate into one cohesive card.
 */
@Composable
fun M3HeroStatusCard(
    phase: Phase,
    statusLabel: String,
    running: Boolean,
    details: String,
    bitrateKbps: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isLive = phase == Phase.LIVE

    val targetContainer = when (phase) {
        Phase.LIVE -> scheme.tertiaryContainer
        Phase.OPENING -> scheme.primaryContainer
        Phase.WAITING -> scheme.secondaryContainer
        Phase.ENDING, Phase.REBOOT -> scheme.errorContainer
        Phase.IDLE -> scheme.surfaceContainerHigh
    }
    val targetContent = when (phase) {
        Phase.LIVE -> scheme.onTertiaryContainer
        Phase.OPENING -> scheme.onPrimaryContainer
        Phase.WAITING -> scheme.onSecondaryContainer
        Phase.ENDING, Phase.REBOOT -> scheme.onErrorContainer
        Phase.IDLE -> scheme.onSurface
    }
    val targetDot = when (phase) {
        Phase.LIVE -> Color(0xFF1B873B)
        Phase.OPENING -> scheme.primary
        Phase.WAITING -> scheme.secondary
        Phase.ENDING, Phase.REBOOT -> scheme.error
        Phase.IDLE -> scheme.primary
    }

    val containerColor by animateColorAsState(targetContainer, M3Motion.effectsDefault(), label = "heroBg")
    val contentColor by animateColorAsState(targetContent, M3Motion.effectsDefault(), label = "heroFg")
    val dotColor by animateColorAsState(targetDot, M3Motion.effectsDefault(), label = "heroDot")

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .m3Enter(0)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top pill row: combined status chip + running state chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = contentColor.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        M3LivePulseDot(phase = phase, color = dotColor, size = 8.dp)
                        Text(
                            text = if (isLive) "ĐANG LIVE" else "Trạng thái",
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor
                        )
                    }
                }

                AnimatedContent(
                    targetState = running,
                    transitionSpec = {
                        (scaleIn(M3Motion.spatialFast(), 0.85f) + fadeIn(M3Motion.effectsFast()))
                            .togetherWith(scaleOut(M3Motion.spatialFast(), 0.85f) + fadeOut(M3Motion.effectsFast()))
                    },
                    label = "runChip"
                ) { isRunning ->
                    Surface(
                        shape = CircleShape,
                        color = if (isRunning) dotColor.copy(alpha = 0.16f) else contentColor.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.FiberManualRecord else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (isRunning) dotColor else contentColor.copy(alpha = 0.75f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isRunning) "Đang chạy" else "Đã dừng",
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor
                            )
                        }
                    }
                }
            }

            // Big Expressive status headline with smooth transition
            AnimatedContent(
                targetState = statusLabel,
                transitionSpec = {
                    (slideInVertically(M3Motion.spatialDefault()) { it / 3 } + fadeIn(M3Motion.effectsDefault()))
                        .togetherWith(
                            slideOutVertically(M3Motion.spatialFast()) { -it / 3 } + fadeOut(M3Motion.effectsFast())
                        )
                },
                label = "heroTitle"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.displaySmall.copy(
                        letterSpacing = (-0.5).sp
                    ),
                    color = contentColor
                )
            }

            // Animated details text
            AnimatedVisibility(
                visible = details.isNotBlank(),
                enter = fadeIn(M3Motion.effectsDefault()) + expandVertically(M3Motion.spatialDefault()),
                exit = fadeOut(M3Motion.effectsFast()) + shrinkVertically(M3Motion.spatialFast())
            ) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }

            // Live bitrate metric pill (tabular numerals)
            AnimatedVisibility(
                visible = bitrateKbps > 0,
                enter = fadeIn(M3Motion.effectsDefault()) + expandVertically(M3Motion.spatialDefault()),
                exit = fadeOut(M3Motion.effectsFast()) + shrinkVertically(M3Motion.spatialFast())
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = contentColor.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Bitrate thực tế: $bitrateKbps kbps",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = contentColor
                        )
                    }
                }
            }

            HorizontalDivider(color = contentColor.copy(alpha = 0.14f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.78f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (running) "Đang theo dõi. Bấm nút Dừng bên dưới khi muốn nghỉ."
                    else "Bấm nút Bắt đầu bên dưới để theo dõi tự động.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.78f)
                )
            }
        }
    }
}

/** Expressive M3 section container using clean tonal card styling. */
@Composable
fun M3SectionCard(
    title: String,
    subtitle: String? = null,
    index: Int = 1,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .m3Enter(index),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.primary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = scheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }
    }
}

/** Expressive M3 pill/segmented selection chips with animated shape & check pop. */
@Composable
fun <T> M3SegmentedChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val source = remember(value) { MutableInteractionSource() }
            val corner by animateDpAsState(
                targetValue = if (on) 99.dp else 12.dp,
                animationSpec = M3Motion.spatialFast(),
                label = "chipCorner"
            )
            val bg by animateColorAsState(
                targetValue = if (on) scheme.primaryContainer else scheme.surfaceContainerHigh,
                animationSpec = M3Motion.effectsFast(),
                label = "chipBg"
            )
            val fg by animateColorAsState(
                targetValue = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                animationSpec = M3Motion.effectsFast(),
                label = "chipFg"
            )

            Surface(
                shape = RoundedCornerShape(corner),
                color = bg,
                modifier = Modifier
                    .m3PressScale(source, 0.94f)
                    .heightIn(min = 40.dp)
                    .clickable(
                        interactionSource = source,
                        indication = null,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(value)
                        }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedVisibility(
                        visible = on,
                        enter = expandHorizontally(M3Motion.spatialFast()) + scaleIn(M3Motion.spatialFast(), 0.5f) + fadeIn(M3Motion.effectsFast()),
                        exit = shrinkHorizontally(M3Motion.spatialFast()) + scaleOut(M3Motion.spatialFast(), 0.5f) + fadeOut(M3Motion.effectsFast())
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Standard Material 3 Expressive Switch with checkmark icon thumb when ON. */
@Composable
fun M3ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        } else null,
        modifier = modifier
    )
}

/** Expressive permission row inside a rounded tonal group. */
@Composable
fun M3PermissionRow(
    title: String,
    granted: Boolean,
    action: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val okBg = Color(0xFF1B873B).copy(alpha = 0.14f)
    val okInk = Color(0xFF146C2E)
    val warnBg = Color(0xFFB25300).copy(alpha = 0.14f)
    val warnInk = Color(0xFF9A4400)
    val badgeBg by animateColorAsState(if (granted) okBg else warnBg, M3Motion.effectsDefault(), label = "permBg")
    val badgeInk by animateColorAsState(if (granted) okInk else warnInk, M3Motion.effectsDefault(), label = "permInk")
    val source = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = badgeBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = badgeInk,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface
            )
            Text(
                text = if (granted) "Đã cấp" else "Chưa cấp",
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) badgeInk else scheme.onSurfaceVariant
            )
        }
        if (!granted) {
            FilledTonalButton(
                onClick = onClick,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                interactionSource = source,
                modifier = Modifier
                    .m3PressScale(source, 0.94f)
                    .heightIn(min = 36.dp)
            ) {
                Text(action, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Expressive M3 log line with subtle slide-in and semantic left accent bar. */
@Composable
fun M3LogLine(text: String) {
    val scheme = MaterialTheme.colorScheme
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(220, easing = M3Motion.EmphasizedDecel))
    }

    val lower = text.lowercase()
    val (accent, bg, fg) = when {
        lower.contains("error") || lower.contains("lỗi") || lower.contains("fail") || lower.contains("denied") ->
            Triple(scheme.error, scheme.errorContainer.copy(alpha = 0.55f), scheme.onErrorContainer)
        lower.contains("warn") || lower.contains("cảnh báo") || lower.contains("retry") ->
            Triple(Color(0xFFB25300), Color(0xFFB25300).copy(alpha = 0.12f), scheme.onSurface)
        lower.contains("connected") || lower.contains("started") || lower.contains("live") ->
            Triple(Color(0xFF1B873B), scheme.tertiaryContainer.copy(alpha = 0.45f), scheme.onSurface)
        else ->
            Triple(scheme.outlineVariant, scheme.surfaceContainerLowest, scheme.onSurfaceVariant)
    }

    val slidePx = with(LocalDensity.current) { 8.dp.toPx() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.value
                translationY = (1f - enter.value) * slidePx
            }
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .drawBehind {
                drawRect(
                    color = accent,
                    size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)
                )
            }
            .padding(start = 11.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 17.sp
            ),
            color = fg
        )
    }
}
