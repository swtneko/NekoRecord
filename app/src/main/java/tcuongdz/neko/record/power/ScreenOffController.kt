package tcuongdz.neko.record.power

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tcuongdz.neko.record.data.ScreenOffMethod

/** Screen power control through a direct ADB shell connection. */
object ScreenOffController {
    @Volatile private var turnedOffByUs = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var keepOffJob: Job? = null

    /** KEYCODE_SLEEP and KEYCODE_WAKEUP always set the state; they never toggle. */
    private const val KEYCODE_SLEEP = 223
    private const val KEYCODE_WAKEUP = 224

    suspend fun turnOff(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean {
        val ok = setScreenPower(context, method, turnOn = false, log = log)
        if (ok) startKeepOff(context, method)
        return ok
    }

    suspend fun turnOn(context: Context, method: ScreenOffMethod, log: (String) -> Unit): Boolean {
        stopKeepOff()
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
            if (turnOn) log("Đã bật màn hình qua ADB") else log("Đã tắt màn hình qua ADB")
            return true
        }

        // Fallback for older Android: sleep/wake (may lock the screen).
        val keyCode = if (turnOn) KEYCODE_WAKEUP else KEYCODE_SLEEP
        if (!runShell(context, "input keyevent $keyCode")) {
            log("ADB không gửi được thao tác phím nguồn")
            return false
        }
        turnedOffByUs = !turnOn
        if (turnOn) log("Đã gửi thao tác bật màn hình qua ADB")
        else log("Đã gửi thao tác tắt màn hình qua ADB (có thể khoá màn hình trên Android < 15)")
        return true
    }

    /**
     * Keep the display off while recording. Only re-apply power-off when the
     * primary display clearly reports an ON state; calling power-off while it is
     * already off can crash some ROMs. Stop after repeated failures.
     */
    private fun startKeepOff(context: Context, method: ScreenOffMethod) {
        stopKeepOff()
        keepOffJob = scope.launch {
            var consecutiveFailures = 0
            while (turnedOffByUs) {
                delay(4000)
                if (!turnedOffByUs) break
                if (!NekoAdb.autoConnect(context)) continue
                // Only re-apply if the display clearly reports ON.
                val state = runCatching { displayState(context) }.getOrNull()
                if (state != DisplayState.ON) {
                    consecutiveFailures = 0
                    continue
                }
                val ok = runCatching { NekoAdb.shell(context, "cmd display power-off 0").getOrNull() }.getOrNull()
                val success = ok != null && !ok.lowercase().let {
                    it.contains("error") || it.contains("exception") || it.contains("unknown command") ||
                        it.contains("not found") || it.contains("usage:")
                }
                if (success) {
                    consecutiveFailures = 0
                } else {
                    consecutiveFailures++
                    if (consecutiveFailures >= 3) {
                        // Stop hammering; the device may not support repeated calls.
                        break
                    }
                }
            }
        }
    }

    private fun stopKeepOff() {
        keepOffJob?.cancel()
        keepOffJob = null
    }

    private enum class DisplayState { ON, OFF, UNKNOWN }

    /**
     * Reads the primary display state. Returns ON only when a field clearly says
     * ON; OFF when clearly OFF; UNKNOWN otherwise (treated as "do not re-apply",
     * to avoid crashes).
     */
    private suspend fun displayState(context: Context): DisplayState {
        val displayOut = NekoAdb.shell(context, "dumpsys display").getOrNull()
        if (displayOut != null) {
            val lower = displayOut.lowercase()
            val committed = Regex("committedstate[^a-z0-9]*(on|off|doze)").find(lower)?.groupValues?.get(1)
            val state = committed ?: Regex("state[^a-z0-9]*(on|off|doze)").find(lower)?.groupValues?.get(1)
            val chosen = committed ?: state
            when (chosen) {
                "on" -> return DisplayState.ON
                "off", "doze" -> return DisplayState.OFF
            }
        }
        val powerOut = NekoAdb.shell(context, "dumpsys power").getOrNull()
        if (powerOut != null) {
            val lower = powerOut.lowercase()
            val m = Regex("display power[^a-z0-9]*(on|off)").find(lower)
                ?: Regex("minteractive[^a-z0-9]*(true|false)").find(lower)
            val v = m?.groupValues?.get(1)
            when (v) {
                "on", "true" -> return DisplayState.ON
                "off", "false" -> return DisplayState.OFF
            }
        }
        return DisplayState.UNKNOWN
    }

    private suspend fun runShell(context: Context, command: String): Boolean {
        val output = NekoAdb.shell(context, command).getOrNull() ?: return false
        val lower = output.lowercase()
        return !lower.contains("error") &&
            !lower.contains("exception") &&
            !lower.contains("unknown command") &&
            !lower.contains("not found") &&
            !lower.contains("usage:")
    }

    private suspend fun runShellSilent(context: Context, command: String) {
        runCatching { NekoAdb.shell(context, command) }
    }
}
