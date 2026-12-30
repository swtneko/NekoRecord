package tcuongdz.neko.record.service

import android.app.Notification
import tcuongdz.neko.record.power.NekoAdb
import kotlinx.coroutines.Dispatchers
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import tcuongdz.neko.record.App
import tcuongdz.neko.record.R
import tcuongdz.neko.record.data.SettingsRepository
import tcuongdz.neko.record.remote.RemoteServer

/**
 * Keeps the remote control web server alive on its own, so another phone can
 * connect even when the monitor is not running (for example to start it or to
 * change the account before the first live).
 */
class RemoteService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repo: SettingsRepository
    private var server: RemoteServer? = null
    private var key: Triple<Boolean, Int, String>? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        repo = SettingsRepository(this)
        val n: Notification = NotificationCompat.Builder(this, App.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle("NekoRecord")
            .setContentText("Điều khiển từ xa đang bật")
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        runCatching { ServiceCompat.startForeground(this, 4711, n, type) }
        scope.launch {
            repo.state.collect { s ->
                val k = Triple(s.remoteEnabled && s.remoteToken.length >= 8, s.remotePort, s.remoteToken)
                if (k == key) return@collect
                key = k
                server?.stop()
                server = null
                if (!k.first) {
                    stopSelf()
                    return@collect
                }
                val srv = RemoteServer(
                    repo = repo,
                    port = s.remotePort,
                    token = s.remoteToken,
                    page = { assets.open("remote.html").bufferedReader().use { it.readText() } },
                    onAction = ::runAction,
                    onAdb = ::runAdb,
                    log = { MonitorBus.log(it) }
                )
                if (srv.start()) server = srv
            }
        }
    }

    private fun action(a: String) =
        startService(Intent(this, MonitorService::class.java).setAction(a))

    /** Asks for the screen capture consent on this phone. It needs one tap there. */
    private fun openGrant(): String {
        val intent = Intent(this, tcuongdz.neko.record.ui.MainActivity::class.java)
            .putExtra(tcuongdz.neko.record.ui.MainActivity.EXTRA_REGRANT, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        // Also post a heads-up notice in case Android blocks opening from the background.
        runCatching {
            val pi = PendingIntent.getActivity(
                this, 77, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(this, App.CHANNEL_ALERT)
                .setSmallIcon(R.drawable.ic_stat_guard)
                .setContentTitle("NekoRecord cần quyền quay màn hình")
                .setContentText("Chạm để mở hộp xin quyền, rồi bấm Bắt đầu ngay")
                .setContentIntent(pi).setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(pi, true)
                .build()
            getSystemService(android.app.NotificationManager::class.java).notify(4712, n)
        }
        runCatching { startActivity(intent) }
        return "Đã gửi yêu cầu. Trên máy quay hãy bấm 'Bắt đầu ngay' ở hộp xin quyền (Android bắt buộc chạm tại máy)."
    }

    private fun runAdb(o: org.json.JSONObject): String = kotlinx.coroutines.runBlocking(Dispatchers.IO) {
        val host = o.optString("host").trim()
        val port = o.optInt("port", 0)
        when (o.optString("op")) {
            "pair" -> {
                if (port <= 0 || o.optString("code").isBlank()) return@runBlocking "Nhập cổng ghép đôi và mã 6 số"
                NekoAdb.pairWireless(this@RemoteService, port, o.getString("code"), host.ifBlank { "127.0.0.1" })
                    .fold({ "Ghép đôi ADB thành công. Bấm Bắt đầu ADB." }, { "Ghép đôi thất bại: ${it.message}" })
            }
            "connect" -> {
                val h = host.ifBlank { "127.0.0.1" }
                val p = if (port > 0) port else 5555
                NekoAdb.connect(this@RemoteService, h, p)
                    .fold({ "Đã kết nối ADB tới $h:$p" }, { "Kết nối thất bại: ${it.message}" })
            }
            "auto" -> if (NekoAdb.autoConnect(this@RemoteService, 8_000)) "Đã kết nối ADB"
            else "Chưa kết nối được. Bật Gỡ lỗi qua mạng không dây và ghép đôi trước"
            "disconnect" -> { NekoAdb.disconnect(); "Đã ngắt ADB" }
            "test" -> NekoAdb.shell(this@RemoteService, "echo ok")
                .fold({ "ADB OK: ${it.trim()}" }, { "Lệnh thử thất bại: ${it.message}" })
            else -> "?"
        }
    }

    private fun runAction(name: String): String = when (name) {
        "stop" -> { startService(MonitorService.stopIntent(this)); "Đã dừng theo dõi" }
        "dim" -> { startService(MonitorService.toggleDimIntent(this)); "Đã đổi độ sáng" }
        "pause" -> { action(MonitorService.ACTION_TOGGLE_PAUSE); "Đã gửi lệnh tạm dừng/tiếp tục" }
        "cover" -> { action(MonitorService.ACTION_TOGGLE_COVER); "Đã gửi lệnh che màn hình" }
        "grant" -> openGrant()
        "revoke" -> { startService(MonitorService.revokeIntent(this)); "Đã tắt quyền quay màn hình" }
        "start" -> {
            val s = repo.current
            val st = MonitorBus.state.value
            when {
                st.running -> "Đang theo dõi rồi"
                s.tiktokUser.isBlank() -> "Chưa có tài khoản TikTok"
                st.hasProjection -> {
                    ContextCompat.startForegroundService(this, MonitorService.startIntent(this, 0, null))
                    "Đã bắt đầu theo dõi"
                }
                s.needCapture -> openGrant()
                else -> {
                    ContextCompat.startForegroundService(this, MonitorService.startIntent(this, 0, null))
                    "Đã bắt đầu theo dõi"
                }
            }
        }
        else -> "?"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        server?.stop()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, RemoteService::class.java))
            }
        }
    }
}
