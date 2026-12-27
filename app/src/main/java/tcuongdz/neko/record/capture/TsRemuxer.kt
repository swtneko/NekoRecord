package tcuongdz.neko.record.capture

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

/**
 * Converts the crash-safe MPEG-TS recording into a normal MP4 without
 * re-encoding. A .ts file cut by a dead battery is still readable, so this also
 * rescues recordings that were interrupted.
 */
object TsRemuxer {
    /** @return the MP4 file, or null when the .ts could not be converted. */
    fun toMp4(ts: File, out: File = File(ts.parentFile, ts.nameWithoutExtension + ".mp4")): File? {
        if (!ts.exists() || ts.length() < 4096) return null
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        return try {
            extractor.setDataSource(ts.absolutePath)
            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val map = HashMap<Int, Int>()
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    map[i] = muxer.addTrack(format)
                    extractor.selectTrack(i)
                }
            }
            if (map.isEmpty()) return null
            muxer.start()
            started = true

            val buffer = ByteBuffer.allocate(2 * 1024 * 1024)
            val info = MediaCodec.BufferInfo()
            var firstUs = -1L
            var samples = 0
            while (true) {
                buffer.clear()
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                val track = map[extractor.sampleTrackIndex]
                val time = extractor.sampleTime
                if (track != null && time >= 0) {
                    if (firstUs < 0) firstUs = time
                    info.set(0, size, (time - firstUs).coerceAtLeast(0), extractor.sampleFlags)
                    muxer.writeSampleData(track, buffer, info)
                    samples++
                }
                extractor.advance()
            }
            muxer.stop()
            muxer.release()
            muxer = null
            if (samples == 0) {
                out.delete()
                null
            } else {
                out
            }
        } catch (t: Throwable) {
            runCatching { if (started) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { out.delete() }
            null
        } finally {
            runCatching { extractor.release() }
        }
    }
}
