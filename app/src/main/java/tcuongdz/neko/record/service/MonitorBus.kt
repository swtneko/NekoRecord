package tcuongdz.neko.record.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Phase { IDLE, WAITING, OPENING, LIVE, ENDING, REBOOT }

data class MonitorState(
    val running: Boolean = false,
    val phase: Phase = Phase.IDLE,
    val details: String = "",
    val hasProjection: Boolean = false,
    val currentBitrateKbps: Int = 0,
    val log: List<String> = emptyList()
)

/** Shared state between the service and the UI. */
object MonitorBus {

    private val _state = MutableStateFlow(MonitorState())
    val state: StateFlow<MonitorState> = _state

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun setRunning(running: Boolean) {
        _state.value = _state.value.copy(running = running)
    }

    fun setPhase(phase: Phase, details: String = "") {
        _state.value = _state.value.copy(phase = phase, details = details)
    }

    fun setProjection(has: Boolean) {
        _state.value = _state.value.copy(hasProjection = has)
    }

    fun setBitrate(kbps: Int) {
        _state.value = _state.value.copy(currentBitrateKbps = kbps)
    }

    fun log(message: String) {
        val line = "${timeFormat.format(Date())}  $message"
        val list = (_state.value.log + line).takeLast(300)
        _state.value = _state.value.copy(log = list)
    }

    fun clearLog() {
        _state.value = _state.value.copy(log = emptyList())
    }
}
