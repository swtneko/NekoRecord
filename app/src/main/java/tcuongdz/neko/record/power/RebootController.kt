package tcuongdz.neko.record.power

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import tcuongdz.neko.record.admin.NekoRecordAdmin
import tcuongdz.neko.record.data.RebootMethod

/**
 * Restarts the phone. Every path needs extra help from the user:
 * - ROOT: the su binary must be installed.
 * - ADB: the app must be connected via Wireless debugging or classic ADB
 *   (Settings > Nâng cao).
 * - DEVICE_OWNER: the app must be the device owner (set with adb, see README).
 */
object RebootController {

    suspend fun reboot(context: Context, method: RebootMethod, log: (String) -> Unit): Boolean {
        val appContext = context.applicationContext
        return when (method) {
            RebootMethod.ROOT -> rootReboot(appContext, log)
            RebootMethod.ADB -> adbReboot(appContext, log)
            RebootMethod.DEVICE_OWNER -> deviceOwnerReboot(appContext, log)
            RebootMethod.NONE -> {
                log("Reboot is off")
                false
            }
        }
    }

    private fun rootReboot(context: Context, log: (String) -> Unit): Boolean {
        log("Reboot with root")
        return exec(listOf("su", "-c", "reboot"))
            .also { ok -> if (!ok) log("Root reboot failed") }
    }

    private suspend fun adbReboot(context: Context, log: (String) -> Unit): Boolean {
        log("Reboot qua ADB")
        if (!NekoAdb.autoConnect(context)) {
            log("ADB reboot failed: chưa kết nối ADB")
            return false
        }
        val result = NekoAdb.shell(context, "reboot")
        if (result.isFailure) {
            log("ADB reboot failed: ${result.exceptionOrNull()?.message}")
            return false
        }
        return true
    }

    private fun deviceOwnerReboot(context: Context, log: (String) -> Unit): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        if (dpm == null || !dpm.isDeviceOwnerApp(context.packageName)) {
            log("This app is not the device owner")
            return false
        }
        log("Reboot with Device Owner")
        return runCatching {
            dpm.reboot(ComponentName(context, NekoRecordAdmin::class.java))
            true
        }.getOrElse {
            log("Device Owner reboot failed: ${it.message}")
            false
        }
    }

    private fun exec(command: List<String>): Boolean = runCatching {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        process.waitFor()
        true
    }.getOrElse { false }
}
