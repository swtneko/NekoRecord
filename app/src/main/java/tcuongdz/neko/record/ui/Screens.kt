package tcuongdz.neko.record.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings as SystemSettings
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest
import rikka.shizuku.Shizuku
import tcuongdz.neko.record.data.AudioSource
import tcuongdz.neko.record.data.EndDetectMode
import tcuongdz.neko.record.data.Orientation
import tcuongdz.neko.record.data.RebootMethod
import tcuongdz.neko.record.data.QualitySettings
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.data.StreamMode
import tcuongdz.neko.record.service.MonitorBus
import tcuongdz.neko.record.service.Phase
import tcuongdz.neko.record.update.AppUpdater
import tcuongdz.neko.record.update.UpdateInfo
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NekoRecordApp(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSignInYouTube: () -> Unit,
    onPickClientSecret: () -> Unit,
    onPickRecordingLocation: () -> Unit,
    onOverlayPermission: () -> Unit,
    onBatteryPermission: () -> Unit,
    onShizukuPermission: () -> Unit,
    onGrantCapture: () -> Unit,
    onTestCapture: () -> Unit,
    onNotificationSettings: () -> Unit
) {
    val state by MonitorBus.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissions = remember(resumeTick) { readPermissions(context) }

    val navItems = listOf(
        Triple(0, Icons.Filled.Visibility, "Theo dõi"),
        Triple(1, Icons.Filled.Videocam, "Phát"),
        Triple(2, Icons.Filled.Stop, "Kết thúc"),
        Triple(3, Icons.Filled.List, "Log"),
        Triple(4, Icons.Filled.Settings, "Cài đặt")
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("NekoRecord") },
                actions = {
                    Text(
                        text = statusText(state.phase),
                        color = statusColor(state.phase),
                        modifier = Modifier.padding(end = 16.dp),
                        fontSize = 13.sp
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar {
                navItems.forEach { (index, icon, label) ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            when (tab) {
                0 -> MonitorTab(settings, onUpdate, onStart, onStop, permissions,
                    onOverlayPermission, onBatteryPermission, onShizukuPermission, onGrantCapture,
                    onTestCapture, onNotificationSettings)
                1 -> OutputTab(settings, onUpdate)
                2 -> EndTab(settings, onUpdate)
                3 -> LogTab()
                else -> SettingsTab(settings, onUpdate, onSignInYouTube, onPickClientSecret, onPickRecordingLocation)
            }
        }
    }
}

private data class Permissions(
    val overlay: Boolean,
    val battery: Boolean,
    val notifications: Boolean,
    val shizuku: Boolean,
    val captureReady: Boolean,
    val allFilesAccess: Boolean
)

private fun readPermissions(context: Context): Permissions {
    val overlay = SystemSettings.canDrawOverlays(context)
    val pm = context.getSystemService(PowerManager::class.java)
    val battery = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true
    val shizukuGranted = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)
    val allFilesAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else true
    return Permissions(
        overlay = overlay,
        battery = battery,
        notifications = notifications,
        shizuku = shizukuGranted,
        captureReady = MonitorBus.state.value.hasProjection,
        allFilesAccess = allFilesAccess
    )
}

private fun statusText(phase: Phase): String = when (phase) {
    Phase.IDLE -> "Chưa chạy"
    Phase.WAITING -> "Đang chờ"
    Phase.OPENING -> "Đang mở"
    Phase.LIVE -> "Đang live"
    Phase.ENDING -> "Đang dừng"
    Phase.REBOOT -> "Đang restart"
}

@Composable
private fun statusColor(phase: Phase): Color = when (phase) {
    Phase.LIVE -> Color(0xFF4CDE7A)
    Phase.REBOOT, Phase.ENDING -> Color(0xFFFFB300)
    Phase.OPENING -> Color(0xFF64B5F6)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

// ---------------------------------------------------------------- tab: run

@Composable
private fun MonitorTab(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    permissions: Permissions,
    onOverlayPermission: () -> Unit,
    onBatteryPermission: () -> Unit,
    onShizukuPermission: () -> Unit,
    onGrantCapture: () -> Unit,
    onTestCapture: () -> Unit,
    onNotificationSettings: () -> Unit
) {
    val state by MonitorBus.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = MaterialTheme.shapes.large
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(statusText(state.phase), style = MaterialTheme.typography.titleMedium)
                Text(state.details, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.currentBitrateKbps > 0) {
                    Text("Bitrate thật: ${state.currentBitrateKbps} kbps", fontSize = 12.sp)
                }
            }
        }

        if (state.running) {
            Button(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text("Dừng") }
        } else {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Bắt đầu theo dõi") }
        }

        UpdateCard(settings, onUpdate)

        Spacer(Modifier.height(4.dp))

        Text("Quyền cần thiết", style = MaterialTheme.typography.titleSmall)
        if (!permissions.overlay) {
            OutlinedButton(onClick = onOverlayPermission, modifier = Modifier.fillMaxWidth()) {
                Text("Cấp 'Hiển thị trên ứng dụng khác'")
            }
        }
        if (!permissions.battery) {
            OutlinedButton(onClick = onBatteryPermission, modifier = Modifier.fillMaxWidth()) {
                Text("Bỏ tối ưu pin")
            }
        }
        if (!permissions.notifications) {
            OutlinedButton(onClick = onNotificationSettings, modifier = Modifier.fillMaxWidth()) {
                Text("Bật thông báo cho NekoRecord")
            }
        }
        if (!permissions.shizuku) {
            OutlinedButton(onClick = onShizukuPermission, modifier = Modifier.fillMaxWidth()) {
                Text("Cấp quyền Shizuku (để restart máy)")
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !permissions.allFilesAccess) {
            val context = LocalContext.current
            OutlinedButton(
                onClick = {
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
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cấp quyền truy cập tất cả file (lưu video thẳng vào Movies)") }
            Text(
                "Bật 'Cho phép quản lý tất cả file' cho NekoRecord, rồi quay lại app.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            "Android bắt buộc cấp lại quyền quay màn hình sau mỗi lần mở app hoặc khởi động lại máy.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(8.dp))

        Text("Nguồn", style = MaterialTheme.typography.titleSmall)
        TextFieldRow("Tài khoản TikTok", settings.tiktokUser, { v ->
            onUpdate { it.copy(tiktokUser = v.trim().removePrefix("@")) }
        }, "ví dụ: tiktok hoặc @tiktok")
        NumberRow("Chu kỳ kiểm tra (giây)", settings.pollSeconds) { v ->
            onUpdate { it.copy(pollSeconds = v.coerceIn(5, 3600)) }
        }
        SwitchRow("Mở bằng app TikTok", "Tắt: mở bằng trình duyệt", settings.openInTikTokApp) { v ->
            onUpdate { it.copy(openInTikTokApp = v) }
        }
    }
}

@Composable
private fun UpdateCard(settings: Settings, onUpdate: ((Settings) -> Settings) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val current = "Phiên bản: ${AppUpdater.currentVersionName()}"
    var status by remember { mutableStateOf("Đang kiểm tra bản mới…") }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var apkFile by remember { mutableStateOf<java.io.File?>(null) }
    var busy by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

    val intervalDays = settings.updateCheckIntervalDays.coerceIn(3, 21)
    val lastCheck = settings.lastUpdateCheckMillis

    // Kiem tra xem da tai APK ma chua cai chua, va tu dong kiem tra ban moi khi den han.
    LaunchedEffect(Unit) {
        // Nap file da tai (neu co) de khong phai tai lai.
        val downloaded = AppUpdater.downloadedUpdate(context)
        if (downloaded != null) {
            update = downloaded.info
            apkFile = downloaded.file
            status = "Đã tải xong bản ${downloaded.info.versionName}. Bấm Cài đặt."
        }
        val due = System.currentTimeMillis() - lastCheck >= intervalDays * 24L * 60 * 60 * 1000
        if (!due && downloaded == null) {
            status = "Đã kiểm tra gần đây. ${current}"
            checked = true
            return@LaunchedEffect
        }
        if (!due) {
            checked = true
            return@LaunchedEffect
        }
        // Kiem tra ban moi tren GitHub.
        busy = true
        status = "Đang kiểm tra bản mới…"
        AppUpdater.check()
            .onSuccess { found ->
                onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                if (found == null) {
                    // Da moi nhat: don dep file cu neu con.
                    if (downloaded != null) AppUpdater.clearDownloaded(context)
                    update = null
                    apkFile = null
                    status = "Bạn đang dùng bản mới nhất"
                } else {
                    update = found
                    val d = AppUpdater.downloadedUpdate(context)
                    if (d != null && d.info.versionCode == found.versionCode) {
                        apkFile = d.file
                        status = "Đã tải xong bản ${found.versionName}. Bấm Cài đặt."
                    } else {
                        // File tai ve khong khop ban moi: xoa de tai lai cho dung.
                        if (d != null) AppUpdater.clearDownloaded(context)
                        apkFile = null
                        status = "Có bản mới ${found.versionName}"
                    }
                }
                checked = true
            }
            .onFailure { e ->
                onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                status = if (downloaded != null)
                    "Đã tải xong bản ${downloaded.info.versionName}. Bấm Cài đặt."
                else "Không kiểm tra được: ${e.message}"
                checked = true
            }
        busy = false
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cập nhật ứng dụng", style = MaterialTheme.typography.titleSmall)
            Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (busy && apkFile == null && update != null) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text("${(progress * 100).toInt()}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            val info = update
            if (info == null) {
                OutlinedButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        status = "Đang kiểm tra bản mới…"
                        scope.launch {
                            AppUpdater.check()
                                .onSuccess { found ->
                                    onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                                    if (found == null) {
                                        AppUpdater.clearDownloaded(context)
                                        update = null
                                        apkFile = null
                                        status = "Bạn đang dùng bản mới nhất"
                                    } else {
                                        update = found
                                        val d = AppUpdater.downloadedUpdate(context)
                                        if (d != null && d.info.versionCode == found.versionCode) {
                                            apkFile = d.file
                                            status = "Đã tải xong bản ${found.versionName}. Bấm Cài đặt."
                                        } else {
                                            if (d != null) AppUpdater.clearDownloaded(context)
                                            apkFile = null
                                            status = "Có bản mới ${found.versionName}"
                                        }
                                    }
                                }
                                .onFailure { e ->
                                    onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                                    status = "Không kiểm tra được: ${e.message}"
                                }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Đang kiểm tra…" else "Kiểm tra lại") }
            } else if (apkFile == null) Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        progress = 0f
                        status = "Đang tải bản ${info.versionName}…"
                        scope.launch {
                            AppUpdater.download(context, info) { p ->
                                scope.launch { progress = p }
                            }
                                .onSuccess { file ->
                                    apkFile = file
                                    status = "Đã tải xong bản ${info.versionName}. Bấm Cài đặt."
                                }
                                .onFailure { status = "Tải lỗi: ${it.message}" }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Đang tải…" else "Tải bản ${info.versionName}") }
            else {
                    Button(
                        onClick = {
                            val file = apkFile
                            if (file == null) {
                                status = current
                            } else if (!AppUpdater.canInstall(context)) {
                                status = "Bật 'Cài đặt ứng dụng không rõ nguồn gốc' cho NekoRecord, rồi bấm Cài đặt lại"
                                AppUpdater.openInstallPermission(context)
                            } else {
                                runCatching { AppUpdater.install(context, file) }
                                    .onFailure { status = "Không mở được bộ cài: ${it.message}" }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cài đặt bản ${info.versionName}") }
                    OutlinedButton(
                        onClick = {
                            AppUpdater.clearDownloaded(context)
                            update = null
                            apkFile = null
                            status = current
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Để sau") }
            }
        }
    }
}

// ------------------------------------------------------------- tab: output

@Composable
private fun OutputTab(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Cách phát", style = MaterialTheme.typography.titleSmall)
        ChipRow(
            options = listOf(
                StreamMode.SCREEN_RECORD to "Quay màn hình",
                StreamMode.CUSTOM_RTMP to "RTMP riêng",
                StreamMode.YOUTUBE to "YouTube"
            ),
            selected = settings.streamMode,
            onSelect = { mode -> onUpdate { it.copy(streamMode = mode) } }
        )

        SwitchRow("Lưu file MP4 trên máy", if (settings.recordingLocationUri.isBlank())
            "Mặc định: /storage/emulated/0/Movies/NekoRecord" else "Lưu vào thư mục đã chọn", settings.saveRecording) { v ->
            onUpdate { it.copy(saveRecording = v) }
        }

        Text("Chất lượng và vị trí lưu video nằm trong tab Cài đặt.", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (settings.streamMode == StreamMode.CUSTOM_RTMP) {
            Text("RTMP", style = MaterialTheme.typography.titleSmall)
            TextFieldRow("RTMP URL", settings.rtmpUrl, { v -> onUpdate { it.copy(rtmpUrl = v) } },
                "rtmp://a.rtmp.youtube.com/live2")
            TextFieldRow("Stream key", settings.rtmpKey, { v -> onUpdate { it.copy(rtmpKey = v) } },
                "dán key vào đây", password = true)
        }

        if (settings.streamMode == StreamMode.YOUTUBE) {
            Text("YouTube", style = MaterialTheme.typography.titleSmall)
            Text("Kết nối Google và nội dung buổi live nằm trong tab Cài đặt.", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EndTab(settings: Settings, onUpdate: ((Settings) -> Settings) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Cách biết live đã hết", style = MaterialTheme.typography.titleSmall)
        ChipRow(
            options = listOf(
                EndDetectMode.OFFLINE_POLL to "Hỏi TikTok",
                EndDetectMode.SCREEN_TEXT to "Đọc chữ trên màn hình"
            ),
            selected = settings.endMode,
            onSelect = { mode -> onUpdate { it.copy(endMode = mode) } }
        )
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
                onUpdate { it.copy(endCheckIntervalSeconds = v.coerceIn(2, 60)) }
            }
            Text(
                "App dùng nhận dạng chữ của Google (ML Kit) trên ảnh màn hình. " +
                    "Nếu máy không cho tạo thêm màn hình ảo, app tự chuyển sang cách hỏi TikTok.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))
        Text("Sau khi live kết thúc", style = MaterialTheme.typography.titleSmall)
        SwitchRow("Khởi động lại điện thoại", "Restart máy sau khi dừng mọi thứ", settings.rebootAfterEnd) { v ->
            onUpdate { it.copy(rebootAfterEnd = v) }
        }
        if (settings.rebootAfterEnd) {
            ChipRow(
                options = listOf(
                    RebootMethod.ROOT to "Root",
                    RebootMethod.SHIZUKU to "Shizuku",
                    RebootMethod.DEVICE_OWNER to "Device Owner"
                ),
                selected = settings.rebootMethod,
                onSelect = { m -> onUpdate { it.copy(rebootMethod = m) } }
            )
            NumberRow("Chờ trước khi restart (giây)", settings.rebootDelaySeconds) { v ->
                onUpdate { it.copy(rebootDelaySeconds = v.coerceIn(0, 600)) }
            }
            Text(
                "Root: cần su. Shizuku: mở Shizuku và cấp quyền cho app. " +
                    "Device Owner: cài bằng ADB (xem README).",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------- tab: log

@Composable
private fun LogTab() {
    val state by MonitorBus.state.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Log", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { MonitorBus.clearLog() }) { Text("Xoá") }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(8.dp)
        ) {
            items(state.log) { line ->
                Text(
                    text = line,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ------------------------------------------------------------- small parts

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun TextFieldRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String? = null,
    password: Boolean = false,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { placeholder?.let { Text(it, fontSize = 12.sp) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 4,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun NumberRow(label: String, value: Int, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    // Keep the latest value/onChange so the dispose handler below never uses
    // stale values captured when this effect was first created.
    val latestValue by androidx.compose.runtime.rememberUpdatedState(value)
    val latestOnChange by androidx.compose.runtime.rememberUpdatedState(onChange)
    LaunchedEffect(value) {
        if (!focused) text = value.toString()
    }
    // Save the typed value even if the field is still focused when the user
    // leaves the screen or closes the app (blur may never fire in that case).
    DisposableEffect(Unit) {
        onDispose {
            val fixed = text.toIntOrNull() ?: latestValue
            if (fixed != latestValue) latestOnChange(fixed)
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            // Keep the text free while typing. The value is normalised only when
            // the field loses focus, so editing a number does not jump to min/max.
            text = raw.filter { it.isDigit() }
            // Persist valid values as they are typed so a tab switch or app
            // kill does not lose the edit. Normalisation still happens on blur.
            val parsed = text.toIntOrNull()
            if (parsed != null && parsed != latestValue) latestOnChange(parsed)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                focused = state.isFocused
                if (!state.isFocused) {
                    val fixed = text.toIntOrNull() ?: value
                    text = fixed.toString()
                    onChange(fixed)
                }
            }
    )
}

@Composable
private fun SwitchRow(label: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, fontSize = 14.sp)
            Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> ChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    labelOf: (Pair<T, String>) -> String = { it.second },
    valueOf: (Pair<T, String>) -> T = { it.first }
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val optionValue = valueOf(option)
            FilterChip(
                selected = optionValue == selected,
                onClick = { onSelect(optionValue) },
                label = { Text(labelOf(option), fontSize = 12.sp) }
            )
        }
    }
}

// ------------------------------------------------------------- tab: settings

@Composable
private fun SettingsTab(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onSignInYouTube: () -> Unit,
    onPickClientSecret: () -> Unit,
    onPickRecordingLocation: () -> Unit
) {
    var showTutorial by remember { mutableStateOf(false) }
    var section by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = section != null) { section = null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (section == null) {
            Text("Cài đặt", style = MaterialTheme.typography.titleLarge)

            OutlinedButton(onClick = { showTutorial = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Hướng dẫn sử dụng (Tutorial)")
            }

            SettingsEntry("Chức năng quay video", "Chất lượng quay, vị trí lưu video") {
                section = "recording"
            }
            SettingsEntry("Cài đặt livestream", "Chất lượng livestream") {
                section = "streaming"
            }
            SettingsEntry("YouTube (nâng cao)", "Kết nối Google, tiêu đề, privacy...") {
                section = "youtube"
            }
            SettingsEntry("Cập nhật ứng dụng", "Tự kiểm tra bản mới") {
                section = "update"
            }
            SettingsEntry("Bóng nổi", "Nút nhỏ trên màn hình") {
                section = "floating"
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = { section = null }) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Quay lại")
                }
                Text(
                    when (section) {
                        "recording" -> "Chức năng quay video"
                        "streaming" -> "Cài đặt livestream"
                        "youtube" -> "YouTube (nâng cao)"
                        "update" -> "Cập nhật ứng dụng"
                        "floating" -> "Bóng nổi"
                        else -> "Cài đặt"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            }

            when (section) {
                "recording" -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Chất lượng quay video (lưu máy)", style = MaterialTheme.typography.titleSmall)
                            QualitySettingsEditor(
                                quality = settings.recordQuality,
                                onChange = { q -> onUpdate { it.copy(recordQuality = q) } },
                                showKeyframe = false,
                                showAdaptive = false
                            )
                            Text("Vị trí lưu video", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (settings.recordingLocationUri.isBlank()) "Mặc định: /storage/emulated/0/Movies/NekoRecord"
                                else settings.recordingLocationUri,
                                fontSize = 12.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onPickRecordingLocation, modifier = Modifier.weight(1f)) {
                                    Text("Chọn thư mục")
                                }
                                if (settings.recordingLocationUri.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onUpdate { it.copy(recordingLocationUri = "") } },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Dùng mặc định") }
                                }
                            }
                        }
                    }
                }
                "streaming" -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Cài đặt livestream", style = MaterialTheme.typography.titleSmall)
                            QualitySettingsEditor(
                                quality = settings.streamQuality,
                                onChange = { q -> onUpdate { it.copy(streamQuality = q) } },
                                showKeyframe = true,
                                showAdaptive = true
                            )
                        }
                    }
                }
                "youtube" -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("YouTube (nâng cao)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Tạo OAuth Client loại Android trong Google Cloud Console, bật YouTube Data API v3, " +
                                    "bật Custom URI scheme trong Advanced settings, tải file JSON rồi chọn file đó ở đây.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onPickClientSecret, modifier = Modifier.fillMaxWidth()) {
                                Text("Chọn file client JSON")
                            }
                            Text(
                                if (settings.ytClientId.isBlank()) "Chưa có Client ID"
                                else "Đã có Client ID: ${settings.ytClientId.take(24)}…",
                                fontSize = 12.sp,
                                color = if (settings.ytClientId.isBlank()) Color(0xFFFFB300) else Color(0xFF4CDE7A)
                            )
                            TextFieldRow("Client ID", settings.ytClientId, { v -> onUpdate { it.copy(ytClientId = v.trim()) } })
                            TextFieldRow("Client Secret", settings.ytClientSecret, { v ->
                                onUpdate { it.copy(ytClientSecret = v.trim()) }
                            }, password = true)
                            Button(onClick = onSignInYouTube, modifier = Modifier.fillMaxWidth()) {
                                Text(if (settings.ytRefreshToken.isBlank()) "Kết nối Google" else "Kết nối lại Google")
                            }
                            Text(
                                if (settings.ytRefreshToken.isBlank()) "Chưa kết nối" else "Đã kết nối",
                                fontSize = 12.sp,
                                color = if (settings.ytRefreshToken.isBlank()) Color(0xFFFFB300) else Color(0xFF4CDE7A)
                            )
                            TextFieldRow("Tiêu đề", settings.ytTitle, { v -> onUpdate { it.copy(ytTitle = v) } })
                            TextFieldRow("Mô tả", settings.ytDescription, { v -> onUpdate { it.copy(ytDescription = v) } })
                            TextFieldRow("Tên stream key", settings.ytStreamName, { v ->
                                onUpdate { it.copy(ytStreamName = v.trim()) }
                            }, "NekoRecord tìm stream theo tên này")
                            ChipRow(
                                options = listOf("public" to "Công khai", "unlisted" to "Không công khai", "private" to "Riêng tư"),
                                selected = settings.ytPrivacy,
                                onSelect = { v -> onUpdate { it.copy(ytPrivacy = v) } }
                            )
                            ChipRow(
                                options = listOf("720p" to "720p", "1080p" to "1080p", "480p" to "480p", "240p" to "240p"),
                                selected = settings.ytResolution,
                                onSelect = { v -> onUpdate { it.copy(ytResolution = v) } }
                            )
                            ChipRow(
                                options = listOf("30fps" to "30 fps", "60fps" to "60 fps"),
                                selected = settings.ytFrameRate,
                                onSelect = { v -> onUpdate { it.copy(ytFrameRate = v) } }
                            )
                            SwitchRow("Auto-start", "YouTube tự phát khi có dữ liệu", settings.ytAutoStart) { v ->
                                onUpdate { it.copy(ytAutoStart = v) }
                            }
                            SwitchRow("Auto-stop", "YouTube tự kết thúc khi hết dữ liệu", settings.ytAutoStop) { v ->
                                onUpdate { it.copy(ytAutoStop = v) }
                            }
                        }
                    }
                }
                "update" -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Cập nhật ứng dụng", style = MaterialTheme.typography.titleSmall)
                            Text("Tự động kiểm tra bản mới mỗi", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ChipRow(
                                options = listOf(3 to "3 ngày", 7 to "1 tuần", 14 to "2 tuần", 21 to "3 tuần"),
                                selected = settings.updateCheckIntervalDays,
                                onSelect = { d -> onUpdate { it.copy(updateCheckIntervalDays = d) } }
                            )
                            UpdateCard(settings, onUpdate)
                        }
                    }
                }
                "floating" -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bóng nổi (floating ball)", style = MaterialTheme.typography.titleSmall)
                            SwitchRow("Bật bóng nổi", "Hiện một nút nhỏ trên màn hình để mở nhanh app", settings.floatingBallEnabled) { v ->
                                onUpdate { it.copy(floatingBallEnabled = v) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTutorial) {
        TutorialDialog(onDismiss = { showTutorial = false })
    }
}

@Composable
private fun SettingsEntry(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun QualitySettingsEditor(
    quality: QualitySettings,
    onChange: (QualitySettings) -> Unit,
    showKeyframe: Boolean,
    showAdaptive: Boolean
) {
    Text("Chế độ quay", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    ChipRow(
        options = listOf(
            Orientation.PORTRAIT to "Quay dọc",
            Orientation.LANDSCAPE to "Quay ngang"
        ),
        selected = quality.orientation,
        onSelect = { o ->
            onChange(
                if (quality.orientation == o) quality
                else quality.copy(
                    orientation = o,
                    videoWidth = quality.videoHeight,
                    videoHeight = quality.videoWidth
                )
            )
        }
    )
    Text("Độ phân giải có sẵn", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val presets = listOf(
        Triple("360p", 640, 360),
        Triple("480p", 854, 480),
        Triple("720p", 1280, 720),
        Triple("1080p", 1920, 1080),
        Triple("1440p", 2560, 1440)
    )
    val landscape = quality.orientation == Orientation.LANDSCAPE
    val currentPreset = presets.firstOrNull { (_, w, h) ->
        val targetW = if (landscape) w else h
        val targetH = if (landscape) h else w
        quality.videoWidth == targetW && quality.videoHeight == targetH
    }?.first ?: "custom"
    ChipRow(
        options = presets.map { it.first to it.first } + ("custom" to "Tự nhập"),
        selected = currentPreset,
        onSelect = { key ->
            val preset = presets.firstOrNull { it.first == key }
            if (preset != null) {
                val (_, w, h) = preset
                onChange(
                    quality.copy(
                        videoWidth = if (quality.orientation == Orientation.LANDSCAPE) w else h,
                        videoHeight = if (quality.orientation == Orientation.LANDSCAPE) h else w
                    )
                )
            }
        }
    )
    val context = LocalContext.current
    OutlinedButton(onClick = {
        val dm = context.resources.displayMetrics
        val w = dm.widthPixels.coerceAtLeast(1)
        val h = dm.heightPixels.coerceAtLeast(1)
        val shortSide = 1080
        val longSide = (shortSide * maxOf(w, h) / minOf(w, h)).coerceIn(160, 4096)
        val portrait = h >= w
        onChange(
            quality.copy(
                orientation = if (portrait) Orientation.PORTRAIT else Orientation.LANDSCAPE,
                videoWidth = if (portrait) shortSide else longSide,
                videoHeight = if (portrait) longSide else shortSide
            )
        )
    }, modifier = Modifier.fillMaxWidth()) {
        Text("Dùng tỉ lệ máy (tự fetch)")
    }
    NumberRow("Độ rộng (px)", quality.videoWidth) { v ->
        onChange(quality.copy(videoWidth = v.coerceIn(160, 4096)))
    }
    NumberRow("Độ cao (px)", quality.videoHeight) { v ->
        onChange(quality.copy(videoHeight = v.coerceIn(160, 4096)))
    }
    Text(
        "Tổng: ${quality.videoWidth} x ${quality.videoHeight} px.",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    NumberRow("FPS", quality.fps) { v -> onChange(quality.copy(fps = v.coerceIn(10, 60))) }
    NumberRow("Bitrate (kbps)", quality.bitrateKbps) { v ->
        onChange(quality.copy(bitrateKbps = v.coerceIn(300, 20000)))
    }
    if (showKeyframe) {
        NumberRow("Keyframe (giây)", quality.keyframeSeconds) { v ->
            onChange(quality.copy(keyframeSeconds = v.coerceIn(1, 10)))
        }
    }
    Text("Âm thanh", style = MaterialTheme.typography.titleSmall)
    ChipRow(
        options = listOf(
            AudioSource.SYSTEM_AND_MIC to "Hệ thống + Micro",
            AudioSource.INTERNAL to "Hệ thống",
            AudioSource.MIC to "Micro",
            AudioSource.NONE to "Không có"
        ),
        selected = quality.audioSource,
        onSelect = { src -> onChange(quality.copy(audioSource = src)) }
    )
    if (showAdaptive) {
        SwitchRow("Auto bitrate", "Tự giảm/tăng bitrate theo mạng", quality.adaptiveBitrate) { v ->
            onChange(quality.copy(adaptiveBitrate = v))
        }
        if (quality.adaptiveBitrate) {
            NumberRow("Bitrate nhỏ nhất", quality.minBitrateKbps) { v ->
                onChange(quality.copy(minBitrateKbps = v.coerceIn(200, 20000)))
            }
            NumberRow("Bitrate lớn nhất", quality.maxBitrateKbps) { v ->
                onChange(quality.copy(maxBitrateKbps = v.coerceIn(500, 40000)))
            }
        }
    }
}

@Composable
private fun TutorialDialog(onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hướng dẫn sử dụng NekoRecord") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Theo dõi: nhập tài khoản TikTok, chu kỳ kiểm tra, quyền cần thiết.")
                Text("2. Phát: chọn cách phát (quay màn hình, RTMP riêng, YouTube).")
                Text("3. Kết thúc: cách biết live đã hết và restart máy.")
                Text("4. Log: xem log hoạt động.")
                Text("5. Cài đặt: chất lượng quay video, chất lượng livestream, YouTube nâng cao, vị trí lưu video, bóng nổi.")
                Text("Bắt đầu theo dõi: cấp quyền quay màn hình, app sẽ tự mở TikTok khi live.")
                Text("Khi live kết thúc, video được copy vào thư mục đã chọn (mặc định Movies/NekoRecord).")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Đã hiểu") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Bỏ qua") }
        }
    )
}
