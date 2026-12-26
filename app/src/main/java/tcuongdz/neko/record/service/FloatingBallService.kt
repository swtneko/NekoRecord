package tcuongdz.neko.record.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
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
import tcuongdz.neko.record.data.SettingsRepository
import tcuongdz.neko.record.power.ScreenDimmer
import tcuongdz.neko.record.ui.MainActivity
import java.util.Locale

/**
 * Floating ball in the style of the LiveNow app, in the blue of the logo.
 * Idle: NekoRecord, Cài đặt, Bắt đầu. Running: the recorded time, with Dừng,
 * Tạm dừng and Che màn. The dim switch is always there.
 */
class FloatingBallService : Service() {

    private var windowManager: WindowManager? = null
    private var root: FrameLayout? = null
    private var ball: View? = null
    private var menu: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null

    private var logoView: View? = null
    private var timerView: TextView? = null
    private var ballX = 0
    private var ballY = 0
    private var shownMenuKey = ""

    private val blue = Color.parseColor("#2C69D9")
    private val white = Color.WHITE

    private val handler = Handler(Looper.getMainLooper())
    private var ticks = 0
    private val tick = object : Runnable {
        override fun run() {
            refreshBall()
            if (++ticks % 4 == 0) applySizeChange()
            handler.postDelayed(this, 500)
        }
    }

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
        handler.removeCallbacks(tick)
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

    private var builtPercent = 100
    private var lastX = -1
    private var lastY = -1

    private fun percent(): Int =
        SettingsRepository(this).current.floatingBallSizePercent.coerceIn(50, 180)

    private fun scale() = builtPercent / 100f

    /** Size in px for a dp value, with the user's ball size applied. */
    private fun sdp(value: Int): Int = (dp(value) * scale()).toInt().coerceAtLeast(1)

    /** Rebuilds the ball when the size setting changed, keeping its place. */
    private fun applySizeChange() {
        if (percent() == builtPercent || root == null) return
        val lp = params
        if (lp != null) {
            lastX = if (menu?.visibility == View.VISIBLE) ballX else lp.x
            lastY = if (menu?.visibility == View.VISIBLE) ballY else lp.y
        }
        root?.let { runCatching { windowManager?.removeView(it) } }
        root = null
        showBall()
    }

    private fun showBall() {
        if (root != null) return
        builtPercent = percent()
        if (!Settings.canDrawOverlays(this)) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val container = FrameLayout(this)
        val collapsed = buildBall()
        val expanded = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
        }
        container.addView(collapsed)
        container.addView(expanded)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (lastX >= 0) lastX else (resources.displayMetrics.widthPixels - sdp(BALL_DP)).coerceAtLeast(0)
            y = if (lastY >= 0) lastY else dp(320)
        }

        wm.addView(container, lp)
        root = container
        ball = collapsed
        menu = expanded
        params = lp

        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    // ------------------------------------------------------------- collapsed

    /** The app logo while idle; a blue timer while running. */
    private fun buildBall(): View {
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ball_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = circleDrawable(blue)
            outlineProvider = ViewOutlineProvider.BACKGROUND
            clipToOutline = true
        }
        val timer = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(white)
            textSize = 12f * scale()
            setTypeface(typeface, Typeface.BOLD)
            background = circleDrawable(blue).apply { setStroke(dp(2), white) }
            visibility = View.GONE
        }
        val holder = FrameLayout(this).apply {
            addView(logo, FrameLayout.LayoutParams(sdp(BALL_DP), sdp(BALL_DP)))
            addView(timer, FrameLayout.LayoutParams(sdp(BALL_DP), sdp(BALL_DP)))
        }
        logoView = logo
        timerView = timer

        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        holder.setOnTouchListener { _, event ->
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
                    if (kotlin.math.abs(dx) > slop || kotlin.math.abs(dy) > slop) moved = true
                    if (moved) {
                        lp.x = startX + dx
                        lp.y = startY + dy
                        updateWindow()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        // Stick to the nearer side of the screen.
                        val width = resources.displayMetrics.widthPixels
                        lp.x = if (lp.x + sdp(BALL_DP) / 2 < width / 2) 0 else width - sdp(BALL_DP)
                        updateWindow()
                    } else {
                        expand()
                    }
                    true
                }
                else -> false
            }
        }
        return holder
    }

    private fun refreshBall() {
        val state = MonitorBus.state.value
        logoView?.visibility = if (state.running) View.GONE else View.VISIBLE
        timerView?.apply {
            visibility = if (state.running) View.VISIBLE else View.GONE
            text = when {
                !state.capturing -> "Chờ\nlive"
                state.paused -> "${clock(state)}\nTạm dừng"
                state.covered -> "${clock(state)}\nĐang che"
                else -> clock(state)
            }
        }
        // The buttons follow the state, also when a live ends with the menu open.
        if (menu?.visibility == View.VISIBLE && menuKey() != shownMenuKey) expand()
    }

    private fun clock(state: MonitorState): String {
        val total = state.recordedMs(SystemClock.elapsedRealtime()) / 1000
        val h = total / 3600
        val m = total % 3600 / 60
        val s = total % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    // ---------------------------------------------------------------- expanded

    private fun menuKey(): String {
        val s = MonitorBus.state.value
        return "${s.running}|${s.capturing}|${s.paused}|${s.covered}|${ScreenDimmer.isDimmed}"
    }

    private fun fillMenu(column: LinearLayout) {
        column.removeAllViews()
        val state = MonitorBus.state.value
        if (!state.running) {
            column.addView(menuItem(R.drawable.ball_ic_record, "NekoRecord") { openApp(tab = 0) })
            column.addView(menuItem(R.drawable.ball_ic_settings, "Cài đặt") { openApp(tab = 4) })
            column.addView(menuItem(R.drawable.ball_ic_start, "Bắt đầu") {
                openApp(tab = 0, autoStart = true)
            })
            column.addView(dimItem())
        } else {
            column.addView(menuItem(R.drawable.ball_ic_stop, "Dừng") {
                send(MonitorService.ACTION_STOP)
            })
            if (state.capturing) {
                column.addView(menuItem(
                    if (state.paused) R.drawable.ball_ic_resume else R.drawable.ball_ic_pause,
                    if (state.paused) "Tiếp tục" else "Tạm dừng"
                ) { send(MonitorService.ACTION_TOGGLE_PAUSE) })
                column.addView(menuItem(
                    if (state.covered) R.drawable.ball_ic_uncover else R.drawable.ball_ic_cover,
                    if (state.covered) "Bỏ che" else "Che màn"
                ) { send(MonitorService.ACTION_TOGGLE_COVER) })
            } else {
                column.addView(menuItem(R.drawable.ball_ic_settings, "Cài đặt") { openApp(tab = 4) })
            }
            column.addView(dimItem())
        }
        column.addView(closeItem())
    }

    private fun dimItem(): View {
        val dimmed = ScreenDimmer.isDimmed
        return menuItem(
            if (dimmed) R.drawable.ball_ic_bright else R.drawable.ball_ic_dim,
            if (dimmed) "Bật sáng" else "Giảm sáng"
        ) {
            val s = SettingsRepository(this).current
            ScreenDimmer.setLevel(s.dimLevelPercent / 100f)
            ScreenDimmer.setColor(s.dimColor.color.toInt())
            ScreenDimmer.toggle(this)
            collapse()
        }
    }

    private fun menuItem(iconRes: Int, label: String, onClick: () -> Unit): View {
        val button = FrameLayout(this).apply {
            background = circleDrawable(white)
            contentDescription = label
            setOnClickListener { onClick() }
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(blue, PorterDuff.Mode.SRC_IN)
        }
        button.addView(icon, FrameLayout.LayoutParams(sdp(24), sdp(24), Gravity.CENTER))
        return item(button, label)
    }

    private fun closeItem(): View {
        val button = FrameLayout(this).apply {
            background = circleDrawable(Color.parseColor("#CC0E2A5E"))
            contentDescription = "Đóng"
            setOnClickListener { collapse() }
        }
        val icon = ImageView(this).apply { setImageResource(R.drawable.ball_ic_close) }
        button.addView(icon, FrameLayout.LayoutParams(sdp(22), sdp(22), Gravity.CENTER))
        return item(button, null)
    }

    private fun item(button: View, label: String?): View {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(3), 0, dp(3))
        }
        column.addView(button, LinearLayout.LayoutParams(sdp(48), sdp(48)))
        if (label != null) {
            val text = TextView(this).apply {
                text = label
                setTextColor(white)
                textSize = 11f * scale()
                gravity = Gravity.CENTER
                maxLines = 1
                setShadowLayer(6f, 0f, 1f, Color.BLACK)
            }
            column.addView(text, LinearLayout.LayoutParams(sdp(MENU_DP), LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        return column
    }

    private fun circleDrawable(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    // ---------------------------------------------------------------- actions

    /** Opens the menu upwards, so the close button stays near the ball. */
    private fun expand() {
        val lp = params ?: return
        val column = menu ?: return
        if (column.visibility != View.VISIBLE) {
            ballX = lp.x
            ballY = lp.y
        }
        fillMenu(column)
        shownMenuKey = menuKey()
        ball?.visibility = View.GONE
        column.visibility = View.VISIBLE
        column.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val metrics = resources.displayMetrics
        lp.x = ballX.coerceIn(0, (metrics.widthPixels - column.measuredWidth).coerceAtLeast(0))
        lp.y = (ballY + sdp(BALL_DP) - column.measuredHeight)
            .coerceIn(0, (metrics.heightPixels - column.measuredHeight).coerceAtLeast(0))
        updateWindow()
    }

    private fun collapse() {
        val lp = params ?: return
        if (menu?.visibility != View.VISIBLE) return
        menu?.visibility = View.GONE
        ball?.visibility = View.VISIBLE
        lp.x = ballX
        lp.y = ballY
        updateWindow()
    }

    private fun updateWindow() {
        val view = root ?: return
        val lp = params ?: return
        windowManager?.updateViewLayout(view, lp)
    }

    private fun send(action: String) {
        collapse()
        runCatching { startService(Intent(this, MonitorService::class.java).setAction(action)) }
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
        private const val BALL_DP = 56
        private const val MENU_DP = 76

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
