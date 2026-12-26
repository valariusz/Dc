package com.example.afktimer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class OverlayService : Service() {

    companion object {
        const val ACTION_SHOW = "com.example.afktimer.SHOW"
        const val ACTION_HIDE = "com.example.afktimer.HIDE"

        @Volatile
        private var runningInstance: OverlayService? = null

        fun showPanel(context: Context) {
            runningInstance?.let { service ->
                service.handler.post { service.showPanelInternal() }
            }
        }

        fun hidePanel(context: Context) {
            runningInstance?.let { service ->
                service.handler.post { service.hidePanelInternal() }
            }
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var panel: LinearLayout
    private lateinit var status: TextView
    private lateinit var timer: TextView
    private lateinit var restart: Button
    private lateinit var params: WindowManager.LayoutParams

    private val handler = Handler(Looper.getMainLooper())
    private var endAt = 0L
    private var ready = false
    private var attached = false

    private val ticker = object : Runnable {
        override fun run() {
            if (ready) return

            val remaining =
                (endAt - System.currentTimeMillis()).coerceAtLeast(0L)

            if (remaining <= 0L) {
                setReady()
            } else {
                val seconds = (remaining + 999) / 1000
                timer.text = String.format(
                    Locale.getDefault(),
                    "00:%02d",
                    seconds
                )
                handler.postDelayed(this, 200)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        runningInstance = this
        createNotificationChannel()

        val notification = Notification.Builder(this, "afk_timer")
            .setContentTitle("AFK Timer çalışıyor")
            .setContentText("Discord açıkken sayaç gösterilir.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()

        startForeground(1, notification)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        buildPanel()
        startCooldown()
        hidePanelInternal()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "afk_timer",
                "AFK Timer",
                NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun buildPanel() {
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            setBackgroundColor(Color.rgb(28, 30, 36))
        }

        val header = TextView(this).apply {
            text = "AFK TIMER  •  sürükle"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "● COOLDOWN"
            textSize = 16f
            setTextColor(Color.rgb(255, 75, 75))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 4)
        }

        timer = TextView(this).apply {
            text = "00:15"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        restart = Button(this).apply {
            text = "YENİDEN BAŞLAT"
            isEnabled = false
            setOnClickListener { startCooldown() }
        }

        panel.addView(header)
        panel.addView(status)
        panel.addView(timer)
        panel.addView(restart)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 180
        }

        header.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX - (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        if (attached) {
                            windowManager.updateViewLayout(panel, params)
                        }
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(panel, params)
        attached = true
    }

    private fun showPanelInternal() {
        if (!attached) {
            windowManager.addView(panel, params)
            attached = true
        }
    }

    private fun hidePanelInternal() {
        if (attached) {
            windowManager.removeView(panel)
            attached = false
        }
    }

    private fun startCooldown() {
        val seconds = getSharedPreferences("afk_settings", MODE_PRIVATE)
            .getInt("cooldown_seconds", 15)

        ready = false
        status.text = "● COOLDOWN"
        status.setTextColor(Color.rgb(255, 75, 75))
        timer.setTextColor(Color.WHITE)
        restart.isEnabled = false
        restart.text = "BEKLENİYOR..."

        endAt = System.currentTimeMillis() + seconds * 1000L
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private fun setReady() {
        ready = true
        handler.removeCallbacks(ticker)
        status.text = "● YAZABİLİRSİN"
        status.setTextColor(Color.rgb(60, 220, 125))
        timer.text = "HAZIR"
        timer.setTextColor(Color.rgb(60, 220, 125))
        restart.isEnabled = true
        restart.text = "YENİDEN BAŞLAT"
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        when (intent?.action) {
            ACTION_SHOW -> showPanelInternal()
            ACTION_HIDE -> hidePanelInternal()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (runningInstance === this) runningInstance = null
        handler.removeCallbacks(ticker)
        hidePanelInternal()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
