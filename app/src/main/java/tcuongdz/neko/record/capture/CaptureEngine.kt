package tcuongdz.neko.record.capture

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.media.ImageReader
import android.media.MediaCodecInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.Surface
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.audio.InternalAudioSource
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.sources.audio.MixAudioSource
import com.pedro.encoder.input.sources.audio.NoAudioSource
import com.pedro.encoder.input.sources.video.ScreenSource
import com.pedro.library.base.recording.RecordController
import com.pedro.library.generic.GenericStream
import com.pedro.library.util.Mpeg2TsMuxerRecordController
import com.pedro.encoder.input.gl.render.filters.`object`.ImageFilterRender
import com.pedro.encoder.utils.gl.TranslateTo
import com.pedro.library.view.TakePhotoCallback
import tcuongdz.neko.record.data.AudioSource as AudioMode
import tcuongdz.neko.record.data.Orientation
import tcuongdz.neko.record.data.Settings
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * One encoder pipeline: screen -> H264/AAC -> RTMP and/or MP4 file.
 *
 * The system gives one capture token per consent and the token expires about
 * 5 minutes after it is created. This class calls [activate] right after the
 * consent, so the token is used at once. A small preview surface keeps the
 * MediaProjection session alive while the app waits for a TikTok live. The
 * encoder itself only runs during a live ([startCapture] / [stopCapture]).
 */
class CaptureEngine(
    private val context: Context,
    private val onLog: (String) -> Unit,
    private val onConnected: () -> Unit,
    private val onConnectionFailed: (String) -> Unit,
    private val onProjectionStopped: () -> Unit = {}
) {

    private var stream: GenericStream? = null
    private var projection: MediaProjection? = null
    private var previewReader: ImageReader? = null
    private var previewSurface: Surface? = null

    @Volatile
    var lastBitrateKbps: Int = 0
        private set

    /** True while the screen projection session is alive. */
    @Volatile
    var running: Boolean = false
        private set

    private val mainHandler = Handler(Looper.getMainLooper())

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            onLog("Hệ thống dừng quyền quay màn hình (Android ${Build.VERSION.SDK_INT}, đang ${if (stream?.isRecording == true || stream?.isStreaming == true) "quay" else "chờ"})")
            running = false
            onProjectionStopped()
        }
    }

    // ---- automatic reconnect while streaming ----
    @Volatile private var wantStream = false
    @Volatile private var reconnecting = false
    private var streamEndpoint: String? = null
    private var retryDelayMs = 0L
    private var netCallback: ConnectivityManager.NetworkCallback? = null
    private var lastNet: Network? = null
    private var hadLoss = false
    private val retryRunnable = Runnable { reconnectNow() }

    private fun scheduleRetry() {
        mainHandler.removeCallbacks(retryRunnable)
        val d = retryDelayMs
        retryDelayMs = if (d == 0L) 1000L else minOf(d * 2, 5000L)
        mainHandler.postDelayed(retryRunnable, d)
    }

    private fun reconnectNow() {
        val gs = stream
        val ep = streamEndpoint
        if (!wantStream || gs == null || ep.isNullOrBlank()) return
        mainHandler.removeCallbacks(retryRunnable)
        reconnecting = true
        onLog("Mạng đổi hoặc rớt, đang kết nối lại luồng phát…")
        runCatching { gs.stopStream() }
        runCatching { gs.startStream(ep) }.onFailure {
            onLog("Kết nối lại thất bại: ${it.message}")
            reconnecting = false
            scheduleRetry()
        }
    }

    private fun watchNetwork() {
        if (netCallback != null) return
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val changed = hadLoss || (lastNet != null && lastNet != network)
                hadLoss = false
                lastNet = network
                if (changed && wantStream) mainHandler.post { retryDelayMs = 0L; reconnectNow() }
            }

            override fun onLost(network: Network) {
                if (network == lastNet) {
                    lastNet = null
                    hadLoss = true
                }
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(cb); netCallback = cb }
    }

    private fun unwatchNetwork() {
        val cb = netCallback ?: return
        netCallback = null
        lastNet = null
        hadLoss = false
        runCatching { context.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb) }
    }

    private val recordListener = object : RecordController.Listener {
        override fun onStatusChange(status: RecordController.Status) {
            onLog("Record: $status")
        }
    }

    private val connectChecker = object : ConnectChecker {
        override fun onConnectionStarted(url: String) {
            onLog("RTMP: connecting")
        }

        override fun onConnectionSuccess() {
            onLog("RTMP: connected")
            reconnecting = false
            retryDelayMs = 0L
            onConnected()
        }

        override fun onConnectionFailed(reason: String) {
            onLog("RTMP: failed ($reason)")
            onConnectionFailed(reason)
            if (wantStream) scheduleRetry()
        }

        override fun onNewBitrate(bitrate: Long) {
            lastBitrateKbps = (bitrate / 1000).toInt()
        }

        override fun onDisconnect() {
            onLog("RTMP: disconnected")
            if (wantStream && !reconnecting) scheduleRetry()
        }

        override fun onAuthError() {
            onLog("RTMP: auth error, check the stream key")
        }

        override fun onAuthSuccess() {
            onLog("RTMP: auth ok")
        }
    }

    /**
     * Uses the consent now and keeps a screen projection session alive until
     * [release] is called. Must run while the mediaProjection foreground service
     * is already running.
     */
    fun activate(resultCode: Int, data: Intent, settings: Settings): Boolean = onMainThread {
        releaseInternal()

        val manager = context.getSystemService(MediaProjectionManager::class.java)
        if (manager == null) {
            onLog("No MediaProjectionManager")
            return@onMainThread false
        }
        val mp = runCatching { manager.getMediaProjection(resultCode, data) }.getOrElse {
            onLog("getMediaProjection failed: ${it.message}")
            null
        } ?: return@onMainThread false

        projection = mp
        runCatching { mp.registerCallback(projectionCallback, mainHandler) }
            .onFailure { onLog("Cannot register the projection callback: ${it.message}") }

        if (!prepare(mp, settings)) {
            releaseInternal()
            return@onMainThread false
        }
        running = true
        true
    }

    private fun prepare(mp: MediaProjection, settings: Settings): Boolean {
        val q = settings.activeQuality
        val portrait = q.orientation == Orientation.PORTRAIT
        val longSide = maxOf(q.videoWidth, q.videoHeight)
        val shortSide = minOf(q.videoWidth, q.videoHeight)
        val rotation = if (portrait) 90 else 0
        val bitrate = q.bitrateKbps * 1000

        fun build(mode: AudioMode): GenericStream {
            val videoSource = ScreenSource(context, mp)
            val audioSource = when (mode) {
                AudioMode.NONE -> NoAudioSource()
                AudioMode.MIC -> MicrophoneSource()
                AudioMode.INTERNAL -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    InternalAudioSource(mp)
                } else {
                    MicrophoneSource()
                }
                AudioMode.SYSTEM_AND_MIC -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MixAudioSource(mp)
                } else {
                    MicrophoneSource()
                }
            }
            return GenericStream(context, connectChecker, videoSource, audioSource).also {
                // MPEG-TS has no index at the end, so a recording cut by a dead
                // battery stays playable. It is converted to MP4 afterwards.
                it.setRecordController(Mpeg2TsMuxerRecordController())
            }
        }

        fun prepareVideo(gs: GenericStream): Boolean = runCatching {
            gs.prepareVideo(
                width = longSide,
                height = shortSide,
                bitrate = bitrate,
                fps = q.fps,
                iFrameInterval = q.keyframeSeconds.coerceAtLeast(1),
                rotation = rotation,
                profile = MediaCodecInfo.CodecProfileLevel.AVCProfileHigh,
                level = MediaCodecInfo.CodecProfileLevel.AVCLevel41
            )
        }.getOrElse {
            onLog("Video encoder refused ${q.videoWidth}x${q.videoHeight}@${q.fps}: ${it.message}")
            false
        }

        var gs = build(q.audioSource)
        if (!prepareVideo(gs)) {
            gs.release()
            return false
        }

        if (q.audioSource != AudioMode.NONE) {
            val audioOk = runCatching {
                gs.prepareAudio(
                    bitrate = 128 * 1024,
                    // 48 kHz is the native rate of the system mixer, so no resampling crackle.
                    sampleRate = 48000,
                    isStereo = true,
                    // Echo canceler and noise suppressor distort the game/live sound.
                    echoCanceler = false,
                    noiseSuppressor = false
                )
            }.getOrElse {
                onLog("prepareAudio failed: ${it.message}")
                false
            }
            if (!audioOk) {
                onLog("Audio is off (source ${q.audioSource})")
                gs.release()
                gs = build(AudioMode.NONE)
                if (!prepareVideo(gs)) {
                    gs.release()
                    return false
                }
            }
        }

        // A tiny preview surface activates the projection without encoding.
        // MediaProjection only produces a frame when the screen changes, so the
        // encoder forces frames only during a live (see startCapture).
        val reader = ImageReader.newInstance(PREVIEW_SIZE, PREVIEW_SIZE, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener({ r ->
            runCatching { r.acquireLatestImage()?.close() }
        }, mainHandler)
        val surface = reader.surface
        val previewOk = runCatching {
            gs.startPreview(surface, PREVIEW_SIZE, PREVIEW_SIZE)
            true
        }.getOrElse {
            onLog("startPreview failed: ${it.message}")
            false
        }
        if (!previewOk) {
            runCatching { reader.close() }
            gs.release()
            return false
        }

        previewReader = reader
        previewSurface = surface
        stream = gs
        return true
    }

    /**
     * Starts the encoder for one live. The projection was already created in
     * [activate], so the system does not ask for consent again.
     *
     * @param endpoint full RTMP url with the key, or null to only record a file.
     * @return the recorded file path when recording, else null.
     */
    fun startCapture(settings: Settings, endpoint: String?): String? = onMainThread {
        val gs = stream
        if (gs == null) {
            onLog("Screen capture is not active")
            return@onMainThread null
        }

        val wantRecord = settings.saveRecording
        if (endpoint.isNullOrBlank() && !wantRecord) {
            onLog("Nothing to do: no stream url and recording is off")
            return@onMainThread null
        }

        var recordPath: String? = null
        if (wantRecord) {
            val path = newRecordFile().absolutePath
            val started = runCatching {
                gs.startRecord(path, null, recordListener)
                true
            }.getOrElse {
                onLog("Cannot start recording: ${it.message}")
                false
            }
            if (started) {
                recordPath = path
                onLog("Recording to ${File(path).name} (crash-safe .ts, converted to MP4 when the live ends)")
            }
        }

        if (!endpoint.isNullOrBlank()) {
            streamEndpoint = endpoint
            wantStream = true
            retryDelayMs = 0L
            reconnecting = false
            watchNetwork()
            runCatching { gs.startStream(endpoint) }
                .onSuccess { onLog("Streaming to ${endpoint.substringBeforeLast('/')}/***") }
                .onFailure { onLog("Cannot start the stream: ${it.message}") }
        }

        // MediaProjection only emits frames when the screen changes. Force the
        // selected fps so the stream and the MP4 keep a steady frame rate.
        runCatching { gs.getGlInterface().setForceRender(true, settings.activeQuality.fps.coerceIn(1, 60)) }

        covered = false
        paused = false
        logoStep = 0 // bottom-left first
        applyOverlays(gs, settings)
        startLogoJumps()

        running = true
        recordPath
    }

    /** Stops the stream and the file for one live, but keeps the projection alive. */
    fun stopCapture() = onMainThread {
        wantStream = false
        mainHandler.removeCallbacks(retryRunnable)
        unwatchNetwork()
        val gs = stream ?: return@onMainThread
        runCatching { gs.stopStream() }
        runCatching { if (gs.isRecording) gs.stopRecord() }
        clearOverlays(gs)
        runCatching { gs.getGlInterface().setForceRender(false) }
        lastBitrateKbps = 0
        running = true
    }

    /** Grabs the picture that goes to the encoder. Used for text detection. */
    fun takePhoto(onFrame: (Bitmap?) -> Unit) {
        val gs = stream
        if (gs == null) {
            onFrame(null)
            return
        }
        runCatching {
            gs.getGlInterface().takePhoto(object : TakePhotoCallback {
                override fun onTakePhoto(bitmap: Bitmap?) = onFrame(bitmap)
            })
        }.onFailure { onFrame(null) }
    }

    fun setBitrate(kbps: Int) {
        mainHandler.post {
            val gs = stream ?: return@post
            val safe = kbps.coerceAtLeast(200)
            runCatching { gs.setVideoBitrateOnFly(safe * 1000) }
                .onFailure { onLog("Cannot change bitrate: ${it.message}") }
        }
    }

    /** Ends the projection session. Call it when the monitor stops. */
    fun release() {
        onMainThread { releaseInternal() }
    }

    private fun releaseInternal() {
        wantStream = false
        mainHandler.removeCallbacks(retryRunnable)
        unwatchNetwork()
        stream?.let { clearOverlays(it) }
        val gs = stream
        stream = null
        running = false
        lastBitrateKbps = 0

        if (gs != null) {
            runCatching { gs.stopStream() }
            runCatching { if (gs.isRecording) gs.stopRecord() }
            runCatching { gs.stopPreview() }
            runCatching { gs.release() }
        }

        runCatching { previewReader?.close() }
        previewReader = null
        runCatching { previewSurface?.release() }
        previewSurface = null

        val mp = projection
        projection = null
        if (mp != null) {
            runCatching { mp.unregisterCallback(projectionCallback) }
            runCatching { mp.stop() }
        }
    }

    /** Runs [block] on the main thread and waits for it, unless already there. */
    private fun <T> onMainThread(block: () -> T): T {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        var result: T? = null
        var error: Throwable? = null
        val latch = CountDownLatch(1)
        mainHandler.post {
            try {
                result = block()
            } catch (t: Throwable) {
                error = t
            } finally {
                latch.countDown()
            }
        }
        latch.await(15, TimeUnit.SECONDS)
        error?.let { throw it }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun newRecordFile(): File {
        // On Android 11+ we can only write to the shared Movies folder when the
        // user has granted "All files access" (MANAGE_EXTERNAL_STORAGE). With that
        // permission the file is saved straight to /storage/emulated/0/Movies/NekoRecord
        // and stays accessible after a crash. Otherwise fall back to the app-private
        // folder and copy the file out when the live ends.
        val canWriteShared = Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
            Environment.isExternalStorageManager()
        val dir = if (canWriteShared) {
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "NekoRecord")
        } else {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
            File(base, "NekoRecord")
        }
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "live_${System.currentTimeMillis()}.ts")
    }

    // ------------------------------------------------------------ logo

    private var logoFilter: ImageFilterRender? = null
    private var logoStep = 0
    private val corners = arrayOf(
        TranslateTo.BOTTOM_LEFT, TranslateTo.BOTTOM_RIGHT,
        TranslateTo.TOP_RIGHT, TranslateTo.TOP_LEFT
    )

    private val logoTick = object : Runnable {
        override fun run() {
            val f = logoFilter ?: return
            // The logo is always on screen. It jumps straight to the next corner.
            logoStep = (logoStep + 1) % corners.size
            runCatching { f.setPosition(corners[logoStep]) }
            mainHandler.postDelayed(this, LOGO_STAY_MS)
        }
    }

    // ------------------------------------------------------------ overlays

    private var covered = false
    private var paused = false

    /** Hides the screen from viewers. The phone itself keeps working as usual. */
    fun setCovered(cover: Boolean, settings: Settings): Boolean = onMainThread {
        val gs = stream ?: return@onMainThread false
        covered = cover
        applyOverlays(gs, settings)
    }

    /**
     * Pauses one live. The MP4 skips the paused part. A stream cannot stop
     * sending, so viewers see the cover picture and hear nothing.
     */
    fun setPaused(pause: Boolean, settings: Settings): Boolean = onMainThread {
        val gs = stream ?: return@onMainThread false
        paused = pause
        runCatching {
            if (gs.isRecording) {
                if (pause) gs.pauseRecord() else gs.resumeRecord()
            }
            setMuted(gs, pause)
        }.onFailure {
            onLog("Tạm dừng lỗi: ${it.message}")
            return@onMainThread false
        }
        applyOverlays(gs, settings)
        true
    }

    private fun setMuted(gs: GenericStream, mute: Boolean) {
        when (val source = gs.audioSource) {
            is MicrophoneSource -> if (mute) source.mute() else source.unMute()
            is InternalAudioSource -> if (mute) source.mute() else source.unMute()
            is MixAudioSource -> if (mute) source.mute() else source.unMute()
            else -> Unit
        }
    }

    /**
     * Draws into every frame, so the MP4 and the stream both have it. The cover
     * goes first, so the logo always stays on top.
     */
    private fun applyOverlays(gs: GenericStream, settings: Settings): Boolean {
        val q = settings.activeQuality
        val portrait = q.orientation == Orientation.PORTRAIT
        val frameW = if (portrait) minOf(q.videoWidth, q.videoHeight) else maxOf(q.videoWidth, q.videoHeight)
        val frameH = if (portrait) maxOf(q.videoWidth, q.videoHeight) else minOf(q.videoWidth, q.videoHeight)

        logoFilter = null
        runCatching { gs.getGlInterface().clearFilters() }

        var ok = true
        if (covered || paused) {
            ok = runCatching {
                val picture = CoverImage.render(context, frameW, frameH)
                val filter = ImageFilterRender()
                gs.getGlInterface().addFilter(filter)
                filter.setImage(picture)
                filter.setScale(100f, 100f)
                filter.setPosition(TranslateTo.TOP_LEFT)
                filter.alpha = 1f
            }.onFailure { onLog("Che màn hình: lỗi (${it.message})") }.isSuccess
        }
        addLogo(gs, frameW, frameH)
        return ok
    }

    private fun addLogo(gs: GenericStream, frameW: Int, frameH: Int) {
        val bmp = runCatching {
            context.assets.open("watermark.png").use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
        if (bmp == null) {
            onLog("Logo: không tìm thấy watermark.png")
            return
        }
        runCatching {
            // Width = 30% of the short side; height keeps the logo aspect.
            val widthPx = minOf(frameW, frameH) * LOGO_WIDTH_RATIO
            val heightPx = widthPx * bmp.height / bmp.width
            val percentX = widthPx / frameW * 100f
            val percentY = heightPx / frameH * 100f

            val filter = ImageFilterRender()
            gs.getGlInterface().addFilter(filter)
            filter.setImage(bmp)
            filter.setScale(percentX, percentY)
            filter.setPosition(corners[logoStep])
            filter.alpha = 1f
            logoFilter = filter
        }.onFailure {
            onLog("Logo: không bật được (${it.message})")
            logoFilter = null
        }
    }

    private fun startLogoJumps() {
        mainHandler.removeCallbacks(logoTick)
        mainHandler.postDelayed(logoTick, LOGO_STAY_MS)
    }

    private fun clearOverlays(gs: GenericStream) {
        mainHandler.removeCallbacks(logoTick)
        logoFilter = null
        runCatching { gs.getGlInterface().clearFilters() }
        if (paused) runCatching { setMuted(gs, false) }
        covered = false
        paused = false
    }

    private companion object {
        const val LOGO_STAY_MS = 4_000L
        const val LOGO_WIDTH_RATIO = 0.30f
        const val PREVIEW_SIZE = 64
    }
}
