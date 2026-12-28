package tcuongdz.neko.record.service

import android.app.Notification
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
                    onStopRequest = { startService(MonitorService.stopIntent(this@RemoteService)) },
                    onDimToggle = { startService(MonitorService.toggleDimIntent(this@RemoteService)) },
                    log = { MonitorBus.log(it) }
                )
                if (srv.start()) server = srv
            }
        }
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
