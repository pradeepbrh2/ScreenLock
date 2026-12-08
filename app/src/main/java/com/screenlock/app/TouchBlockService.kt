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
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getBoolean(KEY_LOCK_ACTIVE, false)

        private fun setLockActive(active: Boolean) {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LOCK_ACTIVE, active)
                .apply()
            ScreenLockTileService.requestRefresh(this)
        }
    }
}

private class LockOverlayView(
    context: android.content.Context,
    private val onUnlock: () -> Unit
) : View(context) {
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(12, 0, 0, 0)
    }
    private val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(205, 30, 30, 35)
    }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        strokeCap = Paint.Cap.ROUND
    }

    private var firstTapAt = 0L
    private var firstTapX = 0f
    private var firstTapY = 0f
    private val density = resources.displayMetrics.density
    private val iconRadius get() = dp(34f)
    private val hitRadius get() = dp(62f)

    init {
        setBackgroundColor(Color.TRANSPARENT)
        isClickable = true
        isFocusable = false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shade)
        val cx = width / 2f
        val cy = height / 2f
        canvas.drawCircle(cx, cy, iconRadius, circle)

        val body = RectF(
            cx - dp(12f), cy - dp(2f),
            cx + dp(12f), cy + dp(16f)
        )
        canvas.drawRoundRect(body, dp(3f), dp(3f), glyph)
        canvas.drawArc(
            cx - dp(8f), cy - dp(13f),
            cx + dp(8f), cy + dp(5f),
            180f, 180f, false, glyph
        )

        val hint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = dp(11f)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("DOUBLE TAP", cx, cy + dp(54f), hint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val cx = width / 2f
            val cy = height / 2f
            val dx = event.x - cx
            val dy = event.y - cy
            val inUnlockZone = dx * dx + dy * dy <= hitRadius * hitRadius

            if (inUnlockZone) {
                val now = SystemClock.uptimeMillis()
                val isDoubleTap =
                    now - firstTapAt <= DOUBLE_TAP_TIMEOUT_MS &&
                        abs(event.x - firstTapX) < hitRadius &&
                        abs(event.y - firstTapY) < hitRadius

                if (isDoubleTap) {
                    firstTapAt = 0L
                    onUnlock()
                } else {
                    firstTapAt = now
                    firstTapX = event.x
                    firstTapY = event.y
                }
            } else {
                firstTapAt = 0L
            }
        }
        // Consume every touch so the app underneath never receives it.
        return true
    }

    private fun dp(value: Float): Float = value * density

    private companion object {
        const val DOUBLE_TAP_TIMEOUT_MS = 650L
    }
}
