package tcuongdz.neko.record.oauth

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.URLDecoder

/**
 * Small HTTP server on the loopback interface. Google sends the browser back here
 * with the authorization code, because a "Desktop" OAuth client accepts a loopback
 * redirect (any port on localhost / 127.0.0.1 / ::1).
 */
class LoopbackServer : AutoCloseable {

    // Bind to the wildcard address so both IPv4 (127.0.0.1) and IPv6 (::1)
    // connections from the browser reach the server.
    private val socket = ServerSocket(0, 8, null)

    /** Example: http://localhost:53412 */
    val redirectUri: String = "http://localhost:${socket.localPort}"

    /** Waits for the redirect and returns the query parameters. */
    fun awaitParams(timeoutMs: Int = 300_000): Map<String, String> {
        socket.soTimeout = timeoutMs
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val remaining = (deadline - System.currentTimeMillis()).toInt().coerceAtLeast(1000)
            socket.soTimeout = remaining
            val client = try {
                socket.accept()
            } catch (e: java.net.SocketTimeoutException) {
                break
            }
            client.use { c ->
                val reader = BufferedReader(InputStreamReader(c.getInputStream(), Charsets.US_ASCII))
                val requestLine = reader.readLine().orEmpty()
                val method = requestLine.split(' ').getOrNull(0).orEmpty().uppercase()
                var line = reader.readLine()
                while (!line.isNullOrBlank()) line = reader.readLine()

                // Chrome Private Network Access: answer preflight so the browser
                // is allowed to navigate from a public page to localhost.
                if (method == "OPTIONS") {
                    val out = c.getOutputStream()
                    out.write(
                        ("HTTP/1.1 204 No Content\r\n" +
                            "Access-Control-Allow-Origin: *\r\n" +
                            "Access-Control-Allow-Private-Network: true\r\n" +
                            "Access-Control-Allow-Methods: GET, OPTIONS\r\n" +
                            "Access-Control-Allow-Headers: *\r\n" +
                            "Content-Length: 0\r\n" +
                            "Connection: close\r\n\r\n").toByteArray(Charsets.US_ASCII)
                    )
                    out.flush()
                    return@use
                }

                val target = requestLine.split(' ').getOrNull(1).orEmpty()
                val query = target.substringAfter('?', "")
                val params = query.split('&')
                    .filter { it.isNotBlank() }
                    .associate {
                        URLDecoder.decode(it.substringBefore('='), "UTF-8") to
                            URLDecoder.decode(it.substringAfter('=', ""), "UTF-8")
                    }

                val isCallback = params.containsKey("code") || params.containsKey("error")
                val title = if (params.containsKey("code")) "Đã kết nối NekoRecord"
                else if (params.containsKey("error")) "Không kết nối được" else "NekoRecord"
                val body = "<!doctype html><meta charset=\"utf-8\"><title>$title</title>" +
                    "<body style=\"font-family:sans-serif;background:#111;color:#eee;padding:32px\">" +
                    "<h2>$title</h2><p>Đóng tab này và quay lại ứng dụng NekoRecord.</p></body>"
                val bytes = body.toByteArray(Charsets.UTF_8)
                val out = c.getOutputStream()
                out.write(
                    ("HTTP/1.1 200 OK\r\n" +
                        "Content-Type: text/html; charset=utf-8\r\n" +
                        "Content-Length: ${bytes.size}\r\n" +
                        "Access-Control-Allow-Origin: *\r\n" +
                        "Access-Control-Allow-Private-Network: true\r\n" +
                        "Connection: close\r\n\r\n").toByteArray(Charsets.US_ASCII)
                )
                out.write(bytes)
                out.flush()

                if (isCallback) return params
            }
        }
        throw java.net.SocketTimeoutException("Hết thời gian chờ đăng nhập Google")
    }

    override fun close() {
        runCatching { socket.close() }
    }
}

/** Reads a refresh_token (and optional client info) from a token/json file. */
object GoogleTokenFile {

    data class Parsed(
        val refreshToken: String?,
        val clientId: String?,
        val clientSecret: String?
    )

    fun parse(text: String): Parsed? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("{")) {
            // A file that only contains the raw refresh token (usually starts with 1//).
            val single = trimmed.lines().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            return if (single.isNotEmpty() && !single.contains(' ')) Parsed(single, null, null) else null
        }
        val root = runCatching { org.json.JSONObject(trimmed) }.getOrNull() ?: return null
        val obj = root.optJSONObject("installed")
            ?: root.optJSONObject("web")
            ?: root.optJSONObject("token")
            ?: root
        fun pick(key: String): String? {
            val a = obj.optString(key).takeIf { it.isNotBlank() && it != "null" }
            if (a != null) return a
            return root.optString(key).takeIf { it.isNotBlank() && it != "null" }
        }
        val refresh = pick("refresh_token")
        val clientId = pick("client_id")
        val clientSecret = pick("client_secret")
        if (refresh == null && clientId == null && clientSecret == null) return null
        return Parsed(refresh, clientId, clientSecret)
    }
}

/** Reads client_id and client_secret from a client_secret.json file. */
object GoogleClientSecret {

    fun parse(text: String): Pair<String, String>? {
        val root = runCatching { org.json.JSONObject(text) }.getOrNull() ?: return null
        val obj = root.optJSONObject("installed") ?: root.optJSONObject("web") ?: return null
        val id = obj.optString("client_id").takeIf { it.isNotBlank() } ?: return null
        val secret = obj.optString("client_secret").orEmpty().trim()
        return id to secret
    }
}