package com.lightkrusher.zenith

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

data class VantaLink(
    val icon: String,
    val title: String,
    val subtitle: String,
    val url: String
)

/**
 * VANTA-styled dialogs: dark surface, neon purple border, custom buttons.
 * Replaces the default gray AlertDialog look everywhere in the app.
 */
object VantaDialog {

    fun info(
        activity: AppCompatActivity,
        icon: String,
        title: String,
        message: String,
        noteTitle: String? = null,
        note: String? = null,
        positiveLabel: String? = null,
        onPositive: (() -> Unit)? = null,
        negativeLabel: String? = null,
        onNegative: (() -> Unit)? = null,
        imageRes: Int? = null,
        links: List<VantaLink> = emptyList()
    ) {
        val dialog = base(activity)
        val root = dialogRoot(activity)
        root.addView(headerRow(activity, icon, title) { dialog.dismiss() })
        val body = activity.vBox()

        if (imageRes != null) {
            val screenWidth = activity.resources.displayMetrics.widthPixels
            val photoW = minOf(activity.dp(176), (screenWidth * 0.58f).toInt())
            val photoH = (photoW * 1.34f).toInt()
            val photo = ImageView(activity).apply {
                setImageResource(imageRes)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = activity.cardBg(
                    activity.vantaColor(R.color.zenith_surface_high),
                    20,
                    activity.vantaColor(R.color.zenith_accent_purple),
                    2
                )
                clipToOutline = true
                contentDescription = title
            }
            body.addView(
                photo,
                LinearLayout.LayoutParams(photoW, photoH).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    topMargin = activity.dp(12)
                }
            )
        }

        if (message.isNotBlank()) {
            val msg = activity.makeText(
                message,
                13.5f,
                activity.vantaColor(R.color.zenith_text_secondary)
            ).apply {
                setLineSpacing(activity.dp(4).toFloat(), 1f)
                setTextIsSelectable(true)
            }
            body.addView(
                msg,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = activity.dp(10) }
            )
        }

        if (links.isNotEmpty()) {
            val linkCol = activity.vBox()
            for ((index, link) in links.withIndex()) {
                val row = activity.hBox().apply {
                    background = activity.cardBg(
                        activity.vantaColor(R.color.zenith_surface_high),
                        14,
                        activity.vantaColor(R.color.zenith_border),
                        1
                    )
                    setPadding(
                        activity.dp(12),
                        activity.dp(10),
                        activity.dp(12),
                        activity.dp(10)
                    )
                    isClickable = true
                    setOnClickListener {
                        try {
                            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                        } catch (t: Throwable) {
                        }
                    }
                }
                row.addView(
                    activity.iconTile(
                        link.icon,
                        34,
                        18,
                        activity.vantaColor(R.color.zenith_accent_purple_glow),
                        activity.vantaColor(R.color.zenith_surface),
                        10
                    )
                )
                val mid = activity.vBox().apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        marginStart = activity.dp(10)
                        marginEnd = activity.dp(8)
                    }
                }
                mid.addView(
                    activity.makeText(
                        link.title,
                        13f,
                        activity.vantaColor(R.color.zenith_text_primary),
                        bold = true
                    )
                )
                mid.addView(
                    activity.makeText(
                        link.subtitle,
                        11f,
                        activity.vantaColor(R.color.zenith_text_secondary)
                    ).apply { setPadding(0, activity.dp(2), 0, 0) }
                )
                row.addView(mid)
                row.addView(
                    activity.iconView(
                        "ic_launch",
                        16,
                        activity.vantaColor(R.color.zenith_accent_purple_glow)
                    )
                )
                linkCol.addView(
                    row,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = if (index == links.lastIndex) 0 else activity.dp(8) }
                )
            }
            body.addView(
                linkCol,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = activity.dp(12) }
            )
        }

        if (!note.isNullOrBlank()) {
            val panel = activity.vBox().apply {
                background = activity.cardBg(
                    activity.vantaColor(R.color.zenith_surface_high),
                    16,
                    activity.vantaColor(R.color.zenith_border),
                    1
                )
                setPadding(
                    activity.dp(14),
                    activity.dp(12),
                    activity.dp(14),
                    activity.dp(12)
                )
            }
            if (!noteTitle.isNullOrBlank()) {
                panel.addView(
                    activity.makeText(
                        noteTitle,
                        11f,
                        activity.vantaColor(R.color.zenith_accent_purple_glow),
                        bold = true,
                        spacing = 0.12f
                    )
                )
            }
            panel.addView(
                activity.makeText(
                    note,
                    12.5f,
                    activity.vantaColor(R.color.zenith_text_secondary)
                ).apply {
                    setLineSpacing(activity.dp(3).toFloat(), 1f)
                    if (!noteTitle.isNullOrBlank()) {
                        setPadding(0, activity.dp(5), 0, 0)
                    }
                }
            )
            body.addView(
                panel,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = activity.dp(14) }
            )
        }

        if (body.childCount > 0) {
            val metrics = activity.resources.displayMetrics
            val contentWidth = (metrics.widthPixels - activity.dp(72)).coerceAtLeast(1)
            body.measure(
                View.MeasureSpec.makeMeasureSpec(contentWidth, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            val maxHeight = (metrics.heightPixels * 0.66f).toInt().coerceAtLeast(activity.dp(220))
            if (body.measuredHeight > maxHeight) {
                val scroll = ScrollView(activity).apply {
                    isFillViewport = false
                    addView(
                        body,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT
                        )
                    )
                }
                root.addView(
                    scroll,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        maxHeight
                    )
                )
            } else {
                root.addView(
                    body,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                )
            }
        }

        addButtons(
            activity,
            root,
            dialog,
            positiveLabel,
            onPositive,
            negativeLabel,
            onNegative
        )

        show(activity, dialog, root)
    }

    fun input(
        activity: AppCompatActivity,
        icon: String,
        title: String,
        message: String,
        initial: String,
        positiveLabel: String? = null,
        negativeLabel: String? = null,
        fieldType: Int = InputType.TYPE_CLASS_TEXT,
        onPositive: (String) -> Unit
    ) {
        val dialog = base(activity)
        val root = dialogRoot(activity)
        root.addView(headerRow(activity, icon, title) { dialog.dismiss() })

        if (message.isNotBlank()) {
            root.addView(
                activity.makeText(
                    message,
                    12.5f,
                    activity.vantaColor(R.color.zenith_text_secondary)
                ).apply {
                    setLineSpacing(activity.dp(3).toFloat(), 1f)
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = activity.dp(10) }
            )
        }

        val edit = EditText(activity).apply {
            setText(initial)
            setSelection(text.length)
            inputType = fieldType
            isSingleLine = true
            textSize = 14f
            setTextColor(activity.vantaColor(R.color.zenith_text_primary))
            setHintTextColor(activity.vantaColor(R.color.zenith_text_muted))
            background = activity.cardBg(
                activity.vantaColor(R.color.zenith_surface_high),
                14,
                activity.vantaColor(R.color.zenith_border),
                1
            )
            setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(12))
        }
        root.addView(
            edit,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = activity.dp(12) }
        )

        addButtons(
            activity,
            root,
            dialog,
            positiveLabel,
            { onPositive(edit.text.toString()) },
            negativeLabel ?: activity.getString(R.string.cancel),
            null
        )
        show(activity, dialog, root)
    }

    fun list(
        activity: AppCompatActivity,
        icon: String,
        title: String,
        items: List<String>,
        selected: Int,
        onSelect: (Int) -> Unit
    ) {
        val dialog = base(activity)
        val root = dialogRoot(activity)
        root.addView(headerRow(activity, icon, title) { dialog.dismiss() })

        val listCol = activity.vBox()
        for ((index, label) in items.withIndex()) {
            val isSelected = index == selected
            val row = activity.hBox().apply {
                background = if (isSelected) {
                    activity.cardBg(
                        activity.vantaColor(R.color.zenith_surface_high),
                        14,
                        activity.vantaColor(R.color.zenith_accent_purple),
                        1
                    )
                } else {
                    activity.cardBg(
                        activity.vantaColor(R.color.zenith_surface),
                        14,
                        activity.vantaColor(R.color.zenith_border),
                        1
                    )
                }
                setPadding(
                    activity.dp(14),
                    activity.dp(12),
                    activity.dp(14),
                    activity.dp(12)
                )
                isClickable = true
                setOnClickListener {
                    dialog.dismiss()
                    onSelect(index)
                }
            }
            row.addView(
                activity.makeText(
                    label,
                    13.5f,
                    if (isSelected) activity.vantaColor(R.color.zenith_accent_purple_glow)
                    else activity.vantaColor(R.color.zenith_text_primary),
                    bold = isSelected
                ).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                }
            )
            if (isSelected) {
                row.addView(
                    activity.iconView(
                        "ic_check",
                        18,
                        activity.vantaColor(R.color.zenith_accent_purple_glow)
                    )
                )
            }
            listCol.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = activity.dp(8) }
            )
        }

        val scroll = ScrollView(activity).apply {
            isFillViewport = false
            addView(
                listCol,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                activity.dp(380)
            ).apply { topMargin = activity.dp(12) }
        )

        show(activity, dialog, root)
    }

    private fun base(activity: AppCompatActivity): Dialog {
        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCanceledOnTouchOutside(true)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog.window?.setDimAmount(0.78f)
        return dialog
    }

    private fun dialogRoot(activity: AppCompatActivity): LinearLayout =
        activity.vBox().apply {
            background = activity.cardBg(
                activity.vantaColor(R.color.zenith_surface_elevated),
                26,
                activity.vantaColor(R.color.zenith_border_glow),
                1
            )
            setPadding(
                activity.dp(18),
                activity.dp(18),
                activity.dp(18),
                activity.dp(18)
            )
        }

    private fun headerRow(
        activity: AppCompatActivity,
        icon: String,
        title: String,
        onClose: () -> Unit
    ): LinearLayout {
        val row = activity.hBox()
        row.addView(
            activity.iconTile(
                icon,
                42,
                22,
                activity.vantaColor(R.color.zenith_accent_purple_glow),
                activity.vantaColor(R.color.zenith_surface_high),
                13
            )
        )
        row.addView(
            activity.makeText(
                title,
                17.5f,
                activity.vantaColor(R.color.zenith_text_primary),
                bold = true
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    marginStart = activity.dp(12)
                    marginEnd = activity.dp(8)
                }
            }
        )
        val close = ImageView(activity).apply {
            setImageResource(Icons.res("ic_x"))
            setColorFilter(activity.vantaColor(R.color.zenith_text_secondary))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(activity.dp(7), activity.dp(7), activity.dp(7), activity.dp(7))
            background = activity.cardBg(
                activity.vantaColor(R.color.zenith_surface_high),
                12,
                activity.vantaColor(R.color.zenith_border),
                1
            )
            contentDescription = activity.getString(R.string.close)
            setOnClickListener { onClose() }
        }
        row.addView(close, LinearLayout.LayoutParams(activity.dp(34), activity.dp(34)))
        return row
    }

    private fun addButtons(
        activity: AppCompatActivity,
        root: LinearLayout,
        dialog: Dialog,
        positiveLabel: String?,
        onPositive: (() -> Unit)?,
        negativeLabel: String?,
        onNegative: (() -> Unit)?
    ) {
        val hasPositive = !positiveLabel.isNullOrBlank()
        val hasNegative = !negativeLabel.isNullOrBlank()
        if (!hasPositive && !hasNegative) {
            val ok = pillButton(activity, activity.getString(R.string.ok), true) {
                dialog.dismiss()
            }
            root.addView(
                ok,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = activity.dp(18) }
            )
            return
        }

        val row = activity.hBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = activity.dp(18) }
        }
        if (hasNegative) {
            val neg = pillButton(activity, negativeLabel!!, false) {
                dialog.dismiss()
                onNegative?.invoke()
            }
            val lp = if (hasPositive) {
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            } else {
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            row.addView(neg, lp)
        }
        if (hasPositive) {
            val pos = pillButton(activity, positiveLabel!!, true) {
                dialog.dismiss()
                onPositive?.invoke()
            }
            val lp = if (hasNegative) {
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = activity.dp(10)
                }
            } else {
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            row.addView(pos, lp)
        }
        root.addView(row)
    }

    private fun pillButton(
        activity: AppCompatActivity,
        label: String,
        primary: Boolean,
        onClick: () -> Unit
    ): TextView = activity.makeText(
        label,
        13.5f,
        if (primary) Color.WHITE else activity.vantaColor(R.color.zenith_text_primary),
        bold = true
    ).apply {
        gravity = Gravity.CENTER
        setPadding(activity.dp(14), activity.dp(13), activity.dp(14), activity.dp(13))
        maxLines = 1
        background = if (primary) {
            activity.gradientBg(
                activity.vantaColor(R.color.zenith_accent_purple),
                activity.vantaColor(R.color.zenith_gradient_end),
                18,
                activity.vantaColor(R.color.zenith_accent_purple_glow)
            )
        } else {
            activity.cardBg(
                activity.vantaColor(R.color.zenith_surface_high),
                18,
                activity.vantaColor(R.color.zenith_border),
                1
            )
        }
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun show(activity: AppCompatActivity, dialog: Dialog, root: LinearLayout) {
        dialog.setContentView(root)
        dialog.show()
        val width = activity.resources.displayMetrics.widthPixels
        val target = (width - activity.dp(36)).coerceAtLeast(activity.dp(260))
        dialog.window?.setLayout(target, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}
