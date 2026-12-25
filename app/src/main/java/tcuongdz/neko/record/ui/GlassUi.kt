package tcuongdz.neko.record.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tcuongdz.neko.record.service.Phase

@Composable
fun GlassBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f),
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    )
}

@Composable
fun GlassTopBar(
    title: String,
    phase: Phase,
    scrolled: Boolean,
    showBack: Boolean = false,
    backLabel: String = "Cài đặt",
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (scrolled)
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        else Color.Transparent,
        animationSpec = tween(260),
        label = "glassBarBg"
    )
    val titleAlpha by animateFloatAsState(
        targetValue = if (showBack || scrolled) 1f else 0.92f,
        animationSpec = tween(220),
        label = "glassTitleAlpha"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (showBack && onBack != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onBack)
                ) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(
                        backLabel,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            } else {
                Text(
                    "NekoRecord",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayerAlpha(titleAlpha)
                )
            }
            if (!showBack) {
                GlassStatusPill(phase = phase)
            } else {
                Spacer(Modifier.size(1.dp))
            }
        }
        if (showBack) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayerAlpha(titleAlpha)
            )
        }
    }
}

@Composable
fun GlassBottomBar(
    items: List<Pair<Int, String>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val icons = listOf(
        Icons.Rounded.Home,
        Icons.Rounded.Videocam,
        Icons.Rounded.StopCircle,
        Icons.Rounded.Article,
        Icons.Rounded.Settings
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, (_, label) ->
                val on = index == selected
                val tint by animateColorAsState(
                    targetValue = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "glassTabTint$index"
                )
                val scale by animateFloatAsState(
                    targetValue = if (on) 1.08f else 1f,
                    animationSpec = tween(220),
                    label = "glassTabScale$index"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onSelect(index) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        icons.getOrElse(index) { Icons.Rounded.Settings },
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayerScale(scale)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        color = tint,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassStatusPill(phase: Phase) {
    Text(
        text = when (phase) {
            Phase.LIVE -> "Đang live"
            Phase.IDLE -> "Chưa chạy"
            else -> "Đang xử lý"
        },
        color = MaterialTheme.colorScheme.primary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    )
}

private fun Modifier.graphicsLayerAlpha(alpha: Float): Modifier =
    this.then(Modifier.graphicsLayer { this.alpha = alpha })

private fun Modifier.graphicsLayerScale(scale: Float): Modifier =
    this.then(Modifier.graphicsLayer { scaleX = scale; scaleY = scale })
