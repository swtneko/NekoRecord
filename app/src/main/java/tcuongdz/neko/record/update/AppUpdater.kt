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
                val dir = File(context.filesDir, "update").apply { mkdirs() }
                val out = File(dir, "nekorecord-update.apk")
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
