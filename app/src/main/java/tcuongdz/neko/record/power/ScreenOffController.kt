package tcuongdz.neko.record.power

import android.content.Context
import tcuongdz.neko.record.data.ScreenOffMethod

/** Screen power control through a direct ADB shell connection. */
object ScreenOffController {
    @Volatile private var turnedOffByUs = false

    /** KEYCODE_SLEEP and KEYCODE_WAKEUP always set the state; they never toggle. */
    private const val KEYCODE_SLEEP = 223
    private const val KEYCODE_WAKEUP = 224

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

        // Prefer turning only the display off (no lock, system keeps running).
        // `cmd display power-off/on 0` exists on Android 15+.
        val displayCmd = if (turnOn) "cmd display power-on 0" else "cmd display power-off 0"
        if (runShell(context, displayCmd)) {
            turnedOffByUs = !turnOn
            log(if (turnOn) "Đã bật màn hình qua ADB" else "Đã tắt màn hình qua ADB")
            return true
        }

        // Fallback for older Android: sleep/wake (may lock the screen).
        val keyCode = if (turnOn) KEYCODE_WAKEUP else KEYCODE_SLEEP
        if (!runShell(context, "input keyevent $keyCode")) {
            log("ADB không gửi được thao tác phím nguồn")
            return false
        }
        turnedOffByUs = !turnOn
        log(
            if (turnOn) "Đã gửi thao tác bật màn hình qua ADB"
            else "Đã gửi thao tác tắt màn hình qua ADB (có thể khoá màn hình trên Android < 15)"
        )
        return true
    }

    /**
     * Reads "is the screen on" from the first dump that answers. ROMs differ:
     * AOSP prints `Display Power: state=ON`, some print `mWakefulness`, and
     * vendor builds can hide one or both, so try several sources.
     */
    private suspend fun readDisplayState(context: Context): Boolean? {
        val power = NekoAdb.shell(context, "dumpsys power").getOrNull().orEmpty()
        matchState(power, "Display Power: state=(ON|OFF)")?.let { return it }
        matchWakefulness(power, "mWakefulness=(Awake|Asleep|Dozing)")?.let { return it }

        val display = NekoAdb.shell(context, "dumpsys display").getOrNull().orEmpty()
        matchState(display, "mScreenState=(ON|OFF)")?.let { return it }

        val policy = NekoAdb.shell(context, "dumpsys window policy").getOrNull().orEmpty()
        matchState(policy, "screenState=SCREEN_STATE_(ON|OFF)")?.let { return it }
        return null
    }

    private fun matchState(text: String, pattern: String): Boolean? =
        Regex(pattern, RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.equals("ON", ignoreCase = true)

    private fun matchWakefulness(text: String, pattern: String): Boolean? =
        Regex(pattern, RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)
            ?.let { it.equals("Awake", ignoreCase = true) }

    private suspend fun runShell(context: Context, command: String): Boolean {
        val output = NekoAdb.shell(context, command).getOrNull() ?: return false
        val lower = output.lowercase()
        return !lower.contains("error") &&
            !lower.contains("exception") &&
            !lower.contains("unknown command") &&
            !lower.contains("not found") &&
            !lower.contains("usage:")
    }
}
