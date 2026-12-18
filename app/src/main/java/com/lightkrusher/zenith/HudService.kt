package com.lightkrusher.zenith

import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * VANTA floating HUD: draggable neon overlay showing battery temperature,
 * charge, display refresh rate, free RAM and the clock.
 */
class HudService : Service() {

    private lateinit var windowManager: WindowManager
    private var hudView: View? = null
    private lateinit var lineMain: TextView
    private lateinit var lineSub: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, 1000L)
        }
    }

    private fun prefs() = getSharedPreferences(LocaleHelper.PREFS, Context.MODE_PRIVATE)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs().edit().putBoolean("hud_running", true).apply()
        if (!Settings.canDrawOverlays(this)) {
            prefs().edit().putBoolean("hud_running", false).apply()
            stopSelf()
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = cardBg(
                vantaColor(R.color.zenith_surface_elevated),
                18,
                vantaColor(R.color.zenith_accent_purple),
                1
            )
        }

        val title = makeText(
            "⚡ LIGHT ZENITH HUD",
            9.5f,
            vantaColor(R.color.zenith_accent_purple_glow),
            bold = true,
            spacing = 0.14f
        )
        lineMain = makeText("", 13f, vantaColor(R.color.zenith_text_primary), bold = true).apply {
            setPadding(0, dp(4), 0, 0)
        }
        lineSub = makeText("", 11f, vantaColor(R.color.zenith_text_secondary)).apply {
            setPadding(0, dp(2), 0, 0)
        }
        root.addView(title)
        root.addView(lineMain)
        root.addView(lineSub)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(96)
        }

        var startX = 0
        var startY = 0
        var touchX = 0
        var touchY = 0
        root.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchX = ev.rawX.toInt()
                    touchY = ev.rawY.toInt()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (ev.rawX.toInt() - touchX)
                    lp.y = startY + (ev.rawY.toInt() - touchY)
                    try {
                        windowManager.updateViewLayout(root, lp)
                    } catch (t: Throwable) {
                        // View may already be detached.
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(root, lp)
            hudView = root
        } catch (t: Throwable) {
            prefs().edit().putBoolean("hud_running", false).apply()
            stopSelf()
            return
        }

        update()
        handler.post(ticker)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    private fun update() {
        val battery = try {
            registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (t: Throwable) {
            null
        }
        val tempRaw = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempStr = if (tempRaw == Int.MIN_VALUE) "—" else String.format(Locale.US, "%.1f°C", tempRaw / 10f)
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val pctStr = if (level >= 0 && scale > 0) "${(level * 100 / scale)}%" else "—"

        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val ramGb = mi.availMem.toDouble() / (1024.0 * 1024.0 * 1024.0)

        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        lineMain.text = "🌡 $tempStr   🔋 $pctStr   ⚡ ${refreshRate()}Hz"
        lineSub.text = "RAM ${String.format(Locale.US, "%.1f", ramGb)} GB   🕒 $time"
    }

    private fun refreshRate(): Int = try {
        val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        @Suppress("DEPRECATION")
        val display = dm.getDisplay(android.view.Display.DEFAULT_DISPLAY)
        (display?.refreshRate ?: 60f).roundToInt()
    } catch (t: Throwable) {
        60
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        hudView?.let {
            try {
                windowManager.removeView(it)
            } catch (t: Throwable) {
                // Already detached.
            }
        }
        hudView = null
        prefs().edit().putBoolean("hud_running", false).apply()
        super.onDestroy()
    }
}
