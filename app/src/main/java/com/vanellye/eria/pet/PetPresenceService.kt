package com.vanellye.eria.pet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.vanellye.eria.R

class PetPresenceService : Service() {
    private var petView: View? = null
    private lateinit var windowManager: WindowManager

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @Suppress("DEPRECATION")
    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            Notification.Builder(this).setPriority(Notification.PRIORITY_LOW)
        }
        return builder
            .setContentTitle(getString(R.string.pet_notification_title))
            .setContentText(getString(R.string.pet_notification_text))
            .setSmallIcon(android.R.drawable.star_on)
            .setOngoing(true)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this) || PetRegistry.all(this).isEmpty()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (petView == null) showPetOverlay()
        return START_STICKY
    }

    private fun showPetOverlay() {
        val pets = PetRegistry.all(this)
        if (pets.isEmpty()) return

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            background = GradientDrawable().apply {
                setColor(0xEE17152D.toInt())
                cornerRadius = 28f
                setStroke(2, 0xFFBDA6FF.toInt())
            }
        }
        val title = TextView(this).apply {
            text = getString(R.string.pet_panel_title, pets.size)
            textSize = 16f
            setTextColor(0xFFFFE7A6.toInt())
            setPadding(2, 4, 2, 10)
            isClickable = true
            setOnClickListener { }
        }
        val details = TextView(this).apply {
            text = pets.joinToString("\n\n") { pet ->
                getString(R.string.pet_detail_format, pet.name, pet.species, pet.firstDream)
            }
            textSize = 12f
            setTextColor(0xFFE8E3FF.toInt())
            visibility = View.GONE
        }
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val explore = Button(this).apply {
            text = getString(R.string.pet_show)
            setOnClickListener {
                details.visibility = if (details.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                text = getString(if (details.visibility == View.VISIBLE) R.string.pet_hide else R.string.pet_show)
            }
        }
        val close = Button(this).apply {
            text = "×"
            contentDescription = getString(R.string.pet_close)
            setOnClickListener { stopSelf() }
        }
        actions.addView(explore)
        actions.addView(close)
        panel.addView(title)
        panel.addView(details)
        panel.addView(actions)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 140
        }

        title.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            override fun onTouch(view: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = (startX - (event.rawX - touchX)).toInt()
                        params.y = (startY + (event.rawY - touchY)).toInt()
                        windowManager.updateViewLayout(panel, params)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        view.performClick()
                        return true
                    }
                }
                return false
            }
        })
        windowManager.addView(panel, params)
        petView = panel
    }

    @Suppress("DEPRECATION")
    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

    override fun onDestroy() {
        petView?.let { runCatching { windowManager.removeView(it) } }
        petView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.pet_notification_title),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "dig_pet_presence"
        private const val NOTIFICATION_ID = 4101
        private const val ACTION_START = "com.vanellye.eria.pet.START_PRESENCE"

        fun serviceIntent(context: Context): Intent =
            Intent(context, PetPresenceService::class.java).setAction(ACTION_START)
    }
}
