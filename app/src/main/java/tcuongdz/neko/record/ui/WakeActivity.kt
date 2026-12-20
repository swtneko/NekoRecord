package tcuongdz.neko.record.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import tcuongdz.neko.record.tiktok.TikTokLauncher
import tcuongdz.neko.record.service.MonitorBus

/**
 * Turns the screen on, asks the system to drop the lock screen, then opens
 * the TikTok live. It has no UI, so it finishes at once.
 */
class WakeActivity : ComponentActivity() {

    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val user = intent.getStringExtra(EXTRA_USER).orEmpty()
        val roomId = intent.getStringExtra(EXTRA_ROOM_ID)
        val preferApp = intent.getBooleanExtra(EXTRA_PREFER_APP, true)

        val keyguard = getSystemService(KeyguardManager::class.java)
        val handler = Handler(Looper.getMainLooper())
        handler.postDelayed({ openTikTok(user, roomId, preferApp) }, 1200)

        if (keyguard != null && keyguard.isKeyguardLocked) {
            keyguard.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() = openTikTok(user, roomId, preferApp)
                    override fun onDismissError() = openTikTok(user, roomId, preferApp)
                    override fun onDismissCancelled() = finish()
                }
            )
        } else {
            openTikTok(user, roomId, preferApp)
        }
    }

    private fun openTikTok(user: String, roomId: String?, preferApp: Boolean) {
        if (done) return
        done = true
        val ok = TikTokLauncher.open(this, user, roomId, preferApp)
        if (ok) {
            MonitorBus.log("TikTok opened (room=${roomId ?: "unknown"})")
        } else {
            MonitorBus.log("Cannot open TikTok: no app and no browser found")
        }
        finish()
    }

    companion object {
        private const val EXTRA_USER = "user"
        private const val EXTRA_ROOM_ID = "room_id"
        private const val EXTRA_PREFER_APP = "prefer_app"

        fun intent(context: Context, user: String, roomId: String?, preferApp: Boolean): Intent =
            Intent(context, WakeActivity::class.java)
                .putExtra(EXTRA_USER, user)
                .putExtra(EXTRA_ROOM_ID, roomId)
                .putExtra(EXTRA_PREFER_APP, preferApp)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
    }
}
