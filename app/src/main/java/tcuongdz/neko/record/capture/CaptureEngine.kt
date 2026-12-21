package tcuongdz.neko.record.capture

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodecInfo
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import tcuongdz.neko.record.data.AudioSource
import tcuongdz.neko.record.data.Orientation
import tcuongdz.neko.record.data.Settings
import com.pedro.common.ConnectChecker
import com.pedro.library.rtmp.RtmpDisplay
import com.pedro.library.view.TakePhotoCallback
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * One encoder pipeline: screen -> H264/AAC -> RTMP and/or MP4 file.
 *
 * RootEncoder makes the MediaProjection from the consent result, so this class
 * must get that result (resultCode + data). The system allows one capture
 * session per consent, so a new live needs a new consent.
 *
 * RootEncoder needs a Looper thread, so every call into it runs on the main
 * thread even when the caller is a background coroutine.
 */
class CaptureEngine(
    private val context: Context,
    private val onLog: (String) -> Unit,
    private val onConnected: () -> Unit,
    private val onConnectionFailed: (String) -> Unit,
    private val onProjectionStopped: () -> Unit = {}
) {

    private var display: RtmpDisplay? = null
    private var targetStream = false

    @Volatile
    var lastBitrateKbps: Int = 0
        private set

    @Volatile
    var running: Boolean = false
        private set

    private val mainHandler = Handler(Looper.getMainLooper())

    private val connectChecker = object : ConnectChecker {
        override fun onConnectionStarted(url: String) {
            onLog("RTMP: connecting")
        }

        override fun onConnectionSuccess() {
            onLog("RTMP: connected")
            onConnected()
        }

        override fun onConnectionFailed(reason: String) {
            onLog("RTMP: failed ($reason)")
            onConnectionFailed(reason)
        }

        override fun onNewBitrate(bitrate: Long) {
            lastBitrateKbps = (bitrate / 1000).toInt()
        }

        override fun onDisconnect() {
            onLog("RTMP: disconnected")
        }

        override fun onAuthError() {
            onLog("RTMP: auth error, check the stream key")
        }

        override fun onAuthSuccess() {
            onLog("RTMP: auth ok")
        }
    }

    /**
     * @param endpoint full RTMP url with the key, or null to only record a file.
     * @return the recorded file path when recording, else null.
     */
    fun start(resultCode: Int, data: Intent, settings: Settings, endpoint: String?): String? =
        onMainThread {
            stopInternal()

            val wantedRecord = settings.saveRecording
            if (endpoint.isNullOrBlank() && !wantedRecord) {
                onLog("Nothing to do: no stream url and recording is off")
                return@onMainThread null
            }

            val q = settings.activeQuality
            val portrait = q.orientation == Orientation.PORTRAIT
            val longSide = maxOf(q.videoWidth, q.videoHeight)
            val shortSide = minOf(q.videoWidth, q.videoHeight)
            // RootEncoder takes the base size and swaps it when rotation is 90.
            // rotation = 90 gives a portrait frame, rotation = 0 a landscape frame.
            val rotation = if (portrait) 90 else 0
            val bitrate = q.bitrateKbps * 1000
            val dpi = context.resources.displayMetrics.densityDpi

            val rtmp = RtmpDisplay(context, true, connectChecker)
            try {
                rtmp.setIntentResult(resultCode, data)
                // Detect when the system stops the MediaProjection session (Android 14/15
                // revoke, screen lock, status bar chip, ...) so we can stop cleanly.
                rtmp.setMediaProjectionCallback(object : MediaProjection.Callback() {
                    override fun onStop() {
                        onLog("Hệ thống dừng quyền quay màn hình")
                        onProjectionStopped()
                    }
                })

                // Pass (long side, short side). With rotation 90 the encoder
                // makes short x long (portrait) with no squashing; with
                // rotation 0 it makes long x short (landscape).
                val videoOk = rtmp.prepareVideo(
                    longSide,
                    shortSide,
                    q.fps,
                    bitrate,
                    rotation,
                    dpi,
                    MediaCodecInfo.CodecProfileLevel.AVCProfileHigh,
                    MediaCodecInfo.CodecProfileLevel.AVCLevel41,
                    q.keyframeSeconds.coerceAtLeast(1)
                )
                if (!videoOk) {
                    onLog("Video encoder refused ${q.videoWidth}x${q.videoHeight}@${q.fps}")
                    return@onMainThread null
                }

                val audioOk = when (q.audioSource) {
                    AudioSource.NONE -> false
                    AudioSource.MIC -> rtmp.prepareAudio(128 * 1024, 44100, true, false, false)
                    AudioSource.INTERNAL -> runCatching { rtmp.prepareInternalAudio(128 * 1024, 44100, true) }
                        .getOrElse {
                            onLog("Internal audio not available, using the microphone")
                            rtmp.prepareAudio(128 * 1024, 44100, true, false, false)
                        }
                    AudioSource.SYSTEM_AND_MIC -> runCatching { rtmp.prepareInternalAudio(128 * 1024, 44100, true) }
                        .getOrElse {
                            onLog("System audio not available, using the microphone")
                            rtmp.prepareAudio(128 * 1024, 44100, true, false, false)
                        }
                }
                if (!audioOk) onLog("Audio is off")

                var recordPath: String? = null
                if (wantedRecord) {
                    recordPath = newRecordFile().absolutePath
                    rtmp.startRecord(recordPath)
                    onLog("Recording to ${File(recordPath).name} (temporary, will be moved to Movies/NekoRecord)")
                }

                if (!endpoint.isNullOrBlank()) {
                    rtmp.startStream(endpoint)
                    targetStream = true
                    onLog("Streaming to ${endpoint.substringBeforeLast('/')}/***")
                }

                display = rtmp
                running = true
                recordPath
            } catch (t: Throwable) {
                onLog("Capture start failed: ${t.message ?: t.javaClass.simpleName}")
                onLog("Capture stack: ${t.stackTrace.take(4).joinToString(" <- ") { it.toString() }}")
                runCatching { rtmp.stopStream() }
                runCatching { rtmp.stopRecord() }
                null
            }
        }

    /** Grabs the picture that goes to the encoder. Used for text detection. */
    fun takePhoto(onFrame: (Bitmap?) -> Unit) {
        val rtmp = display
        if (rtmp == null) {
            onFrame(null)
            return
        }
        runCatching {
            rtmp.glInterface.takePhoto(object : TakePhotoCallback {
                override fun onTakePhoto(bitmap: Bitmap?) = onFrame(bitmap)
            })
        }.onFailure { onFrame(null) }
    }

    fun setBitrate(kbps: Int) {
        mainHandler.post {
            val rtmp = display ?: return@post
            val safe = kbps.coerceAtLeast(200)
            runCatching { rtmp.setVideoBitrateOnFly(safe * 1000) }
                .onFailure { onLog("Cannot change bitrate: ${it.message}") }
        }
    }

    fun stop() {
        onMainThread { stopInternal() }
    }

    private fun stopInternal() {
        val rtmp = display ?: return
        display = null
        targetStream = false
        running = false
        lastBitrateKbps = 0
        runCatching { rtmp.stopStream() }
        runCatching { if (rtmp.isRecording) rtmp.stopRecord() }
        runCatching { rtmp.stopStream() }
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
        return File(dir, "live_${System.currentTimeMillis()}.mp4")
    }
}
