package tcuongdz.neko.record.power

import android.content.Context
import android.os.Build
import tcuongdz.neko.record.data.ScreenOffMethod

/** Turns the phone screen panel off and on while recording. */
object ScreenOffController {

    fun turnOff(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean {
        if (method != ScreenOffMethod.SHIZUKU) {
            log("Tắt màn hình cần Shizuku. Chạy lệnh thủ công nếu dùng ADB.")
            return false
        }
        if (!shizukuReady()) {
            log("Shizuku chưa chạy hoặc chưa cấp quyền")
            return false
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            log("Tắt màn hình qua Shizuku chỉ hỗ trợ Android 15 trở lên")
            return false
        }
        log("Tắt màn hình qua Shizuku")
        return runShizuku("cmd", "display", "power-off", "0")
            .also { ok -> if (!ok) log("Tắt màn hình thất bại") }
    }

    fun turnOn(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean {
        if (method != ScreenOffMethod.SHIZUKU) return false
        if (!shizukuReady()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
        log("Bật lại màn hình qua Shizuku")
        return runShizuku("cmd", "display", "power-on", "0")
    }

    fun isReady(): Boolean = shizukuReady()

    private fun shizukuReady(): Boolean = runCatching {
        val cls = Class.forName("rikka.shizuku.Shizuku")
        val ping = cls.getMethod("pingBinder")
        val check = cls.getMethod("checkSelfPermission")
        ping.invoke(null) == true && check.invoke(null) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private fun runShizuku(vararg command: String): Boolean = runCatching {
        val cls = Class.forName("rikka.shizuku.Shizuku")
        val newProcess = cls.getMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        val process = newProcess.invoke(null, command, null, null) as Process
        process.waitFor()
        process.exitValue() == 0
    }.getOrElse { false }
}