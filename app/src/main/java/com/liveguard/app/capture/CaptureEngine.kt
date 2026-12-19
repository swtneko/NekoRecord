package com.liveguard.app.capture

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodecInfo
import android.os.Environment
import com.liveguard.app.data.AudioSource
import com.liveguard.app.data.Settings
import com.pedro.common.ConnectChecker
import com.pedro.library.rtmp.RtmpDisplay
import com.pedro.library.view.TakePhotoCallback
import java.io.File

/**
 * One encoder pipeline: screen -> H264/AAC -> RTMP and/or MP4 file.
 *
 * RootEncoder makes the MediaProjection from the consent result, so this class
 * must get that result (resultCode + data). The system allows one capture
 * session per consent, so a new live needs a new consent.
 */
class CaptureEngine(
    private val context: Context,
    private val onLog: (String) -> Unit,
    private val onConnected: () -> Unit,
    private val onConnectionFailed: (String) -> Unit
) {

    private var display: RtmpDisplay? = null
    private var targetStream = false

    @Volatile
    var lastBitrateKbps: Int = 0
        private set

    @Volatile
    var running: Boolean = false
        private set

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
    fun start(resultCode: Int, data: Intent, settings: Settings, endpoint: String?): String? {
        stop()

        val wantedRecord = settings.saveRecording
        if (endpoint.isNullOrBlank() && !wantedRecord) {
            onLog("Nothing to do: no stream url and recording is off")
            return null
        }

        val rotation = 90 // portrait
        val bitrate = settings.bitrateKbps * 1000
        val dpi = context.resources.displayMetrics.densityDpi

        val rtmp = RtmpDisplay(context, true, connectChecker)
        return try {
            rtmp.setIntentResult(resultCode, data)

            val videoOk = rtmp.prepareVideo(
                settings.videoWidth,
                settings.videoHeight,
                settings.fps,
                bitrate,
                rotation,
                dpi,
                MediaCodecInfo.CodecProfileLevel.AVCProfileHigh,
                MediaCodecInfo.CodecProfileLevel.AVCLevel41,
                settings.keyframeSeconds.coerceAtLeast(1)
            )
            if (!videoOk) {
                onLog("Video encoder refused ${settings.videoWidth}x${settings.videoHeight}@${settings.fps}")
                return null
            }

            val audioOk = when (settings.audioSource) {
                AudioSource.NONE -> false
                AudioSource.MIC -> rtmp.prepareAudio(128 * 1024, 44100, true, false, false)
                AudioSource.INTERNAL -> runCatching { rtmp.prepareInternalAudio(128 * 1024, 44100, true) }
                    .getOrElse {
                        onLog("Internal audio not available, using the microphone")
                        rtmp.prepareAudio(128 * 1024, 44100, true, false, false)
                    }
            }
            if (!audioOk) onLog("Audio is off")

            var recordPath: String? = null
            if (wantedRecord) {
                recordPath = newRecordFile().absolutePath
                rtmp.startRecord(recordPath)
                onLog("Recording to $recordPath")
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
            onLog("Capture start failed: ${t.message}")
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
        val rtmp = display ?: return
        val safe = kbps.coerceAtLeast(200)
        runCatching { rtmp.setVideoBitrateOnFly(safe * 1000) }
            .onFailure { onLog("Cannot change bitrate: ${it.message}") }
    }

    fun stop() {
        val rtmp = display ?: return
        runCatching { rtmp.stopStream() }
        runCatching { if (rtmp.isRecording) rtmp.stopRecord() }
        runCatching { rtmp.stopStream() }
        display = null
        targetStream = false
        running = false
        lastBitrateKbps = 0
    }

    private fun newRecordFile(): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        val out = File(dir, "LiveGuard")
        if (!out.exists()) out.mkdirs()
        return File(out, "live_${System.currentTimeMillis()}.mp4")
    }
}
