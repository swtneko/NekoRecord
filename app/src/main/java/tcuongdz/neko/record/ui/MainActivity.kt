package tcuongdz.neko.record.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings as SystemSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import tcuongdz.neko.record.data.AudioSource
import tcuongdz.neko.record.data.DisplayMode
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.data.SettingsRepository
import tcuongdz.neko.record.oauth.GoogleOAuth
import tcuongdz.neko.record.oauth.GoogleTokenFile
import tcuongdz.neko.record.oauth.LoopbackServer
import tcuongdz.neko.record.service.FloatingBallService
import tcuongdz.neko.record.power.ScreenDimmer
import tcuongdz.neko.record.service.MonitorBus
import tcuongdz.neko.record.service.MonitorService
import tcuongdz.neko.record.update.AppUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import tcuongdz.neko.record.power.NekoAdb

class MainActivity : ComponentActivity() {

    private lateinit var repo: SettingsRepository
    private val http: OkHttpClient by lazy { OkHttpClient() }

    private val captureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val grantOnly = grantOnlyRequest
            grantOnlyRequest = false
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                if (grantOnly && !MonitorBus.state.value.running) {
                    ContextCompat.startForegroundService(
                        this, MonitorService.grantIntent(this, result.resultCode, result.data)
                    )
                    toast("Đã có quyền quay màn hình. Bấm Bắt đầu khi sẵn sàng")
                } else {
                    startMonitor(result.resultCode, result.data)
                }
            } else {
                toast("Không có quyền quay màn hình")
                MonitorBus.log("Screen capture permission denied")
            }
        }

    private val testLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                ContextCompat.startForegroundService(
                    this,
                    MonitorService.testIntent(this, result.resultCode, result.data)
                )
                toast("Đang thử quay màn hình 4 giây…")
            } else {
                toast("Không có quyền quay màn hình")
                MonitorBus.log("Screen capture test consent denied")
            }
        }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // Start right after the system dialog closes.
            if (pendingStart) {
                pendingStart = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    toast("Thông báo đang tắt: app sẽ không hiện thông báo chạy nền")
                    MonitorBus.log("POST_NOTIFICATIONS denied: the running notice will be hidden")
                }
                askCaptureAndStart()
            }
        }

    private var pendingStart = false
    private var regrantRequest = false
    private var grantOnlyRequest = false

    // Tab and start action requested by the floating ball menu.
    private var requestedTab by mutableStateOf<Int?>(null)
    private var autoStartRequest by mutableStateOf(false)

    private val mediaPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val recordingLocationPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri == null) return@registerForActivityResult
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            repo.update { it.copy(recordingLocationUri = uri.toString()) }
            toast("Đã chọn thư mục lưu video")
            MonitorBus.log("Recording location set: $uri")
        }

    private val tokenFilePicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                val parsed = text?.let { GoogleTokenFile.parse(it) }
                if (parsed == null) {
                    toast("File không đúng. Cần file token.json có refresh_token.")
                    return@launch
                }
                repo.update {
                    it.copy(
                        ytRefreshToken = parsed.refreshToken ?: it.ytRefreshToken,
                        ytClientId = parsed.clientId ?: "",
                        ytClientSecret = parsed.clientSecret ?: ""
                    )
                }
                toast(
                    if (parsed.refreshToken != null) "Đã nhập token YouTube"
                    else "Đã lưu Client ID/Secret. File này chưa có refresh_token."
                )
                MonitorBus.log(
                    "YouTube token file loaded (refresh=${parsed.refreshToken != null})"
                )
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = SettingsRepository(this)
        AppUpdater.cleanupIfInstalled(this)
        enableEdgeToEdge()
        readRequest(intent)

        val mediaPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(this, mediaPerm) != PackageManager.PERMISSION_GRANTED) {
            mediaPermissionLauncher.launch(mediaPerm)
        }

        lifecycleScope.launch {
            repo.state.collect { s ->
                tcuongdz.neko.record.i18n.Translator.init(applicationContext)
                tcuongdz.neko.record.i18n.Translator.setLanguage(s.language)
                if (s.floatingBallEnabled) FloatingBallService.start(this@MainActivity)
                else FloatingBallService.stop(this@MainActivity)
                ScreenDimmer.setLevel(s.dimLevelPercent / 100f)
                ScreenDimmer.setColor(s.dimColor.color.toInt())
            }
        }


        setContent {
            val settings by repo.state.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(settings.remoteEnabled) {
                if (settings.remoteEnabled) tcuongdz.neko.record.service.RemoteService.start(this@MainActivity)
            }
            val dark = when {
                settings.appTheme == tcuongdz.neko.record.data.AppTheme.ANIME -> true
                settings.appTheme == tcuongdz.neko.record.data.AppTheme.CUTE &&
                    settings.cuteColorTheme == tcuongdz.neko.record.data.CuteColorTheme.COCOA -> true
                settings.displayMode == DisplayMode.LIGHT -> false
                settings.displayMode == DisplayMode.DARK -> true
                else -> isSystemInDarkTheme()
            }
            // Keep the status bar icons readable in a forced light/dark mode.
            LaunchedEffect(dark) {
                androidx.core.view.WindowCompat
                    .getInsetsController(window, window.decorView)
                    .apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
            }
            NekoRecordTheme(
                appTheme = settings.appTheme,
                darkTheme = dark,
                cuteColorTheme = settings.cuteColorTheme,
                cutePattern = settings.cutePattern
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NekoRecordApp(
                        settings = settings,
                        onUpdate = { block -> repo.update(block) },
                        onStart = { requestStart() },
                        onStop = { stopMonitor() },
                        onSignInYouTube = { signInYouTube() },
                        onPickTokenFile = { pickTokenFile() },
                        onPickRecordingLocation = { pickRecordingLocation() },
                        onOverlayPermission = { openOverlaySettings() },
                        onBatteryPermission = { openBatterySettings() },
                        onAdbPairWireless = { port, code -> pairAdbWireless(port, code) },
                        onAdbPairAuto = { startAdbPairing() },
                        onAdbConnect = { host, port -> connectAdb(host, port) },
                        onAdbTest = { testAdb() },
                        onGrantCapture = { askCaptureOnly() },
                        onTestCapture = { askCaptureTest() },
                        onNotificationSettings = { openNotificationSettings() },
                        requestedTab = requestedTab,
                        onTabRequestHandled = { requestedTab = null },
                        autoStart = autoStartRequest,
                        onAutoStartHandled = { autoStartRequest = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readRequest(intent)
    }

    /** Reads the tab and start flags sent by the floating ball. */
    private fun readRequest(intent: Intent?) {
        if (intent == null) return
        val tab = intent.getIntExtra(EXTRA_TAB, -1)
        if (tab in 0..4) requestedTab = tab
        if (intent.getBooleanExtra(EXTRA_REGRANT, false)) {
            intent.removeExtra(EXTRA_REGRANT)
            regrantRequest = true
        }
        if (intent.getBooleanExtra(EXTRA_AUTO_START, false)) {
            requestedTab = 0
            autoStartRequest = true
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        if (regrantRequest) {
            regrantRequest = false
            askCaptureOnly()
        }
    }

    // --------------------------------------------------------------- monitor

    private fun requestStart() {
        if (repo.current.tiktokUser.isBlank()) {
            toast("Nhập tên tài khoản TikTok trước")
            return
        }
        pendingStart = true
        val wanted = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wanted += Manifest.permission.POST_NOTIFICATIONS
        }
        if (repo.current.activeQuality.audioSource != AudioSource.NONE) {
            wanted += Manifest.permission.RECORD_AUDIO
        }
        val missing = wanted.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            pendingStart = false
            askCaptureAndStart()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun askCaptureAndStart() {
        val s = repo.current
        if (!s.needCapture) {
            startMonitor(0, null)
            return
        }
        val cur = MonitorBus.state.value
        if (cur.hasProjection && !cur.running) {
            // The consent was already given with "Xin quyền": just start watching.
            startMonitor(0, null)
            return
        }
        val manager = getSystemService(MediaProjectionManager::class.java)
        if (manager == null) {
            toast("Thiết bị không hỗ trợ quay màn hình")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !canLaunchFromBackground()) {
            toast("Hãy cấp quyền 'Hiển thị trên ứng dụng khác' để app tự mở TikTok")
        }
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun askCaptureOnly() {
        if (MonitorBus.state.value.capturing) {
            toast("Đang quay live, chưa đổi quyền được. Chờ live kết thúc.")
            return
        }
        // Already granted: the same button turns the permission off.
        if (MonitorBus.state.value.hasProjection) {
            startService(MonitorService.revokeIntent(this))
            toast("Đã tắt quyền quay màn hình")
            return
        }
        // Works when stopped, and also while waiting: the running service takes
        // the new consent without restarting.
        val manager = getSystemService(MediaProjectionManager::class.java) ?: return
        grantOnlyRequest = true
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun askCaptureTest() {
        if (MonitorBus.state.value.running) {
            toast("Đang chạy. Bấm DỪNG trước khi kiểm tra.")
            return
        }
        val manager = getSystemService(MediaProjectionManager::class.java)
        if (manager == null) {
            toast("Thiết bị không hỗ trợ quay màn hình")
            return
        }
        testLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun openNotificationSettings() {
        val intent = Intent(SystemSettings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(SystemSettings.EXTRA_APP_PACKAGE, packageName)
        runCatching { startActivity(intent) }.onFailure {
            runCatching {
                startActivity(
                    Intent(
                        SystemSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        }
    }

    private fun startMonitor(resultCode: Int, data: Intent?) {
        val intent = MonitorService.startIntent(this, resultCode, data)
        ContextCompat.startForegroundService(this, intent)
        toast("Đã bắt đầu theo dõi")
    }

    private fun stopMonitor() {
        startService(MonitorService.stopIntent(this))
        toast("Đã dừng")
    }

    // ---------------------------------------------------------------- Google

    private fun pickTokenFile() {
        runCatching { tokenFilePicker.launch(arrayOf("*/*")) }
            .onFailure { toast("Không mở được bộ chọn file") }
    }

    private fun pickRecordingLocation() {
        runCatching { recordingLocationPicker.launch(null) }
            .onFailure { toast("Không mở được bộ chọn thư mục") }
    }

    private fun signInYouTube() {
        val s = repo.current
        val clientId = s.ytClientId.ifBlank { GoogleOAuth.DEFAULT_CLIENT_ID }
        val clientSecret = s.ytClientSecret.ifBlank { GoogleOAuth.DEFAULT_CLIENT_SECRET }
        val verifier = GoogleOAuth.newVerifier()
        val state = GoogleOAuth.newState()

        lifecycleScope.launch {
            // Desktop OAuth client: the browser comes back to a local server.
            val server = withContext(Dispatchers.IO) {
                runCatching { LoopbackServer() }.getOrNull()
            }
            if (server == null) {
                toast("Không mở được cổng localhost để nhận đăng nhập")
                return@launch
            }
            try {
                val redirectUri = server.redirectUri
                val url = GoogleOAuth.authUrl(clientId, redirectUri, verifier, state)
                val opened = runCatching {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.isSuccess
                if (!opened) {
                    toast("Không mở được trình duyệt")
                    return@launch
                }
                toast("Đăng nhập trong trình duyệt, app tự nhận kết quả")

                MonitorBus.log("Đang chờ Google trả về mã trên $redirectUri")
                val params = withContext(Dispatchers.IO) {
                    runCatching { server.awaitParams(300_000) }.getOrNull()
                }
                if (params == null) {
                    toast("Hết thời gian chờ đăng nhập Google")
                    return@launch
                }
                MonitorBus.log("Google tra ve: ${params.keys}")
                val error = params["error"]
                if (error != null) {
                    toast("Google từ chối: $error")
                    return@launch
                }
                if (params["state"] != state) {
                    toast("Phiên đăng nhập không hợp lệ, thử lại")
                    return@launch
                }
                val code = params["code"]
                if (code == null) {
                    toast("Google không trả về mã đăng nhập")
                    return@launch
                }

                MonitorBus.log("Đang đổi token từ Google")
                val tokens = GoogleOAuth.exchangeCode(
                    http, clientId, clientSecret, redirectUri, code, verifier
                )
                MonitorBus.log("Token: refresh=${tokens.refreshToken != null} err=${tokens.error}")
                val refresh = tokens.refreshToken
                if (refresh == null) {
                    toast("Đăng nhập thất bại: ${tokens.error}")
                    MonitorBus.log("YouTube sign-in failed: ${tokens.error}")
                    return@launch
                }
                repo.update { it.copy(ytRefreshToken = refresh) }
                toast("Đã kết nối YouTube")
                MonitorBus.log("YouTube account connected")
            } catch (e: Exception) {
                toast("Đăng nhập lỗi: ${e.message}")
                MonitorBus.log("YouTube sign-in error: ${e.message}")
            } finally {
                server.close()
            }
        }
    }

    // ------------------------------------------------------------ permissions

    private fun openOverlaySettings() {
        val intent = Intent(
            SystemSettings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        runCatching { startActivity(intent) }
    }

    private fun openBatterySettings() {
        val pm = getSystemService(PowerManager::class.java)
        if (pm != null && !pm.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(
                SystemSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(intent) }.onFailure { openBatterySettingsList() }
        } else {
            openBatterySettingsList()
        }
    }

    private fun openBatterySettingsList() {
        runCatching { startActivity(Intent(SystemSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }

    // ------------------------------------------------------------------ ADB

    private val pairingPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { startAdbPairingNow() }

    /** Starts the notice that finds the pairing port and asks for the 6-digit code. */
    private fun startAdbPairing() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pairingPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        startAdbPairingNow()
    }

    private fun startAdbPairingNow() {
        tcuongdz.neko.record.service.AdbPairingService.start(this)
        toast("Mở mã ghép đôi trong Tùy chọn nhà phát triển")
    }

    private fun pairAdbWireless(port: Int, code: String) {
        lifecycleScope.launch {
            val result = NekoAdb.pairWireless(this@MainActivity, port, code)
            result.onSuccess {
                toast("Ghép đôi ADB thành công")
                MonitorBus.log("Đã ghép đôi Wireless debugging")
            }.onFailure {
                toast("Ghép đôi thất bại: ${it.message}")
                MonitorBus.log("Ghép đôi ADB thất bại: ${it.message}")
            }
        }
    }

    private fun connectAdb(host: String, port: Int) {
        lifecycleScope.launch {
            val result = NekoAdb.connect(this@MainActivity, host, port)
            result.onSuccess {
                toast("Đã kết nối ADB")
                MonitorBus.log("Đã kết nối ADB tới $host:$port")
            }.onFailure {
                toast("Kết nối thất bại: ${it.message}")
                MonitorBus.log("Kết nối ADB thất bại: ${it.message}")
            }
        }
    }

    private fun testAdb() {
        lifecycleScope.launch {
            val connected = NekoAdb.autoConnect(this@MainActivity)
            if (!connected) {
                toast("Chưa kết nối được ADB")
                return@launch
            }
            val result = NekoAdb.shell(this@MainActivity, "echo ok")
            result.onSuccess { out ->
                toast("ADB OK: ${out.trim()}")
            }.onFailure {
                toast("Lệnh thử thất bại: ${it.message}")
            }
        }
    }

    private fun canLaunchFromBackground(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || SystemSettings.canDrawOverlays(this)

    private fun toast(text: String) {
        val fx = tcuongdz.neko.record.ui.CuteFxHost.controller
        if (fx != null) {
            fx.toast(text)
            return
        }
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    companion object {
        /** Opens the app on one of the five tabs (0..4). */
        const val EXTRA_TAB = "extra_tab"

        /** Starts the TikTok monitor right after the activity resumes. */
        const val EXTRA_AUTO_START = "extra_auto_start"
        const val EXTRA_REGRANT = "extra_regrant"
    }
}
