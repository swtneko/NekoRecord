package tcuongdz.neko.record.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import tcuongdz.neko.record.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** One new version found on GitHub Releases. */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String
)

/**
 * Checks GitHub Releases for a newer APK and installs it inside the app.
 * The build number (versionCode) comes from the CI run number.
 */
object AppUpdater {
    private const val REPO = "swtneko/NekoRecord"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"

    fun currentVersionName(): String = BuildConfig.VERSION_NAME

    fun updateDir(context: Context): File = File(context.filesDir, "update").apply { mkdirs() }
    fun updateFile(context: Context): File = File(updateDir(context), "nekorecord-update.apk")
    fun metaFile(context: Context): File = File(updateDir(context), "nekorecord-update.apk.json")

    data class DownloadedUpdate(val info: UpdateInfo, val file: File)

    /** Returns the APK already downloaded but not yet installed, if any. */
    fun downloadedUpdate(context: Context): DownloadedUpdate? {
        val file = updateFile(context)
        val meta = metaFile(context)
        if (!file.exists() || file.length() < 100_000L) {
            clearDownloaded(context)
            return null
        }
        if (!meta.exists()) {
            // Khong biet thuoc ban nao: xoa de tranh tai lai vo ich.
            clearDownloaded(context)
            return null
        }
        return runCatching {
            val json = JSONObject(meta.readText())
            val info = UpdateInfo(
                json.getInt("versionCode"),
                json.getString("versionName"),
                json.optString("apkUrl")
            )
            if (info.versionCode <= BuildConfig.VERSION_CODE) {
                // Da cai xong ban nay (hoac moi hon): don dep.
                clearDownloaded(context)
                null
            } else {
                DownloadedUpdate(info, file)
            }
        }.getOrElse {
            clearDownloaded(context)
            null
        }
    }

    /** Delete the saved APK and its metadata. */
    fun clearDownloaded(context: Context) {
        runCatching { updateFile(context).delete() }
        runCatching { metaFile(context).delete() }
        runCatching { File(updateDir(context), "nekorecord-update.apk.part").delete() }
    }

    /** Call when the app starts: remove the APK if its version is already installed. */
    fun cleanupIfInstalled(context: Context) {
        val meta = metaFile(context)
        if (meta.exists()) {
            runCatching {
                val code = JSONObject(meta.readText()).getInt("versionCode")
                if (code <= BuildConfig.VERSION_CODE) clearDownloaded(context)
            }.onFailure { clearDownloaded(context) }
        } else {
            // Khong co metadata: file cu khong dung duoc, xoa luon.
            clearDownloaded(context)
        }
    }

    /** Returns null when this app is already the newest version. */
    suspend fun check(): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "NekoRecord/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode != 200) error("GitHub tra ve ${conn.responseCode}")
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name")
                val code = parseVersionCode(tag)
                if (code <= BuildConfig.VERSION_CODE) return@runCatching null

                var apkUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url")
                            break
                        }
                    }
                }
                val url = apkUrl ?: error("Ban moi khong co file APK")
                UpdateInfo(code, tag.trimStart('v', 'V'), url)
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun download(context: Context, info: UpdateInfo): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                clearDownloaded(context)
                val dir = updateDir(context)
                val out = updateFile(context)
                val tmp = File(dir, "nekorecord-update.apk.part")
                if (tmp.exists()) tmp.delete()

                val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "NekoRecord/${BuildConfig.VERSION_NAME}")
                }
                try {
                    if (conn.responseCode !in 200..299) error("May chu tra ve ${conn.responseCode}")
                    conn.inputStream.use { input ->
                        tmp.outputStream().use { output -> input.copyTo(output) }
                    }
                } finally {
                    conn.disconnect()
                }
                if (tmp.length() < 100_000L) error("File tai ve khong hop le")
                if (out.exists()) out.delete()
                if (!tmp.renameTo(out)) error("Khong luu duoc file")
                // Luu metadata de nhan ra ban da tai khi quay lai app.
                JSONObject().apply {
                    put("versionCode", info.versionCode)
                    put("versionName", info.versionName)
                    put("apkUrl", info.apkUrl)
                }.let { metaFile(context).writeText(it.toString()) }
                out
            }
        }

    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    /** Takes the last number in the tag, e.g. "v1.0.42" -> 42. */
    private fun parseVersionCode(tag: String): Int {
        val numbers = Regex("\\d+").findAll(tag).map { it.value }.toList()
        return numbers.lastOrNull()?.toIntOrNull() ?: 0
    }
}
