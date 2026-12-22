package tcuongdz.neko.record.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings as SystemSettings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import tcuongdz.neko.record.data.AudioSource
import tcuongdz.neko.record.data.EndDetectMode
import tcuongdz.neko.record.data.Orientation
import tcuongdz.neko.record.data.QualitySettings
import tcuongdz.neko.record.data.RebootMethod
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.data.StreamMode
import tcuongdz.neko.record.service.MonitorBus
import tcuongdz.neko.record.service.Phase
import tcuongdz.neko.record.update.AppUpdater
import tcuongdz.neko.record.update.UpdateInfo

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NekoRecordApp(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSignInYouTube: () -> Unit,
    onPickTokenFile: () -> Unit,
    onPickRecordingLocation: () -> Unit,
    onOverlayPermission: () -> Unit,
    onBatteryPermission: () -> Unit,
    onShizukuPermission: () -> Unit,
    onGrantCapture: () -> Unit,
    onTestCapture: () -> Unit,
    onNotificationSettings: () -> Unit,
    requestedTab: Int? = null,
    onTabRequestHandled: () -> Unit = {},
    autoStart: Boolean = false,
    onAutoStartHandled: () -> Unit = {}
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

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            tab = requestedTab
            onTabRequestHandled()
        }
    }
    LaunchedEffect(autoStart, resumeTick) {
        if (autoStart && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            onAutoStartHandled()
            onStart()
        }
    }

    val navItems = listOf(
        Triple(0, Icons.Filled.Visibility, "Theo dõi"),
        Triple(1, Icons.Filled.Videocam, "Phát"),
        Triple(2, Icons.Filled.Stop, "Kết thúc"),
        Triple(3, Icons.Filled.List, "Log"),
        Triple(4, Icons.Filled.Settings, "Cài đặt")
    )

    val reducedMotion = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            !android.animation.ValueAnimator.areAnimatorsEnabled()
        else false
    }

    val scrollBehavior = androidx.compose.material3.TopAppBarDefaults
        .exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    scrollBehavior = scrollBehavior,
                    title = {
                        Column {
                            Text(
                                "NekoRecord",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                statusText(state.phase),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        StatusPill(state.phase)
                        Spacer(Modifier.width(16.dp))
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
                ) {
                    navItems.forEach { (index, icon, label) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1, fontSize = 11.sp) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(120)).togetherWith(fadeOut(tween(90)))
                    } else {
                        val forward = targetState > initialState
                        (
                            slideInHorizontally(tween(300)) { width ->
                                if (forward) width / 7 else -width / 7
                            } + fadeIn(tween(240))
                            ).togetherWith(
                            slideOutHorizontally(tween(200)) { width ->
                                if (forward) -width / 7 else width / 7
                            } + fadeOut(tween(140))
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
                label = "tab"
            ) { current ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Keep the content readable on tablets and wide windows.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                    when (current) {
                        0 -> MonitorTab(
                            settings, onUpdate, onStart, onStop, permissions,
                            onOverlayPermission, onBatteryPermission, onShizukuPermission,
                            onGrantCapture, onTestCapture, onNotificationSettings
                        )
                        1 -> OutputTab(settings, onUpdate)
                        2 -> EndTab(settings, onUpdate)
                        3 -> LogTab()
                        else -> SettingsTab(
                            settings, onUpdate, onSignInYouTube, onPickTokenFile,
                            onPickRecordingLocation
                        )
                    }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------- small pieces

@Composable
private fun NekoCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

// Section title in the primary role: it marks the group without a card per row.
@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        subtitle?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusPill(phase: Phase) {
    val color = statusColor(phase)
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(
                statusText(phase),
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun InfoText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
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

// Fixed status colors. They stay readable with every theme, in light and dark.
private val StatusLiveColor = Color(0xFF1B873B)
private val StatusWarnColor = Color(0xFFB25300)
private val StatusInfoColor = Color(0xFF0A6FEB)

@Composable
private fun statusColor(phase: Phase): Color = when (phase) {
    Phase.LIVE -> StatusLiveColor
    Phase.REBOOT, Phase.ENDING -> StatusWarnColor
    Phase.OPENING -> StatusInfoColor
    else -> MaterialTheme.colorScheme.primary
}

private fun phaseIcon(phase: Phase): ImageVector = when (phase) {
    Phase.LIVE -> Icons.Filled.Videocam
    Phase.WAITING, Phase.OPENING -> Icons.Filled.Visibility
    Phase.ENDING -> Icons.Filled.Stop
    Phase.REBOOT -> Icons.Filled.Refresh
    Phase.IDLE -> Icons.Filled.PlayArrow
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
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "TRẠNG THÁI",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Text(
                            statusText(state.phase),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            state.details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            phaseIcon(state.phase),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = state.currentBitrateKbps > 0,
                    enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)
                    ) {
                        Text(
                            "Bitrate thật: ${state.currentBitrateKbps} kbps",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        val pressSource = remember { MutableInteractionSource() }
        val pressed by pressSource.collectIsPressedAsState()
        val buttonScale by animateFloatAsState(
            targetValue = if (pressed) 0.96f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "press"
        )
        Button(
            onClick = if (state.running) onStop else onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .graphicsLayer {
                    scaleX = buttonScale
                    scaleY = buttonScale
                },
            shape = RoundedCornerShape(100.dp),
            interactionSource = pressSource
        ) {
            AnimatedContent(
                targetState = state.running,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.8f))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.8f))
                },
                label = "start-stop"
            ) { running ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (running) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (running) "Dừng" else "Bắt đầu theo dõi",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        UpdateCard(settings, onUpdate)

        NekoCard {
            SectionHeader("Quyền cần thiết", "App cần các quyền này để chạy ổn định.")
            PermissionRow(
                "Hiển thị trên ứng dụng khác",
                permissions.overlay,
                "Cấp",
                onOverlayPermission
            )
            PermissionRow(
                "Bỏ tối ưu pin",
                permissions.battery,
                "Mở",
                onBatteryPermission
            )
            PermissionRow(
                "Thông báo",
                permissions.notifications,
                "Bật",
                onNotificationSettings
            )
            PermissionRow(
                "Shizuku (restart máy)",
                permissions.shizuku,
                "Cấp",
                onShizukuPermission
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                PermissionRow(
                    "Truy cập tất cả file",
                    permissions.allFilesAccess,
                    "Cấp",
                    {
                        runCatching {
                            context.startActivity(
                                Intent(SystemSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(SystemSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                )
                            }
                        }
                    }
                )
            }
            InfoText(
                "Quyền quay màn hình do Android cấp. App giữ phiên quay cho tới khi bạn bấm Dừng."
            )
        }

        NekoCard {
            SectionHeader("Nguồn", "Tài khoản TikTok cần theo dõi.")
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

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    action: String,
    onClick: () -> Unit
) {
    val tone = if (granted) StatusLiveColor else StatusWarnColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(MaterialTheme.shapes.small)
                .background(tone.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!granted) {
            FilledTonalButton(
                onClick = onClick,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(action, style = MaterialTheme.typography.labelLarge)
            }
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
        val downloaded = AppUpdater.downloadedUpdate(context)
        if (downloaded != null) {
            update = downloaded.info
            apkFile = downloaded.file
            status = "Đã tải xong bản ${downloaded.info.versionName}. Bấm Cài đặt."
        }
        val due = System.currentTimeMillis() - lastCheck >= intervalDays * 24L * 60 * 60 * 1000
        if (!due && downloaded == null) {
            status = "Đã kiểm tra gần đây. $current"
            checked = true
            return@LaunchedEffect
        }
        if (!due) {
            checked = true
            return@LaunchedEffect
        }
        busy = true
        status = "Đang kiểm tra bản mới…"
        AppUpdater.check()
            .onSuccess { found ->
                onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                if (found == null) {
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

    NekoCard {
        SectionHeader("Cập nhật ứng dụng")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                status,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (checked && !busy && update == null) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = StatusLiveColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (busy && apkFile == null && update != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp))
            )
            InfoText("${(progress * 100).toInt()}%")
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
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(100.dp)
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
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(100.dp)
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
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(100.dp)
            ) { Text("Cài đặt bản ${info.versionName}") }
            OutlinedButton(
                onClick = {
                    AppUpdater.clearDownloaded(context)
                    update = null
                    apkFile = null
                    status = current
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(100.dp)
            ) { Text("Để sau") }
        }
    }
}

// ------------------------------------------------------------- tab: output

@Composable
private fun OutputTab(settings: Settings, onUpdate: ((Settings) -> Settings) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NekoCard {
            SectionHeader("Cách phát", "Chọn nơi gửi hình và tiếng.")
            ChipRow(
                options = listOf(
                    StreamMode.SCREEN_RECORD to "Quay màn hình",
                    StreamMode.CUSTOM_RTMP to "RTMP riêng",
                    StreamMode.YOUTUBE to "YouTube"
                ),
                selected = settings.streamMode,
                onSelect = { mode -> onUpdate { it.copy(streamMode = mode) } }
            )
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
            NekoCard {
                SectionHeader("RTMP")
                TextFieldRow(
                    "RTMP URL",
                    settings.rtmpUrl,
                    { v -> onUpdate { it.copy(rtmpUrl = v) } },
                    "rtmp://a.rtmp.youtube.com/live2"
                )
                TextFieldRow(
                    "Stream key",
                    settings.rtmpKey,
                    { v -> onUpdate { it.copy(rtmpKey = v) } },
                    "dán key vào đây",
                    password = true
                )
            }
        }

        if (settings.streamMode == StreamMode.YOUTUBE) {
            NekoCard {
                SectionHeader("YouTube", "Kết nối Google và nội dung buổi live nằm trong tab Cài đặt.")
                FilledTonalButton(
                    onClick = { },
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        if (settings.ytRefreshToken.isBlank()) "Chưa kết nối YouTube"
                        else "Đã kết nối YouTube"
                    )
                }
            }
        }
    }
}

@Composable
private fun EndTab(settings: Settings, onUpdate: ((Settings) -> Settings) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NekoCard {
            SectionHeader("Cách biết live đã hết")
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
                InfoText(
                    "App dùng nhận dạng chữ của Google (ML Kit) trên ảnh màn hình. " +
                        "Nếu máy không cho tạo thêm màn hình ảo, app tự chuyển sang cách hỏi TikTok."
                )
            }
        }

        NekoCard {
            SectionHeader("Sau khi live kết thúc")
            SwitchRow(
                "Khởi động lại điện thoại",
                "Restart máy sau khi dừng mọi thứ",
                settings.rebootAfterEnd
            ) { v -> onUpdate { it.copy(rebootAfterEnd = v) } }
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
                InfoText(
                    "Root: cần su. Shizuku: mở Shizuku và cấp quyền cho app. " +
                        "Device Owner: cài bằng ADB (xem README)."
                )
            }
        }
    }
}

// ---------------------------------------------------------------- tab: log

@Composable
private fun LogTab() {
    val state by MonitorBus.state.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader("Log", "Hoạt động gần đây của app.")
            OutlinedButton(
                onClick = { MonitorBus.clearLog() },
                shape = RoundedCornerShape(100.dp)
            ) { Text("Xoá") }
        }
        Card(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            LazyColumn(contentPadding = PaddingValues(14.dp)) {
                if (state.log.isEmpty()) {
                    item {
                        Text(
                            "Chưa có hoạt động nào. Log hiện ở đây khi app chạy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(state.log) { line ->
                    Text(
                        text = line,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------- small parts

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
        shape = MaterialTheme.shapes.small,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun NumberRow(label: String, value: Int, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    val latestValue by androidx.compose.runtime.rememberUpdatedState(value)
    val latestOnChange by androidx.compose.runtime.rememberUpdatedState(onChange)
    LaunchedEffect(value) {
        if (!focused) text = value.toString()
    }
    DisposableEffect(Unit) {
        onDispose {
            val fixed = text.toIntOrNull() ?: latestValue
            if (fixed != latestValue) latestOnChange(fixed)
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            text = raw.filter { it.isDigit() }
            val parsed = text.toIntOrNull()
            if (parsed != null && parsed != latestValue) latestOnChange(parsed)
        },
        label = { Text(label) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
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
private fun SwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> ChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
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
    onPickTokenFile: () -> Unit,
    onPickRecordingLocation: () -> Unit
) {
    var showTutorial by remember { mutableStateOf(false) }
    var section by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = section != null) { section = null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (section == null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Cài đặt",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                InfoText("Chất lượng, YouTube, bóng nổi và cập nhật.")
            }

            FilledTonalButton(
                onClick = { showTutorial = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(100.dp)
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Hướng dẫn sử dụng")
            }

            NekoCard {
                SettingsEntry(
                    Icons.Filled.Videocam,
                    "Chức năng quay video",
                    "Chất lượng quay, vị trí lưu video"
                ) { section = "recording" }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsEntry(
                    Icons.Filled.Visibility,
                    "Cài đặt livestream",
                    "Chất lượng livestream"
                ) { section = "streaming" }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsEntry(
                    Icons.Filled.PlayArrow,
                    "YouTube",
                    "Đăng nhập Google hoặc nhập file token"
                ) { section = "youtube" }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsEntry(
                    Icons.Filled.Refresh,
                    "Cập nhật ứng dụng",
                    "Tự kiểm tra bản mới"
                ) { section = "update" }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsEntry(
                    Icons.Filled.Star,
                    "Bóng nổi",
                    "Bóng NekoRecord trên màn hình"
                ) { section = "floating" }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { section = null },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Quay lại")
                }
                Text(
                    when (section) {
                        "recording" -> "Chức năng quay video"
                        "streaming" -> "Cài đặt livestream"
                        "youtube" -> "YouTube"
                        "update" -> "Cập nhật ứng dụng"
                        "floating" -> "Bóng nổi"
                        else -> "Cài đặt"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            when (section) {
                "recording" -> {
                    NekoCard {
                        SectionHeader("Chất lượng quay video (lưu máy)")
                        QualitySettingsEditor(
                            quality = settings.recordQuality,
                            onChange = { q -> onUpdate { it.copy(recordQuality = q) } },
                            showKeyframe = false,
                            showAdaptive = false
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        InfoText("Vị trí lưu video")
                        Text(
                            if (settings.recordingLocationUri.isBlank())
                                "Mặc định: /storage/emulated/0/Movies/NekoRecord"
                            else settings.recordingLocationUri,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onPickRecordingLocation,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(100.dp)
                            ) { Text("Chọn thư mục") }
                            if (settings.recordingLocationUri.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onUpdate { it.copy(recordingLocationUri = "") } },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(100.dp)
                                ) { Text("Dùng mặc định") }
                            }
                        }
                    }
                }
                "streaming" -> {
                    NekoCard {
                        SectionHeader("Cài đặt livestream")
                        QualitySettingsEditor(
                            quality = settings.streamQuality,
                            onChange = { q -> onUpdate { it.copy(streamQuality = q) } },
                            showKeyframe = true,
                            showAdaptive = true
                        )
                    }
                }
                "youtube" -> {
                    NekoCard(
                        container = if (settings.ytRefreshToken.isBlank())
                            MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        SectionHeader(
                            "1. Đăng nhập Google",
                            "Mở trình duyệt để đăng nhập. App nhận kết quả qua localhost."
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (settings.ytRefreshToken.isBlank())
                                    StatusWarnColor else StatusLiveColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                if (settings.ytRefreshToken.isBlank()) "Chưa kết nối"
                                else "Đã kết nối Google",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Button(
                            onClick = onSignInYouTube,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                if (settings.ytRefreshToken.isBlank()) "Đăng nhập Google"
                                else "Đăng nhập lại Google"
                            )
                        }
                    }

                    NekoCard {
                        SectionHeader(
                            "2. Tự nhập file token",
                            "Chọn file token.json có refresh_token. File client_secret.json cũng được."
                        )
                        OutlinedButton(
                            onClick = onPickTokenFile,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(100.dp)
                        ) { Text("Chọn file token") }
                        InfoText(
                            "Cách lấy: dùng Google OAuth Playground hoặc đăng nhập trên máy tính, " +
                                "tải file token JSON, rồi chọn ở đây."
                        )
                    }

                    NekoCard {
                        SectionHeader("Nội dung buổi live")
                        TextFieldRow("Tiêu đề", settings.ytTitle, { v ->
                            onUpdate { it.copy(ytTitle = v) }
                        })
                        TextFieldRow("Mô tả", settings.ytDescription, { v ->
                            onUpdate { it.copy(ytDescription = v) }
                        })
                        TextFieldRow(
                            "Tên stream key",
                            settings.ytStreamName,
                            { v -> onUpdate { it.copy(ytStreamName = v.trim()) } },
                            "NekoRecord tìm stream theo tên này"
                        )
                        InfoText("Quyền riêng tư")
                        ChipRow(
                            options = listOf(
                                "public" to "Công khai",
                                "unlisted" to "Không công khai",
                                "private" to "Riêng tư"
                            ),
                            selected = settings.ytPrivacy,
                            onSelect = { v -> onUpdate { it.copy(ytPrivacy = v) } }
                        )
                        InfoText("Độ phân giải")
                        ChipRow(
                            options = listOf(
                                "720p" to "720p",
                                "1080p" to "1080p",
                                "480p" to "480p",
                                "240p" to "240p"
                            ),
                            selected = settings.ytResolution,
                            onSelect = { v -> onUpdate { it.copy(ytResolution = v) } }
                        )
                        InfoText("FPS")
                        ChipRow(
                            options = listOf("30fps" to "30 fps", "60fps" to "60 fps"),
                            selected = settings.ytFrameRate,
                            onSelect = { v -> onUpdate { it.copy(ytFrameRate = v) } }
                        )
                        SwitchRow(
                            "Auto-start",
                            "YouTube tự phát khi có dữ liệu",
                            settings.ytAutoStart
                        ) { v -> onUpdate { it.copy(ytAutoStart = v) } }
                        SwitchRow(
                            "Auto-stop",
                            "YouTube tự kết thúc khi hết dữ liệu",
                            settings.ytAutoStop
                        ) { v -> onUpdate { it.copy(ytAutoStop = v) } }
                    }
                }
                "update" -> {
                    NekoCard {
                        SectionHeader("Cập nhật ứng dụng", "Tự động kiểm tra bản mới mỗi")
                        ChipRow(
                            options = listOf(
                                3 to "3 ngày",
                                7 to "1 tuần",
                                14 to "2 tuần",
                                21 to "3 tuần"
                            ),
                            selected = settings.updateCheckIntervalDays,
                            onSelect = { d -> onUpdate { it.copy(updateCheckIntervalDays = d) } }
                        )
                    }
                    UpdateCard(settings, onUpdate)
                }
                "floating" -> {
                    NekoCard {
                        SectionHeader("Bóng nổi", "Bóng NekoRecord nổi trên màn hình.")
                        SwitchRow(
                            "Bật bóng nổi",
                            "Hiện bóng NekoRecord, Settings, Start trên màn hình",
                            settings.floatingBallEnabled
                        ) { v -> onUpdate { it.copy(floatingBallEnabled = v) } }
                        InfoText(
                            "Chạm bóng để mở menu. Giữ và kéo để đổi vị trí. " +
                                "Bấm ✕ để thu menu lại. Bóng tự bật lại khi khởi động máy."
                        )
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
private fun SettingsEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QualitySettingsEditor(
    quality: QualitySettings,
    onChange: (QualitySettings) -> Unit,
    showKeyframe: Boolean,
    showAdaptive: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoText("Chế độ quay")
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
        InfoText("Độ phân giải có sẵn")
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
        OutlinedButton(
            onClick = {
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
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(100.dp)
        ) { Text("Dùng tỉ lệ máy (tự fetch)") }
        NumberRow("Độ rộng (px)", quality.videoWidth) { v ->
            onChange(quality.copy(videoWidth = v.coerceIn(160, 4096)))
        }
        NumberRow("Độ cao (px)", quality.videoHeight) { v ->
            onChange(quality.copy(videoHeight = v.coerceIn(160, 4096)))
        }
        InfoText("Tổng: ${quality.videoWidth} x ${quality.videoHeight} px.")
        NumberRow("FPS", quality.fps) { v -> onChange(quality.copy(fps = v.coerceIn(10, 60))) }
        NumberRow("Bitrate (kbps)", quality.bitrateKbps) { v ->
            onChange(quality.copy(bitrateKbps = v.coerceIn(300, 20000)))
        }
        if (showKeyframe) {
            NumberRow("Keyframe (giây)", quality.keyframeSeconds) { v ->
                onChange(quality.copy(keyframeSeconds = v.coerceIn(1, 10)))
            }
        }
        SectionHeader("Âm thanh")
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
            SwitchRow(
                "Auto bitrate",
                "Tự giảm/tăng bitrate theo mạng",
                quality.adaptiveBitrate
            ) { v -> onChange(quality.copy(adaptiveBitrate = v)) }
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
}

@Composable
private fun TutorialDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hướng dẫn sử dụng NekoRecord") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1. Theo dõi: nhập tài khoản TikTok, chu kỳ kiểm tra, quyền cần thiết.")
                Text("2. Phát: chọn cách phát (quay màn hình, RTMP riêng, YouTube).")
                Text("3. Kết thúc: cách biết live đã hết và restart máy.")
                Text("4. Log: xem log hoạt động.")
                Text("5. Cài đặt: chất lượng, YouTube, vị trí lưu video, bóng nổi.")
                Text("YouTube: đăng nhập Google hoặc chọn file token có refresh_token.")
                Text("Bắt đầu theo dõi: cấp quyền quay màn hình, app sẽ tự mở TikTok khi live.")
                Text("Khi live kết thúc, video được copy vào thư mục đã chọn (mặc định Movies/NekoRecord).")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(100.dp)) { Text("Đã hiểu") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(100.dp)) {
                Text("Bỏ qua")
            }
        }
    )
}
