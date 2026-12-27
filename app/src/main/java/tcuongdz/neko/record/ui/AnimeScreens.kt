package tcuongdz.neko.record.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as SystemSettings
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import tcuongdz.neko.record.data.EndDetectMode
import tcuongdz.neko.record.data.RebootMethod
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.data.StreamMode
import tcuongdz.neko.record.service.MonitorBus
import tcuongdz.neko.record.service.MonitorState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Anime theme, page by page. Every tab is laid out like a manga page: a
 * splash panel with focus lines and a sound-effect word, big stage cards
 * instead of chip lists, caption boxes instead of log rows and a game menu
 * grid instead of a settings list.
 */

private val Paper get() = AnimeTokens.neonViolet
private val Ink get() = AnimeTokens.deepVoid
private val PageCut = CutCornerShape(topStart = 0.dp, topEnd = 26.dp, bottomEnd = 0.dp, bottomStart = 26.dp)
private val TileCutA = CutCornerShape(topStart = 18.dp, topEnd = 0.dp, bottomEnd = 18.dp, bottomStart = 0.dp)
private val TileCutB = CutCornerShape(topStart = 0.dp, topEnd = 18.dp, bottomEnd = 0.dp, bottomStart = 18.dp)

@Composable
private fun AnimePage(scrollState: ScrollState, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content
    )
}

/** Sound-effect word: heavy italic with a hard colored shadow, tilted. */
@Composable
private fun AnimeSfx(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    shadow: Color = AnimeTokens.neonPink,
    tilt: Float = -4f
) {
    Box(modifier.graphicsLayer { rotationZ = tilt }) {
        Text(
            text,
            color = shadow,
            fontSize = size,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            maxLines = 2,
            modifier = Modifier.offset(3.dp, 3.dp)
        )
        Text(
            text,
            color = color,
            fontSize = size,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            maxLines = 2
        )
    }
}

private fun DrawScope.focusLines(center: Offset, color: Color, count: Int = 56, inner: Float) {
    val outer = size.maxDimension * 1.2f
    for (i in 0 until count) {
        val jitter = sin(i * 12.9898f) * 0.35f
        val a = (2.0 * PI * (i + jitter) / count).toFloat()
        val half = (0.012f + 0.02f * (0.5f + 0.5f * sin(i * 3.7f)))
        val p = Path().apply {
            moveTo(center.x + cos(a - half) * outer, center.y + sin(a - half) * outer)
            lineTo(center.x + cos(a + half) * outer, center.y + sin(a + half) * outer)
            lineTo(center.x + cos(a) * inner, center.y + sin(a) * inner)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
private fun CaptionBox(text: String, modifier: Modifier = Modifier, tilt: Float = 0f) {
    Text(
        text,
        color = Ink,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .graphicsLayer { rotationZ = tilt }
            .background(Color.White)
            .border(2.dp, Ink)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

// ------------------------------------------------------------------ home

@Composable
internal fun AnimeHomeScreen(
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
    AnimePage(scrollState) {
        AnimeCard(title = "QUYỀN QUAY MÀN HÌNH", rarity = AnimeRarity.R, modifier = Modifier.fillMaxWidth()) {
            CaptureGrantBar(state, settings, onUpdate, onGrantCapture)
        }
        // Splash page.
        Box(
            Modifier
                .fillMaxWidth()
                .height(270.dp)
                .padding(end = 8.dp, bottom = 8.dp)
                .onGloballyPositioned { targets["home.status"] = it.boundsInRoot() }
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(8.dp, 8.dp)
                    .background(AnimeTokens.neonPink, PageCut)
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clip(PageCut)
                    .background(Paper)
                    .drawBehind {
                        focusLines(
                            Offset(size.width / 2f, size.height * 0.46f),
                            Ink.copy(alpha = 0.85f),
                            inner = size.minDimension * 0.34f
                        )
                    }
                    .border(3.dp, Ink, PageCut)
            ) {
                CaptionBox(
                    "TẬP 1 · TRẠNG THÁI",
                    Modifier.align(Alignment.TopStart).padding(10.dp),
                    tilt = -2f
                )
                if (state.currentBitrateKbps > 0) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(66.dp)
                            .background(Ink, androidx.compose.foundation.shape.CircleShape)
                            .border(2.dp, AnimeTokens.neonGold, androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${state.currentBitrateKbps}", color = AnimeTokens.neonGold, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text("kbps", color = AnimeTokens.neonGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .background(Paper.copy(alpha = 0.92f), RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    AnimeSfx(
                        statusText(state.phase).uppercase() + "!",
                        size = 30.sp,
                        shadow = statusColor(state.phase)
                    )
                }
                CaptionBox(
                    state.details.ifBlank {
                        if (state.running) "Đang theo dõi. Bấm DỪNG để kết thúc." else "Sẵn sàng. Bấm START để bắt đầu theo dõi."
                    },
                    Modifier.align(Alignment.BottomStart).padding(10.dp).fillMaxWidth(0.92f),
                    tilt = 0.6f
                )
            }
        }

        AnimePrimaryButton(
            text = if (state.running) "DỪNG LẠI!!" else "START!!",
            onClick = if (state.running) onStop else onStart,
            accent = if (state.running) AnimeTokens.neonGold else AnimeTokens.neonPink,
            modifier = Modifier.fillMaxWidth()
        )

        // Missions: one tile per permission.
        val missions = buildList {
            add(Mission("Hiện trên app khác", permissions.overlay, Icons.Rounded.Layers, onOverlayPermission))
            add(Mission("Bỏ tối ưu pin", permissions.battery, Icons.Rounded.BatteryChargingFull, onBatteryPermission))
            add(Mission("Thông báo", permissions.notifications, Icons.Rounded.Notifications, onNotificationSettings))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(Mission("Truy cập file", permissions.allFilesAccess, Icons.Rounded.Folder) {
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
        Column(Modifier.onGloballyPositioned { targets["home.permissions"] = it.boundsInRoot() }) {
            AnimeSectionLabel("NHIỆM VỤ  ${missions.count { it.done }}/${missions.size}")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                missions.chunked(2).forEachIndexed { row, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEachIndexed { col, m ->
                            MissionTile(
                                m,
                                if ((row + col) % 2 == 0) TileCutA else TileCutB,
                                Modifier.weight(1f).animeEnter(row * 2 + col)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Target.
        Column(
            Modifier.onGloballyPositioned { targets["home.source"] = it.boundsInRoot() },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimeSectionLabel("MỤC TIÊU")
            SpeechBubble("@" + settings.tiktokUser.ifBlank { "???" })
            AnimeCard(title = "CHI TIẾT", rarity = AnimeRarity.R, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            }
        }

        AnimeCard(title = "CẬP NHẬT", rarity = AnimeRarity.SR, modifier = Modifier.fillMaxWidth()) {
            UpdateSectionContent(settings, onUpdate)
        }
    }
}

private class Mission(val label: String, val done: Boolean, val icon: ImageVector, val onClick: () -> Unit)

@Composable
private fun MissionTile(m: Mission, shape: androidx.compose.ui.graphics.Shape, modifier: Modifier) {
    val bg = if (m.done) Paper else AnimeTokens.panel
    val fg = if (m.done) Ink else AnimeTokens.ink
    Box(
        modifier
            .height(112.dp)
            .clip(shape)
            .background(bg)
            .border(2.5.dp, if (m.done) Ink else AnimeTokens.neonGold, shape)
            .then(
                if (!m.done) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = m.onClick
                ) else Modifier
            )
            .padding(12.dp)
    ) {
        Icon(m.icon, null, tint = fg, modifier = Modifier.size(26.dp).align(Alignment.TopStart))
        Text(
            m.label,
            color = fg,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            fontSize = 13.sp,
            maxLines = 2,
            modifier = Modifier.align(Alignment.CenterStart).padding(top = 8.dp)
        )
        if (m.done) {
            Text(
                "CLEAR!",
                color = AnimeTokens.neonPink,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = 16.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer { rotationZ = -10f }
                    .border(2.dp, AnimeTokens.neonPink)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        } else {
            Text(
                "CẤP ▶",
                color = Ink,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(AnimeTokens.neonGold)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun SpeechBubble(text: String) {
    Column(Modifier.fillMaxWidth().padding(end = 6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Paper, RoundedCornerShape(26.dp))
                .border(3.dp, Ink, RoundedCornerShape(26.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text,
                color = Ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                maxLines = 1
            )
        }
        androidx.compose.foundation.Canvas(
            Modifier.padding(start = 42.dp).offset(y = (-3).dp).size(width = 30.dp, height = 20.dp)
        ) {
            val p = Path().apply {
                moveTo(0f, 0f); lineTo(size.width * 0.35f, size.height); lineTo(size.width, 0f)
            }
            drawPath(p, Paper)
            drawLine(Ink, Offset(0f, 0f), Offset(size.width * 0.35f, size.height), 3.dp.toPx())
            drawLine(Ink, Offset(size.width * 0.35f, size.height), Offset(size.width, 0f), 3.dp.toPx())
        }
    }
}

// ----------------------------------------------------------- stage select

@Composable
private fun StageCard(
    index: Int,
    num: String,
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = if (index % 2 == 0) TileCutA else TileCutB
    val bg = if (selected) Paper else AnimeTokens.panel
    val fg = if (selected) Ink else AnimeTokens.ink
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = if (index % 2 == 0) 0.dp else 14.dp, end = if (index % 2 == 0) 14.dp else 0.dp)
            .animeEnter(index)
    ) {
        if (selected) {
            Box(
                Modifier.matchParentSize().offset(6.dp, 6.dp).background(AnimeTokens.neonPink, shape)
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bg)
                .border(if (selected) 3.dp else 1.5.dp, if (selected) Ink else AnimeTokens.inkMuted.copy(alpha = 0.6f), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                num,
                color = if (selected) AnimeTokens.neonPink else AnimeTokens.inkMuted.copy(alpha = 0.5f),
                fontSize = 44.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = fg,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic
                )
                Text(desc, color = fg.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            if (selected) {
                Text(
                    "SELECT!",
                    color = AnimeTokens.neonPink,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -8f }
                        .border(2.dp, AnimeTokens.neonPink)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
internal fun AnimeOutputScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    scrollState: ScrollState
) {
    val targets = LocalTutorialTargets.current
    AnimePage(scrollState) {
        Column(
            Modifier.onGloballyPositioned { targets["output.mode"] = it.boundsInRoot() },
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimeSfx("CHỌN MÀN!", 30.sp, tilt = -2f, color = AnimeTokens.ink, shadow = AnimeTokens.neonPink)
            }
            val modes = listOf(
                Triple(StreamMode.SCREEN_RECORD, "01", "QUAY MÀN HÌNH" to "Lưu thẳng file video trên máy"),
                Triple(StreamMode.CUSTOM_RTMP, "02", "RTMP RIÊNG" to "Đẩy hình tới server của bạn"),
                Triple(StreamMode.YOUTUBE, "03", "YOUTUBE" to "Phát lên kênh Google của bạn")
            )
            modes.forEachIndexed { i, (mode, num, td) ->
                StageCard(i, num, td.first, td.second, settings.streamMode == mode) {
                    onUpdate { it.copy(streamMode = mode) }
                }
            }
        }
        AnimeCard(title = "LƯU TRỮ", rarity = AnimeRarity.R, modifier = Modifier.fillMaxWidth()) {
            SwitchRow(
                "Lưu file MP4 trên máy",
                if (settings.recordingLocationUri.isBlank())
                    "Mặc định: /storage/emulated/0/Movies/NekoRecord"
                else "Lưu vào thư mục đã chọn",
                settings.saveRecording
            ) { v -> onUpdate { it.copy(saveRecording = v) } }
            InfoText("Chất lượng và vị trí lưu video nằm trong tab Cài đặt.")
        }
        if (settings.streamMode == StreamMode.CUSTOM_RTMP) {
            AnimeCard(title = "RTMP", rarity = AnimeRarity.SR, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextFieldRow("RTMP URL", settings.rtmpUrl, { v -> onUpdate { it.copy(rtmpUrl = v) } }, "rtmp://a.rtmp.youtube.com/live2")
                    TextFieldRow("Stream key", settings.rtmpKey, { v -> onUpdate { it.copy(rtmpKey = v) } }, "dán key vào đây", password = true)
                }
            }
        }
        if (settings.streamMode == StreamMode.YOUTUBE) {
            val ok = settings.ytRefreshToken.isNotBlank()
            AnimeCard(title = "YOUTUBE", rarity = if (ok) AnimeRarity.SSR else AnimeRarity.N, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        null,
                        tint = if (ok) StatusLiveColor else AnimeTokens.neonGold
                    )
                    Text(
                        if (ok) "Đã kết nối YouTube" else "Chưa kết nối YouTube. Vào Cài đặt → YouTube.",
                        color = AnimeTokens.ink,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun AnimeEndScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    scrollState: ScrollState
) {
    val targets = LocalTutorialTargets.current
    AnimePage(scrollState) {
        Column(
            Modifier.onGloballyPositioned { targets["end.mode"] = it.boundsInRoot() },
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimeSfx("HẾT LIVE?!", 30.sp, tilt = -2f, color = AnimeTokens.ink, shadow = AnimeTokens.neonPink)
            StageCard(0, "A", "HỎI TIKTOK", "Hỏi server xem live đã tắt chưa", settings.endMode == EndDetectMode.OFFLINE_POLL) {
                onUpdate { it.copy(endMode = EndDetectMode.OFFLINE_POLL) }
            }
            StageCard(1, "B", "ĐỌC MÀN HÌNH", "Nhận chữ báo hết live trên màn hình", settings.endMode == EndDetectMode.SCREEN_TEXT) {
                onUpdate { it.copy(endMode = EndDetectMode.SCREEN_TEXT) }
            }
        }
        AnimeCard(title = "COMBO", rarity = AnimeRarity.R, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberRow("Số lần kiểm tra liên tiếp", settings.endChecks) { v ->
                    onUpdate { it.copy(endChecks = v.coerceIn(1, 50)) }
                }
                if (settings.endMode == EndDetectMode.SCREEN_TEXT) {
                    TextFieldRow(
                        "Chữ báo hết live (mỗi dòng một cụm)",
                        settings.endMarkers,
                        { v -> onUpdate { it.copy(endMarkers = v) } },
                        "live has ended",
                        singleLine = false
                    )
                    NumberRow("Chu kỳ đọc màn hình (giây)", settings.endCheckIntervalSeconds) { v ->
                        onUpdate { it.copy(endCheckIntervalSeconds = v.coerceIn(1, 60)) }
                    }
                    InfoText(
                        "App dùng nhận dạng chữ của Google (ML Kit) trên ảnh màn hình. " +
                            "Nếu máy không cho tạo thêm màn hình ảo, app tự chuyển sang cách hỏi TikTok."
                    )
                }
            }
        }
        AnimeCard(title = "SAU TRẬN", rarity = AnimeRarity.SR, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwitchRow(
                    "Khởi động lại điện thoại",
                    "Restart máy sau khi dừng mọi thứ",
                    settings.rebootAfterEnd
                ) { v -> onUpdate { it.copy(rebootAfterEnd = v) } }
                if (settings.rebootAfterEnd) {
                    ChipRow(
                        options = listOf(
                            RebootMethod.ROOT to "Root",
                            RebootMethod.ADB to "ADB",
                            RebootMethod.DEVICE_OWNER to "Device Owner"
                        ),
                        selected = settings.rebootMethod,
                        onSelect = { m -> onUpdate { it.copy(rebootMethod = m) } }
                    )
                    NumberRow("Chờ trước khi restart (giây)", settings.rebootDelaySeconds) { v ->
                        onUpdate { it.copy(rebootDelaySeconds = v.coerceIn(0, 600)) }
                    }
                    InfoText(
                        "Root: cần su. ADB: ghép đôi Wireless debugging hoặc kết nối ADB trong Nâng cao. " +
                            "Device Owner: cài bằng ADB (xem README)."
                    )
                }
            }
        }
        AnimeCard(title = "ĐIỀU KHIỂN TỪ XA", rarity = AnimeRarity.SR, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteControlContent(settings, onUpdate)
            }
        }
    }
}

// -------------------------------------------------------------------- log

@Composable
internal fun AnimeLogScreen() {
    val state by MonitorBus.state.collectAsStateWithLifecycle()
    val targets = LocalTutorialTargets.current
    val lines = state.log
    LazyColumn(
        Modifier.fillMaxSize().onGloballyPositioned { targets["log"] = it.boundsInRoot() },
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "head") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    AnimeSfx("NHẬT KÝ", 30.sp, tilt = -2f, color = AnimeTokens.ink, shadow = AnimeTokens.neonPink)
                    Text(
                        if (lines.isEmpty()) "Trang giấy còn trắng" else "${lines.size} khung truyện",
                        color = AnimeTokens.inkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (lines.isNotEmpty()) {
                    Text(
                        "XOÁ",
                        color = Ink,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier
                            .background(AnimeTokens.neonGold, slant(0.2f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { MonitorBus.clearLog() }
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }
        if (lines.isEmpty()) {
            item(key = "empty") {
                Box(Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
                    AnimeSfx("SHIIIN…", 44.sp, color = AnimeTokens.ink, shadow = AnimeTokens.neonPink, tilt = -6f)
                }
            }
        }
        itemsIndexed(lines) { i, line ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationZ = if (i % 2 == 0) -0.5f else 0.5f },
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    "#${i + 1}",
                    color = AnimeTokens.neonGold,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .background(Ink)
                        .border(1.5.dp, AnimeTokens.neonGold)
                        .padding(horizontal = 5.dp, vertical = 4.dp)
                )
                Text(
                    line,
                    color = Ink,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .weight(1f)
                        .background(Paper)
                        .border(2.dp, Ink)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

// --------------------------------------------------------------- settings

private class MenuEntry(val id: String, val title: String, val sub: String, val icon: ImageVector)

@Composable
internal fun AnimeSettingsMenu(
    onSectionChange: (String?) -> Unit,
    onStartTutorial: () -> Unit
) {
    val targets = LocalTutorialTargets.current
    val entries = listOf(
        MenuEntry("appearance", "GIAO DIỆN", "Sáng tối, theme", Icons.Rounded.Palette),
        MenuEntry("recording", "QUAY VIDEO", "Chất lượng, nơi lưu", Icons.Rounded.Videocam),
        MenuEntry("streaming", "LIVESTREAM", "Chất lượng phát", Icons.Rounded.Visibility),
        MenuEntry("youtube", "YOUTUBE", "Google, token", Icons.Rounded.PlayArrow),
        MenuEntry("update", "CẬP NHẬT", "Kiểm tra bản mới", Icons.Rounded.Refresh),
        MenuEntry("floating", "BÓNG NỔI", "Bóng trên màn hình", Icons.Rounded.Star),
        MenuEntry("screen", "MÀN HÌNH", "Ảnh che, giảm sáng", Icons.Rounded.Visibility),
        MenuEntry("advanced", "NÂNG CAO", "Kết nối ADB", Icons.Rounded.Settings)
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AnimeSfx("MENU!", 34.sp, tilt = -3f, color = AnimeTokens.ink, shadow = AnimeTokens.neonPink)
        // Tutorial banner.
        Row(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { targets["settings.tutorial"] = it.boundsInRoot() }
                .clip(PageCut)
                .background(AnimeTokens.neonGold)
                .border(3.dp, Ink, PageCut)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onStartTutorial() }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Info, null, tint = Ink, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("HƯỚNG DẪN", color = Ink, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = 18.sp)
                Text("Xem lại cách dùng NekoRecord", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            Modifier.onGloballyPositioned { targets["settings.list"] = it.boundsInRoot() },
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            entries.chunked(2).forEachIndexed { r, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEachIndexed { c, e ->
                        val idx = r * 2 + c
                        MenuTile(idx, e, Modifier.weight(1f)) {
                            onSectionChange(e.id)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun MenuTile(index: Int, e: MenuEntry, modifier: Modifier, onClick: () -> Unit) {
    val light = (index + index / 2) % 2 == 0
    val shape = if (index % 2 == 0) TileCutA else TileCutB
    val bg = if (light) Paper else AnimeTokens.panel
    val fg = if (light) Ink else AnimeTokens.ink
    Box(
        modifier
            .height(116.dp)
            .animeEnter(index)
            .clip(shape)
            .background(bg)
            .border(2.5.dp, if (light) Ink else AnimeTokens.neonPink, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(12.dp)
    ) {
        Text(
            "%02d".format(index + 1),
            color = fg.copy(alpha = 0.55f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.align(Alignment.TopEnd)
        )
        Icon(e.icon, null, tint = if (light) AnimeTokens.neonPink else AnimeTokens.neonGold, modifier = Modifier.size(30.dp).align(Alignment.TopStart))
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(e.title, color = fg, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = 15.sp, maxLines = 1)
            Text(e.sub, color = fg.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}
