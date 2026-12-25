package tcuongdz.neko.record.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import tcuongdz.neko.record.App
import tcuongdz.neko.record.R
import tcuongdz.neko.record.power.NekoAdb

/**
 * Pairs Wireless debugging without asking the user for the pairing port.
 *
 * Android publishes the pairing port over mDNS (`_adb-tls-pairing._tcp`) only
 * while the "Pair device with pairing code" dialog is open. This service
 * watches for that service, then turns its notice into a reply notification:
 * the user taps "Trả lời", types the 6-digit code shown on the phone, and the
 * app pairs with the port it found by itself.
 */
class AdbPairingService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var pairingStarted = false
    private var lastFailedPort = 0
    private var lastFailedAt = 0L

    private val timeout = Runnable {
        finishWith("Hết thời gian chờ mã ghép đôi. Bấm Ghép đôi lại rồi mở mã mới.", success = false)
    }

    private val retry = object : Runnable {
        override fun run() {
            if (pairingStarted) return
            // Android sometimes misses the first search; start it again.
            beginDiscovery()
            handler.postDelayed(this, RETRY_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                finishWith("Đã huỷ ghép đôi ADB", success = false)
                return START_NOT_STICKY
            }
            ACTION_CODE -> {
                val port = intent.getIntExtra(EXTRA_PORT, 0)
                val host = intent.getStringExtra(EXTRA_HOST).orEmpty()
                val code = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_CODE)?.toString()?.trim().orEmpty()
                if (port <= 0 || code.isEmpty()) {
                    postReplyNotification(port, host)
                    return START_NOT_STICKY
                }
                pairingStarted = true
                handler.removeCallbacks(retry)
                stopDiscovery()
                showForeground(searchingNotification("Đang ghép đôi bằng mã $code…"))
                pair(host, port, code)
                return START_NOT_STICKY
            }
        }
        showForeground(searchingNotification())
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, TIMEOUT_MS)
        handler.removeCallbacks(retry)
        handler.postDelayed(retry, RETRY_MS)
        beginDiscovery()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopDiscovery()
        releaseMulticastLock()
        scope.cancel()
        super.onDestroy()
    }

    // ------------------------------------------------------------- discovery

    /** Looks for the pairing server Android publishes while the code dialog is open. */
    private fun beginDiscovery() {
        if (pairingStarted) return
        val manager = getSystemService(Context.NSD_SERVICE) as? NsdManager ?: run {
            finishWith("Thiết bị này không hỗ trợ tìm cổng ghép đôi tự động.", success = false)
            return
        }
        stopDiscovery()
        nsd = manager
        acquireMulticastLock()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String?) = Unit
            override fun onDiscoveryStopped(serviceType: String?) = Unit
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                handler.post {
                    if (!pairingStarted) {
                        finishWith("Không tìm được cổng ghép đôi (lỗi $errorCode).", success = false)
                    }
                }
            }

            override fun onServiceFound(info: NsdServiceInfo) {
                if (!info.serviceType.orEmpty().contains(PAIRING_SERVICE)) return
                runCatching {
                    @Suppress("DEPRECATION")
                    manager.resolveService(info, resolveListener)
                }
            }

            override fun onServiceLost(info: NsdServiceInfo) = Unit
        }
        discovery = listener
        runCatching { manager.discoverServices(PAIRING_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
            .onFailure { finishWith("Không bắt đầu được tìm cổng ghép đôi: ${it.message}", success = false) }
    }

    private val resolveListener = object : NsdManager.ResolveListener {
        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit

        override fun onServiceResolved(info: NsdServiceInfo) {
            val port = info.port
            if (port <= 0 || pairingStarted) return
            // Do not offer a port again right after it failed: Android opens a
            // new port each time the pairing dialog opens, and a stale one
            // only wastes the code the user types.
            if (port == lastFailedPort && System.currentTimeMillis() - lastFailedAt < RETRY_SAME_PORT_MS) return
            val address = info.host?.hostAddress
                ?.takeIf { it.isNotBlank() && it != "0.0.0.0" }
                ?: LOOPBACK
            handler.post { onPortFound(address, port) }
        }
    }

    private fun onPortFound(host: String, port: Int) {
        if (pairingStarted) return
        pairingStarted = true
        handler.removeCallbacks(retry)
        handler.removeCallbacks(timeout)
        stopDiscovery()
        postReplyNotification(port, host)
    }

    private fun stopDiscovery() {
        val listener = discovery ?: return
        discovery = null
        runCatching { nsd?.stopServiceDiscovery(listener) }
    }

    private fun acquireMulticastLock() {
        if (multicastLock?.isHeld == true) return
        runCatching {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wifi?.createMulticastLock("nekorecord-adb-pairing")?.apply {
                setReferenceCounted(false)
                acquire()
                multicastLock = this
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching { if (multicastLock?.isHeld == true) multicastLock?.release() }
        multicastLock = null
    }

    // --------------------------------------------------------------- pairing

    private fun pair(host: String, port: Int, code: String) {
        scope.launch {
            val result = NekoAdb.pairWireless(applicationContext, port, code, host)
            if (result.isSuccess) {
                val connected = NekoAdb.autoConnect(applicationContext, 8_000)
                MonitorBus.log("Đã ghép đôi Wireless debugging (cổng $port, kết nối=$connected)")
                finishWith(
                    if (connected) "Đã ghép đôi và kết nối ADB" else "Đã ghép đôi ADB",
                    success = true
                )
            } else {
                val message = result.exceptionOrNull()?.message ?: "Ghép đôi thất bại"
                MonitorBus.log("Ghép đôi ADB thất bại (cổng $port): $message")
                handler.post { retryAfterFailure(port, message) }
            }
        }
    }

    /**
     * A failed attempt usually means the dialog was closed or reopened with a
     * new port, so look for the port again instead of stopping.
     */
    private fun retryAfterFailure(port: Int, reason: String) {
        lastFailedPort = port
        lastFailedAt = System.currentTimeMillis()
        pairingStarted = false
        handler.removeCallbacks(retry)
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, TIMEOUT_MS)
        handler.postDelayed(retry, RETRY_MS)
        showForeground(
            searchingNotification(
                "Ghép đôi thất bại: $reason. Mở lại mã ghép đôi trên màn hình, NekoRecord tự tìm cổng mới."
            )
        )
        MonitorBus.log("Đang tìm lại cổng ghép đôi sau lỗi: $reason")
        beginDiscovery()
    }

    // ---------------------------------------------------------- notifications

    private fun showForeground(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching { ServiceCompat.startForeground(this, NOTIF_ID, notification, type) }
            .onFailure {
                runCatching { ServiceCompat.startForeground(this, NOTIF_ID, notification, 0) }
            }
    }

    private fun cancelIntent(): PendingIntent = PendingIntent.getService(
        this,
        11,
        Intent(this, AdbPairingService::class.java).setAction(ACTION_CANCEL),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun openSettingsIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        12,
        Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun searchingNotification(extra: String? = null): Notification {
        val text = extra
            ?: "Mở Cài đặt > Tùy chọn nhà phát triển > Gỡ lỗi qua mạng không dây > Ghép đôi thiết bị bằng mã ghép đôi. NekoRecord tự tìm cổng."
        return NotificationCompat.Builder(this, App.CHANNEL_ADB_PAIRING)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle("Đang tìm cổng ghép đôi ADB")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openSettingsIntent())
            .addAction(0, "Huỷ", cancelIntent())
            .build()
    }

    /** The notice the user replies to with the 6-digit code. */
    private fun postReplyNotification(port: Int, host: String) {
        val replyIntent = Intent(this, AdbPairingService::class.java).apply {
            action = ACTION_CODE
            putExtra(EXTRA_PORT, port)
            putExtra(EXTRA_HOST, host)
        }
        val replyPending = PendingIntent.getService(
            this,
            13,
            replyIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val input = RemoteInput.Builder(KEY_CODE).setLabel("Mã ghép đôi 6 số").build()
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_stat_guard,
            "Nhập mã 6 số",
            replyPending
        )
            .addRemoteInput(input)
            .setAllowGeneratedReplies(false)
            .build()

        val text = "Tìm thấy cổng $port. Bấm Trả lời, nhập mã 6 số đang hiện trên màn hình."
        val notification = NotificationCompat.Builder(this, App.CHANNEL_ADB_PAIRING)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle("Nhập mã ghép đôi ADB")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openSettingsIntent())
            .addAction(replyAction)
            .addAction(0, "Huỷ", cancelIntent())
            .build()
        showForeground(notification)
    }

    private fun finishWith(message: String, success: Boolean) {
        pairingStarted = true
        handler.removeCallbacksAndMessages(null)
        stopDiscovery()
        releaseMulticastLock()

        val done = NotificationCompat.Builder(this, App.CHANNEL_ADB_PAIRING)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle("Ghép đôi ADB")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .build()
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        runCatching { NotificationManagerCompat.from(this).notify(NOTIF_ID, done) }
        MonitorBus.log(message)
        handler.postDelayed({ stopSelf() }, 500)
    }

    companion object {
        const val ACTION_START = "tcuongdz.neko.record.action.ADB_PAIR_START"
        const val ACTION_CODE = "tcuongdz.neko.record.action.ADB_PAIR_CODE"
        const val ACTION_CANCEL = "tcuongdz.neko.record.action.ADB_PAIR_CANCEL"
        const val EXTRA_PORT = "extra_pair_port"
        const val EXTRA_HOST = "extra_pair_host"
        const val KEY_CODE = "extra_pair_code"

        private const val PAIRING_SERVICE = "_adb-tls-pairing"
        private const val PAIRING_TYPE = "_adb-tls-pairing._tcp"
        private const val LOOPBACK = "127.0.0.1"
        private const val NOTIF_ID = 4021
        private const val TIMEOUT_MS = 180_000L
        private const val RETRY_MS = 12_000L
        private const val RETRY_SAME_PORT_MS = 30_000L

        /** Starts the notice and the mDNS search for the pairing port. */
        fun start(context: Context) {
            val intent = Intent(context, AdbPairingService::class.java).setAction(ACTION_START)
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { runCatching { context.startService(intent) } }
        }
    }
}
