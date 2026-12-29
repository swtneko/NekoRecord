package tcuongdz.neko.record.service

import android.os.SystemClock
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
    val log: List<String> = emptyList(),
    /** True between the start and the end of one recording/stream. */
    val capturing: Boolean = false,
    val paused: Boolean = false,
    val covered: Boolean = false,
    /** [SystemClock.elapsedRealtime] values used for the timer. */
    val captureStartMs: Long = 0L,
    val pauseStartMs: Long = 0L,
    val pausedTotalMs: Long = 0L
) {
    /** Recorded time, without the paused parts. */
    fun recordedMs(now: Long): Long {
        if (!capturing) return 0L
        val end = if (paused) pauseStartMs else now
        return (end - captureStartMs - pausedTotalMs).coerceAtLeast(0L)
    }
}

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

    fun captureStarted() {
        _state.value = _state.value.copy(
            capturing = true, paused = false, covered = false,
            captureStartMs = SystemClock.elapsedRealtime(), pauseStartMs = 0L, pausedTotalMs = 0L
        )
    }

    fun captureStopped() {
        _state.value = _state.value.copy(capturing = false, paused = false, covered = false)
    }

    fun setPaused(paused: Boolean) {
        val s = _state.value
        if (s.paused == paused) return
        val now = SystemClock.elapsedRealtime()
        _state.value = if (paused) {
            s.copy(paused = true, pauseStartMs = now)
        } else {
            s.copy(paused = false, pausedTotalMs = s.pausedTotalMs + (now - s.pauseStartMs))
        }
    }

    fun setCovered(covered: Boolean) {
        _state.value = _state.value.copy(covered = covered)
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
