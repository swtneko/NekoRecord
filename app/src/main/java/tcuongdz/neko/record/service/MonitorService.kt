package tcuongdz.neko.record.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.ConnectivityManager
import android.net.Uri
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.core.content.IntentCompat
import tcuongdz.neko.record.App
import tcuongdz.neko.record.R
import tcuongdz.neko.record.capture.AdaptiveBitrate
import tcuongdz.neko.record.capture.CaptureEngine
import tcuongdz.neko.record.capture.ScreenTextDetector
import tcuongdz.neko.record.capture.TsRemuxer
import tcuongdz.neko.record.data.EndDetectMode
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.data.SettingsRepository
import tcuongdz.neko.record.data.StreamMode
import tcuongdz.neko.record.power.RebootController
import tcuongdz.neko.record.power.ScreenDimmer
import tcuongdz.neko.record.tiktok.LiveStatus
import tcuongdz.neko.record.tiktok.TikTokLiveChecker
import tcuongdz.neko.record.ui.MainActivity
import tcuongdz.neko.record.ui.WakeActivity
import tcuongdz.neko.record.youtube.YouTubeApi
import tcuongdz.neko.record.youtube.YouTubeLiveSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * The engine: poll TikTok, open the live, start the capture, watch for the end,
 * then optionally restart the phone.
 */
class MonitorService : Service() {

    private lateinit var repo: SettingsRepository
    private lateinit var http: OkHttpClient
    private lateinit var ytApi: YouTubeApi
    private lateinit var ytSession: YouTubeLiveSession
    private val checker by lazy { TikTokLiveChecker(http) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loopJob: Job? = null
    private var uiJob: Job? = null
    private var sampleJob: Job? = null

    private var engine: CaptureEngine? = null
    private var detector: ScreenTextDetector? = null
    private var adaptive: AdaptiveBitrate? = null

    @Volatile private var projectionAlive = false
    private var lastOpenedRoomId: String? = null
    private var lastOpenedAt = 0L
    @Volatile private var projectionNoticeShown = false
    private var recordedFile: File? = null
    private var liveRoomId: String? = null

    private var wakeLock: PowerManager.WakeLock? = null

    private val markerHits = AtomicInteger(0)
    @Volatile private var textDetectionOn = false
    @Volatile private var streaming = false

    override fun onCreate() {
        super.onCreate()
        repo = SettingsRepository(this)
        http = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
        ytApi = YouTubeApi(http, { repo.current }, ::log)
        ytSession = YouTubeLiveSession(
            ytApi,
            ::log,
            loadBroadcastId = { repo.getString(SettingsRepository.YT_BROADCAST_ID) },
            saveBroadcastId = { repo.putString(SettingsRepository.YT_BROADCAST_ID, it) },
            loadStreamId = { repo.getString(SettingsRepository.YT_BROADCAST_STREAM_ID) },
            saveStreamId = { repo.putString(SettingsRepository.YT_BROADCAST_STREAM_ID, it) }
        )
        observeState()
        observeRemote()
        recoverLeftoverRecordings()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            // The system restarted the process. The screen capture consent and
            // the projection are gone, so there is nothing usable to keep.
            startAsForeground("Restarted")
            MonitorBus.setRunning(true)
            acquireWakeLock()
            projectionAlive = false
            log("Service restarted by the system; the screen capture session is gone")
            startLoop()
            return START_STICKY
        }

        when (intent.action) {
            ACTION_STOP -> {
                log("Stop requested")
                if (projectionAlive && engine != null) stopMonitoringKeepConsent() else shutdown()
                return if (projectionAlive) START_STICKY else START_NOT_STICKY
            }

            ACTION_REVOKE -> {
                log("Đã tắt quyền quay màn hình")
                shutdown()
                return START_NOT_STICKY
            }

            ACTION_TEST -> {
                startAsForeground("Đang kiểm tra quay màn hình")
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val data = IntentCompat.getParcelableExtra(intent, EXTRA_RESULT_DATA, Intent::class.java)
                if (resultCode == 0 || data == null) {
                    log("Screen capture test: no consent result")
                    shutdown()
                } else {
                    runCaptureTest(resultCode, data)
                }
                return START_NOT_STICKY
            }

            ACTION_GRANT -> {
                // Only keeps the screen capture consent. Monitoring starts later, with Start.
                startAsForeground("Đã có quyền quay màn hình")
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val data = IntentCompat.getParcelableExtra(intent, EXTRA_RESULT_DATA, Intent::class.java)
                if (resultCode == 0 || data == null) {
                    if (!MonitorBus.state.value.running) shutdown()
                    return START_NOT_STICKY
                }
                if (MonitorBus.state.value.capturing && projectionAlive) {
                    log("Đang quay live, bỏ qua yêu cầu cấp quyền mới")
                } else {
                    activateCapture(resultCode, data, repo.current, idle = !MonitorBus.state.value.running)
                }
                return START_STICKY
            }

            ACTION_TOGGLE_DIM -> {
                val nowDimmed = ScreenDimmer.toggle(applicationContext)
                log(if (nowDimmed) "Đã giảm sáng màn hình" else "Đã bật sáng màn hình")
                MonitorBus.log(if (nowDimmed) "Đã giảm sáng màn hình" else "Đã bật sáng màn hình")
                return START_STICKY
            }

            ACTION_TOGGLE_PAUSE -> {
                val pause = !MonitorBus.state.value.paused
                if (MonitorBus.state.value.capturing && engine?.setPaused(pause, repo.current) == true) {
                    MonitorBus.setPaused(pause)
                    log(if (pause) "Đã tạm dừng" else "Đã tiếp tục")
                } else {
                    log("Không tạm dừng/tiếp tục được")
                }
                return START_STICKY
            }

            ACTION_TOGGLE_COVER -> {
                val cover = !MonitorBus.state.value.covered
                if (MonitorBus.state.value.capturing && engine?.setCovered(cover, repo.current) == true) {
                    MonitorBus.setCovered(cover)
                    log(if (cover) "Đã che màn hình với người xem" else "Đã bỏ che màn hình")
                } else {
                    log("Không che được màn hình")
                }
                return START_STICKY
            }

            ACTION_START -> {
                startAsForeground("Starting")
                MonitorBus.setRunning(true)
                acquireWakeLock()

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val data = IntentCompat.getParcelableExtra(intent, EXTRA_RESULT_DATA, Intent::class.java)
                if (resultCode != 0 && data != null) {
                    if (MonitorBus.state.value.capturing && projectionAlive) {
                        log("Đang quay live, bỏ qua yêu cầu cấp quyền mới")
                    } else {
                        activateCapture(resultCode, data, repo.current)
                    }
                } else {
                    if (!projectionAlive) {
                        log("No screen capture consent")
                        MonitorBus.setProjection(false)
                    } else {
                        MonitorBus.setPhase(Phase.WAITING, "Đang chờ live")
                    }
                }

                startLoop()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopEverything()
        scope.cancel()
        super.onDestroy()
    }

    // ------------------------------------------------------------------ loop

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = scope.launch { runLoop() }
    }

    private suspend fun runLoop() = coroutineScope {
        var liveRun = false
        var offlineCount = 0
        var markerCount = 0

        while (isActive) {
            if (!projectionAlive && !liveRun) {
                // Do not shut down: keep waiting so the person can grant the
                // screen capture again (a new account, or a live that came back).
                if (!projectionNoticeShown) {
                    projectionNoticeShown = true
                    log("Quyền quay màn hình không còn. Mở app (hoặc chạm thông báo) để cấp lại, app vẫn chờ.")
                }
                MonitorBus.setProjection(false)
                MonitorBus.setPhase(Phase.WAITING, "Mất quyền quay màn hình · chạm để cấp lại")
                delay(3000)
                continue
            }
            projectionNoticeShown = false

            val s = repo.current

            if (s.tiktokUser.isBlank()) {
                MonitorBus.setPhase(Phase.WAITING, "Chưa nhập tên tài khoản TikTok")
                delay(3000)
                continue
            }

            if (!liveRun) {
                MonitorBus.setPhase(Phase.WAITING, "Đang chờ @${s.tiktokUser} lên live")
                val status = runCatching { checker.check(s.tiktokUser) }
                    .getOrElse {
                        log("TikTok check failed: ${it.message}")
                        LiveStatus(false, reason = it.message)
                    }

                if (status.isLive) {
                    log("Live found: room=${status.roomId ?: "?"} title=${status.title ?: "-"}")
                    liveRun = true
                    offlineCount = 0
                    markerCount = 0
                    markerHits.set(0)
                    runCatching { beginLive(status, s) }
                        .onFailure { log("Live start failed: ${it.message}") }
                } else if (status.reason != null) {
                    log("Not live (${status.reason})")
                }
                delay(s.pollSeconds.coerceAtLeast(5) * 1000L)
                continue
            }

            // ---- the live should be running: look for its end ----
            if (!projectionAlive) {
                log("Quyền quay màn hình bị hệ thống dừng, kết thúc live")
                liveRun = false
                runCatching { endLive(s) }.onFailure { log("Live stop failed: ${it.message}") }
                continue
            }

            if (s.endMode == EndDetectMode.SCREEN_TEXT && textDetectionOn) {
                val hits = markerHits.getAndSet(0)
                if (hits > 0) {
                    markerCount++
                    log("End marker $markerCount/${s.endChecks}")
                    MonitorBus.setPhase(Phase.LIVE, "Đang live · dấu hiệu kết thúc $markerCount/${s.endChecks}")
                } else {
                    markerCount = 0
                }
                if (markerCount >= s.endChecks.coerceAtLeast(1)) {
                    liveRun = false
                    runCatching { endLive(s) }.onFailure { log("Live stop failed: ${it.message}") }
                    continue
                }
                delay(s.endCheckIntervalSeconds.coerceAtLeast(1) * 1000L)
            } else {
                val status = runCatching { checker.check(s.tiktokUser) }
                    .getOrElse { LiveStatus(false, reason = it.message) }
                if (status.isLive) {
                    offlineCount = 0
                    MonitorBus.setPhase(Phase.LIVE, "Đang live")
                } else if (!status.confirmed) {
                    // Network trouble or a blocked answer is not proof that the live ended.
                    log("Không kiểm tra được (${status.reason ?: "lỗi mạng"}), giữ nguyên trạng thái live")
                } else {
                    offlineCount++
                    log("Offline check $offlineCount/${s.endChecks} (${status.reason ?: "offline"})")
                    MonitorBus.setPhase(Phase.LIVE, "Đang live · offline $offlineCount/${s.endChecks}")
                }
                if (offlineCount >= s.endChecks.coerceAtLeast(1)) {
                    liveRun = false
                    runCatching { endLive(s) }.onFailure { log("Live stop failed: ${it.message}") }
                    continue
                }
                delay(s.pollSeconds.coerceAtLeast(5) * 1000L)
            }
        }
    }

    // --------------------------------------------------------------- live on

    private fun activateCapture(resultCode: Int, data: Intent, s: Settings, idle: Boolean = false) {
        engine?.release()
        engine = null
        projectionAlive = false

        val capture = CaptureEngine(
            context = applicationContext,
            onLog = ::log,
            onConnected = {
                streaming = true
                val current = repo.current
                if (current.streamMode == StreamMode.YOUTUBE && !current.ytAutoStart) {
                    scope.launch { ytSession.goLive() }
                }
            },
            onConnectionFailed = { reason ->
                streaming = false
                log("Stream dropped: $reason")
            },
            onProjectionStopped = {
                projectionAlive = false
                MonitorBus.setProjection(false)
                // Granted but not monitoring: nothing left to keep alive.
                if (!MonitorBus.state.value.running) shutdown()
            }
        )

        if (capture.activate(resultCode, data, s)) {
            engine = capture
            projectionAlive = true
            MonitorBus.setProjection(true)
            log("Screen capture session is ready and stays active while waiting for a live")
        } else {
            capture.release()
            MonitorBus.setProjection(false)
            log("Cannot start the screen capture session. Press Dung then Bat dau again.")
        }
        if (idle) {
            if (projectionAlive) {
                MonitorBus.setPhase(Phase.IDLE, "Đã có quyền quay màn hình · bấm Bắt đầu để theo dõi")
                log("Đã có quyền quay màn hình, chưa theo dõi. Bấm Bắt đầu khi sẵn sàng")
            } else {
                shutdown()
            }
        }
    }

    private suspend fun beginLive(status: LiveStatus, s: Settings) {
        liveRoomId = status.roomId
        MonitorBus.setPhase(Phase.OPENING, "Đã thấy live, đang mở TikTok")

        // Same room as the one opened a moment ago: TikTok is already showing it, so do
        // not open it again (that would restart the room every minute or two).
        val now = android.os.SystemClock.elapsedRealtime()
        val sameRoom = status.roomId != null && status.roomId == lastOpenedRoomId &&
            now - lastOpenedAt < 30 * 60 * 1000L
        if (sameRoom) {
            log("Cùng phòng live vừa mở, không mở lại TikTok")
        } else {
            runCatching {
                startActivity(WakeActivity.intent(this, s.tiktokUser, status.roomId, s.openInTikTokApp))
            }.onFailure { log("Cannot wake the screen: ${it.message}") }
            lastOpenedRoomId = status.roomId
            lastOpenedAt = now
            delay(2500)
        }

        var endpoint: String? = null
        when (s.streamMode) {
            StreamMode.SCREEN_RECORD -> Unit
            StreamMode.CUSTOM_RTMP -> {
                endpoint = s.rtmpEndpoint.takeIf { it.isNotBlank() }
                if (endpoint == null) log("RTMP url is empty, the stream cannot start")
            }

            StreamMode.YOUTUBE -> {
                val stream = ytSession.prepare(s)
                if (stream == null) {
                    log("YouTube setup failed, only the local MP4 is recorded")
                } else {
                    endpoint = "${stream.ingestionAddress}/${stream.streamKey}"
                }
            }
        }

        val capture = engine
        if (capture == null || !projectionAlive) {
            log("No active screen capture session. Stop and start again.")
            MonitorBus.setPhase(Phase.LIVE, "Đang live · mất quyền quay màn hình")
            return
        }

        val sendEndpoint = if (s.streamMode == StreamMode.SCREEN_RECORD) null else endpoint
        val recordPath = capture.startCapture(s, sendEndpoint)
        recordedFile = recordPath?.let { File(it) }
        if (recordPath != null || sendEndpoint != null) MonitorBus.captureStarted()

        if (recordPath != null) log("Đang quay video: ${File(recordPath).name} (sẽ lưu vào Movies/NekoRecord khi kết thúc)")

        if (s.dimWhenPreparingLive) {
            runCatching { ScreenDimmer.dim(applicationContext, s.dimLevelPercent / 100f, s.dimColor.color.toInt()) }
                .onFailure { log("Giảm sáng thất bại: ${it.message}") }
        }

        if (s.dimWhileLive && !ScreenDimmer.isDimmed) {
            runCatching { ScreenDimmer.dim(applicationContext, s.dimLevelPercent / 100f, s.dimColor.color.toInt()) }
                .onFailure { log("Giảm sáng thất bại: ${it.message}") }
        }

        if (sendEndpoint != null) {
            adaptive = AdaptiveBitrate(
                minKbps = s.activeQuality.minBitrateKbps.coerceAtLeast(200),
                maxKbps = s.activeQuality.maxBitrateKbps.coerceAtLeast(s.activeQuality.bitrateKbps),
                targetKbps = s.activeQuality.bitrateKbps,
                onApply = { kbps -> engine?.setBitrate(kbps) },
                onLog = ::log
            )
            startSampling(s)
        }

        if (s.endMode == EndDetectMode.SCREEN_TEXT) {
            val textDetector = ScreenTextDetector(
                markers = s.markers,
                intervalMs = s.endCheckIntervalSeconds.coerceAtLeast(1) * 1000L,
                onMatch = { marker ->
                    markerHits.incrementAndGet()
                    log("Text on screen: \"$marker\"")
                },
                onLog = ::log
            )
            textDetector.start(scope) { onFrame -> capture.takePhoto(onFrame) }
            detector = textDetector
            textDetectionOn = true
        }

        MonitorBus.setPhase(Phase.LIVE, "Đang live")
    }

    private fun startSampling(s: Settings) {
        sampleJob?.cancel()
        sampleJob = scope.launch {
            while (isActive) {
                delay(5000)
                val capture = engine ?: continue
                if (!capture.running) continue
                val actual = capture.lastBitrateKbps
                MonitorBus.setBitrate(actual)
                if (s.activeQuality.adaptiveBitrate && streaming) {
                    adaptive?.sample(actual, linkDownKbps())
                }
            }
        }
    }

    // -------------------------------------------------------------- live off

    private suspend fun endLive(s: Settings) {
        MonitorBus.setPhase(Phase.ENDING, "Đang dừng")
        sampleJob?.cancel()
        sampleJob = null
        adaptive = null

        detector?.stop()
        detector = null
        textDetectionOn = false
        markerHits.set(0)

        engine?.stopCapture()
        streaming = false
        MonitorBus.captureStopped()

        runCatching { ScreenDimmer.restore(applicationContext) }

        val recorded = recordedFile
        recordedFile = null
        if (recorded != null && recorded.exists()) {
            // Give the encoder a moment to flush the last packets.
            delay(500)
            withContext(Dispatchers.IO) { finalizeRecording(recorded, s) }
        }

        if (s.streamMode == StreamMode.YOUTUBE) {
            runCatching { ytSession.finish(s) }
        }
        log("Live ended, capture and stream stopped")

        if (s.rebootAfterEnd) {
            MonitorBus.setPhase(Phase.REBOOT, "Khởi động lại sau ${s.rebootDelaySeconds}s")
            delay(s.rebootDelaySeconds.coerceAtLeast(0) * 1000L)
            val ok = RebootController.reboot(this, s.rebootMethod, ::log)
            if (!ok) log("Reboot did not start")
        }

        liveRoomId = null
        MonitorBus.setPhase(Phase.WAITING, "Đang chờ live tiếp theo")
        if (projectionAlive) {
            log("Sẵn sàng cho live tiếp theo, giữ nguyên quyền quay màn hình")
        } else {
            log("Quyền quay màn hình đã mất, cần bấm Dừng rồi Bắt đầu lại")
        }
    }

    // ------------------------------------------------------------ self test

    /**
     * Opens the screen projection for 4 seconds and closes it. The system shows its
     * screen-sharing notice during that time, so the user can see that the consent works.
     */
    private fun runCaptureTest(resultCode: Int, data: Intent) {
        scope.launch {
            val result = runCatching {
                val manager = getSystemService(MediaProjectionManager::class.java)
                    ?: error("no MediaProjectionManager")
                val projection = manager.getMediaProjection(resultCode, data)
                    ?: error("getMediaProjection returned null")
                val callback = object : MediaProjection.Callback() {
                    override fun onStop() {
                        log("Screen projection stopped by the system")
                    }
                }
                projection.registerCallback(callback, Handler(Looper.getMainLooper()))
                val size = 64
                val reader = ImageReader.newInstance(size, size, PixelFormat.RGBA_8888, 2)
                val display: VirtualDisplay? = projection.createVirtualDisplay(
                    "NekoRecordTest",
                    size,
                    size,
                    resources.displayMetrics.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    reader.surface,
                    null,
                    null
                )
                delay(4000)
                runCatching { display?.release() }
                runCatching { reader.close() }
                runCatching { projection.unregisterCallback(callback) }
                runCatching { projection.stop() }
                true
            }
            if (result.isSuccess) {
                log("Screen capture test OK: the projection opened and closed")
                MonitorBus.setPhase(Phase.IDLE, "Quyền quay màn hình hoạt động")
            } else {
                val reason = result.exceptionOrNull()?.message ?: "unknown"
                log("Screen capture test FAILED: $reason")
                MonitorBus.setPhase(Phase.IDLE, "Quyền quay màn hình lỗi: $reason")
            }
            shutdown()
        }
    }

    // ------------------------------------------------------------- plumbing

    private fun startAsForeground(text: String) {
        var type = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
        }
        val nm = getSystemService(NotificationManager::class.java)
        if (nm != null && !nm.areNotificationsEnabled()) {
            log("Notifications are OFF for NekoRecord: the system hides the running notice")
        }
        val notification = buildNotification(text)
        runCatching { ServiceCompat.startForeground(this, NOTIF_ID, notification, type) }
            .onSuccess { log("Foreground service is running (type=$type)") }
            .onFailure { error ->
                log("Foreground start failed: ${error.message}")
                // Try again with the screen capture type only.
                val captureOnly = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                } else {
                    0
                }
                runCatching { ServiceCompat.startForeground(this, NOTIF_ID, notification, captureOnly) }
                    .onSuccess { log("Foreground service is running (media projection only)") }
                    .onFailure { second -> log("Foreground start failed again: ${second.message}") }
            }
    }

    private fun buildNotification(text: String, regrant: Boolean = false): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        if (regrant) openIntent.putExtra(MainActivity.EXTRA_REGRANT, true)
        val open = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, MonitorService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleDim = PendingIntent.getService(
            this,
            2,
            Intent(this, MonitorService::class.java).setAction(ACTION_TOGGLE_DIM),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val logo = runCatching { BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_logo) }.getOrNull()
        return NotificationCompat.Builder(this, App.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setLargeIcon(logo)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentTitle("NekoRecord")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(!regrant)
            .setContentIntent(open)
            .addAction(0, "Stop", stop)
            .addAction(0, "Giảm/Bật sáng", toggleDim)
            .build()
    }

    private var remoteJob: Job? = null

    /** Runs the remote control server while the setting is on, and restarts it on a change. */
    private var screenLock: PowerManager.WakeLock? = null

    @Suppress("DEPRECATION")
    private fun applyKeepScreenOn(on: Boolean) {
        if (on) {
            if (screenLock?.isHeld == true) return
            val pm = getSystemService(PowerManager::class.java)
            val lock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "NekoRecord::screen"
            )
            lock.setReferenceCounted(false)
            runCatching { lock.acquire() }.onFailure { log("Không giữ được màn hình sáng: ${it.message}") }
            screenLock = lock
        } else {
            runCatching { if (screenLock?.isHeld == true) screenLock?.release() }
            screenLock = null
        }
    }

    private fun observeRemote() {
        if (remoteJob?.isActive == true) return
        remoteJob = scope.launch {
            repo.state.collect { s ->
                applyKeepScreenOn(s.keepScreenOn)
            }
        }
    }

    private fun observeState() {
        if (uiJob?.isActive == true) return
        uiJob = scope.launch {
            var lastText = ""
            MonitorBus.state.collect { state ->
                val text = when (state.phase) {
                    Phase.IDLE -> "Idle"
                    Phase.WAITING -> state.details.ifBlank { "Waiting for the live" }
                    Phase.OPENING -> "Opening TikTok"
                    Phase.LIVE -> state.details.ifBlank { "Live" }
                    Phase.ENDING -> "Stopping"
                    Phase.REBOOT -> "Rebooting the phone"
                }
                if (text != lastText) {
                    lastText = text
                    runCatching {
                        val nm = getSystemService(android.app.NotificationManager::class.java)
                        val st = MonitorBus.state.value
                        nm.notify(NOTIF_ID, buildNotification(text, st.running && !st.hasProjection && st.phase == Phase.WAITING))
                    }
                }
            }
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java)
        // A partial wake lock keeps the CPU alive without forcing the screen on.
        val lock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "NekoRecord::monitor"
        )
        lock.setReferenceCounted(false)
        // Hold the lock until the monitor stops. A fixed timeout was too short
        // for long waits, and the system releases the lock if the process dies.
        runCatching { lock.acquire() }
            .onFailure { log("Cannot keep the screen on: ${it.message}") }
        wakeLock = lock
        log("CPU stays awake while the monitor runs")
    }

    private fun linkDownKbps(): Int {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return 0
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return 0
        return caps.linkDownstreamBandwidthKbps
    }

    // Manual process-stop cleanup may run without endLive(). Restore screen power
    // first so a previously powered-off display is not left off.
    private fun stopEverything() {
        applyKeepScreenOn(false)
        remoteJob?.cancel()
        remoteJob = null
        runCatching { ScreenDimmer.restore(applicationContext) }
        loopJob?.cancel()
        loopJob = null
        sampleJob?.cancel()
        sampleJob = null
        detector?.stop()
        detector = null
        textDetectionOn = false
        engine?.release()
        engine = null
        streaming = false
        projectionAlive = false
        MonitorBus.captureStopped()
        // Convert and save the recording without blocking the stop. If the
        // process dies first, recoverLeftoverRecordings() finishes it later.
        val recorded = recordedFile
        recordedFile = null
        if (recorded != null && recorded.exists()) {
            val s = repo.current
            finalizeScope.launch { finalizeRecording(recorded, s) }
        }
        // Restore dim if needed.
        runCatching { ScreenDimmer.restore(applicationContext) }
        MonitorBus.setProjection(false)
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    /** Stops watching but keeps the screen capture consent until the person turns it off. */
    private fun stopMonitoringKeepConsent() {
        loopJob?.cancel(); loopJob = null
        sampleJob?.cancel(); sampleJob = null
        adaptive = null
        detector?.stop(); detector = null
        textDetectionOn = false
        runCatching { engine?.stopCapture() }
        streaming = false
        MonitorBus.captureStopped()
        runCatching { ScreenDimmer.restore(applicationContext) }
        val recorded = recordedFile
        recordedFile = null
        if (recorded != null && recorded.exists()) {
            val s = repo.current
            finalizeScope.launch { finalizeRecording(recorded, s) }
        }
        liveRoomId = null
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        MonitorBus.setRunning(false)
        MonitorBus.setPhase(Phase.IDLE, "Đã có quyền quay màn hình · bấm Bắt đầu để theo dõi")
    }

    private fun shutdown() {
        stopEverything()
        MonitorBus.setPhase(Phase.IDLE, "")
        MonitorBus.setRunning(false)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /**
     * Turns a finished .ts recording into an MP4 and puts it in the chosen place.
     * If the conversion fails the .ts itself is kept so nothing is lost.
     */
    private fun finalizeRecording(file: File, s: Settings) {
        var source = file
        if (file.extension.equals("ts", ignoreCase = true)) {
            val mp4 = TsRemuxer.toMp4(file)
            if (mp4 != null) {
                file.delete()
                source = mp4
            } else {
                log("Không chuyển được sang MP4, giữ nguyên file .ts: ${file.name}")
            }
        }
        if (isSharedRecordingFile(source)) {
            log("Video đã lưu tại /storage/emulated/0/Movies/NekoRecord (${source.name})")
            return
        }
        val location = s.recordingLocationUri
        if (location.isNotBlank()) {
            runCatching { saveRecordingToLocation(source, Uri.parse(location)) }
                .onSuccess { log("Đã lưu video vào vị trí đã chọn") }
                .onFailure { log("Không lưu được vào vị trí đã chọn: ${it.message}") }
        } else {
            runCatching { saveRecordingToDefault(source) }
                .onSuccess { log("Đã lưu video vào /storage/emulated/0/Movies/NekoRecord") }
                .onFailure { log("Không lưu được vào thư mục mặc định: ${it.message}") }
        }
    }

    private fun saveRecordingToLocation(file: File, treeUri: Uri) {
        val tree = DocumentFile.fromTreeUri(this, treeUri)
            ?: error("Không mở được thư mục")
        val doc = tree.createFile(if (file.extension == "ts") "video/mp2t" else "video/mp4", file.name)
            ?: error("Không tạo được file trong thư mục")
        contentResolver.openOutputStream(doc.uri)?.use { out ->
            file.inputStream().use { it.copyTo(out) }
        } ?: error("Không mở được luồng ghi")
        file.delete()
    }

    private fun saveRecordingToDefault(file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Video.Media.MIME_TYPE, if (file.extension == "ts") "video/mp2t" else "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/NekoRecord")
            }
            val uri = contentResolver.insert(
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: error("Không tạo được file trong thư mục mặc định")
            contentResolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            } ?: error("Không mở được luồng ghi")
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "NekoRecord")
            if (!dir.exists()) dir.mkdirs()
            val out = File(dir, file.name)
            file.inputStream().use { input -> out.outputStream().use { input.copyTo(it) } }
        }
        file.delete()
    }

    private fun recoverLeftoverRecordings() {
        scope.launch(Dispatchers.IO) {
            val s = repo.current
            if (!s.saveRecording) return@launch
            val dirs = mutableListOf<File>()
            applicationContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                ?.let { dirs += File(it, "NekoRecord") }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()) {
                dirs += File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "NekoRecord")
            }
            val now = System.currentTimeMillis()
            for (dir in dirs) {
                if (!dir.exists()) continue
                val files = dir.listFiles { f ->
                    f.isFile && f.name.startsWith("live_") &&
                        // Skip anything still being written right now.
                        now - f.lastModified() > 60_000 &&
                        (f.extension.equals("ts", true) ||
                            (f.extension.equals("mp4", true) && !isSharedRecordingFile(f)))
                } ?: continue
                for (file in files) {
                    runCatching {
                        finalizeRecording(file, s)
                        log("Đã khôi phục video: ${file.name}")
                    }.onFailure { log("Không khôi phục được ${file.name}: ${it.message}") }
                }
            }
        }
    }

    private fun isSharedRecordingFile(file: File): Boolean {
        return runCatching {
            val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "NekoRecord")
            file.canonicalPath.startsWith(publicDir.canonicalPath)
        }.getOrDefault(false)
    }

    private fun log(message: String) {
        MonitorBus.log(message)
    }

    companion object {
        private val finalizeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        const val ACTION_START = "tcuongdz.neko.record.action.START"
        const val ACTION_STOP = "tcuongdz.neko.record.action.STOP"
        const val ACTION_TOGGLE_DIM = "tcuongdz.neko.record.action.TOGGLE_DIM"
        const val ACTION_TOGGLE_PAUSE = "tcuongdz.neko.record.action.TOGGLE_PAUSE"
        const val ACTION_TOGGLE_COVER = "tcuongdz.neko.record.action.TOGGLE_COVER"
        const val ACTION_REVOKE = "tcuongdz.neko.record.action.REVOKE"
        const val ACTION_GRANT = "tcuongdz.neko.record.action.GRANT"
        const val ACTION_TEST = "tcuongdz.neko.record.action.TEST"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val NOTIF_ID = 42

        fun startIntent(context: Context, resultCode: Int, data: Intent?): Intent =
            Intent(context, MonitorService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, data)

        fun stopIntent(context: Context): Intent =
            Intent(context, MonitorService::class.java).setAction(ACTION_STOP)

        fun toggleDimIntent(context: Context): Intent =
            Intent(context, MonitorService::class.java).setAction(ACTION_TOGGLE_DIM)

        fun revokeIntent(context: Context): Intent =
            Intent(context, MonitorService::class.java).setAction(ACTION_REVOKE)

        fun grantIntent(context: Context, resultCode: Int, data: Intent?): Intent =
            Intent(context, MonitorService::class.java)
                .setAction(ACTION_GRANT)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, data)

        fun testIntent(context: Context, resultCode: Int, data: Intent?): Intent =
            Intent(context, MonitorService::class.java)
                .setAction(ACTION_TEST)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, data)
    }
}
