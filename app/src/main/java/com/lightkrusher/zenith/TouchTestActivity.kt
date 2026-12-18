package com.lightkrusher.zenith

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Touch response tester: measures move-event report rate and touch count
 * while drawing live VANTA touch points.
 */
class TouchTestActivity : AppCompatActivity() {

    private lateinit var rateView: TextView
    private lateinit var countView: TextView
    private lateinit var pad: TouchPadView
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            rateView.text = getString(R.string.touch_rate, pad.currentRate())
            handler.postDelayed(this, 250L)
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = vantaColor(R.color.zenith_bg_primary)
        window.navigationBarColor = vantaColor(R.color.zenith_bg_secondary)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_zenith_root)
        }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)

        val topRow = hBox().apply {
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }
        val close = ImageView(this).apply {
            setImageResource(Icons.res("ic_x"))
            setColorFilter(vantaColor(R.color.zenith_text_primary))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = cardBg(
                vantaColor(R.color.zenith_surface_elevated),
                14,
                vantaColor(R.color.zenith_border),
                1
            )
            contentDescription = getString(R.string.close)
            setOnClickListener { finish() }
        }
        topRow.addView(close, LinearLayout.LayoutParams(dp(40), dp(40)))
        val title = makeText(
            getString(R.string.touch_title),
            20f,
            vantaColor(R.color.zenith_text_primary),
            bold = true,
            spacing = 0.04f
        )
        topRow.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(14)
        })
        root.addView(topRow, matchParams())

        val desc = makeText(
            getString(R.string.touch_desc),
            13f,
            vantaColor(R.color.zenith_text_secondary)
        ).apply {
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(20), 0, dp(20), 0)
        }
        root.addView(desc, matchParams(bottom = 4))

        val stats = hBox().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = cardBg(
                vantaColor(R.color.zenith_surface),
                22,
                vantaColor(R.color.zenith_border),
                1
            )
        }
        rateView = makeText(getString(R.string.touch_rate, 0), 19f, vantaColor(R.color.zenith_accent_purple_glow), bold = true).apply {
            gravity = Gravity.CENTER
        }
        countView = makeText(getString(R.string.touch_count, 0), 15f, vantaColor(R.color.zenith_text_primary), bold = true).apply {
            gravity = Gravity.CENTER
        }
        stats.addView(rateView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        stats.addView(countView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(stats, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(14)
            marginStart = dp(20)
            marginEnd = dp(20)
        })

        pad = TouchPadView(this).apply {
            contentDescription = getString(R.string.touch_title)
            minimumHeight = dp(240)
            onTotalChanged = { total ->
                countView.text = getString(R.string.touch_count, total)
            }
        }
        root.addView(pad, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(16)
            bottomMargin = dp(24)
            marginStart = dp(20)
            marginEnd = dp(20)
        })
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }
}

class TouchPadView(context: Context) : View(context) {

    var onTotalChanged: ((Int) -> Unit)? = null

    private val moveTimes = ArrayDeque<Long>()
    private var totalTouches = 0
    private val points = HashMap<Int, PointF>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density

    init {
        isClickable = true
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    fun currentRate(): Int {
        val now = SystemClock.uptimeMillis()
        while (moveTimes.isNotEmpty() && now - moveTimes.first() > 1000L) {
            moveTimes.removeFirst()
        }
        return moveTimes.size
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                performClick()
                totalTouches += 1
                onTotalChanged?.invoke(totalTouches)
                points.clear()
                capturePoints(event)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                totalTouches += 1
                onTotalChanged?.invoke(totalTouches)
                capturePoints(event)
            }
            MotionEvent.ACTION_MOVE -> {
                val now = SystemClock.uptimeMillis()
                for (i in 0 until event.pointerCount) {
                    moveTimes.addLast(now)
                }
                while (moveTimes.size > 10000) {
                    moveTimes.removeFirst()
                }
                points.clear()
                capturePoints(event)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                points.remove(event.getPointerId(event.actionIndex))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                points.clear()
            }
        }
        invalidate()
        return true
    }

    private fun capturePoints(event: MotionEvent) {
        for (i in 0 until event.pointerCount) {
            points[event.getPointerId(i)] = PointF(event.getX(i), event.getY(i))
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val radius = 24f * density

        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = Color.parseColor("#12101F")
        canvas.drawRoundRect(0f, 0f, w, h, radius, radius, paint)

        // Subtle VANTA dot grid.
        paint.color = Color.parseColor("#2A2145")
        val step = 34f * density
        var gx = step
        while (gx < w) {
            var gy = step
            while (gy < h) {
                canvas.drawCircle(gx, gy, 1.2f * density, paint)
                gy += step
            }
            gx += step
        }

        // Neon border.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f * density
        paint.color = Color.parseColor("#5B3FA8")
        val inset = 0.75f * density
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, radius, radius, paint)

        // Live touch points with glow rings.
        paint.style = Paint.Style.FILL
        for (p in points.values) {
            paint.color = Color.parseColor("#338B5CF6")
            canvas.drawCircle(p.x, p.y, 36f * density, paint)
            paint.color = Color.parseColor("#22D3EE")
            canvas.drawCircle(p.x, p.y, 14f * density, paint)
            paint.color = Color.parseColor("#F5F3FF")
            canvas.drawCircle(p.x, p.y, 6f * density, paint)
        }
    }
}
