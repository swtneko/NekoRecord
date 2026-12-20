package tcuongdz.neko.record.youtube

import tcuongdz.neko.record.data.Settings

/**
 * One TikTok live -> one YouTube broadcast.
 * prepare() makes the stream and the broadcast and links them.
 */
class YouTubeLiveSession(
    private val api: YouTubeApi,
    private val log: (String) -> Unit
) {
    private var broadcastId: String? = null

    suspend fun prepare(s: Settings): StreamInfo? {
        val stream = api.ensureStream(
            s.ytStreamName.ifBlank { "nekorecord" },
            s.ytResolution,
            s.ytFrameRate
        ) ?: return null

        val id = api.createBroadcast(s) ?: return null
        broadcastId = id
        if (!api.bind(id, stream.streamId)) return null

        if (stream.ingestionAddress.isBlank() || stream.streamKey.isBlank()) {
            log("YouTube: stream has no ingestion address or key")
            return null
        }
        log("YouTube: ready, rtmp ${stream.ingestionAddress}/****")
        return stream
    }

    /** Needed only when auto-start is off. */
    suspend fun goLive() {
        val id = broadcastId ?: return
        api.transition(id, "live")
    }

    /** Always closes the broadcast when auto-stop is on. */
    suspend fun finish(s: Settings) {
        val id = broadcastId ?: return
        broadcastId = null
        if (s.ytAutoStop) api.transition(id, "complete")
    }
}
