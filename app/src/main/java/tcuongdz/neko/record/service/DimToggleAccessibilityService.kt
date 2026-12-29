package tcuongdz.neko.record.service

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import tcuongdz.neko.record.power.ScreenDimmer

/**
 * Optional accessibility service: toggles the deep-dim overlay with a triple
 * press of the volume-down key. Enable it in Android Settings > Accessibility.
 */
class DimToggleAccessibilityService : AccessibilityService() {

    private var lastPressMs: Long = 0L
    private var pressCount: Int = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {
        // Not used; key events are handled in onKeyEvent.
    }

    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false
        if (event.keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) return false

        val now = System.currentTimeMillis()
        if (now - lastPressMs > 1000L) {
            pressCount = 0
        }
        pressCount++
        lastPressMs = now

        if (pressCount >= 3) {
            pressCount = 0
            val nowDimmed = ScreenDimmer.toggle(applicationContext)
            // Consume the key event so volume does not change.
            return true
        }
        return false
    }
}