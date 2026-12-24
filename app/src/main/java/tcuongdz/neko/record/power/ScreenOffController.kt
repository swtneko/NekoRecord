package tcuongdz.neko.record.power

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import tcuongdz.neko.record.data.ScreenOffMethod

/** Screen power control through Shizuku's shell process. */
object ScreenOffController {
    @Volatile private var turnedOffByUs = false

    fun turnOff(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean =
        setScreenPower(method, turnOn = false, log = log)

    fun turnOn(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean {
        if (!turnedOffByUs) return false
        val result = setScreenPower(method, turnOn = true, log = log)
        if (result) turnedOffByUs = false
        return result
    }

    fun isReady(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private fun setScreenPower(method: ScreenOffMethod, turnOn: Boolean, log: (String) -> Unit): Boolean {
        if (method != ScreenOffMethod.SHIZUKU) {
            log("ADB USB/không dây chưa được NekoRecord kết nối. Hãy chọn Shizuku.")
            return false
        }
        if (!isReady()) {
            log("Shizuku chưa chạy hoặc chưa cấp quyền cho NekoRecord")
            return false
        }

        val state = readDisplayState()
        if (state == null) {
            log("Không đọc được trạng thái màn hình qua Shizuku. Không gửi phím nguồn để tránh bật/tắt nhầm.")
            return false
        }
        if (state == turnOn) {
            if (turnOn) turnedOffByUs = false else turnedOffByUs = true
            log(if (turnOn) "Màn hình đã bật" else "Màn hình đã tắt")
            return true
        }

        // scrcpy injects one power-key press to turn an already-on display off.
        val ok = runCommand("input", "keyevent", "KEYCODE_POWER")
        if (!ok) {
            log("Shizuku không chạy được thao tác phím nguồn giống scrcpy")
            return false
        }
        if (turnOn) turnedOffByUs = false else turnedOffByUs = true
        log(if (turnOn) "Đã gửi thao tác bật màn hình qua Shizuku" else "Đã gửi thao tác tắt màn hình qua Shizuku")
        return true
    }

    private fun readDisplayState(): Boolean? = runCatching {
        val process = ShizukuShell.start(arrayOf("dumpsys", "power")) ?: return null
        val output = process.inputStream.bufferedReader().use { it.readText() }
        if (process.waitFor() != 0) return null
        Regex("Display Power: state=(ON|OFF)", RegexOption.IGNORE_CASE)
            .find(output)?.groupValues?.get(1)?.equals("ON", ignoreCase = true)
    }.getOrNull()

    private fun runCommand(vararg command: String): Boolean = runCatching {
        val process = ShizukuShell.start(arrayOf(*command)) ?: return false
        process.waitFor() == 0
    }.getOrDefault(false)
}
