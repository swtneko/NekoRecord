package tcuongdz.neko.record.remote

import org.json.JSONArray
import org.json.JSONObject
import tcuongdz.neko.record.data.AudioSource
import tcuongdz.neko.record.power.NekoAdb
import tcuongdz.neko.record.data.DimColor
import tcuongdz.neko.record.data.EndDetectMode
import tcuongdz.neko.record.data.Orientation
import tcuongdz.neko.record.data.QualitySettings
import tcuongdz.neko.record.data.RebootMethod
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.data.SettingsRepository
import tcuongdz.neko.record.data.StreamMode
import tcuongdz.neko.record.service.MonitorBus
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors

/**
 * Tiny HTTP server so another phone (or any browser) can see the status and
 * change the main settings of this phone while it is recording. Every API call
 * needs the secret token. Starting a new screen capture still needs a tap on
 * this phone, because Android never allows that to be done remotely.
 */
class RemoteServer(
    private val repo: SettingsRepository,
    private val port: Int,
    private val token: String,
    private val page: () -> String,
    /** Runs a button action (start, stop, grant, dim, pause, cover) and returns a short message. */
    private val onAction: (String) -> String,
    /** ADB from afar: {op: pair|connect|auto|disconnect|test, host, port, code}. */
    private val onAdb: (JSONObject) -> String,
    private val log: (String) -> Unit
) {
    @Volatile private var server: ServerSocket? = null
    private val pool = Executors.newFixedThreadPool(4)
    @Volatile private var failures = 0

    fun start(): Boolean {
        if (server != null) return true
        return try {
            val s = ServerSocket(port)
            server = s
            Thread({
                while (!s.isClosed) {
                    val c = try { s.accept() } catch (_: Exception) { break }
                    pool.execute { handle(c) }
                }
            }, "neko-remote").apply { isDaemon = true }.start()
            log("Điều khiển từ xa đang chạy ở cổng $port")
            true
        } catch (e: Exception) {
            log("Không mở được cổng điều khiển từ xa $port: ${e.message}")
            false
        }
    }

    fun stop() {
        runCatching { server?.close() }
        server = null
        pool.shutdownNow()
    }

    private class Request(val method: String, val path: String, val headers: Map<String, String>, val body: String)

    private fun handle(c: Socket) {
        c.use { sock ->
            sock.soTimeout = 8000
            val req = runCatching { read(sock.getInputStream()) }.getOrNull() ?: return
            val out = sock.getOutputStream()
            val (code, type, body) = route(req)
            val bytes = body.toByteArray(Charsets.UTF_8)
            val head = "HTTP/1.1 $code\r\nContent-Type: $type; charset=utf-8\r\n" +
                "Content-Length: ${bytes.size}\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n"
            out.write(head.toByteArray(Charsets.US_ASCII))
            out.write(bytes)
            out.flush()
        }
    }

    private fun read(input: InputStream): Request? {
        val ins = BufferedInputStream(input)
        val head = ByteArrayOutputStream()
        var last4 = 0
        while (head.size() < 16 * 1024) {
            val b = ins.read()
            if (b < 0) return null
            head.write(b)
            last4 = (last4 shl 8) or b
            if (last4 == 0x0D0A0D0A) break
        }
        val lines = head.toString("ISO-8859-1").split("\r\n")
        val parts = lines.firstOrNull()?.split(' ') ?: return null
        if (parts.size < 2) return null
        val headers = HashMap<String, String>()
        for (l in lines.drop(1)) {
            val i = l.indexOf(':')
            if (i > 0) headers[l.substring(0, i).trim().lowercase()] = l.substring(i + 1).trim()
        }
        val len = (headers["content-length"]?.toIntOrNull() ?: 0).coerceIn(0, 64 * 1024)
        val buf = ByteArray(len)
        var off = 0
        while (off < len) {
            val n = ins.read(buf, off, len - off)
            if (n < 0) break
            off += n
        }
        return Request(parts[0].uppercase(), parts[1].substringBefore('?'), headers, String(buf, 0, off, Charsets.UTF_8))
    }

    private fun authorized(r: Request): Boolean {
        val given = r.headers["x-token"].orEmpty()
        return given.isNotEmpty() && MessageDigest.isEqual(given.toByteArray(), token.toByteArray())
    }

    private fun route(r: Request): Triple<String, String, String> {
        if (r.method == "GET" && (r.path == "/" || r.path == "/index.html")) {
            return Triple("200 OK", "text/html", page())
        }
        if (!r.path.startsWith("/api/")) return Triple("404 Not Found", "text/plain", "not found")
        if (!authorized(r)) {
            // Slow down guessing.
            failures++
            Thread.sleep((failures.coerceAtMost(5) * 400).toLong())
            return Triple("401 Unauthorized", "application/json", "{\"error\":\"token\"}")
        }
        failures = 0
        return try {
            when {
                r.method == "GET" && r.path == "/api/state" -> ok(stateJson())
                r.method == "POST" && r.path == "/api/settings" -> {
                    apply(JSONObject(r.body.ifBlank { "{}" }))
                    ok(stateJson())
                }
                r.method == "POST" && r.path == "/api/adb" -> {
                    val body = runCatching { JSONObject(r.body) }.getOrDefault(JSONObject())
                    val msg = runCatching { onAdb(body) }.getOrElse { "Lỗi: ${it.message}" }
                    ok(JSONObject().put("ok", true).put("message", msg).put("adb", NekoAdb.isConnected()))
                }
                r.method == "POST" && r.path.startsWith("/api/do/") -> {
                    val name = r.path.removePrefix("/api/do/")
                    if (name !in setOf("start", "stop", "grant", "revoke", "dim", "pause", "cover")) {
                        return Triple("404 Not Found", "application/json", "{\"error\":\"not found\"}")
                    }
                    log("Điện thoại khác yêu cầu: $name")
                    val msg = onAction(name)
                    ok(JSONObject().put("ok", true).put("message", msg))
                }
                else -> Triple("404 Not Found", "application/json", "{\"error\":\"not found\"}")
            }
        } catch (e: Exception) {
            Triple("400 Bad Request", "application/json", JSONObject().put("error", e.message ?: "bad request").toString())
        }
    }

    private fun ok(o: JSONObject) = Triple("200 OK", "application/json", o.toString())

    private fun stateJson(): JSONObject {
        val st = MonitorBus.state.value
        val s = repo.current
        val now = android.os.SystemClock.elapsedRealtime()
        val o = JSONObject()
            .put("running", st.running)
            .put("phase", st.phase.name)
            .put("details", st.details)
            .put("hasProjection", st.hasProjection)
            .put("capturing", st.capturing)
            .put("paused", st.paused)
            .put("covered", st.covered)
            .put("bitrate", st.currentBitrateKbps)
            .put("recordedMs", st.recordedMs(now))
            .put("needCapture", s.needCapture)
            .put("adb", NekoAdb.isConnected())
            .put("adbHost", s.adbHost).put("adbPort", s.adbPort)
            .put("log", JSONArray(st.log.takeLast(120)))
        val set = JSONObject()
            .put("tiktokUser", s.tiktokUser).put("pollSeconds", s.pollSeconds)
            .put("openInTikTokApp", s.openInTikTokApp)
            .put("streamMode", s.streamMode.name).put("saveRecording", s.saveRecording)
            .put("rtmpUrl", s.rtmpUrl).put("rtmpKeySet", s.rtmpKey.isNotBlank())
            .put("ytTitle", s.ytTitle).put("ytDescription", s.ytDescription)
            .put("ytStreamName", s.ytStreamName).put("ytPrivacy", s.ytPrivacy)
            .put("ytAutoStart", s.ytAutoStart).put("ytAutoStop", s.ytAutoStop)
            .put("endMode", s.endMode.name).put("endChecks", s.endChecks)
            .put("endCheckIntervalSeconds", s.endCheckIntervalSeconds).put("endMarkers", s.endMarkers)
            .put("rebootAfterEnd", s.rebootAfterEnd).put("rebootMethod", s.rebootMethod.name)
            .put("rebootDelaySeconds", s.rebootDelaySeconds)
            .put("keepScreenOn", s.keepScreenOn)
            .put("dimWhenPreparingLive", s.dimWhenPreparingLive).put("dimWhileLive", s.dimWhileLive)
            .put("dimLevelPercent", s.dimLevelPercent).put("dimColor", s.dimColor.name)
        for ((pre, q) in listOf("rec" to s.recordQuality, "str" to s.streamQuality)) {
            set.put("${pre}_orientation", q.orientation.name).put("${pre}_fps", q.fps)
                .put("${pre}_bitrateKbps", q.bitrateKbps).put("${pre}_keyframeSeconds", q.keyframeSeconds)
                .put("${pre}_audioSource", q.audioSource.name).put("${pre}_adaptiveBitrate", q.adaptiveBitrate)
                .put("${pre}_minBitrateKbps", q.minBitrateKbps).put("${pre}_maxBitrateKbps", q.maxBitrateKbps)
        }
        return o.put("settings", set)
    }

    private inline fun <reified E : Enum<E>> JSONObject.enumOf(k: String): E = enumValueOf<E>(getString(k))

    private fun quality(q: QualitySettings, pre: String, o: JSONObject): QualitySettings {
        var n = q
        if (o.has("${pre}_orientation")) n = n.copy(orientation = o.enumOf<Orientation>("${pre}_orientation"))
        if (o.has("${pre}_fps")) n = n.copy(fps = o.getInt("${pre}_fps").coerceIn(5, 120))
        if (o.has("${pre}_bitrateKbps")) n = n.copy(bitrateKbps = o.getInt("${pre}_bitrateKbps").coerceIn(300, 60000))
        if (o.has("${pre}_keyframeSeconds")) n = n.copy(keyframeSeconds = o.getInt("${pre}_keyframeSeconds").coerceIn(1, 10))
        if (o.has("${pre}_audioSource")) n = n.copy(audioSource = o.enumOf<AudioSource>("${pre}_audioSource"))
        if (o.has("${pre}_adaptiveBitrate")) n = n.copy(adaptiveBitrate = o.getBoolean("${pre}_adaptiveBitrate"))
        if (o.has("${pre}_minBitrateKbps")) n = n.copy(minBitrateKbps = o.getInt("${pre}_minBitrateKbps").coerceIn(300, 60000))
        if (o.has("${pre}_maxBitrateKbps")) n = n.copy(maxBitrateKbps = o.getInt("${pre}_maxBitrateKbps").coerceIn(300, 60000))
        return n
    }

    /** Only these settings can be changed from afar. */
    private fun apply(o: JSONObject) {
        repo.update { s ->
            var n: Settings = s
            if (o.has("tiktokUser")) n = n.copy(tiktokUser = o.getString("tiktokUser").trim().removePrefix("@"))
            if (o.has("pollSeconds")) n = n.copy(pollSeconds = o.getInt("pollSeconds").coerceIn(5, 600))
            if (o.has("openInTikTokApp")) n = n.copy(openInTikTokApp = o.getBoolean("openInTikTokApp"))
            if (o.has("streamMode")) n = n.copy(streamMode = o.enumOf<StreamMode>("streamMode"))
            if (o.has("saveRecording")) n = n.copy(saveRecording = o.getBoolean("saveRecording"))
            if (o.has("rtmpUrl")) n = n.copy(rtmpUrl = o.getString("rtmpUrl").trim())
            if (o.optString("rtmpKey").isNotBlank()) n = n.copy(rtmpKey = o.getString("rtmpKey").trim())
            if (o.has("ytTitle")) n = n.copy(ytTitle = o.getString("ytTitle"))
            if (o.has("ytDescription")) n = n.copy(ytDescription = o.getString("ytDescription"))
            if (o.has("ytStreamName")) n = n.copy(ytStreamName = o.getString("ytStreamName").trim())
            if (o.has("ytPrivacy")) {
                val v = o.getString("ytPrivacy")
                if (v in setOf("public", "unlisted", "private")) n = n.copy(ytPrivacy = v)
            }
            if (o.has("ytAutoStart")) n = n.copy(ytAutoStart = o.getBoolean("ytAutoStart"))
            if (o.has("ytAutoStop")) n = n.copy(ytAutoStop = o.getBoolean("ytAutoStop"))
            if (o.has("endMode")) n = n.copy(endMode = o.enumOf<EndDetectMode>("endMode"))
            if (o.has("endChecks")) n = n.copy(endChecks = o.getInt("endChecks").coerceIn(1, 30))
            if (o.has("endCheckIntervalSeconds")) n = n.copy(endCheckIntervalSeconds = o.getInt("endCheckIntervalSeconds").coerceIn(1, 60))
            if (o.has("endMarkers")) n = n.copy(endMarkers = o.getString("endMarkers"))
            if (o.has("rebootAfterEnd")) n = n.copy(rebootAfterEnd = o.getBoolean("rebootAfterEnd"))
            if (o.has("rebootMethod")) n = n.copy(rebootMethod = o.enumOf<RebootMethod>("rebootMethod"))
            if (o.has("rebootDelaySeconds")) n = n.copy(rebootDelaySeconds = o.getInt("rebootDelaySeconds").coerceIn(0, 600))
            if (o.has("keepScreenOn")) n = n.copy(keepScreenOn = o.getBoolean("keepScreenOn"))
            if (o.has("dimWhenPreparingLive")) n = n.copy(dimWhenPreparingLive = o.getBoolean("dimWhenPreparingLive"))
            if (o.has("dimWhileLive")) n = n.copy(dimWhileLive = o.getBoolean("dimWhileLive"))
            if (o.has("dimLevelPercent")) n = n.copy(dimLevelPercent = o.getInt("dimLevelPercent").coerceIn(0, 100))
            if (o.has("dimColor")) n = n.copy(dimColor = o.enumOf<DimColor>("dimColor"))
            n = n.copy(
                recordQuality = quality(n.recordQuality, "rec", o),
                streamQuality = quality(n.streamQuality, "str", o)
            )
            n
        }
        log("Cài đặt được đổi từ điện thoại khác")
    }

    companion object {
        fun newToken(): String {
            val chars = "abcdefghjkmnpqrstuvwxyz23456789"
            val r = SecureRandom()
            return (1..20).map { chars[r.nextInt(chars.length)] }.joinToString("")
        }

        /** Addresses (Wi-Fi, Tailscale…) the other phone can type. */
        fun localAddresses(): List<String> = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .map { it.hostAddress.orEmpty() }
                .filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
