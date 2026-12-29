package tcuongdz.neko.record.tiktok

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LiveStatus(
    val isLive: Boolean,
    val roomId: String? = null,
    val title: String? = null,
    val reason: String? = null,
    /** False when the answer may be wrong (blocked, empty or failed requests). */
    val confirmed: Boolean = true
)

/**
 * Reads the public TikTok web API. No login and no signing key are used.
 *
 * TikTok changes these endpoints often. The checker tries three ways:
 * 1. api-live/user/room
 * 2. webcast/room/check_alive with the room id
 * 3. the live page HTML, where a live room has status 2
 */
class TikTokLiveChecker(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    private val userAgent =
        "Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/122.0.0.0 Mobile Safari/537.36"

    suspend fun check(rawUser: String, knownRoomId: String? = null): LiveStatus = withContext(Dispatchers.IO) {
        val user = rawUser.trim().removePrefix("@")
        if (user.isEmpty()) return@withContext LiveStatus(false, reason = "no user name")

        val api = runCatching { checkApi(user) }.getOrNull()
        if (api != null && api.isLive) return@withContext api

        // While a live is running, ask about that exact room too: a slow or odd answer
        // from the user lookup must not end a live that is still alive.
        if (!knownRoomId.isNullOrEmpty()) {
            val alive = runCatching { checkAlive(knownRoomId) }.getOrNull()
            if (alive == true) return@withContext LiveStatus(true, knownRoomId, api?.title)
        }

        val roomId = api?.roomId
        if (!roomId.isNullOrEmpty()) {
            val alive = runCatching { checkAlive(roomId) }.getOrNull()
            if (alive == true) return@withContext LiveStatus(true, roomId, api.title)
        }

        val html = runCatching { checkHtml(user) }.getOrNull()
        if (html != null && html.isLive) return@withContext html
        // The API answered with real data: trust it over the web page, which can
        // be a blocked or empty page that only looks "offline".
        if (api != null) return@withContext api
        if (html != null) return@withContext html.copy(confirmed = false, reason = "chỉ đọc được trang web")
        return@withContext LiveStatus(false, reason = "all checks failed", confirmed = false)
    }

    private fun checkApi(user: String): LiveStatus? {
        val url = "https://www.tiktok.com/api-live/user/room/?aid=1988&sourceType=54&uniqueId=$user"
        val body = get(url, "https://www.tiktok.com/@$user/live") ?: return null
        val root = JSONObject(body)
        val data = root.optJSONObject("data") ?: return null

        val liveRoom = data.optJSONObject("liveRoom")
        val userObj = data.optJSONObject("user")
        val roomId = firstNonEmpty(
            liveRoom?.optString("roomId"),
            userObj?.optString("roomId"),
            data.optJSONObject("roomInfo")?.optString("roomId")
        )
        val title = liveRoom?.optString("title")?.takeIf { it.isNotBlank() }
        val status = liveRoom?.optInt("status", -1) ?: -1

        val isLive = status == 2 ||
            liveRoom?.optBoolean("live", false) == true ||
            (status != 4 && !roomId.isNullOrEmpty() && roomId != "0")

        // An answer without liveRoom (rate limit, region, empty data) proves nothing.
        val known = liveRoom != null && status != -1
        return LiveStatus(isLive = isLive, roomId = roomId?.takeIf { it != "0" }, title = title, confirmed = isLive || known)
    }

    private fun checkAlive(roomId: String): Boolean? {
        val body = get(
            "https://webcast.tiktok.com/webcast/room/check_alive/?aid=1988&room_ids=$roomId",
            "https://www.tiktok.com/"
        ) ?: return null
        val arr = JSONObject(body).optJSONArray("data") ?: return null
        if (arr.length() == 0) return null
        return arr.optJSONObject(0)?.optBoolean("alive", false)
    }

    private fun checkHtml(user: String): LiveStatus? {
        val body = get("https://www.tiktok.com/@$user/live", null) ?: return null
        val roomId = Regex("\"roomId\":\"(\\d+)\"").find(body)?.groupValues?.get(1)
        val live = body.contains("\"statusCode\":2") || body.contains("\"status\":2")
        return LiveStatus(isLive = live, roomId = roomId)
    }

    private fun get(url: String, referer: String?): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json, text/html")
            .header("Accept-Language", "en-US,en;q=0.9")
            .apply { if (referer != null) header("Referer", referer) }
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()?.takeIf { it.isNotBlank() }
        }
    }

    private fun firstNonEmpty(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() && it != "null" }
}
