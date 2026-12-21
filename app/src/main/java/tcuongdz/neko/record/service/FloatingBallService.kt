package tcuongdz.neko.record.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import tcuongdz.neko.record.ui.MainActivity

/**
 * Floating ball in the style of the LiveNow app: a small round "LIVE NOW"
 * badge that opens a vertical menu of round buttons (Live Now, Settings,
 * Start) and a close button.
 */
class FloatingBallService : Service() {

    private var windowManager: WindowManager? = null
    private var root: LinearLayout? = null
    private var ball: View? = null
    private var menu: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null

    private val red = Color.parseColor("#FF0033")
    private val white = Color.WHITE

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        showBall()
    }

    override fun onDestroy() {
        root?.let { windowManager?.removeView(it) }
        root = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun showBall() {
        if (root != null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val collapsed = buildCollapsed()
        val expanded = buildMenu()
        expanded.visibility = View.GONE
        container.addView(collapsed)
        container.addView(expanded)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (resources.displayMetrics.widthPixels - dp(88)).coerceAtLeast(0)
            y = dp(240)
        }

        wm.addView(container, lp)
        root = container
        ball = collapsed
        menu = expanded
        params = lp
    }

    // ------------------------------------------------------------- collapsed

    private fun buildCollapsed(): View {
        val badge = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(red)
            }
            setPadding(dp(6), dp(4), dp(8), dp(4))
        }

        val live = TextView(this).apply {
            text = "LIVE"
            setTextColor(red)
            textSize = 9f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = dp(3).toFloat()
                setColor(white)
            }
            setPadding(dp(3), dp(1), dp(3), dp(1))
        }
        val now = TextView(this).apply {
            text = "NOW"
            setTextColor(white)
            textSize = 9f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(4), 0, 0, 0)
        }
        badge.addView(live)
        badge.addView(now)

        val circle = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#B3555555"))
            }
            addView(badge, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            ))
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        circle.setOnTouchListener { view, event ->
            val lp = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    lp.x = startX + dx
                    lp.y = startY + dy
                    windowManager?.updateViewLayout(root, lp)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) expand()
                    true
                }
                else -> false
            }
        }

        val size = dp(72)
        return FrameLayout(this).apply {
            addView(circle, FrameLayout.LayoutParams(size, size))
        }
    }

    // ---------------------------------------------------------------- expanded

    private fun buildMenu(): LinearLayout {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        column.addView(menuItem(android.R.drawable.ic_menu_camera, "Live Now") {
            openApp(tab = 1)
        })
        column.addView(menuItem(android.R.drawable.ic_menu_preferences, "Settings") {
            openApp(tab = 4)
        })
        column.addView(recordItem("Start") {
            openApp(tab = 0, autoStart = true)
        })
        column.addView(closeItem())
        return column
    }

    private fun menuItem(iconRes: Int, label: String, onClick: () -> Unit): View {
        val button = FrameLayout(this).apply {
            background = circleDrawable(white)
            isClickable = true
            setOnClickListener { onClick() }
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(red, PorterDuff.Mode.SRC_IN)
        }
        button.addView(icon, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
        return item(button, label)
    }

    /** A red ring, like the record button on a camera. */
    private fun recordItem(label: String, onClick: () -> Unit): View {
        val inner = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(3), red)
                setColor(Color.TRANSPARENT)
            }
        }
        val button = FrameLayout(this).apply {
            background = circleDrawable(white)
            isClickable = true
            setOnClickListener { onClick() }
        }
        button.addView(inner, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
        return item(button, label)
    }

    private fun closeItem(): View {
        val button = FrameLayout(this).apply {
            background = circleDrawable(Color.parseColor("#CC444444"))
            isClickable = true
            setOnClickListener { collapse() }
        }
        val cross = TextView(this).apply {
            text = "✕"
            setTextColor(white)
            textSize = 20f
        }
        button.addView(cross, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        return item(button, null)
    }

    private fun item(button: View, label: String?): View {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(6), 0, dp(10))
        }
        column.addView(button, LinearLayout.LayoutParams(dp(56), dp(56)))
        if (label != null) {
            val text = TextView(this).apply {
                text = label
                setTextColor(white)
                textSize = 12f
                gravity = Gravity.CENTER
                setShadowLayer(4f, 0f, 1f, Color.BLACK)
                setPadding(0, dp(4), 0, 0)
            }
            column.addView(text)
        }
        return column
    }

    private fun circleDrawable(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    // ---------------------------------------------------------------- actions

    private fun expand() {
        ball?.visibility = View.GONE
        menu?.visibility = View.VISIBLE
        root?.let { r -> params?.let { windowManager?.updateViewLayout(r, it) } }
    }

    private fun collapse() {
        menu?.visibility = View.GONE
        ball?.visibility = View.VISIBLE
        root?.let { r -> params?.let { windowManager?.updateViewLayout(r, it) } }
    }

    private fun openApp(tab: Int, autoStart: Boolean = false) {
        collapse()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_TAB, tab)
            if (autoStart) putExtra(MainActivity.EXTRA_AUTO_START, true)
        }
        startActivity(intent)
    }

    companion object {
        fun start(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !Settings.canDrawOverlays(context)
            ) return
            context.startService(Intent(context, FloatingBallService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingBallService::class.java))
        }
    }
}
