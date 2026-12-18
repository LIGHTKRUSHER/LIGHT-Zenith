package com.lightkrusher.zenith

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun Context.vantaColor(id: Int): Int = ContextCompat.getColor(this, id)

fun Context.cardBg(fill: Int, radiusDp: Int = 22, stroke: Int? = null, strokeDp: Int = 1): GradientDrawable {
    val g = GradientDrawable()
    g.shape = GradientDrawable.RECTANGLE
    g.setColor(fill)
    g.cornerRadius = dp(radiusDp).toFloat()
    if (stroke != null) g.setStroke(dp(strokeDp), stroke)
    return g
}

fun Context.gradientBg(start: Int, end: Int, radiusDp: Int = 20, stroke: Int? = null): GradientDrawable {
    val g = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(start, end))
    g.shape = GradientDrawable.RECTANGLE
    g.cornerRadius = dp(radiusDp).toFloat()
    if (stroke != null) g.setStroke(dp(1), stroke)
    return g
}

fun Context.makeText(text: String, sizeSp: Float, color: Int, bold: Boolean = false, spacing: Float = 0f): TextView {
    return TextView(this).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        else typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        if (spacing != 0f) letterSpacing = spacing
        includeFontPadding = false
    }
}

fun Context.vBox(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
}

fun Context.hBox(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
}

fun Context.matchParams(top: Int = 0, bottom: Int = 0, height: Int = LinearLayout.LayoutParams.WRAP_CONTENT): LinearLayout.LayoutParams {
    return LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply {
        topMargin = dp(top)
        bottomMargin = dp(bottom)
    }
}

fun Context.wrapParams(top: Int = 0, bottom: Int = 0): LinearLayout.LayoutParams {
    return LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(top)
        bottomMargin = dp(bottom)
    }
}

fun Context.weightParams(weight: Float = 1f, top: Int = 0, bottom: Int = 0, start: Int = 0, end: Int = 0): LinearLayout.LayoutParams {
    return LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
        topMargin = dp(top)
        bottomMargin = dp(bottom)
        marginStart = dp(start)
        marginEnd = dp(end)
    }
}

fun Context.sectionLabel(text: String): TextView =
    makeText(text, 11f, vantaColor(R.color.zenith_text_muted), bold = true, spacing = 0.14f)

fun Context.spacer(heightDp: Int): View = View(this).apply {
    layoutParams = LinearLayout.LayoutParams(1, dp(heightDp))
}

fun Context.hSpacer(widthDp: Int): View = View(this).apply {
    layoutParams = LinearLayout.LayoutParams(dp(widthDp), 1)
}
