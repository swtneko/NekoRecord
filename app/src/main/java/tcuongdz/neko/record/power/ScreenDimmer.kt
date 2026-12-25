package tcuongdz.neko.record.power

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout

/**
 * Dims the screen as deeply as possible without turning it off.
 *
 * Two layers are used:
 *  1. System brightness is set to 0 (the hardware minimum).
 *  2. A black overlay window is added on top with a high alpha, which darkens
 *     the screen below the hardware minimum.
 *
 * The previous brightness is saved and restored by [restore].
 */
object ScreenDimmer {

    private var overlayView: View? = null
    private var dimmed: Boolean = false

    val isDimmed: Boolean get() = dimmed

    /** Dim the screen as deeply as possible. Safe to call repeatedly. */
    fun dim(context: Context, alpha: Float = 0.92f) {
        if (dimmed) return
        val appContext = context.applicationContext
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return

        // Add a black overlay on top of everything. The overlay also asks the
        // system for the lowest hardware brightness while it is visible.
        runCatching {
            val overlay = FrameLayout(appContext).apply {
                setBackgroundColor(Color.BLACK)
                this.alpha = alpha.coerceIn(0.5f, 0.98f)
            }
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                screenBrightness = 0.01f
            }
            wm.addView(overlay, params)
            overlayView = overlay
        }

        dimmed = true
    }

    /** Restore the original brightness and remove the overlay. */
    fun restore(context: Context) {
        if (!dimmed && overlayView == null) return
        val appContext = context.applicationContext
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        runCatching { overlayView?.let { wm?.removeView(it) } }
        overlayView = null
        dimmed = false
    }

    /** Toggle between dimmed and normal. */
    fun toggle(context: Context): Boolean {
        return if (dimmed) {
            restore(context)
            false
        } else {
            dim(context)
            true
        }
    }
}