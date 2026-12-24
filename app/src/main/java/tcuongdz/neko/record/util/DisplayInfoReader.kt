package tcuongdz.neko.record.util

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import androidx.core.view.ViewCompat
import kotlin.math.abs

/** Display cutout (notch) insets in pixels. */
data class DisplayCutoutInfo(
    val safeInsetTopPx: Int,
    val safeInsetBottomPx: Int,
    val safeInsetLeftPx: Int,
    val safeInsetRightPx: Int
)

enum class ScreenOrientation { PORTRAIT, LANDSCAPE, UNDEFINED }

/**
 * A snapshot of the device display.
 *
 * [aspectRatio] is always >= 1: the long side divided by the short side, so a
 * 1080 x 2400 phone gives 2.22. [aspectRatioExact] is the same value as a
 * reduced string ("20:9"), and [aspectRatioStandard] is the closest well known
 * ratio ("20:9", "19.5:9", "16:9", ...). Use [orientation] to know which way
 * the screen is turned.
 */
data class DisplayInfo(
    val widthPx: Int,
    val heightPx: Int,
    val widthDp: Float,
    val heightDp: Float,
    val density: Float,
    val densityDpi: Int,
    val scaledDensity: Float,
    val aspectRatio: Float,
    val aspectRatioExact: String,
    val aspectRatioStandard: String?,
    val refreshRateHz: Float,
    val supportedRefreshRatesHz: List<Float>,
    val orientation: ScreenOrientation,
    val rotationDegrees: Int,
    val cutout: DisplayCutoutInfo?
)

/**
 * Reads the display size, density, ratio, refresh rate and cutout.
 *
 * Uses WindowManager.currentWindowMetrics on Android 11+ and the display
 * metrics on older versions. The cutout is only filled when [context] is an
 * Activity whose window is attached.
 *
 * ```
 * val info = DisplayInfoReader.read(this)   // this = Activity or any Context
 * Text("${info.widthPx} x ${info.heightPx} px, ${info.aspectRatioStandard}")
 * ```
 */
object DisplayInfoReader {

    /** Well known ratios, long side first. */
    private val STANDARD_RATIOS = listOf(
        1.0f to "1:1",
        4f / 3f to "4:3",
        3f / 2f to "3:2",
        16f / 10f to "16:10",
        16f / 9f to "16:9",
        18f / 9f to "18:9",
        19.5f / 9f to "19.5:9",
        20f / 9f to "20:9",
        21f / 9f to "21:9"
    )

    /** Max distance from a standard ratio before we report null. */
    private const val RATIO_TOLERANCE = 0.06f

    fun read(context: Context): DisplayInfo {
        val metrics = context.resources.displayMetrics
        val windowManager = context.getSystemService(WindowManager::class.java)

        val widthPx: Int
        val heightPx: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null) {
            val bounds = windowManager.currentWindowMetrics.bounds
            widthPx = bounds.width()
            heightPx = bounds.height()
        } else {
            widthPx = metrics.widthPixels
            heightPx = metrics.heightPixels
        }

        val longSide = maxOf(widthPx, heightPx)
        val shortSide = minOf(widthPx, heightPx).coerceAtLeast(1)
        val ratio = longSide.toFloat() / shortSide

        val display = context.displayOf(windowManager)
        val modes = display?.supportedModes
            ?.map { roundRate(it.refreshRate) }
            ?.distinct()
            ?.sorted()
            .orEmpty()

        return DisplayInfo(
            widthPx = widthPx,
            heightPx = heightPx,
            widthDp = widthPx / metrics.density,
            heightDp = heightPx / metrics.density,
            density = metrics.density,
            densityDpi = metrics.densityDpi,
            scaledDensity = metrics.scaledDensity,
            aspectRatio = ratio,
            aspectRatioExact = exactRatio(longSide, shortSide),
            aspectRatioStandard = nearestStandard(ratio),
            refreshRateHz = display?.refreshRate ?: 0f,
            supportedRefreshRatesHz = modes,
            orientation = orientationOf(context.resources.configuration.orientation),
            rotationDegrees = rotationDegrees(display?.rotation ?: 0),
            cutout = cutoutOf(context)
        )
    }

    private fun Context.displayOf(windowManager: WindowManager?) = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) getDisplay()
        else @Suppress("DEPRECATION") windowManager?.defaultDisplay
    }.getOrNull()

    private fun orientationOf(value: Int) = when (value) {
        Configuration.ORIENTATION_PORTRAIT -> ScreenOrientation.PORTRAIT
        Configuration.ORIENTATION_LANDSCAPE -> ScreenOrientation.LANDSCAPE
        else -> ScreenOrientation.UNDEFINED
    }

    /** Display rotation to the clockwise degrees the picture is turned. */
    private fun rotationDegrees(rotation: Int) = when (rotation) {
        1 -> 90
        2 -> 180
        3 -> 270
        else -> 0
    }

    private fun nearestStandard(ratio: Float): String? = STANDARD_RATIOS
        .minByOrNull { abs(it.first - ratio) }
        ?.takeIf { abs(it.first - ratio) <= RATIO_TOLERANCE }
        ?.second

    private fun exactRatio(longSide: Int, shortSide: Int): String {
        val divisor = gcd(longSide, shortSide)
        return "${longSide / divisor}:${shortSide / divisor}"
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = a.coerceAtLeast(1)
        var y = b.coerceAtLeast(1)
        while (y != 0) {
            val temp = y
            y = x % y
            x = temp
        }
        return x
    }

    /** Keep refresh rates readable: 59.94 -> 59.94, 60.000004 -> 60. */
    private fun roundRate(rate: Float) = (rate * 100f).toInt() / 100f

    private fun cutoutOf(context: Context): DisplayCutoutInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val activity = context as? Activity ?: return null
        val insets = ViewCompat.getRootWindowInsets(activity.window.decorView) ?: return null
        val cutout = insets.displayCutout ?: return null
        return DisplayCutoutInfo(
            safeInsetTopPx = cutout.safeInsetTop,
            safeInsetBottomPx = cutout.safeInsetBottom,
            safeInsetLeftPx = cutout.safeInsetLeft,
            safeInsetRightPx = cutout.safeInsetRight
        )
    }
}
