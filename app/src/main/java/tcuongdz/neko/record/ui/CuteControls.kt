package tcuongdz.neko.record.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Candy-style controls of the Cute theme, matching the NekoAutolive web UI:
 * pill buttons with a hard bottom shadow that sinks when pressed, round
 * inputs with a soft focus halo, a puffy slider and a progress bar with a
 * border. GlassControls.kt picks these when the Cute theme is on.
 */

/** Candy pill button (.btn / .btn.p). Filled = accent colour, otherwise a white card. */
@Composable
internal fun CuteCandyButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    filled: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val p = LocalCutePalette.current
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val fill = if (filled) p.ac else p.card
    val border = if (filled) lerp(p.ac, Color.Black, 0.2f) else p.line
    val shadow = if (filled) lerp(p.ac, Color.Black, 0.38f) else p.jelly
    val ink = if (filled) p.acInk else p.tx
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .height(48.dp)
            .cuteJellyPress(
                source = source,
                radius = 99.dp,
                fill = fill,
                borderColor = border,
                shadowColor = shadow
            )
            .clickable(interactionSource = source, indication = null, enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides LocalTextStyle.current.copy(fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
        ) { content() }
    }
}

/** Text-only action: accent colour, bouncy on press with a soft tinted background. */
@Composable
internal fun CuteTextAction(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val p = LocalCutePalette.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(160), label = "textActionScale")
    val bg by animateColorAsState(if (pressed) p.acs else Color.Transparent, tween(160), label = "textActionBg")
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .height(40.dp)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            LocalContentColor provides p.ac,
            LocalTextStyle provides LocalTextStyle.current.copy(fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
        ) { content() }
    }
}

/** Input with a 2dp border, round corners and a soft halo when focused. */
@Composable
internal fun CuteTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    readOnly: Boolean,
    textStyle: TextStyle,
    label: (@Composable () -> Unit)?,
    placeholder: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    supportingText: (@Composable () -> Unit)?,
    isError: Boolean,
    visualTransformation: VisualTransformation,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    singleLine: Boolean,
    maxLines: Int,
    minLines: Int
) {
    val p = LocalCutePalette.current
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        when {
            isError -> p.pkInk
            focused -> p.ac
            else -> p.line
        },
        tween(220), label = "fieldBorder"
    )
    val halo by animateFloatAsState(if (focused) 1f else 0f, tween(220), label = "fieldHalo")
    val lift by animateFloatAsState(if (focused) -1f else 0f, tween(220), label = "fieldLift")
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.alpha(if (enabled) 1f else 0.6f)) {
        if (label != null) {
            CompositionLocalProvider(
                LocalContentColor provides p.tx2,
                LocalTextStyle provides LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            ) { Box(Modifier.padding(start = 4.dp, bottom = 5.dp)) { label() } }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = lift * density }
                .drawBehind {
                    if (halo > 0.01f) {
                        drawRoundRect(
                            color = p.acs.copy(alpha = halo),
                            topLeft = Offset(-4.dp.toPx(), -4.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(size.width + 8.dp.toPx(), size.height + 8.dp.toPx()),
                            cornerRadius = CornerRadius(20.dp.toPx())
                        )
                    }
                }
                .clip(shape)
                .background(p.field)
                .border(2.dp, borderColor, shape)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                    enabled = enabled,
                    readOnly = readOnly,
                    textStyle = textStyle.copy(color = p.tx, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(p.ac),
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    minLines = minLines,
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty() && placeholder != null) {
                                CompositionLocalProvider(
                                    LocalContentColor provides p.tx3,
                                    LocalTextStyle provides textStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                ) { placeholder() }
                            }
                            inner()
                        }
                    }
                )
            }
            if (trailingIcon != null) trailingIcon()
        }
        if (supportingText != null) {
            CompositionLocalProvider(
                LocalContentColor provides if (isError) p.pkInk else p.tx2,
                LocalTextStyle provides LocalTextStyle.current.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            ) { Box(Modifier.padding(start = 6.dp, top = 5.dp)) { supportingText() } }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
/** Puffy slider: thick rounded track and a round knob with a white ring and hard shadow. */
@Composable
internal fun CuteSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier,
    valueRange: ClosedFloatingPointRange<Float>
) {
    val p = LocalCutePalette.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val grow by animateFloatAsState(if (pressed) 1.18f else 1f, tween(160), label = "knob")
    androidx.compose.material3.Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        valueRange = valueRange,
        interactionSource = source,
        thumb = {
            Box(
                Modifier
                    .size(28.dp)
                    .graphicsLayer { scaleX = grow; scaleY = grow }
                    .drawBehind {
                        drawCircle(p.jelly, radius = size.minDimension / 2f, center = center + Offset(0f, 3.dp.toPx()))
                        drawCircle(p.card, radius = size.minDimension / 2f)
                        drawCircle(p.ac, radius = size.minDimension / 2f, style = Stroke(width = 3.dp.toPx()))
                        drawCircle(p.ac, radius = 5.dp.toPx())
                    }
            )
        },
        track = { state ->
            val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
            val frac = ((state.value - valueRange.start) / span).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(p.off)
                    .border(2.dp, p.line, CircleShape)
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .clip(CircleShape)
                        .background(p.ac)
                )
            }
        }
    )
}

/** Progress bar like the web one: bordered pill with a candy fill. */
@Composable
internal fun CuteProgress(progress: () -> Float, modifier: Modifier) {
    val p = LocalCutePalette.current
    val shown by animateFloatAsState(progress().coerceIn(0f, 1f), tween(300), label = "progress")
    Box(
        modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .background(p.off)
            .border(2.dp, p.line, CircleShape)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(shown)
                .clip(CircleShape)
                .background(p.mtInk)
        )
    }
}
