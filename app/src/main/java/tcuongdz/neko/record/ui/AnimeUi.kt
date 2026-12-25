package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.sp
import kotlin.math.sin

private fun animeAnimOn(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        android.animation.ValueAnimator.areAnimatorsEnabled()
    else true

val AnimeBounce = spring<Float>(dampingRatio = 0.55f, stiffness = 420f)
val AnimeSnappy = spring<Float>(dampingRatio = 0.78f, stiffness = 500f)

object AnimeTokens {
    val panelRadius = 20.dp
    val cardRadius = 18.dp
    val dockHeight = 72.dp

    val neonPink = Color(0xFFFF6EC7)
    val neonViolet = Color(0xFFB388FF)
    val neonGold = Color(0xFFFFD54F)
    val neonCyan = Color(0xFF64FFDA)
    val deepVoid = Color(0xFF0A0614)
    val panel = Color(0xFF1A1228)
    val panelElevated = Color(0xFF241A36)
    val ink = Color(0xFFFFF0FA)
    val inkMuted = Color(0xFFC9B8D4)
}

enum class AnimeRarity { N, R, SR, SSR }

fun AnimeRarity.accent(): Color = when (this) {
    AnimeRarity.N -> Color(0xFF9E9E9E)
    AnimeRarity.R -> AnimeTokens.neonCyan
    AnimeRarity.SR -> AnimeTokens.neonViolet
    AnimeRarity.SSR -> AnimeTokens.neonGold
}

fun AnimeRarity.label(): String = name

/** Deep void + soft radial glow blobs — not a Material gradient remake. */
@Composable
fun AnimeBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(AnimeTokens.deepVoid)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AnimeTokens.neonPink.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.12f, h * 0.08f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.12f, h * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AnimeTokens.neonViolet.copy(alpha = 0.2f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.92f, h * 0.55f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.92f, h * 0.55f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            AnimeTokens.deepVoid.copy(alpha = 0.35f),
                            AnimeTokens.deepVoid.copy(alpha = 0.85f)
                        )
                    )
                )
            }
    )
}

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
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && animeAnimOn()) 0.96f else 1f,
        animationSpec = AnimeBounce,
        label = "animeCardScale"
    )
    val accent = rarity.accent()
    val glowPulse = if (rarity == AnimeRarity.SSR && animeAnimOn()) {
        val inf = rememberInfiniteTransition(label = "ssrGlow")
        val t by inf.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "ssrT"
        )
        t
    } else 0.5f

    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(AnimeTokens.cardRadius),
                ambientColor = accent.copy(alpha = 0.25f),
                spotColor = accent.copy(alpha = 0.35f)
            )
            .drawBehind {
                val spread = 6.dp.toPx() * (0.6f + 0.4f * glowPulse)
                drawRoundRect(
                    color = accent.copy(alpha = 0.18f + 0.12f * glowPulse),
                    topLeft = Offset(-spread, -spread),
                    size = Size(size.width + spread * 2, size.height + spread * 2),
                    cornerRadius = CornerRadius(AnimeTokens.cardRadius.toPx() + spread)
                )
            }
            .clip(RoundedCornerShape(AnimeTokens.cardRadius))
            .background(
                Brush.verticalGradient(
                    listOf(AnimeTokens.panelElevated, AnimeTokens.panel)
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.9f),
                        accent.copy(alpha = 0.25f),
                        AnimeTokens.neonPink.copy(alpha = 0.4f)
                    )
                ),
                shape = RoundedCornerShape(AnimeTokens.cardRadius)
            )
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(14.dp)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        color = AnimeTokens.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                AnimeBadge(rarity = rarity)
            }
            if (title != null) Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun AnimeBadge(
    rarity: AnimeRarity,
    modifier: Modifier = Modifier
) {
    val accent = rarity.accent()
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.18f))
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = rarity.label(),
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
fun AnimePanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(AnimeTokens.panelRadius))
            .background(AnimeTokens.panel.copy(alpha = 0.92f))
            .border(
                1.dp,
                AnimeTokens.neonViolet.copy(alpha = 0.28f),
                RoundedCornerShape(AnimeTokens.panelRadius)
            )
            .padding(14.dp),
        content = content
    )
}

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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = AnimeTokens.ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(AnimeTokens.dockHeight)
                .shadow(
                    20.dp,
                    RoundedCornerShape(24.dp),
                    ambientColor = AnimeTokens.neonPink.copy(alpha = 0.2f),
                    spotColor = AnimeTokens.neonViolet.copy(alpha = 0.35f)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            AnimeTokens.panelElevated,
                            Color(0xFF1E1530),
                            AnimeTokens.panelElevated
                        )
                    )
                )
                .border(
                    1.5.dp,
                    Brush.linearGradient(
                        listOf(
                            AnimeTokens.neonPink.copy(alpha = 0.55f),
                            AnimeTokens.neonViolet.copy(alpha = 0.35f),
                            AnimeTokens.neonGold.copy(alpha = 0.25f)
                        )
                    ),
                    RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selected
                val lift by animateFloatAsState(
                    targetValue = if (isSelected) -6f else 0f,
                    animationSpec = AnimeBounce,
                    label = "dockLift$index"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.15f else 1f,
                    animationSpec = AnimeBounce,
                    label = "dockIcon$index"
                )
                val accent = when (index % 4) {
                    0 -> AnimeTokens.neonPink
                    1 -> AnimeTokens.neonViolet
                    2 -> AnimeTokens.neonGold
                    else -> AnimeTokens.neonCyan
                }
                Column(
                    Modifier
                        .weight(1f)
                        .offset(y = lift.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .size(if (isSelected) 40.dp else 34.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                            .then(
                                if (isSelected) Modifier
                                    .shadow(
                                        8.dp,
                                        CircleShape,
                                        ambientColor = accent.copy(alpha = 0.4f),
                                        spotColor = accent.copy(alpha = 0.5f)
                                    )
                                    .background(accent.copy(alpha = 0.22f), CircleShape)
                                    .border(1.5.dp, accent.copy(alpha = 0.8f), CircleShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) accent else AnimeTokens.inkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accent else AnimeTokens.inkMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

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
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && animeAnimOn()) 0.94f else 1f,
        animationSpec = AnimeBounce,
        label = "animeBtn"
    )
    val shimmer = if (enabled && animeAnimOn()) {
        val inf = rememberInfiniteTransition(label = "btnShimmer")
        val t by inf.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmerT"
        )
        t
    } else 0f

    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .shadow(
                12.dp,
                RoundedCornerShape(16.dp),
                ambientColor = accent.copy(alpha = 0.35f),
                spotColor = accent.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent,
                        accent.copy(alpha = 0.85f),
                        AnimeTokens.neonViolet.copy(alpha = 0.9f)
                    )
                )
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = 0.15f + 0.1f * sin(shimmer * Math.PI * 2).toFloat()
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}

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
        alpha = v
        translationY = (1f - v) * 28f
        scaleX = 0.92f + 0.08f * v
        scaleY = 0.92f + 0.08f * v
    }
}

@Composable
fun AnimeSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = AnimeTokens.neonViolet.copy(alpha = 0.9f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp, top = 4.dp)
    )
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
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && animeAnimOn()) 0.985f else 1f,
        animationSpec = AnimeSnappy,
        label = "animeRowScale"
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) { leading() }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = AnimeTokens.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = AnimeTokens.inkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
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
                    .padding(start = if (leading != null) 56.dp else 14.dp, end = 14.dp)
                    .height(1.dp)
                    .background(AnimeTokens.neonViolet.copy(alpha = 0.22f))
            )
        }
    }
}
