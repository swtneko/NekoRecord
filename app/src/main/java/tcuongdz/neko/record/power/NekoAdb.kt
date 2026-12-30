package tcuongdz.neko.record.power

import android.content.Context
import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import tcuongdz.neko.record.service.MonitorBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.concurrent.TimeUnit

/**
 * Talks to this phone's own adb daemon directly, without the Shizuku app.
 *
 * Two ways in, both end up using this same class once connected:
 * - Wireless debugging (Android 11+): the user pairs once with the port and
 *   code shown under Settings > Developer options > Wireless debugging >
 *   "Pair device with pairing code". No computer needed. After that, the app
 *   reconnects on its own via mDNS ([autoConnect]).
 * - Classic ADB: the user plugs in once and runs `adb tcpip 5555` from a
 *   computer. After that, the app connects straight to that port on
 *   `127.0.0.1` ([connect]), the same way a computer's adb would, and the
 *   phone shows the usual "Allow USB debugging?" prompt once.
 *
 * This has not been tested on a real device from this environment (no
 * Android toolchain here); only the Kotlin/library API usage is verified
 * against the library's own source and sample app.
 */
object NekoAdb {

    @Volatile private var manager: AbsAdbConnectionManager? = null

    @Synchronized
    private fun manager(context: Context): AbsAdbConnectionManager {
        manager?.let { return it }
        val created = Manager(context.applicationContext)
        manager = created
        return created
    }

    /** True once a shell command can be sent right now. */
    fun isConnected(): Boolean = manager?.isConnected == true

    /**
     * One-time pairing for Wireless debugging. [port] is found over mDNS by
     * [tcuongdz.neko.record.service.AdbPairingService]; [code] is the 6-digit
     * code Android shows in the "Pair device with pairing code" dialog.
     *
     * Always uses `127.0.0.1`, like Shizuku: the pairing server runs in this
     * phone's own adbd, so the loopback address avoids the Wi-Fi interface.
     */
    suspend fun pairWireless(
        context: Context,
        port: Int,
        code: String,
        host: String = "127.0.0.1"
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val ok = manager(context).pair(host.trim().ifBlank { "127.0.0.1" }, port, code.trim())
                check(ok) { "Mã ghép đôi sai hoặc đã hết hạn, lấy mã mới rồi thử lại" }
            }.also { result ->
                result.exceptionOrNull()?.let { error ->
                    MonitorBus.log("Ghép đôi ADB lỗi: ${describe(error)}\n" + error.stackTraceToString())
                }
            }
        }

    /**
     * Connects to a host:port that already trusts this app's key - either the
     * Wireless debugging "connect" port (after pairing) or a classic
     * `adb tcpip` port. Safe to call again; does nothing if already connected.
     */
    suspend fun connect(context: Context, host: String, port: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val m = manager(context)
                if (m.isConnected) return@runCatching
                val ok = m.connect(host, port)
                check(ok) { "Không kết nối được tới $host:$port" }
            }.recoverCatching { error ->
                throw IllegalStateException(describe(error), error)
            }
        }

    /**
     * Tries to find and connect to an already-paired Wireless debugging
     * session via mDNS, without asking the user for a host or port again.
     */
    suspend fun autoConnect(context: Context, timeoutMs: Long = 5_000): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val m = manager(context)
                m.isConnected || m.autoConnect(context.applicationContext, timeoutMs)
            }.getOrDefault(false)
        }

    /** Runs one shell command and returns its combined stdout+stderr text. */
    suspend fun shell(context: Context, command: String, timeoutMs: Long = 8_000): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                withTimeout(timeoutMs) {
                    val m = manager(context)
                    check(m.isConnected) { "Chưa kết nối ADB" }
                    m.openStream("shell:$command").use { stream ->
                        stream.openInputStream().bufferedReader(Charsets.UTF_8).readText()
                    }
                }
            }
        }

    fun disconnect() {
        runCatching { manager?.disconnect() }
        manager = null
    }

    /** Short text of an error, including its deepest cause, for the UI. */
    private fun describe(error: Throwable): String {
        val deepest = generateSequence(error) { it.cause }.last()
        val text = deepest.message?.takeIf { it.isNotBlank() } ?: deepest.javaClass.simpleName
        return if (deepest === error) text else "$text (${error.javaClass.simpleName})"
    }

    // -------------------------------------------------------- key & manager

    /**
     * Our half of the adb trust relationship: an RSA key pair and a
     * self-signed certificate, generated once and kept in app-private
     * storage so the phone only needs to ask "Allow debugging?" the first
     * time, not on every connect.
     */
    private class Manager(private val appContext: Context) : AbsAdbConnectionManager() {

        private val keyFile = File(appContext.filesDir, "adb_key.pk8")
        private val certFile = File(appContext.filesDir, "adb_cert.pem")
        private val identity: Pair<PrivateKey, Certificate> by lazy { loadOrCreateIdentity() }

        init {
            setApi(Build.VERSION.SDK_INT)
        }

        override fun getPrivateKey(): PrivateKey = identity.first
        override fun getCertificate(): Certificate = identity.second
        override fun getDeviceName(): String = "NekoRecord"

        private fun loadOrCreateIdentity(): Pair<PrivateKey, Certificate> {
            if (keyFile.exists() && certFile.exists()) {
                val loaded = runCatching {
                    val privateKey = KeyFactory.getInstance("RSA")
                        .generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
                    privateKey to parseCertificate(certFile.readBytes())
                }.getOrNull()
                if (loaded != null) return loaded
                // Corrupted on disk; fall through and make a new one.
            }
            return generateIdentity().also { (privateKey, certificate) ->
                runCatching { keyFile.writeBytes(privateKey.encoded) }
                runCatching { certFile.writeBytes(certificate.encoded) }
            }
        }

        /**
         * Parses a DER certificate. Asks Android's own crypto provider first, then
         * BouncyCastle, then whatever the platform picks by default.
         *
         * Some ROMs ship a provider named "BC" that claims X.509 but cannot build
         * its parser, so a plain `getInstance("X.509")` fails with
         * "no such algorithm: X.509 for provider BC". Trying each provider in turn
         * skips that one.
         */
        private fun parseCertificate(der: ByteArray): Certificate {
            var last: Throwable? = null
            for (name in listOf("AndroidOpenSSL", "BC", null)) {
                val parsed = runCatching {
                    val factory = if (name == null) {
                        CertificateFactory.getInstance("X.509")
                    } else {
                        CertificateFactory.getInstance("X.509", name)
                    }
                    factory.generateCertificate(ByteArrayInputStream(der))
                }
                parsed.getOrNull()?.let { return it }
                last = parsed.exceptionOrNull()
            }
            throw IllegalStateException("Không tạo được chứng chỉ X.509: ${last?.message}", last)
        }

        private fun generateIdentity(): Pair<PrivateKey, Certificate> {
            val keyPair = KeyPairGenerator.getInstance("RSA").apply {
                initialize(2048, SecureRandom())
            }.generateKeyPair()

            val subject = X500Name("CN=NekoRecord")
            val now = Date()
            val expires = Date(now.time + TimeUnit.DAYS.toMillis(365L * 30))
            val builder = X509v3CertificateBuilder(
                subject,
                BigInteger.valueOf(System.currentTimeMillis()),
                now,
                expires,
                subject,
                SubjectPublicKeyInfo.getInstance(keyPair.public.encoded)
            )
            val signer = JcaContentSignerBuilder("SHA256WithRSA").build(keyPair.private)
            // Parse our own certificate instead of using BC's JCA converter: the
            // converter asks provider "BC" for X.509, which fails on some ROMs.
            val certificate = parseCertificate(builder.build(signer).encoded)
            return keyPair.private to certificate
        }
    }
}
