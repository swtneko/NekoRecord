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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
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
    val sheet = LocalCuteSheetKind.current
    val fillWidth = sheet != 0
    val fx = LocalCuteFx.current
    var burstAt by remember { mutableStateOf(Offset.Zero) }
    val fill = when (sheet) { 1 -> p.tr; 2 -> p.card; else -> if (filled) p.ac else p.card }
    val border = when (sheet) { 1 -> p.trLine; 2 -> p.line; else -> if (filled) lerp(p.ac, Color.Black, 0.2f) else p.line }
    val shadow = when (sheet) { 1 -> p.trJelly; 2 -> p.jelly; else -> if (filled) lerp(p.ac, Color.Black, 0.38f) else p.jelly }
    val ink = when (sheet) { 1 -> p.trInk; 2 -> p.tx; else -> if (filled) p.acInk else p.tx }
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .androidx_onPositioned { burstAt = Offset(it.center.x, it.top) }
            .height(if (fillWidth) 52.dp else 48.dp)
            .cuteJellyPress(
                source = source,
                radius = 99.dp,
                fill = fill,
                borderColor = border,
                shadowColor = shadow
            )
            .clickable(interactionSource = source, indication = null, enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (filled && sheet == 0) fx?.sparkleBurst(burstAt, listOf("✨", "🌸", "⭐"))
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

/** Inside the Cute sheet: 0 = none, 1 = main action (.sbtn), 2 = cancel box. Buttons stretch to full width. */
internal val LocalCuteSheetKind = androidx.compose.runtime.compositionLocalOf { 0 }

/** .arow / .gcard press: tiny shrink and a soft accent background. */
@Composable
internal fun Modifier.cuteArowPress(source: MutableInteractionSource, radius: androidx.compose.ui.unit.Dp): Modifier {
    val p = LocalCutePalette.current
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, tween(220, easing = CuteJellyEase), label = "arowScale")
    val bg by animateColorAsState(if (pressed) p.acs else Color.Transparent, tween(160), label = "arowBg")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(RoundedCornerShape(radius))
        .background(bg)
}

/**
 * choose() on the web: a sheet that rises from the bottom (translateY 105% + scale .96, 520ms
 * PLUSH) over a fading scrim, a second "cancel" box under it, and a drag-down to dismiss
 * (more than 88px closes it, less springs back in 380ms JELLY).
 */
@Composable
internal fun CuteDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)?,
    title: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?
) {
    val p = LocalCutePalette.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val rise = remember { androidx.compose.animation.core.Animatable(0f) }
    val drag = remember { androidx.compose.animation.core.Animatable(0f) }
    var sheetHeight by remember { mutableStateOf(1f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        rise.animateTo(1f, tween(520, easing = CutePlushEase))
    }
    fun close() {
        scope.launch {
            rise.animateTo(0f, tween(250, easing = androidx.compose.animation.core.CubicBezierEasing(.5f, 0f, .9f, .5f)))
            onDismissRequest()
        }
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = { close() },
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect { window?.setDimAmount(0f) }
        Box(
            Modifier
                .fillMaxSize()
                .background(p.scrim.copy(alpha = p.scrim.alpha * rise.value.coerceIn(0f, 1f)))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() },
            contentAlignment = Alignment.BottomCenter
        ) {
            val dragPx88 = with(LocalDensity.current) { 88.dp.toPx() }
            Column(
                Modifier
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                    .androidx_widthIn(500.dp)
                    .onSizeChanged { sheetHeight = it.height.toFloat().coerceAtLeast(1f) }
                    .graphicsLayer {
                        val t = rise.value
                        translationY = (1f - t) * sheetHeight * 1.05f + drag.value
                        val sc = 0.96f + 0.04f * t.coerceIn(0f, 1f)
                        scaleX = sc
                        scaleY = sc
                    }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                val d = drag.value
                                scope.launch {
                                    if (d > dragPx88) {
                                        drag.animateTo(sheetHeight * 1.12f, tween(200))
                                        onDismissRequest()
                                    } else {
                                        drag.animateTo(0f, tween(380, easing = CuteJellyEase))
                                    }
                                }
                            },
                            onDragCancel = { scope.launch { drag.animateTo(0f, tween(380, easing = CuteJellyEase)) } }
                        ) { _, amount ->
                            val raw = drag.value + amount
                            scope.launch { drag.snapTo(if (raw < 0f) raw * 0.2f else raw) }
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .cuteJelly(radius = 30.dp, fill = p.card)
                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(width = 44.dp, height = 6.dp).clip(CircleShape).background(p.line))
                    if (title != null) {
                        CompositionLocalProvider(
                            LocalContentColor provides p.tx,
                            LocalTextStyle provides LocalTextStyle.current.copy(
                                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        ) { Box(Modifier.padding(top = 10.dp)) { title() } }
                    }
                    if (text != null) {
                        CompositionLocalProvider(
                            LocalContentColor provides p.tx2,
                            LocalTextStyle provides LocalTextStyle.current.copy(
                                fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        ) { Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp)) { text() } }
                    }
                    CompositionLocalProvider(LocalCuteSheetKind provides 1) {
                        Box(Modifier.fillMaxWidth().padding(top = if (text == null) 12.dp else 0.dp)) { confirmButton() }
                    }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .cuteJelly(radius = 30.dp, fill = p.card)
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp)
                ) {
                    CompositionLocalProvider(LocalCuteSheetKind provides 2) {
                        if (dismissButton != null) dismissButton()
                        else CuteCandyButton(onClick = { close() }, modifier = Modifier, enabled = true, filled = false) {
                            androidx.compose.material3.Text("Huỷ")
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.androidx_widthIn(max: androidx.compose.ui.unit.Dp): Modifier =
    this.then(Modifier.widthIn(max = max).fillMaxWidth())

/** Lets code outside Compose (Activity toasts) reach the Cute overlay controller. */
object CuteFxHost {
    @Volatile var controller: CuteFxController? = null
}

/** Counts cards on a page so each one enters a little later than the one before (staggerIn). */
internal class CuteStagger { var next = 0 }
internal val LocalCuteStagger = androidx.compose.runtime.compositionLocalOf { CuteStagger() }

private fun Modifier.androidx_onPositioned(block: (androidx.compose.ui.geometry.Rect) -> Unit): Modifier =
    this.onGloballyPositioned { block(it.boundsInRoot()) }
