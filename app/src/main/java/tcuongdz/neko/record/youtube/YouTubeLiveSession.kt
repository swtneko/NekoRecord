package tcuongdz.neko.record.youtube

import tcuongdz.neko.record.data.Settings

/**
 * One TikTok live -> one YouTube broadcast.
 * prepare() makes (or reuses) the stream and the broadcast and links them.
 *
 * The broadcast id is persisted by the caller so that after a crash/restart the
 * app can reuse the old broadcast instead of creating a new one. Before reusing,
 * the old broadcast's status is checked: if it is still usable (not completed,
 * revoked or deleted) it is recovered and used again; otherwise a new broadcast
 * is created.
 */
class YouTubeLiveSession(
    private val api: YouTubeApi,
    private val log: (String) -> Unit,
    private val loadBroadcastId: () -> String? = { null },
    private val saveBroadcastId: (String?) -> Unit = {},
    private val loadStreamId: () -> String? = { null },
    private val saveStreamId: (String?) -> Unit = {}
) {
    private var broadcastId: String? = loadBroadcastId()
    private var boundStreamId: String? = loadStreamId()

    private val terminalStatuses = setOf("complete", "revoked", "deleted", "rejected")

    private fun youtubeResolution(s: Settings): String {
        val h = s.streamQuality.videoHeight
        return when {
            h >= 2160 -> "2160p"
            h >= 1440 -> "1440p"
            h >= 1080 -> "1080p"
            h >= 720 -> "720p"
            h >= 480 -> "480p"
            else -> "240p"
        }
    }

    private fun youtubeFrameRate(s: Settings): String {
        return if (s.streamQuality.fps >= 60) "60fps" else "30fps"
    }

    suspend fun prepare(s: Settings): StreamInfo? {
        // Dung do phan giai va fps cua livestream de YouTube khong bi giam chat luong.
        val stream = api.ensureStream(
            s.ytStreamName.ifBlank { "nekorecord" },
            youtubeResolution(s),
            youtubeFrameRate(s)
        ) ?: return null

        // Decide whether the saved broadcast can still be used. Always read the saved
        // id again: it may have been kept from the last run (stop, then start again).
        broadcastId = loadBroadcastId() ?: broadcastId
        boundStreamId = loadStreamId() ?: boundStreamId
        var id = broadcastId
        if (!id.isNullOrBlank()) {
            val status = api.broadcastLifeCycleStatus(id)
            log("YouTube: saved broadcast $id status=${status ?: "unknown"}")
            if (status == null || status in terminalStatuses) {
                log("YouTube: saved broadcast is gone or finished, creating a new one")
                id = null
                broadcastId = null
                boundStreamId = null
                saveBroadcastId(null)
                saveStreamId(null)
            }
        }

        if (id.isNullOrBlank()) {
            val created = api.createBroadcast(s) ?: return null
            id = created
            broadcastId = id
            boundStreamId = stream.streamId
            saveBroadcastId(id)
            saveStreamId(stream.streamId)
            if (!api.bind(id, stream.streamId)) {
                log("YouTube: cannot bind the stream to the broadcast")
                // Keep the id saved? Binding failed, so this broadcast is not usable.
                broadcastId = null
                boundStreamId = null
                saveBroadcastId(null)
                saveStreamId(null)
                return null
            }
        } else {
            // Reuse: bind again only if the stream changed.
            if (boundStreamId != stream.streamId) {
                val ok = api.bind(id, stream.streamId)
                if (ok) {
                    boundStreamId = stream.streamId
                    saveStreamId(stream.streamId)
                } else {
                    log("YouTube: cannot rebind the saved broadcast, creating a new one")
                    val created = api.createBroadcast(s) ?: return null
                    id = created
                    broadcastId = id
                    boundStreamId = stream.streamId
                    saveBroadcastId(id)
                    saveStreamId(stream.streamId)
                    if (!api.bind(id, stream.streamId)) {
                        log("YouTube: cannot bind the stream to the broadcast")
                        broadcastId = null
                        boundStreamId = null
                        saveBroadcastId(null)
                        saveStreamId(null)
                        return null
                    }
                }
            }
            broadcastId = id
        }

        if (stream.ingestionAddress.isBlank() || stream.streamKey.isBlank()) {
            log("YouTube: stream has no ingestion address or key")
            return null
        }
        log("YouTube: ready, rtmp ${stream.ingestionAddress}/****")
        return stream
    }

    /** Needed only when auto-start is off. Skips the transition if already live. */
    suspend fun goLive() {
        val id = broadcastId ?: return
        val status = api.broadcastLifeCycleStatus(id)
        if (status == "live") {
            log("YouTube: broadcast is already live")
            return
        }
        api.transition(id, "live")
    }

    /** Always closes the broadcast when auto-stop is on. */
    suspend fun finish(s: Settings) {
        val id = broadcastId ?: return
        if (s.ytAutoStop) {
            api.transition(id, "complete")
            broadcastId = null
            boundStreamId = null
            saveBroadcastId(null)
            saveStreamId(null)
        } else {
            // Not closed on purpose: the next start fetches its status and keeps using it.
            log("YouTube: giữ broadcast $id để dùng lại")
        }
    }
}
