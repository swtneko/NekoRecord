package tcuongdz.neko.record.oauth

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URLDecoder

/**
 * Small HTTP server on 127.0.0.1. Google sends the browser back here with the
 * authorization code, because a "Desktop" OAuth client accepts a loopback redirect.
 */
class LoopbackServer : AutoCloseable {

    private val socket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))

    /** Example: http://localhost:53412/ */
    val redirectUri: String = "http://localhost:${socket.localPort}/"

    /** Waits for the redirect and returns the query parameters. */
    fun awaitParams(timeoutMs: Int = 300_000): Map<String, String> {
        socket.soTimeout = timeoutMs
        socket.accept().use { client ->
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.US_ASCII))
            val requestLine = reader.readLine().orEmpty()
            val target = requestLine.split(' ').getOrNull(1).orEmpty()
            val query = target.substringAfter('?', "")
            val params = query.split('&')
                .filter { it.isNotBlank() }
                .associate {
                    URLDecoder.decode(it.substringBefore('='), "UTF-8") to
                        URLDecoder.decode(it.substringAfter('=', ""), "UTF-8")
                }

            val ok = params.containsKey("code")
            val title = if (ok) "Đã kết nối NekoRecord" else "Không kết nối được"
            val body = "<!doctype html><meta charset=\"utf-8\"><title>$title</title>" +
                "<body style=\"font-family:sans-serif;background:#111;color:#eee;padding:32px\">" +
                "<h2>$title</h2><p>Đóng tab này và quay lại ứng dụng NekoRecord.</p></body>"
            val bytes = body.toByteArray(Charsets.UTF_8)
            val out = client.getOutputStream()
            out.write(
                ("HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/html; charset=utf-8\r\n" +
                    "Content-Length: ${bytes.size}\r\n" +
                    "Connection: close\r\n\r\n").toByteArray(Charsets.US_ASCII)
            )
            out.write(bytes)
            out.flush()
            return params
        }
    }

    override fun close() {
        runCatching { socket.close() }
    }
}

/** Reads client_id and client_secret from a client_secret.json file. */
object GoogleClientSecret {

    fun parse(text: String): Pair<String, String>? {
        val root = runCatching { org.json.JSONObject(text) }.getOrNull() ?: return null
        val obj = root.optJSONObject("installed") ?: root.optJSONObject("web") ?: return null
        val id = obj.optString("client_id").takeIf { it.isNotBlank() } ?: return null
        val secret = obj.optString("client_secret").takeIf { it.isNotBlank() } ?: return null
        return id to secret
    }
}
