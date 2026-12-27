package tcuongdz.neko.record.remote

import org.json.JSONArray
import org.json.JSONObject
import tcuongdz.neko.record.data.EndDetectMode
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
    private val onStopRequest: () -> Unit,
    private val onDimToggle: () -> Unit,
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
            return Triple("200 OK", "text/html", PAGE)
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
                r.method == "POST" && r.path == "/api/stop" -> {
                    log("Điện thoại khác yêu cầu dừng theo dõi")
                    onStopRequest()
                    ok(JSONObject().put("ok", true))
                }
                r.method == "POST" && r.path == "/api/dim" -> {
                    onDimToggle()
                    ok(JSONObject().put("ok", true))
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
        return JSONObject()
            .put("running", st.running)
            .put("phase", st.phase.name)
            .put("details", st.details)
            .put("hasProjection", st.hasProjection)
            .put("capturing", st.capturing)
            .put("log", JSONArray(st.log.takeLast(60)))
            .put(
                "settings", JSONObject()
                    .put("tiktokUser", s.tiktokUser)
                    .put("pollSeconds", s.pollSeconds)
                    .put("openInTikTokApp", s.openInTikTokApp)
                    .put("streamMode", s.streamMode.name)
                    .put("saveRecording", s.saveRecording)
                    .put("rtmpUrl", s.rtmpUrl)
                    .put("endMode", s.endMode.name)
                    .put("endChecks", s.endChecks)
                    .put("dimWhileLive", s.dimWhileLive)
                    .put("rebootAfterEnd", s.rebootAfterEnd)
            )
    }

    /** Only these settings can be changed from afar. */
    private fun apply(o: JSONObject) {
        repo.update { s ->
            var n: Settings = s
            if (o.has("tiktokUser")) n = n.copy(tiktokUser = o.getString("tiktokUser").trim().removePrefix("@"))
            if (o.has("pollSeconds")) n = n.copy(pollSeconds = o.getInt("pollSeconds").coerceIn(5, 600))
            if (o.has("openInTikTokApp")) n = n.copy(openInTikTokApp = o.getBoolean("openInTikTokApp"))
            if (o.has("streamMode")) n = n.copy(streamMode = StreamMode.valueOf(o.getString("streamMode")))
            if (o.has("saveRecording")) n = n.copy(saveRecording = o.getBoolean("saveRecording"))
            if (o.has("rtmpUrl")) n = n.copy(rtmpUrl = o.getString("rtmpUrl").trim())
            if (o.optString("rtmpKey").isNotBlank()) n = n.copy(rtmpKey = o.getString("rtmpKey").trim())
            if (o.has("endMode")) n = n.copy(endMode = EndDetectMode.valueOf(o.getString("endMode")))
            if (o.has("endChecks")) n = n.copy(endChecks = o.getInt("endChecks").coerceIn(1, 30))
            if (o.has("dimWhileLive")) n = n.copy(dimWhileLive = o.getBoolean("dimWhileLive"))
            if (o.has("rebootAfterEnd")) n = n.copy(rebootAfterEnd = o.getBoolean("rebootAfterEnd"))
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

        private const val PAGE = """<!doctype html><html lang="vi"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>NekoRecord từ xa</title>
<style>
body{font-family:system-ui,sans-serif;margin:0;background:#0b1220;color:#e8eefc}
main{max-width:520px;margin:0 auto;padding:16px}
h1{font-size:20px;margin:8px 0 14px}
.card{background:#141d33;border-radius:14px;padding:14px;margin-bottom:12px}
label{display:block;font-size:13px;opacity:.75;margin:10px 0 4px}
input,select{width:100%;box-sizing:border-box;padding:11px;border-radius:10px;border:1px solid #2a3a63;background:#0e1730;color:#fff;font-size:16px}
button{padding:12px 16px;border:0;border-radius:10px;background:#2f7bff;color:#fff;font-size:16px;margin-top:12px;width:100%}
button.red{background:#c43b3b}button.gray{background:#33415f}
.row{display:flex;align-items:center;justify-content:space-between;margin-top:10px}
.row input{width:auto}
pre{white-space:pre-wrap;font-size:12px;max-height:240px;overflow:auto;background:#0e1730;padding:8px;border-radius:8px}
.pill{display:inline-block;padding:3px 10px;border-radius:99px;background:#33415f;font-size:13px}
.ok{background:#1f7a46}.bad{background:#a33}
</style></head><body><main>
<h1>NekoRecord · điều khiển từ xa</h1>
<div class="card" id="login"><label>Mã truy cập (xem trong app)</label>
<input id="tk" type="password" autocomplete="off"><button onclick="saveTk()">Kết nối</button></div>
<div id="panel" style="display:none">
<div class="card"><div id="st"></div><div style="margin-top:8px" id="dt"></div></div>
<div class="card"><b>Cài đặt</b>
<label>Tài khoản TikTok</label><input id="tiktokUser">
<label>Chu kỳ kiểm tra (giây)</label><input id="pollSeconds" type="number">
<label>Chế độ xuất</label><select id="streamMode"><option value="SCREEN_RECORD">Lưu file</option><option value="CUSTOM_RTMP">RTMP riêng</option><option value="YOUTUBE">YouTube</option></select>
<label>RTMP URL</label><input id="rtmpUrl">
<label>Stream key mới (để trống nếu giữ nguyên)</label><input id="rtmpKey" type="password">
<label>Số lần kiểm tra để kết thúc live</label><input id="endChecks" type="number">
<div class="row"><span>Lưu video</span><input id="saveRecording" type="checkbox"></div>
<div class="row"><span>Mở app TikTok</span><input id="openInTikTokApp" type="checkbox"></div>
<div class="row"><span>Giảm sáng khi live</span><input id="dimWhileLive" type="checkbox"></div>
<button onclick="save()">Lưu cài đặt</button></div>
<div class="card"><button class="gray" onclick="post('/api/dim')">Bật/tắt giảm sáng</button>
<button class="red" onclick="if(confirm('Dừng theo dõi trên máy kia? Phải cấp quyền lại ở máy đó.'))post('/api/stop')">Dừng theo dõi</button></div>
<div class="card"><b>Nhật ký</b><pre id="log"></pre></div></div>
<script>
const F=['tiktokUser','pollSeconds','streamMode','rtmpUrl','endChecks'],B=['saveRecording','openInTikTokApp','dimWhileLive'];
let tk=localStorage.getItem('tk')||'';let filled=false;
function saveTk(){tk=document.getElementById('tk').value.trim();localStorage.setItem('tk',tk);filled=false;load()}
async function api(p,m,b){const r=await fetch(p,{method:m||'GET',headers:{'X-Token':tk,'Content-Type':'application/json'},body:b?JSON.stringify(b):undefined});
if(r.status==401){document.getElementById('login').style.display='';document.getElementById('panel').style.display='none';throw 'token'}
return r.json()}
async function post(p){await api(p,'POST',{});load()}
function show(s){document.getElementById('login').style.display='none';document.getElementById('panel').style.display='';
document.getElementById('st').innerHTML='<span class="pill '+(s.running?'ok':'bad')+'">'+(s.running?'Đang chạy':'Đã dừng')+'</span> <span class="pill">'+s.phase+'</span> <span class="pill '+(s.hasProjection?'ok':'bad')+'">'+(s.hasProjection?'Có quyền quay màn hình':'Mất quyền quay màn hình')+'</span>';
document.getElementById('dt').textContent=s.details||'';
document.getElementById('log').textContent=s.log.join('\n');
if(!filled){filled=true;F.forEach(k=>document.getElementById(k).value=s.settings[k]);B.forEach(k=>document.getElementById(k).checked=s.settings[k])}}
async function load(){try{show(await api('/api/state'))}catch(e){}}
async function save(){const b={};F.forEach(k=>{let v=document.getElementById(k).value;b[k]=(k=='pollSeconds'||k=='endChecks')?parseInt(v):v});
B.forEach(k=>b[k]=document.getElementById(k).checked);const key=document.getElementById('rtmpKey').value;if(key)b.rtmpKey=key;
show(await api('/api/settings','POST',b));document.getElementById('rtmpKey').value='';alert('Đã lưu')}
if(tk)load();setInterval(()=>{if(tk)load()},5000);
</script></body></html>"""
    }
}
