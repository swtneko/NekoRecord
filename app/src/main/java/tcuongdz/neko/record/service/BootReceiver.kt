package tcuongdz.neko.record.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import tcuongdz.neko.record.data.SettingsRepository

/**
 * Brings the floating ball back after the phone starts or after the app is
 * updated, so the background state is kept without opening the app.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != ACTION_QUICKBOOT
        ) {
            return
        }
        val cur = SettingsRepository(context).current
        if (cur.remoteEnabled) RemoteService.start(context)
        if (!cur.floatingBallEnabled) return
        runCatching { FloatingBallService.start(context) }
            .onSuccess { MonitorBus.log("Đã khôi phục bóng nổi cùng app") }
            .onFailure { MonitorBus.log("Không khôi phục được bóng nổi: ${it.message}") }
    }

    private companion object {
        const val ACTION_QUICKBOOT = "android.intent.action.QUICKBOOT_POWERON"
    }
}
