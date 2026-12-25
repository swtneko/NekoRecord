package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** iOS-like spring: snappy but soft settle. */
val GlassSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

val GlassSpringBouncy = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 380f
)

private fun glassAnimatorsOn(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

/** Soft system-gray / blue tokens layered on Material scheme. */
object GlassTokens {
    val continuousRadius = 12.dp
    val cardRadius = 14.dp
    val groupRadius = 12.dp
    val tabBarHeight = 64.dp
    val largeTitleSize = 34.sp
    val titleSize = 17.sp

    @Composable
    fun groupedBackground(): Color =
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    @Composable
    fun cardFill(): Color =
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)

    @Composable
    fun hairline(): Color =
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    @Composable
    fun secondaryLabel(): Color =
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    @Composable
    fun systemBlue(): Color = MaterialTheme.colorScheme.primary
}

/** Full-screen soft gradient behind translucent groups (no real blur dep). */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    val tertiary = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.18f)
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        bg,
                        primary,
                        bg.copy(alpha = 0.92f),
                        tertiary,
                        bg
                    )
                )
            )
    )
}

/**
 * iOS Settings-style inset grouped list: one continuous rounded card with
 * hairline dividers between rows.
 */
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                ),
                color = GlassTokens.secondaryLabel(),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp, top = 4.dp)
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GlassTokens.groupRadius))
                .background(GlassTokens.cardFill())
                .border(
                    width = 0.5.dp,
                    color = GlassTokens.hairline(),
                    shape = RoundedCornerShape(GlassTokens.groupRadius)
                )
        ) {
            content()
        }
        if (footer != null) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = GlassTokens.secondaryLabel(),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp)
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
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && glassAnimatorsOn()) 0.985f else 1f,
        animationSpec = GlassSpring,
        label = "glassRowScale"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(
                    if (onClick != null) Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    ) else Modifier
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { leading() }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = GlassTokens.secondaryLabel(),
                        maxLines = 2,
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
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = if (leading != null) 56.dp else 16.dp)
                    .height(0.5.dp)
                    .background(GlassTokens.hairline())
            )
        }
    }
}

/** Translucent floating card with continuous corners. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && glassAnimatorsOn()) 0.97f else 1f,
        animationSpec = GlassSpringBouncy,
        label = "glassCardScale"
    )
    Column(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(GlassTokens.cardRadius),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f)
            )
            .clip(RoundedCornerShape(GlassTokens.cardRadius))
            .background(GlassTokens.cardFill())
            .border(
                0.5.dp,
                GlassTokens.hairline(),
                RoundedCornerShape(GlassTokens.cardRadius)
            )
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(16.dp),
        content = content
    )
}

/**
 * Large title that shrinks toward the nav bar when [scrolled] is true —
 * similar to iOS large title collapse.
 */
@Composable
fun GlassLargeTitle(
    title: String,
    scrolled: Boolean,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val titleSize by animateFloatAsState(
        targetValue = if (scrolled) 17f else 34f,
        animationSpec = GlassSpring,
        label = "glassTitleSize"
    )
    val bottomPad by animateDpAsState(
        targetValue = if (scrolled) 8.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassTitlePad"
    )
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = bottomPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = titleSize.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

data class GlassNavItem(
    val icon: ImageVector,
    val label: String
)

/**
 * iPhone-like tab bar: floating translucent bar, selected pill, SF-style labels.
 */
@Composable
fun GlassTabBar(
    items: List<GlassNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(GlassTokens.tabBarHeight)
                .shadow(
                    16.dp,
                    RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.10f),
                    spotColor = Color.Black.copy(alpha = 0.18f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                )
                .border(
                    0.5.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selected
                val pillAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = GlassSpring,
                    label = "pill$index"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 1f,
                    animationSpec = GlassSpringBouncy,
                    label = "icon$index"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    // Selected pill behind icon+label
                    Box(
                        Modifier
                            .matchParentSize()
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .graphicsLayer { alpha = pillAlpha }
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                RoundedCornerShape(22.dp)
                            )
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) GlassTokens.systemBlue()
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) GlassTokens.systemBlue()
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Primary filled button with iOS spring press. */
@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && glassAnimatorsOn()) 0.96f else 1f,
        animationSpec = GlassSpringBouncy,
        label = "glassBtn"
    )
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) GlassTokens.systemBlue() else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp
        )
    }
}

/** Staggered fade+rise for list groups (iOS-like entrance). */
@Composable
fun Modifier.glassEnter(index: Int, key: Any? = Unit): Modifier {
    if (!remember { glassAnimatorsOn() }) return this
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        kotlinx.coroutines.delay((index.coerceAtMost(8) * 40L))
        progress.animateTo(1f, GlassSpring)
    }
    return graphicsLayer {
        val v = progress.value
        alpha = v
        translationY = (1f - v) * 16f
    }
}
