package tcuongdz.neko.record.tiktok

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Opens the TikTok live room, in the app when possible, else in a browser. */
object TikTokLauncher {

    private val appPackages = listOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.zhiliaoapp.musically.go"
    )

    /** @return true when a handler was found. */
    fun open(context: Context, user: String, roomId: String?, preferApp: Boolean): Boolean {
        val cleanUser = user.trim().removePrefix("@")

        if (preferApp) {
            for (pkg in appPackages) {
                if (roomId != null) {
                    val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse("snssdk1128://live?room_id=$roomId"))
                    deepLink.setPackage(pkg)
                    deepLink.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (context.startActivitySafe(deepLink)) return true
                }
                val profile = Intent(Intent.ACTION_VIEW, Uri.parse("snssdk1128://user/profile/${cleanUser}"))
                profile.setPackage(pkg)
                profile.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (context.startActivitySafe(profile)) return true
            }
        }

        val webUrl = if (roomId != null) {
            "https://www.tiktok.com/@$cleanUser/live"
        } else {
            "https://www.tiktok.com/@$cleanUser/live"
        }
        val web = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
        web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return context.startActivitySafe(web)
    }

    private fun Context.startActivitySafe(intent: Intent): Boolean = runCatching {
        startActivity(intent)
        true
    }.getOrDefault(false)
}
