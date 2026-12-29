package tcuongdz.neko.record.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.contentColorFor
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import tcuongdz.neko.record.data.AppTheme
import com.kyant.shapes.RoundedRectangle

/*
 * In the Liquid Glass theme these take the place of the Material widgets
 * with the same names: same call, glass look. In any other theme they hand
 * the call straight to Material.
 */

private val glassOn: Boolean
    @Composable get() = LocalAppTheme.current == AppTheme.LIQUID_GLASS

private val bentoOn: Boolean
    @Composable get() = LocalAppTheme.current == AppTheme.BENTO

private val cuteOn: Boolean
    @Composable get() = LocalAppTheme.current == AppTheme.CUTE

private val animeOn: Boolean
    @Composable get() = LocalAppTheme.current == AppTheme.ANIME

@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    if (cuteOn) {
        CuteDialog(onDismissRequest, confirmButton, dismissButton, title, text)
        return
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        title = title,
        text = text
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (cuteOn) {
        CuteCandyButton(onClick, modifier, enabled, filled = true, content = content)
        return
    }
    if (bentoOn) {
        BentoButtonBox({ onClick() }, modifier, enabled, filled = true) { Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = content) }
        return
    }
    if (!glassOn) {
        androidx.compose.material3.Button(
            onClick, modifier, enabled, shape, colors, elevation, border,
            contentPadding, interactionSource, content
        )
        return
    }
    GlassPlainButton(onClick, modifier, enabled, filled = true, content = content)
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (cuteOn) {
        CuteCandyButton(onClick, modifier, enabled, filled = false, content = content)
        return
    }
    if (bentoOn) {
        BentoButtonBox({ onClick() }, modifier, enabled, filled = false) { Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = content) }
        return
    }
    if (!glassOn) {
        androidx.compose.material3.OutlinedButton(
            onClick, modifier, enabled, shape, colors, elevation, border,
            contentPadding, interactionSource, content
        )
        return
    }
    GlassPlainButton(onClick, modifier, enabled, filled = false, content = content)
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.textShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (cuteOn) {
        CuteTextAction(onClick, modifier, enabled, content)
        return
    }
    if (!glassOn) {
        androidx.compose.material3.TextButton(
            onClick, modifier, enabled, shape, colors, elevation, border,
            contentPadding, interactionSource, content
        )
        return
    }
    val fg = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.4f)
    Row(
        modifier
            .clip(Capsule())
            .clickable(enabled = enabled, onClick = onClick)
            .height(44.dp)
            .padding(horizontal = 14.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
            8.dp, Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) { content() }
    }
}

@Composable
private fun GlassPlainButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    filled: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val fg = if (filled) Color.White else MaterialTheme.colorScheme.onSurface
    LiquidButton(
        onClick = { if (enabled) onClick() },
        backdrop = contentBackdrop(),
        modifier = modifier.alpha(if (enabled) 1f else 0.45f),
        isInteractive = enabled,
        tint = if (filled) primary else Color.Unspecified,
        surfaceColor = if (filled) Color.Unspecified else Color.White.copy(alpha = 0.14f)
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) { content() }
    }
}

@Composable
fun ExtendedFloatingActionButton(
    text: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified
) {
    if (cuteOn) {
        CuteCandyButton(onClick, modifier, enabled = true, filled = true) {
            icon()
            text()
        }
        return
    }
    if (!glassOn) {
        val cc = containerColor.takeOrElse { FloatingActionButtonDefaults.containerColor }
        androidx.compose.material3.ExtendedFloatingActionButton(
            text = text,
            icon = icon,
            onClick = onClick,
            modifier = modifier,
            shape = shape ?: FloatingActionButtonDefaults.extendedFabShape,
            containerColor = cc,
            contentColor = contentColor.takeOrElse { contentColorFor(cc) }
        )
        return
    }
    LiquidButton(
        onClick = onClick,
        backdrop = contentBackdrop(),
        modifier = modifier,
        tint = MaterialTheme.colorScheme.primary
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            icon()
            text()
        }
    }
}

@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors()
) {
    var focusedB by remember { mutableStateOf(false) }
    if (cuteOn) {
        CuteTextField(
            value, onValueChange, modifier, enabled, readOnly, textStyle, label, placeholder,
            trailingIcon, supportingText, isError, visualTransformation, keyboardOptions,
            keyboardActions, singleLine, maxLines, minLines
        )
        return
    }
    if (bentoOn) {
        val r = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
        Column(
            modifier
                .clip(r)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(if (focusedB) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, r)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (label != null) {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                    LocalTextStyle provides MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ) { label() }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).onFocusChanged { focusedB = it.isFocused },
                        enabled = enabled,
                        readOnly = readOnly,
                        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
                                        LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        LocalTextStyle provides textStyle.copy(fontSize = 17.sp)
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
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) { supportingText() }
            }
        }
        return
    }
    if (animeOn) {
        val cut = androidx.compose.foundation.shape.CutCornerShape(topStart = 0.dp, topEnd = 14.dp, bottomEnd = 0.dp, bottomStart = 14.dp)
        Column(
            modifier
                .clip(cut)
                .background(AnimeTokens.deepVoid)
                .border(2.dp, if (isError) AnimeTokens.neonPink else AnimeTokens.neonViolet, cut)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            if (label != null) {
                CompositionLocalProvider(
                    LocalContentColor provides AnimeTokens.neonGold,
                    LocalTextStyle provides MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Black)
                ) { label() }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        enabled = enabled,
                        readOnly = readOnly,
                        textStyle = textStyle.copy(color = AnimeTokens.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(AnimeTokens.neonPink),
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
                                        LocalContentColor provides AnimeTokens.inkMuted,
                                        LocalTextStyle provides textStyle.copy(fontSize = 17.sp)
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
                CompositionLocalProvider(LocalContentColor provides AnimeTokens.inkMuted) { supportingText() }
            }
        }
        return
    }
    if (!glassOn) {
        androidx.compose.material3.OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            supportingText = supportingText,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            shape = shape,
            colors = colors
        )
        return
    }
    var focused by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val second = GlassTokens.secondaryLabel()
    Column(
        modifier
            .glassPlate(
                RoundedRectangle(22.dp),
                blurRadius = 6.dp,
                tint = when {
                    isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                    focused -> primary.copy(alpha = 0.16f)
                    else -> null
                },
                shadow = focused
            )
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        if (label != null) {
            CompositionLocalProvider(
                LocalContentColor provides second,
                LocalTextStyle provides MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp)
            ) { label() }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .padding(vertical = 3.dp),
                    enabled = enabled,
                    readOnly = readOnly,
                    textStyle = textStyle.copy(color = ink, fontSize = 17.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(primary),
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
                                    LocalContentColor provides second.copy(alpha = 0.7f),
                                    LocalTextStyle provides textStyle.copy(fontSize = 17.sp)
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
                LocalContentColor provides second,
                LocalTextStyle provides MaterialTheme.typography.bodySmall
            ) { supportingText() }
        }
    }
}

/** Slider: glass thumb that turns into a lens when pressed. */
@Composable
fun NekoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    if (cuteOn) {
        CuteSlider(value, onValueChange, modifier, valueRange)
        return
    }
    if (!glassOn) {
        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            valueRange = valueRange
        )
        return
    }
    LiquidSlider(
        value = { value },
        onValueChange = onValueChange,
        valueRange = valueRange,
        visibilityThreshold = (valueRange.endInclusive - valueRange.start) / 1000f,
        backdrop = contentBackdrop(),
        modifier = modifier.padding(vertical = 10.dp)
    )
}

@Composable
fun LinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier
) {
    if (cuteOn) {
        CuteProgress(progress, modifier)
        return
    }
    if (!glassOn) {
        androidx.compose.material3.LinearProgressIndicator(progress = progress, modifier = modifier)
        return
    }
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress().coerceIn(0f, 1f))
                .clip(CircleShape)
                .background(primary)
        )
    }
}
