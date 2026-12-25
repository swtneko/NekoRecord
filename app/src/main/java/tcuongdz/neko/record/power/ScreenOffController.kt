package tcuongdz.neko.record.power

import android.content.Context
import tcuongdz.neko.record.data.ScreenOffMethod

/** Screen power control through a direct ADB shell connection. */
object ScreenOffController {
    @Volatile private var turnedOffByUs = false

    suspend fun turnOff(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean =
        setScreenPower(context, method, turnOn = false, log = log)

    suspend fun turnOn(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean {
        if (!turnedOffByUs) return false
        val result = setScreenPower(context, method, turnOn = true, log = log)
        if (result) turnedOffByUs = false
        return result
    }

    fun isReady(): Boolean = NekoAdb.isConnected()

    private suspend fun setScreenPower(
        context: Context,
        method: ScreenOffMethod,
        turnOn: Boolean,
        log: (String) -> Unit
    ): Boolean {
        if (method != ScreenOffMethod.ADB) {
            log("Chưa chọn cách kết nối ADB. Vào Cài đặt > Nâng cao để bật.")
            return false
        }
        if (!NekoAdb.autoConnect(context)) {
            log("Chưa kết nối được ADB. Ghép đôi/kết nối lại trong Cài đặt > Nâng cao.")
            return false
        }

        val state = readDisplayState(context)
        if (state == null) {
            log("Không đọc được trạng thái màn hình qua ADB. Không gửi phím nguồn để tránh bật/tắt nhầm.")
            return false
        }
        if (state == turnOn) {
            turnedOffByUs = !turnOn
            log(if (turnOn) "Màn hình đã bật" else "Màn hình đã tắt")
            return true
        }

        // Same trick scrcpy uses: one power-key press flips an already-on display off.
        val ok = runCommand(context, "input", "keyevent", "KEYCODE_POWER")
        if (!ok) {
            log("ADB không gửi được thao tác phím nguồn")
            return false
        }
        turnedOffByUs = !turnOn
        log(if (turnOn) "Đã gửi thao tác bật màn hình qua ADB" else "Đã gửi thao tác tắt màn hình qua ADB")
        return true
    }

    private suspend fun readDisplayState(context: Context): Boolean? {
        val output = NekoAdb.shell(context, "dumpsys power").getOrNull() ?: return null
        return Regex("Display Power: state=(ON|OFF)", RegexOption.IGNORE_CASE)
            .find(output)?.groupValues?.get(1)?.equals("ON", ignoreCase = true)
    }

    private suspend fun runCommand(context: Context, vararg command: String): Boolean =
        NekoAdb.shell(context, command.joinToString(" ")).isSuccess
}
