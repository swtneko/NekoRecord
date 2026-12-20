package tcuongdz.neko.record.capture

/**
 * Simple auto bitrate.
 *
 * Every [sampleSeconds] the engine reports the bitrate it really sends.
 * If the real bitrate stays far under the target, the network cannot carry it,
 * so the target goes down. When the real bitrate fills the target again and the
 * link has spare room, the target goes back up slowly.
 */
class AdaptiveBitrate(
    private val minKbps: Int,
    private val maxKbps: Int,
    private var targetKbps: Int,
    private val onApply: (Int) -> Unit,
    private val onLog: (String) -> Unit
) {
    private var lowSamples = 0
    private var goodSamples = 0

    fun sample(actualKbps: Int, linkDownKbps: Int) {
        if (targetKbps <= 0) return

        if (actualKbps > 0 && actualKbps < targetKbps * 0.7) {
            lowSamples++
            goodSamples = 0
        } else if (actualKbps > targetKbps * 0.9) {
            lowSamples = 0
            goodSamples++
        } else {
            lowSamples = 0
            goodSamples = 0
        }

        if (lowSamples >= 3) {
            lowSamples = 0
            change((targetKbps * 0.8).toInt(), "network is slow")
        } else if (goodSamples >= 4 && linkDownKbps > targetKbps * 2.2) {
            goodSamples = 0
            change((targetKbps * 1.1).toInt(), "spare bandwidth")
        }
    }

    private fun change(newValue: Int, why: String) {
        val clamped = newValue.coerceIn(minKbps, maxKbps)
        if (clamped == targetKbps) return
        targetKbps = clamped
        onApply(clamped)
        onLog("Auto bitrate: ${clamped} kbps ($why)")
    }
}
