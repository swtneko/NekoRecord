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
            // High importance, so the "type the pairing code" reply pops up.
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ADB_PAIRING,
                    "ADB pairing",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Wireless debugging pairing asks for the 6-digit code here"
                }
            )
        }
    }

    companion object {
        const val CHANNEL_MONITOR = "nekorecord_monitor"
        const val CHANNEL_ALERT = "alert"
        const val CHANNEL_ADB_PAIRING = "adb_pairing"
    }
}
