package com.lightkrusher.zenith

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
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

/** Vector icon centered inside a rounded VANTA tile. */
fun Context.iconTile(
    name: String,
    tileDp: Int,
    iconDp: Int,
    tint: Int,
    fill: Int = 0,
    radiusDp: Int = 14,
    stroke: Int? = null
): FrameLayout {
    val tile = FrameLayout(this)
    val bgFill = if (fill == 0) vantaColor(R.color.zenith_surface_high) else fill
    val bgStroke = stroke ?: vantaColor(R.color.zenith_border)
    tile.background = cardBg(bgFill, radiusDp, bgStroke, 1)
    val iv = ImageView(this).apply {
        setImageResource(Icons.res(name))
        setColorFilter(tint)
        scaleType = ImageView.ScaleType.FIT_CENTER
    }
    tile.addView(iv, FrameLayout.LayoutParams(dp(iconDp), dp(iconDp), Gravity.CENTER))
    tile.layoutParams = LinearLayout.LayoutParams(dp(tileDp), dp(tileDp))
    return tile
}

/** Standalone vector icon. */
fun Context.iconView(name: String, sizeDp: Int, tint: Int): ImageView = ImageView(this).apply {
    setImageResource(Icons.res(name))
    setColorFilter(tint)
    scaleType = ImageView.ScaleType.FIT_CENTER
    layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
}

/** Adds a tinted vector icon before the text of a TextView. */
fun TextView.setStartIcon(context: Context, name: String, tint: Int, sizeDp: Int = 18, gapDp: Int = 8) {
    val d = ContextCompat.getDrawable(context, Icons.res(name))?.mutate() ?: return
    d.setBounds(0, 0, context.dp(sizeDp), context.dp(sizeDp))
    d.setTint(tint)
    setCompoundDrawablesRelative(d, null, null, null)
    compoundDrawablePadding = context.dp(gapDp)
}

/** Unselected radio ring used on profile cards. */
fun Context.radioRing(color: Int, sizeDp: Int = 18): View = View(this).apply {
    background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.TRANSPARENT)
        setStroke(dp(1), color)
    }
    layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
}
