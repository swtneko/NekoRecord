package tcuongdz.neko.record.youtube

import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.oauth.GoogleOAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class StreamInfo(
    val streamId: String,
    val ingestionAddress: String,
    val streamKey: String
)

/** Minimal YouTube Live API v3 client: streams, broadcasts, bind, transitions. */
class YouTubeApi(
    private val http: OkHttpClient,
    private val settings: () -> Settings,
    private val log: (String) -> Unit
) {

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private var accessToken: String? = null
    private var tokenValidUntil = 0L

    suspend fun token(forceRefresh: Boolean = false): String? {
        if (!forceRefresh && accessToken != null && System.currentTimeMillis() < tokenValidUntil) {
            return accessToken
        }
        val s = settings()
        val clientId = s.ytClientId.ifBlank { GoogleOAuth.DEFAULT_CLIENT_ID }
        val clientSecret = s.ytClientSecret.ifBlank { GoogleOAuth.DEFAULT_CLIENT_SECRET }
        if (clientId.isBlank() || s.ytRefreshToken.isBlank()) {
            log("YouTube: missing client id or sign-in")
            return null
        }
        val t = GoogleOAuth.refresh(http, clientId, clientSecret, s.ytRefreshToken)
        if (t.accessToken == null) {
            log("YouTube: token refresh failed: ${t.error}")
            return null
        }
        accessToken = t.accessToken
        tokenValidUntil = System.currentTimeMillis() + (t.expiresIn - 60) * 1000
        return accessToken
    }

    /** Finds a stream with this name, or makes one. */
    suspend fun ensureStream(name: String, resolution: String, frameRate: String): StreamInfo? {
        val list = request("GET", "https://www.googleapis.com/youtube/v3/liveStreams?part=id,snippet,cdn&mine=true&maxResults=50", null)
        list?.optJSONArray("items")?.let { items ->
            val found = findByName(items, name, resolution)
            if (found != null) {
                log("YouTube: reusing stream '$name'")
                return found
            }
        }

        val body = JSONObject()
            .put("snippet", JSONObject().put("title", name))
            .put(
                "cdn",
                JSONObject()
                    .put("frameRate", frameRate)
                    .put("ingestionType", "rtmp")
                    .put("resolution", resolution)
            )
        val created = request("POST", "https://www.googleapis.com/youtube/v3/liveStreams?part=snippet,cdn", body)
        val cdn = created?.optJSONObject("cdn")?.optJSONObject("ingestionInfo")
        if (created == null || cdn == null) {
            log("YouTube: cannot create stream '$name'")
            return null
        }
        log("YouTube: created stream '$name'")
        return StreamInfo(
            streamId = created.optString("id"),
            ingestionAddress = cdn.optString("ingestionAddress"),
            streamKey = cdn.optString("streamName")
        )
    }

    private fun findByName(items: JSONArray, name: String, resolution: String): StreamInfo? {
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val title = item.optJSONObject("snippet")?.optString("title").orEmpty()
            if (!title.equals(name, ignoreCase = true)) continue
            val cdnObj = item.optJSONObject("cdn") ?: continue
            val itemRes = cdnObj.optString("resolution")
            if (itemRes.isNotBlank() && !itemRes.equals(resolution, ignoreCase = true)) continue
            val cdn = cdnObj.optJSONObject("ingestionInfo") ?: continue
            return StreamInfo(
                streamId = item.optString("id"),
                ingestionAddress = cdn.optString("ingestionAddress"),
                streamKey = cdn.optString("streamName")
            )
        }
        return null
    }

    suspend fun createBroadcast(s: Settings): String? {
        val body = JSONObject()
            .put(
                "snippet",
                JSONObject()
                    .put("title", s.ytTitle.ifBlank { "TikTok live" })
                    .put("description", s.ytDescription)
                    .put("scheduledStartTime", rfc3339(60))
            )
            .put(
                "status",
                JSONObject()
                    .put("privacyStatus", s.ytPrivacy)
                    .put("selfDeclaredMadeForKids", false)
            )
            .put(
                "contentDetails",
                JSONObject()
                    .put("enableAutoStart", s.ytAutoStart)
                    .put("enableAutoStop", s.ytAutoStop)
                    .put("enableDvr", true)
                    .put("recordFromStart", true)
                    .put("startWithSlate", false)
            )
        val created = request(
            "POST",
            "https://www.googleapis.com/youtube/v3/liveBroadcasts?part=snippet,status,contentDetails",
            body
        )
        val id = created?.optString("id")
        if (id.isNullOrBlank()) {
            log("YouTube: cannot create broadcast")
            return null
        }
        log("YouTube: broadcast created (${id})")
        return id
    }

    suspend fun bind(broadcastId: String, streamId: String): Boolean {
        val res = request(
            "POST",
            "https://www.googleapis.com/youtube/v3/liveBroadcasts/bind?part=id,contentDetails" +
                "&id=$broadcastId&streamId=$streamId",
            null
        )
        val ok = res != null
        if (!ok) log("YouTube: cannot bind the stream to the broadcast")
        return ok
    }

    /** Reads one broadcast, or null if it is gone or the call fails. */
    suspend fun getBroadcast(broadcastId: String): JSONObject? {
        val json = request(
            "GET",
            "https://www.googleapis.com/youtube/v3/liveBroadcasts?part=id,snippet,status,contentDetails&id=$broadcastId",
            null
        ) ?: return null
        val items = json.optJSONArray("items") ?: return null
        if (items.length() == 0) return null
        return items.optJSONObject(0)
    }

    /** lifeCycleStatus of a broadcast: created, ready, testing, live, complete, revoked... */
    suspend fun broadcastLifeCycleStatus(broadcastId: String): String? {
        return getBroadcast(broadcastId)?.optJSONObject("status")?.optString("lifeCycleStatus")
            ?.takeIf { it.isNotBlank() }
    }

    /** status: "live", "complete" or "testing". */
    suspend fun transition(broadcastId: String, status: String): Boolean {
        val res = request(
            "POST",
            "https://www.googleapis.com/youtube/v3/liveBroadcasts/transition?part=status" +
                "&broadcastStatus=$status&id=$broadcastId",
            null
        )
        if (res == null) {
            log("YouTube: transition to '$status' failed")
            return false
        }
        log("YouTube: broadcast is now '$status'")
        return true
    }

    private suspend fun request(method: String, url: String, body: JSONObject?): JSONObject? =
        withContext(Dispatchers.IO) {
            val bearer = token() ?: return@withContext null
            val builder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $bearer")
                .header("Accept", "application/json")
            if (method == "POST") {
                val payload = (body?.toString() ?: "").toRequestBody(jsonType)
                builder.post(payload)
            }
            try {
                http.newCall(builder.build()).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(text) }.getOrNull()
                    if (!resp.isSuccessful) {
                        if (resp.code == 401) {
                            accessToken = null
                            tokenValidUntil = 0
                        }
                        val msg = json?.optJSONObject("error")?.optString("message") ?: "HTTP ${resp.code}"
                        log("YouTube API error: $msg")
                        return@withContext null
                    }
                    return@withContext json ?: JSONObject()
                }
            } catch (t: Throwable) {
                log("YouTube API call failed: ${t.message}")
                null
            }
        }

    private fun rfc3339(offsetSeconds: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(System.currentTimeMillis() + offsetSeconds * 1000))
    }
}
