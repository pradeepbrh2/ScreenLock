package com.screenlock.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class TouchBlockService : Service() {
    private lateinit var windowManager: WindowManager
    private var blockerView: LockOverlayView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopLock()
            ACTION_START, null -> {
                startForeground(NOTIFICATION_ID, buildNotification())
                showOverlay()
            }
        }
        return START_NOT_STICKY
    }

    private fun showOverlay() {
        if (blockerView != null) return
        val view = LockOverlayView(this) { stopLock() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            dimAmount = 0f
        }

        try {
            windowManager.addView(view, params)
            blockerView = view
            setLockActive(true)
        } catch (_: SecurityException) {
            stopSelf()
        } catch (_: WindowManager.BadTokenException) {
            stopSelf()
        }
    }

    private fun setLockActive(active: Boolean) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOCK_ACTIVE, active)
            .apply()
        ScreenLockTileService.requestRefresh(this)
    }

    private fun stopLock() {
        blockerView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
                // The system may already have removed the window.
            }
        }
        blockerView = null
        setLockActive(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TouchBlockService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Screen Lock is active")
            .setContentText("Double-tap the lock symbol to unlock")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop lock",
                stopIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Screen Lock",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        blockerView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
                // The system may already have removed the window.
            }
        }
        blockerView = null
        setLockActive(false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.screenlock.app.action.START"
        const val ACTION_STOP = "com.screenlock.app.action.STOP"
        private const val CHANNEL_ID = "screen_lock_active"
        private const val NOTIFICATION_ID = 4101
        private const val PREFS_NAME = "screen_lock_state"
        private const val KEY_LOCK_ACTIVE = "lock_active"

        fun isLockActive(context: android.content.Context): Boolean =
            context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                .getBoolean(KEY_LOCK_ACTIVE, false)

    }
}

private class LockOverlayView(
    context: android.content.Context,
    private val onUnlock: () -> Unit
) : View(context) {
    private val density = resources.displayMetrics.density
    private val prefs = context.getSharedPreferences("screen_lock_state", android.content.Context.MODE_PRIVATE)
    private val iconRadius get() = dp(31f)
    private val hitRadius get() = dp(58f)
    private val touchSlop = android.view.ViewConfiguration.get(context).scaledTouchSlop

    // Semi-transparent control: visible, but less intrusive over video content.
    private val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(112, 22, 25, 38)
    }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(178, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = dp(2.8f)
        strokeCap = Paint.Cap.ROUND
    }
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 255, 255, 255)
        textSize = dp(10f)
        textAlign = Paint.Align.CENTER
    }

    private var iconX = Float.NaN
    private var iconY = Float.NaN
    private var downX = 0f
    private var downY = 0f
    private var downIconX = 0f
    private var downIconY = 0f
    private var dragging = false
    private var trackingControl = false
    private var firstTapAt = 0L
    private var firstTapX = 0f
    private var firstTapY = 0f

    init {
        setBackgroundColor(Color.TRANSPARENT)
        isClickable = true
        isFocusable = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!iconX.isFinite() || !iconY.isFinite()) {
            iconX = prefs.getFloat(KEY_ICON_X, Float.NaN).takeIf { it.isFinite() } ?: w / 2f
            iconY = prefs.getFloat(KEY_ICON_Y, Float.NaN).takeIf { it.isFinite() } ?: h / 2f
        }
        clampIconPosition()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!iconX.isFinite() || !iconY.isFinite()) return

        canvas.drawCircle(iconX, iconY, iconRadius, circle)
        val body = RectF(
            iconX - dp(11f), iconY - dp(2f),
            iconX + dp(11f), iconY + dp(15f)
        )
        canvas.drawRoundRect(body, dp(3f), dp(3f), glyph)
        canvas.drawArc(
            iconX - dp(7.5f), iconY - dp(13f),
            iconX + dp(7.5f), iconY + dp(4f),
            180f, 180f, false, glyph
        )
        canvas.drawText("DOUBLE TAP", iconX, iconY + dp(48f), hint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                trackingControl = distanceSquared(event.x, event.y, iconX, iconY) <= hitRadius * hitRadius
                dragging = false
                if (trackingControl) {
                    downX = event.x
                    downY = event.y
                    downIconX = iconX
                    downIconY = iconY
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (trackingControl) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (dragging || dx * dx + dy * dy > touchSlop * touchSlop) {
                        dragging = true
                        iconX = downIconX + dx
                        iconY = downIconY + dy
                        clampIconPosition()
                        invalidate()
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (trackingControl) {
                    if (dragging) {
                        prefs.edit().putFloat(KEY_ICON_X, iconX).putFloat(KEY_ICON_Y, iconY).apply()
                        firstTapAt = 0L
                    } else {
                        val now = SystemClock.uptimeMillis()
                        val isDoubleTap = now - firstTapAt <= DOUBLE_TAP_TIMEOUT_MS &&
                            distanceSquared(event.x, event.y, firstTapX, firstTapY) <= hitRadius * hitRadius
                        if (isDoubleTap) {
                            firstTapAt = 0L
                            onUnlock()
                        } else {
                            firstTapAt = now
                            firstTapX = event.x
                            firstTapY = event.y
                        }
                    }
                } else {
                    firstTapAt = 0L
                }
                trackingControl = false
                dragging = false
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                trackingControl = false
                dragging = false
                return true
            }
        }
        // Consume every touch so the app underneath never receives it.
        return true
    }

    private fun clampIconPosition() {
        val margin = hitRadius
        iconX = iconX.coerceIn(margin, (width - margin).coerceAtLeast(margin))
        iconY = iconY.coerceIn(margin, (height - margin).coerceAtLeast(margin))
    }

    private fun distanceSquared(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return dx * dx + dy * dy
    }

    private fun dp(value: Float): Float = value * density

    private companion object {
        const val DOUBLE_TAP_TIMEOUT_MS = 650L
        const val KEY_ICON_X = "lock_icon_x"
        const val KEY_ICON_Y = "lock_icon_y"
    }
}
