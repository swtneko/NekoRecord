@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package tcuongdz.neko.record.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.OverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Burns the NekoRecord logo into a finished MP4.
 *
 * The logo sits in one corner of the frame, jumps to the next corner at once
 * (no slide), and disappears for a moment between jumps. The order is
 * bottom-left, bottom-right, top-right, top-left, then again.
 *
 * It runs after the live ends, on the saved file, so the RTMP stream is not
 * touched. Audio is copied as it is; only the video is encoded again.
 */
object WatermarkProcessor {

    /** Milliseconds one cycle lasts: visible part + hidden part. */
    private const val CYCLE_MS = 5_500L
    private const val VISIBLE_MS = 4_000L

    /** Logo width as a share of the short side of the frame. */
    private const val LOGO_WIDTH_RATIO = 0.30f
    private const val MARGIN_RATIO = 0.03f

    private const val ASSET_NAME = "watermark.png"

    private enum class Corner { BOTTOM_LEFT, BOTTOM_RIGHT, TOP_RIGHT, TOP_LEFT }

    private class Source(val width: Int, val height: Int, val bitrate: Int, val durationMs: Long)

    /**
     * Writes a copy of [input] with the logo to [output].
     * @return null on success, otherwise the reason it failed.
     */
    suspend fun apply(
        context: Context,
        input: File,
        output: File,
        onProgress: (Int) -> Unit = {}
    ): String? {
        val logo = loadLogo(context) ?: return "không tìm thấy $ASSET_NAME"
        val src = readSource(input) ?: return "không đọc được thông tin video"

        val overlay = try {
            CornerOverlay(buildFrames(logo, src.width, src.height))
        } catch (t: Throwable) {
            logo.recycle()
            return "không tạo được ảnh logo (${t.message})"
        }
        logo.recycle()

        if (output.exists()) output.delete()

        val bitrate = if (src.bitrate > 0) src.bitrate else 4_000_000
        val result = withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<String?> { cont ->
                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder().setBitrate(bitrate).build()
                    )
                    .setEnableFallback(true)
                    .build()

                val transformer = Transformer.Builder(context)
                    .setLooper(Looper.getMainLooper())
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) cont.resume(null)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) cont.resume(exportException.message ?: "lỗi không rõ")
                        }
                    })
                    .build()

                val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(input)))
                    .setEffects(
                        Effects(
                            emptyList(),
                            listOf(OverlayEffect(ImmutableList.of(overlay)))
                        )
                    )
                    .build()

                cont.invokeOnCancellation {
                    // Runs on any thread, Transformer must be used on its looper.
                    android.os.Handler(Looper.getMainLooper()).post { runCatching { transformer.cancel() } }
                }

                runCatching { transformer.start(item, output.absolutePath) }
                    .onFailure { if (cont.isActive) cont.resume(it.message ?: "không bắt đầu được") }

                // Report progress while the export runs.
                android.os.Handler(Looper.getMainLooper()).post(object : Runnable {
                    private val holder = ProgressHolder()
                    private var last = -1
                    override fun run() {
                        if (!cont.isActive) return
                        val state = runCatching { transformer.getProgress(holder) }.getOrDefault(-1)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE && holder.progress != last) {
                            last = holder.progress
                            onProgress(last)
                        }
                        android.os.Handler(Looper.getMainLooper()).postDelayed(this, 1000)
                    }
                })
            }
        }

        if (result != null) {
            output.delete()
            return result
        }
        // Give the muxer a moment, then check the file really exists.
        delay(200)
        if (!output.exists() || output.length() < 1024) {
            output.delete()
            return "file đầu ra rỗng"
        }
        return null
    }

    // ------------------------------------------------------------ overlay

    /**
     * One full-frame transparent bitmap per corner, each with the logo drawn in
     * that corner. Media3 stretches a bitmap overlay over the whole frame by
     * default, so a frame-sized bitmap lands the logo exactly where it was drawn.
     * Changing the bitmap is the "jump"; alpha 0 is the "disappear".
     */
    private class CornerOverlay(private val frames: Map<Corner, Bitmap>) : BitmapOverlay() {

        private val order = listOf(
            Corner.BOTTOM_LEFT, Corner.BOTTOM_RIGHT, Corner.TOP_RIGHT, Corner.TOP_LEFT
        )

        private fun slot(presentationTimeUs: Long): Pair<Corner, Boolean> {
            val ms = presentationTimeUs / 1000L
            val cycle = (ms / CYCLE_MS).toInt()
            val visible = (ms % CYCLE_MS) < VISIBLE_MS
            return order[cycle % order.size] to visible
        }

        override fun getBitmap(presentationTimeUs: Long): Bitmap =
            frames.getValue(slot(presentationTimeUs).first)

        override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
            val visible = slot(presentationTimeUs).second
            return OverlaySettings.Builder()
                .setAlphaScale(if (visible) 1f else 0f)
                .build()
        }
    }

    private fun buildFrames(logo: Bitmap, frameW: Int, frameH: Int): Map<Corner, Bitmap> {
        val shortSide = minOf(frameW, frameH)
        val logoW = (shortSide * LOGO_WIDTH_RATIO).toInt().coerceAtLeast(64)
        val logoH = (logoW * logo.height / logo.width.toFloat()).toInt().coerceAtLeast(1)
        val margin = (shortSide * MARGIN_RATIO).toInt()
        val scaled = Bitmap.createScaledBitmap(logo, logoW, logoH, true)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

        val frames = LinkedHashMap<Corner, Bitmap>()
        for (corner in Corner.values()) {
            val left = when (corner) {
                Corner.BOTTOM_LEFT, Corner.TOP_LEFT -> margin
                else -> frameW - logoW - margin
            }
            val top = when (corner) {
                Corner.TOP_LEFT, Corner.TOP_RIGHT -> margin
                else -> frameH - logoH - margin
            }
            val bmp = Bitmap.createBitmap(frameW, frameH, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawBitmap(scaled, left.toFloat(), top.toFloat(), paint)
            frames[corner] = bmp
        }
        scaled.recycle()
        return frames
    }

    // ------------------------------------------------------------ helpers

    private fun loadLogo(context: Context): Bitmap? = runCatching {
        context.assets.open(ASSET_NAME).use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

    /** Frame size as the player shows it (rotation already applied). */
    private fun readSource(file: File): Source? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(file.absolutePath)
            fun num(key: Int) = mmr.extractMetadata(key)?.toLongOrNull() ?: 0L
            var w = num(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).toInt()
            var h = num(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).toInt()
            val rotation = num(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION).toInt()
            if (rotation == 90 || rotation == 270) {
                val t = w; w = h; h = t
            }
            if (w <= 0 || h <= 0) null
            else Source(
                w, h,
                num(MediaMetadataRetriever.METADATA_KEY_BITRATE).toInt(),
                num(MediaMetadataRetriever.METADATA_KEY_DURATION)
            )
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }
}
