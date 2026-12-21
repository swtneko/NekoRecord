package tcuongdz.neko.record

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_MONITOR,
            "NekoRecord",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows the monitor state"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERT, "Alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    companion object {
        const val CHANNEL_MONITOR = "nekorecord_monitor"
        const val CHANNEL_ALERT = "alert"
    }
}
