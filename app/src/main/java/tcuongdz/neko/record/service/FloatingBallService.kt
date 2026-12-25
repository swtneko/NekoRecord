package tcuongdz.neko.record.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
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
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import tcuongdz.neko.record.App
import tcuongdz.neko.record.R
import tcuongdz.neko.record.power.ScreenDimmer
import tcuongdz.neko.record.ui.MainActivity

/**
 * Floating ball in the style of the LiveNow app: a small "NekoRecord" pill
 * that opens a vertical menu of round buttons (Live Now, Settings, Start)
 * and a close button.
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

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        showBall()
        // The system brings the ball back if it kills the process.
        return START_STICKY
    }

    override fun onDestroy() {
        root?.let { windowManager?.removeView(it) }
        root = null
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    /** Keeps the ball alive in the background with a quiet notice. */
    private fun startAsForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, App.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle("NekoRecord")
            .setContentText("Bóng nổi đang chạy nền")
            .setOngoing(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(open)
            .build()
        runCatching { ServiceCompat.startForeground(this, NOTIF_ID, notification, type) }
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
            x = (resources.displayMetrics.widthPixels - dp(92)).coerceAtLeast(0)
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
        // A small rounded label in the theme accent, like the pills in the app.
        val accent = accentColor()
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(accent, darken(accent, 0.3f))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#40FFFFFF"))
            }
            setPadding(dp(8), dp(4), dp(8), dp(4))
            elevation = dp(2).toFloat()
        }

        val label = TextView(this).apply {
            text = "NekoRecord"
            setTextColor(white)
            textSize = 8f
            maxLines = 1
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            letterSpacing = 0.03f
        }
        pill.addView(label)

        // Transparent padding keeps the touch target big without a bigger ball.
        val touchTarget = FrameLayout(this).apply {
            setPadding(dp(10), dp(8), dp(10), dp(8))
            addView(pill)
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        touchTarget.setOnTouchListener { view, event ->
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

        return touchTarget
    }

    /** Android 12+ theme accent, so the ball matches the app. */
    private fun accentColor(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { getColor(android.R.color.system_accent1_600) }.getOrDefault(red)
        } else {
            red
        }

    private fun darken(color: Int, amount: Float): Int = Color.rgb(
        (Color.red(color) * (1f - amount)).toInt().coerceIn(0, 255),
        (Color.green(color) * (1f - amount)).toInt().coerceIn(0, 255),
        (Color.blue(color) * (1f - amount)).toInt().coerceIn(0, 255)
    )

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
        column.addView(menuItem(android.R.drawable.ic_menu_view, "Giảm/Bật sáng") {
            val now = ScreenDimmer.toggle(this@FloatingBallService)
            android.widget.Toast.makeText(
                this@FloatingBallService,
                if (now) "Đã giảm sáng" else "Đã bật sáng",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            collapse()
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
            setColorFilter(accentColor(), PorterDuff.Mode.SRC_IN)
        }
        button.addView(icon, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
        return item(button, label)
    }

    /** A red ring, like the record button on a camera. */
    private fun recordItem(label: String, onClick: () -> Unit): View {
        val inner = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(3), accentColor())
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
        private const val NOTIF_ID = 43

        fun start(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !Settings.canDrawOverlays(context)
            ) return
            val intent = Intent(context, FloatingBallService::class.java)
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { runCatching { context.startService(intent) } }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingBallService::class.java))
        }
    }
}
