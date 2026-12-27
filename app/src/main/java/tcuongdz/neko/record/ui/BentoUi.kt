package tcuongdz.neko.record.ui

import android.os.Build
import android.content.Intent
import android.net.Uri
import android.provider.Settings as SystemSettings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.service.MonitorState

/*
 * Bento theme: a warm paper page with soft color tiles. No glass, no ink
 * outlines. Content sits in rounded tiles of different sizes (a bento box),
 * every row has a pastel icon chip, the tab bar is a row of pills on top
 * where the current pill grows to show its name.
 */

object BentoTokens {
    val tile = 28.dp
    private val pastel = listOf(
        Color(0xFFCDEFDD), // mint
        Color(0xFFFFD9C7), // peach
        Color(0xFFDDD5FF), // lilac
        Color(0xFFCFE6FF), // sky
        Color(0xFFFFEFB5)  // butter
    )
    private val deep = listOf(
        Color(0xFF1B7A4E),
        Color(0xFFB04A1E),
        Color(0xFF5B46C9),
        Color(0xFF1F63B5),
        Color(0xFF8A6A00)
    )

    @Composable
    fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

    /** Background of a pastel chip. */
    @Composable
    fun toneBg(i: Int): Color {
        val k = ((i % 5) + 5) % 5
        return if (isDark()) deep[k].copy(alpha = 0.30f) else pastel[k]
    }

    /** Icon / text color on a pastel chip. */
    @Composable
    fun toneFg(i: Int): Color {
        val k = ((i % 5) + 5) % 5
        return if (isDark()) pastel[k] else deep[k]
    }

    fun indexOf(text: String): Int = (text.hashCode() and 0x7fffffff) % 5
}

@Composable
fun BentoBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
}

/** Page title with the current tab name, status chip and the pill tabs under it. */
@Composable
fun BentoTopBar(
    title: String,
    tab: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "NEKORECORD",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    title,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) trailing()
        }
        BentoTabs(tab, onSelect)
    }
}

@Composable
private fun BentoTabs(selected: Int, onSelect: (Int) -> Unit) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(track)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NekoNavIcons.forEachIndexed { i, icon ->
            val sel = i == selected
            val w by animateFloatAsState(
                targetValue = if (sel) 2.6f else 1f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
                label = "bentoTab$i"
            )
            val bg by animateColorAsState(
                if (sel) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                label = "bentoTabBg$i"
            )
            val fg = if (sel) MaterialTheme.colorScheme.background
            else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                Modifier
                    .weight(w)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(i) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, NekoNavLabels[i], tint = fg, modifier = Modifier.size(22.dp))
                if (sel) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        NekoNavLabels[i],
                        color = fg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/** A tile: rounded plate with an optional title chip. */
@Composable
fun BentoTile(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(BentoTokens.tile)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (title != null) {
            val tone = BentoTokens.indexOf(title)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(12.dp)
                        .background(BentoTokens.toneFg(tone), RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (subtitle != null) {
                Text(
                    subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        content()
    }
}

@Composable
fun BentoRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, spring(0.6f, 500f), label = "bentoRow")
    val tone = BentoTokens.indexOf(title)
    Row(
        modifier
            .fillMaxWidth()
            .scale(s)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(BentoTokens.toneBg(tone), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconTint ?: BentoTokens.toneFg(tone), modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

/** Chunky switch: the thumb carries a check when on. */
@Composable
fun BentoSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(
        if (checked) 1f else 0f,
        spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "bentoSwitch"
    )
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.surfaceContainerHighest
    val track by animateColorAsState(if (checked) on else off, label = "bentoSwitchTrack")
    Box(
        modifier
            .size(width = 56.dp, height = 32.dp)
            .background(track, CircleShape)
            .padding(4.dp)
    ) {
        Box(
            Modifier
                .padding(start = (24f * p).dp)
                .size(24.dp)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) Icon(Icons.Rounded.Check, null, tint = on, modifier = Modifier.size(15.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> BentoChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val sel = value == selected
            val bg by animateColorAsState(
                if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
                label = "bentoChip"
            )
            Text(
                label,
                color = if (sel) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(value) }
                    .padding(horizontal = 16.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
fun BentoStatusChip(text: String, dot: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(9.dp).background(dot, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

/** Pill button. Filled uses the accent, the other one is a quiet outline. */
@Composable
fun BentoButtonBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, spring(0.55f, 500f), label = "bentoBtn")
    val primary = MaterialTheme.colorScheme.primary
    val fg = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .scale(s)
            .clip(RoundedCornerShape(24.dp))
            .background(if (filled) primary else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .height(48.dp)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides (if (enabled) fg else fg.copy(alpha = 0.4f)),
            androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        ) { content() }
    }
}

// ------------------------------------------------------------------ home

private class BMission(val label: String, val done: Boolean, val icon: ImageVector, val onClick: () -> Unit)

@Composable
internal fun BentoHomeScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    state: MonitorState,
    permissions: Permissions,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onOverlayPermission: () -> Unit,
    onBatteryPermission: () -> Unit,
    onNotificationSettings: () -> Unit,
    scrollState: ScrollState,
    onGrantCapture: () -> Unit = {}
) {
    val targets = LocalTutorialTargets.current
    val context = LocalContext.current
    val dark = BentoTokens.isDark()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BentoTile(title = "Quyền quay màn hình", modifier = Modifier.fillMaxWidth()) {
            CaptureGrantBar(state, settings, onUpdate, onGrantCapture)
        }
        // Row 1: big status tile + two small stat tiles.
        Row(
            Modifier.fillMaxWidth().height(206.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val hero = BentoTokens.toneBg(if (state.running) 0 else 4)
            val heroFg = BentoTokens.toneFg(if (state.running) 0 else 4)
            Column(
                Modifier
                    .weight(1.45f)
                    .fillMaxSize()
                    .onGloballyPositioned { targets["home.status"] = it.boundsInRoot() }
                    .clip(RoundedCornerShape(BentoTokens.tile))
                    .background(hero)
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("TRẠNG THÁI", fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold, color = heroFg)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        statusText(state.phase),
                        fontSize = 28.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (dark) Color.White else Color(0xFF1B1B1F),
                        maxLines = 2
                    )
                    if (state.details.isNotBlank()) {
                        Text(
                            state.details,
                            fontSize = 12.sp,
                            color = heroFg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (state.running) "Đang theo dõi" else "Sẵn sàng",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = heroFg,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .size(60.dp)
                            .background(if (dark) Color.White else Color(0xFF1B1B1F), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = if (state.running) onStop else onStart
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (state.running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            if (state.running) "Dừng" else "Bắt đầu",
                            tint = if (dark) Color(0xFF1B1B1F) else Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StatTile(
                    "Bitrate",
                    if (state.currentBitrateKbps > 0) "${state.currentBitrateKbps}" else "—",
                    "kbps",
                    BentoTokens.toneBg(3),
                    BentoTokens.toneFg(3),
                    Modifier.weight(1f)
                )
                StatTile(
                    "Chu kỳ",
                    "${settings.pollSeconds}",
                    "giây",
                    BentoTokens.toneBg(2),
                    BentoTokens.toneFg(2),
                    Modifier.weight(1f)
                )
            }
        }

        // Permissions as colored tiles.
        val missions = buildList {
            add(BMission("Hiện trên app khác", permissions.overlay, Icons.Rounded.Layers, onOverlayPermission))
            add(BMission("Bỏ tối ưu pin", permissions.battery, Icons.Rounded.BatteryChargingFull, onBatteryPermission))
            add(BMission("Thông báo", permissions.notifications, Icons.Rounded.Notifications, onNotificationSettings))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(BMission("Truy cập file", permissions.allFilesAccess, Icons.Rounded.Folder) {
                    runCatching {
                        context.startActivity(
                            Intent(SystemSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    }.onFailure {
                        runCatching {
                            context.startActivity(Intent(SystemSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                        }
                    }
                })
            }
        }
        Column(
            Modifier.onGloballyPositioned { targets["home.permissions"] = it.boundsInRoot() },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Quyền cần thiết", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                Text("${missions.count { it.done }}/${missions.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            missions.chunked(2).forEachIndexed { r, pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEachIndexed { c, m ->
                        PermTile(m, r * 2 + c, Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        BentoTile(
            title = "Nguồn",
            subtitle = "Tài khoản TikTok cần theo dõi.",
            modifier = Modifier.onGloballyPositioned { targets["home.source"] = it.boundsInRoot() }
        ) {
            TextFieldRow(
                "Tài khoản TikTok",
                settings.tiktokUser,
                { v -> onUpdate { it.copy(tiktokUser = v.trim().removePrefix("@")) } },
                "ví dụ: tiktok hoặc @tiktok"
            )
            NumberRow("Chu kỳ kiểm tra (giây)", settings.pollSeconds) { v ->
                onUpdate { it.copy(pollSeconds = v.coerceIn(5, 3600)) }
            }
            SwitchRow(
                "Mở bằng app TikTok",
                "Tắt: mở bằng trình duyệt",
                settings.openInTikTokApp
            ) { v -> onUpdate { it.copy(openInTikTokApp = v) } }
        }
        BentoTile(title = "Cập nhật ứng dụng") {
            UpdateSectionContent(settings, onUpdate)
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    unit: String,
    bg: Color,
    fg: Color,
    modifier: Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BentoTokens.tile))
            .background(bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label.uppercase(), fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, color = fg)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Text(unit, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = fg, modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

@Composable
private fun PermTile(m: BMission, index: Int, modifier: Modifier) {
    val bg = BentoTokens.toneBg(index)
    val fg = BentoTokens.toneFg(index)
    Column(
        modifier
            .height(112.dp)
            .clip(RoundedCornerShape(BentoTokens.tile))
            .background(if (m.done) MaterialTheme.colorScheme.surface else bg)
            .border(
                1.dp,
                if (m.done) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f) else Color.Transparent,
                RoundedCornerShape(BentoTokens.tile)
            )
            .then(if (!m.done) Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = m.onClick
            ) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).background(if (m.done) bg else Color.White.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(m.icon, null, tint = fg, modifier = Modifier.size(19.dp)) }
            Spacer(Modifier.weight(1f))
            if (m.done) {
                Icon(Icons.Rounded.Check, "Đã cấp", tint = StatusLiveColor, modifier = Modifier.size(22.dp))
            } else {
                Icon(Icons.Rounded.ArrowOutward, "Cấp", tint = fg, modifier = Modifier.size(22.dp))
            }
        }
        Column {
            Text(m.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
            Text(
                if (m.done) "Đã cấp" else "Bấm để cấp",
                fontSize = 12.sp,
                color = if (m.done) MaterialTheme.colorScheme.onSurfaceVariant else fg
            )
        }
    }
}

// -------------------------------------------------------- settings menu

private class BEntry(val id: String, val title: String, val sub: String, val icon: ImageVector)

@Composable
internal fun BentoSettingsMenu(onSectionChange: (String?) -> Unit, onStartTutorial: () -> Unit) {
    val targets = LocalTutorialTargets.current
    val entries = listOf(
        BEntry("appearance", "Giao diện", "Sáng tối, theme", Icons.Rounded.Palette),
        BEntry("recording", "Quay video", "Chất lượng, nơi lưu", Icons.Rounded.Videocam),
        BEntry("streaming", "Livestream", "Chất lượng phát", Icons.Rounded.Visibility),
        BEntry("youtube", "YouTube", "Google, token", Icons.Rounded.PlayArrow),
        BEntry("update", "Cập nhật", "Kiểm tra bản mới", Icons.Rounded.Refresh),
        BEntry("floating", "Bóng nổi", "Bóng trên màn hình", Icons.Rounded.Star),
        BEntry("screen", "Màn hình", "Ảnh che, giảm sáng", Icons.Rounded.Visibility),
        BEntry("advanced", "Nâng cao", "Kết nối ADB", Icons.Rounded.Settings)
    )
    val ink = MaterialTheme.colorScheme.onBackground
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { targets["settings.tutorial"] = it.boundsInRoot() }
                .clip(RoundedCornerShape(BentoTokens.tile))
                .background(ink)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onStartTutorial() }
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Hướng dẫn sử dụng", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.background)
                Text("Xem lại cách dùng NekoRecord", fontSize = 13.sp, color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
            }
            Icon(Icons.Rounded.ArrowOutward, null, tint = MaterialTheme.colorScheme.background)
        }
        // Two columns of different heights: a bento wall.
        Row(
            Modifier.fillMaxWidth().onGloballyPositioned { targets["settings.list"] = it.boundsInRoot() },
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            listOf(0, 1).forEach { col ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    entries.filterIndexed { i, _ -> i % 2 == col }.forEachIndexed { k, e ->
                        val idx = entries.indexOf(e)
                        val tall = (k + col) % 2 == 0
                        BentoMenuTile(e, idx, if (tall) 150.dp else 112.dp) { onSectionChange(e.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoMenuTile(e: BEntry, idx: Int, height: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, spring(0.6f, 500f), label = "bentoMenu")
    Column(
        Modifier
            .fillMaxWidth()
            .height(height)
            .scale(s)
            .clip(RoundedCornerShape(BentoTokens.tile))
            .background(BentoTokens.toneBg(idx))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).background(Color.White.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(e.icon, null, tint = BentoTokens.toneFg(idx), modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.ArrowOutward, null, tint = BentoTokens.toneFg(idx), modifier = Modifier.size(20.dp))
        }
        Column {
            Text(e.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
            Text(e.sub, fontSize = 12.sp, color = BentoTokens.toneFg(idx), maxLines = 1)
        }
    }
}
