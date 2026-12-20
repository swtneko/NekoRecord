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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import tcuongdz.neko.record.data.AudioSource
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.data.SettingsRepository
import tcuongdz.neko.record.oauth.GoogleOAuth
import tcuongdz.neko.record.service.MonitorBus
import tcuongdz.neko.record.service.MonitorService
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private lateinit var repo: SettingsRepository
    private val http: OkHttpClient by lazy { OkHttpClient() }

    private val captureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                startMonitor(result.resultCode, result.data)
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

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            toast("Đã cấp quyền Shizuku")
        } else {
            toast("Shizuku từ chối quyền")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = SettingsRepository(this)
        runCatching { Shizuku.addRequestPermissionResultListener(shizukuListener) }
        enableEdgeToEdge()

        handleAuthRedirect(intent)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFFF2C55))) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val settings by repo.state.collectAsStateWithLifecycle()

                    NekoRecordApp(
                        settings = settings,
                        onUpdate = { block -> repo.update(block) },
                        onStart = { requestStart() },
                        onStop = { stopMonitor() },
                        onSignInYouTube = { signInYouTube() },
                        onOverlayPermission = { openOverlaySettings() },
                        onBatteryPermission = { openBatterySettings() },
                        onShizukuPermission = { requestShizuku() },
                        onGrantCapture = { askCaptureOnly() },
                        onTestCapture = { askCaptureTest() },
                        onNotificationSettings = { openNotificationSettings() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthRedirect(intent)
    }

    override fun onResume() {
        super.onResume()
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
        if (repo.current.audioSource != AudioSource.NONE) {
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
        if (MonitorBus.state.value.running) {
            toast("Đang chạy. Bấm Dừng rồi bấm Bắt đầu lại để cấp quyền mới.")
            return
        }
        val manager = getSystemService(MediaProjectionManager::class.java) ?: return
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

    private fun signInYouTube() {
        val s = repo.current
        if (s.ytClientId.isBlank() || s.ytClientSecret.isBlank()) {
            toast("Nhập Client ID và Client Secret trước")
            return
        }
        val verifier = GoogleOAuth.newVerifier()
        val state = GoogleOAuth.newState()
        repo.putString(SettingsRepository.OAUTH_VERIFIER, verifier)
        repo.putString(SettingsRepository.OAUTH_STATE, state)
        val url = GoogleOAuth.authUrl(s.ytClientId, verifier, state)
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure { toast("Không mở được trình duyệt") }
    }

    private fun handleAuthRedirect(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "tcuongdz.neko.record") return

        val error = data.getQueryParameter("error")
        if (error != null) {
            toast("Google từ chối: $error")
            return
        }
        val code = data.getQueryParameter("code") ?: return
        val state = data.getQueryParameter("state")
        val expectedState = repo.getString(SettingsRepository.OAUTH_STATE)
        if (state == null || state != expectedState) {
            toast("Phiên đăng nhập không hợp lệ, thử lại")
            return
        }
        val verifier = repo.getString(SettingsRepository.OAUTH_VERIFIER) ?: return
        val s = repo.current

        lifecycleScope.launch {
            val tokens = GoogleOAuth.exchangeCode(http, s.ytClientId, s.ytClientSecret, code, verifier)
            val refresh = tokens.refreshToken
            if (refresh == null) {
                toast("Đăng nhập thất bại: ${tokens.error}")
                MonitorBus.log("YouTube sign-in failed: ${tokens.error}")
                return@launch
            }
            repo.update { it.copy(ytRefreshToken = refresh) }
            toast("Đã kết nối YouTube")
            MonitorBus.log("YouTube account connected")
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

    private fun requestShizuku() {
        val ok = runCatching {
            if (!Shizuku.pingBinder()) {
                toast("Shizuku chưa chạy")
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast("Shizuku đã có quyền")
            } else {
                Shizuku.requestPermission(0)
            }
        }.getOrElse {
            toast("Shizuku không khả dụng: ${it.message}")
        }
    }

    private fun canLaunchFromBackground(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || SystemSettings.canDrawOverlays(this)

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}
