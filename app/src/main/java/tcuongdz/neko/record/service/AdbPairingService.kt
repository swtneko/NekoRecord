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
import java.net.NetworkInterface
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
    private var connectDiscovery: NsdManager.DiscoveryListener? = null
    private var connectStarted = false
    private var connectDone = false

    private val timeout = Runnable {
        finishWith("Hết thời gian chờ mã ghép đôi. Bấm Ghép đôi lại rồi mở mã mới.", success = false)
    }

    private val connectTimeout = Runnable {
        stopConnectDiscovery()
        releaseMulticastLock()
        finishWith("Đã ghép đôi ADB. Bấm Kiểm tra ADB để kết nối lại.", success = true)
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
            ACTION_REFRESH -> {
                // The pairing dialog is open now: look for its port again, even the same one.
                pairingStarted = false
                lastFailedPort = 0
                lastFailedAt = 0L
                showForeground(searchingNotification("Đang tìm lại cổng ghép đôi… giữ hộp mã ghép đôi đang mở."))
                handler.removeCallbacks(timeout)
                handler.postDelayed(timeout, TIMEOUT_MS)
                handler.removeCallbacks(retry)
                handler.postDelayed(retry, RETRY_MS)
                beginDiscovery()
                MonitorBus.log("Tìm lại cổng ghép đôi theo yêu cầu")
                return START_NOT_STICKY
            }
            ACTION_CANCEL -> {
                finishWith("Đã huỷ ghép đôi ADB", success = false)
                return START_NOT_STICKY
            }
            ACTION_CODE -> {
                val port = intent.getIntExtra(EXTRA_PORT, 0)
                val code = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_CODE)?.toString()?.trim().orEmpty()
                if (port <= 0 || code.isEmpty()) {
                    postReplyNotification(port)
                    return START_NOT_STICKY
                }
                pairingStarted = true
                handler.removeCallbacks(retry)
                stopDiscovery()
                showForeground(searchingNotification("Đang ghép đôi bằng mã $code…"))
                pair(port, code)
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
        stopConnectDiscovery()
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
                handler.post { queueResolve(manager, info) }
            }

            override fun onServiceLost(info: NsdServiceInfo) = Unit
        }
        discovery = listener
        runCatching { manager.discoverServices(PAIRING_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
            .onFailure { finishWith("Không bắt đầu được tìm cổng ghép đôi: ${it.message}", success = false) }
    }

    // NsdManager resolves only one service at a time: a second call fails with
    // "already active" and that used to drop the pairing service for good.
    private val resolveQueue = ArrayDeque<NsdServiceInfo>()
    private var resolving = false

    private fun queueResolve(manager: NsdManager, info: NsdServiceInfo) {
        if (pairingStarted) return
        resolveQueue.addLast(info)
        pumpResolve(manager)
    }

    private fun pumpResolve(manager: NsdManager) {
        if (resolving) return
        val next = resolveQueue.removeFirstOrNull() ?: return
        resolving = true
        val ok = runCatching {
            @Suppress("DEPRECATION")
            manager.resolveService(next, resolveListener)
        }.isSuccess
        if (!ok) {
            resolving = false
            handler.postDelayed({ pumpResolve(manager) }, 300)
        }
    }

    private fun resolveDone(retry: NsdServiceInfo? = null) {
        handler.post {
            resolving = false
            val m = nsd ?: return@post
            if (retry != null) handler.postDelayed({ queueResolve(m, retry) }, 400) else pumpResolve(m)
        }
    }

    private val resolveListener = object : NsdManager.ResolveListener {
        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
            MonitorBus.log("Tìm cổng ghép đôi: giải mã dịch vụ lỗi $errorCode, thử lại")
            resolveDone(info)
        }

        override fun onServiceResolved(info: NsdServiceInfo) {
            resolveDone()
            val port = info.port
            if (port <= 0 || pairingStarted) return
            // Do not offer a port again right after it failed: Android opens a
            // new port each time the pairing dialog opens, and a stale one
            // only wastes the code the user types.
            if (port == lastFailedPort && System.currentTimeMillis() - lastFailedAt < RETRY_SAME_PORT_MS) return
            // Like Shizuku: only accept a service that points at this phone.
            if (!isLocalHost(info.host?.hostAddress)) return
            handler.post { onPortFound(port) }
        }
    }

    /** True when [address] is one of this phone's own addresses. */
    private fun isLocalHost(raw: String?): Boolean {
        val address = raw?.substringBefore('%')
        if (address.isNullOrBlank() || address == "0.0.0.0") return false
        if (address == LOOPBACK || address == "::1") return true
        return runCatching {
            val mine = NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .mapNotNull { it.hostAddress?.substringBefore('%') }
            if (address in mine) return@runCatching true
            // Same IPv4 /24 as this phone: the pairing dialog on this very phone, even
            // when Android reports another address of the same Wi-Fi interface.
            val prefix = address.substringBeforeLast('.', "")
            prefix.isNotEmpty() && address.count { it == '.' } == 3 &&
                mine.any { it.count { c -> c == '.' } == 3 && it.substringBeforeLast('.') == prefix }
        }.getOrDefault(true)
    }

    private fun onPortFound(port: Int) {
        if (pairingStarted) return
        pairingStarted = true
        handler.removeCallbacks(retry)
        handler.removeCallbacks(timeout)
        stopDiscovery()
        postReplyNotification(port)
    }

    private fun stopDiscovery() {
        val listener = discovery ?: return
        discovery = null
        runCatching { nsd?.stopServiceDiscovery(listener) }
    }

    // ------------------------------------------------------------- connect

    /**
     * After pairing, waits for `_adb-tls-connect._tcp` and connects on
     * `127.0.0.1`, the same way Shizuku starts its ADB session.
     */
    private fun findConnectPort() {
        if (connectStarted) return
        connectStarted = true
        showForeground(searchingNotification("Đã ghép đôi. Đang tìm cổng kết nối ADB…"))
        val manager = nsd ?: (getSystemService(Context.NSD_SERVICE) as? NsdManager)?.also { nsd = it }
        if (manager == null) {
            finishWith("Đã ghép đôi ADB", success = true)
            return
        }
        acquireMulticastLock()
        handler.postDelayed(connectTimeout, CONNECT_TIMEOUT_MS)
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String?) = Unit
            override fun onDiscoveryStopped(serviceType: String?) = Unit
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            override fun onServiceLost(info: NsdServiceInfo) = Unit

            override fun onServiceFound(info: NsdServiceInfo) {
                if (!info.serviceType.orEmpty().contains(CONNECT_SERVICE)) return
                runCatching {
                    @Suppress("DEPRECATION")
                    manager.resolveService(info, connectResolveListener)
                }
            }
        }
        connectDiscovery = listener
        runCatching { manager.discoverServices(CONNECT_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private val connectResolveListener = object : NsdManager.ResolveListener {
        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit

        override fun onServiceResolved(info: NsdServiceInfo) {
            val port = info.port
            if (port <= 0 || !isLocalHost(info.host?.hostAddress) || connectDone) return
            connectDone = true
            handler.post {
                handler.removeCallbacks(connectTimeout)
                stopConnectDiscovery()
                connectLoopback(port)
            }
        }
    }

    private fun connectLoopback(port: Int) {
        scope.launch {
            val result = NekoAdb.connect(applicationContext, LOOPBACK, port)
            releaseMulticastLock()
            if (result.isSuccess) {
                MonitorBus.log("Đã kết nối ADB qua Wireless debugging (cổng $port)")
                handler.post { finishWith("Đã ghép đôi và kết nối ADB", success = true) }
                return@launch
            }
            val error = result.exceptionOrNull()?.message ?: "không rõ lỗi"
            MonitorBus.log("Kết nối ADB tại $LOOPBACK:$port thất bại: $error")
            val fallback = NekoAdb.autoConnect(applicationContext, 5_000)
            handler.post {
                finishWith(
                    if (fallback) "Đã ghép đôi và kết nối ADB"
                    else "Đã ghép đôi ADB. Chưa kết nối được: $error. Bấm Kiểm tra ADB để thử lại.",
                    success = true
                )
            }
        }
    }

    private fun stopConnectDiscovery() {
        val listener = connectDiscovery ?: return
        connectDiscovery = null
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

    private fun pair(port: Int, code: String) {
        scope.launch {
            val result = NekoAdb.pairWireless(applicationContext, port, code)
            if (result.isSuccess) {
                MonitorBus.log("Đã ghép đôi Wireless debugging (cổng $port), chờ cổng kết nối")
                handler.post { findConnectPort() }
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

    private fun refreshIntent(): PendingIntent = PendingIntent.getService(
        this,
        14,
        Intent(this, AdbPairingService::class.java).setAction(ACTION_REFRESH),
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
            .addAction(0, "Tìm lại cổng", refreshIntent())
            .addAction(0, "Dừng", cancelIntent())
            .build()
    }

    /** The notice the user replies to with the 6-digit code. */
    private fun postReplyNotification(port: Int) {
        val replyIntent = Intent(this, AdbPairingService::class.java).apply {
            action = ACTION_CODE
            putExtra(EXTRA_PORT, port)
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
            .addAction(0, "Tìm lại cổng", refreshIntent())
            .addAction(0, "Dừng", cancelIntent())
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
        const val ACTION_REFRESH = "tcuongdz.neko.record.action.ADB_PAIR_REFRESH"
        const val EXTRA_PORT = "extra_pair_port"
        const val KEY_CODE = "extra_pair_code"

        private const val PAIRING_SERVICE = "_adb-tls-pairing"
        private const val PAIRING_TYPE = "_adb-tls-pairing._tcp"
        private const val CONNECT_SERVICE = "_adb-tls-connect"
        private const val CONNECT_TYPE = "_adb-tls-connect._tcp"
        private const val LOOPBACK = "127.0.0.1"
        private const val NOTIF_ID = 4021
        private const val TIMEOUT_MS = 180_000L
        private const val RETRY_MS = 12_000L
        private const val RETRY_SAME_PORT_MS = 30_000L
        private const val CONNECT_TIMEOUT_MS = 20_000L

        /** Starts the notice and the mDNS search for the pairing port. */
        fun start(context: Context) {
            val intent = Intent(context, AdbPairingService::class.java).setAction(ACTION_START)
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { runCatching { context.startService(intent) } }
        }
    }
}
