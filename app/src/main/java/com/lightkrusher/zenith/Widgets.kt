package com.lightkrusher.zenith

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View

/**
 * VANTA neon pill toggle used across the feature list.
 */
class ZenithSwitch(context: Context) : View(context) {

    var isOn: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var onCheckedChange: ((Boolean) -> Unit)? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val density = resources.displayMetrics.density

    init {
        isClickable = true
        isFocusable = true
        contentDescription = "Toggle"
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((54 * density).toInt(), (32 * density).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = h / 2f
        rect.set(0f, 0f, w, h)

        if (isOn) {
            paint.shader = LinearGradient(
                0f, 0f, w, 0f,
                Color.parseColor("#A855F7"),
                Color.parseColor("#6D28D9"),
                Shader.TileMode.CLAMP
            )
            paint.color = Color.WHITE
        } else {
            paint.shader = null
            paint.color = Color.parseColor("#241E3D")
        }
        canvas.drawRoundRect(rect, r, r, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density
        paint.color = if (isOn) Color.parseColor("#C084FC") else Color.parseColor("#3A2E63")
        val inset = 0.5f * density
        rect.inset(inset, inset)
        canvas.drawRoundRect(rect, r - inset, r - inset, paint)
        paint.style = Paint.Style.FILL

        val kr = r - 4f * density
        val cx = if (isOn) w - r else r
        val cy = h / 2f

        if (isOn) {
            paint.color = Color.parseColor("#33C084FC")
            canvas.drawCircle(cx, cy, kr + 2f * density, paint)
        }
        paint.color = if (isOn) Color.parseColor("#FFFFFF") else Color.parseColor("#8C86AE")
        canvas.drawCircle(cx, cy, kr, paint)
    }

    override fun performClick(): Boolean {
        super.performClick()
        isOn = !isOn
        onCheckedChange?.invoke(isOn)
        return true
    }
}
