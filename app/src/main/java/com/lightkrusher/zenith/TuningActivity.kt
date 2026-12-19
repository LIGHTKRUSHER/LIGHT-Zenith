package com.lightkrusher.zenith

import android.content.Context
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

/**
 * Manual tuning screen: refresh rate / FPS target, animation scale, DPI,
 * and a live settings-table editor backed by Shizuku.
 */
class TuningActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    private lateinit var minHzInput: EditText
    private lateinit var maxHzInput: EditText
    private lateinit var animInput: EditText
    private lateinit var dpiInput: EditText

    private lateinit var editorSearch: EditText
    private lateinit var editorListHost: LinearLayout
    private lateinit var editorCountView: TextView
    private var selectedTable = "system"
    private val tableChips = HashMap<String, TextView>()
    private var editorEntries = ArrayList<Pair<String, String>>()
    private var editorQuery = ""

    private lateinit var shizukuStatus: TextView
    private lateinit var shizukuIcon: ImageView

    private lateinit var rootOverlay: FrameLayout
    private var bannerView: View? = null
    private val bannerHandler = Handler(Looper.getMainLooper())
    private val bannerHideRunnable = Runnable { hideBanner() }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        window.statusBarColor = vantaColor(R.color.zenith_bg_primary)
        window.navigationBarColor = vantaColor(R.color.zenith_bg_secondary)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        refreshShizukuStatus()
        loadSettings()
    }

    override fun onDestroy() {
        bannerHandler.removeCallbacks(bannerHideRunnable)
        super.onDestroy()
    }

    private fun buildUi() {
        rootOverlay = FrameLayout(this)
        setContentView(rootOverlay)
        ViewCompat.setOnApplyWindowInsetsListener(rootOverlay) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(rootOverlay)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_zenith_root)
        }
        rootOverlay.addView(
            root,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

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
        topRow.addView(
            makeText(
                getString(R.string.tuning_title),
                20f,
                vantaColor(R.color.zenith_text_primary),
                bold = true,
                spacing = 0.04f
            ),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(14)
            }
        )
        root.addView(topRow, matchParams())

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val col = vBox().apply {
            setPadding(dp(20), dp(4), dp(20), dp(34))
        }
        scroll.addView(
            col,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(
            scroll,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        col.addView(
            makeText(
                getString(R.string.tuning_subtitle),
                13f,
                vantaColor(R.color.zenith_text_secondary)
            ).apply {
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(2), 0, dp(12))
            }
        )
        col.addView(buildStatusCard(), catalogCardLp(16))
        col.addView(buildHzCard(), catalogCardLp(16))
        col.addView(buildAnimCard(), catalogCardLp(16))
        col.addView(buildDpiCard(), catalogCardLp(16))
        col.addView(buildEditorCard(), catalogCardLp(0))
    }

    private fun catalogCardLp(bottomDp: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(bottomDp) }

    private fun tuningCard(): LinearLayout = vBox().apply {
        background = cardBg(
            vantaColor(R.color.zenith_surface),
            22,
            vantaColor(R.color.zenith_border),
            1
        )
        setPadding(dp(18), dp(16), dp(18), dp(16))
    }

    private fun addCardHeader(card: LinearLayout, title: String, desc: String) {
        card.addView(
            makeText(title, 15.5f, vantaColor(R.color.zenith_text_primary), bold = true)
        )
        card.addView(
            makeText(desc, 12.5f, vantaColor(R.color.zenith_text_secondary)).apply {
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(5), 0, 0)
            }
        )
    }

    private fun buildStatusCard(): LinearLayout {
        val row = hBox().apply {
            background = cardBg(
                vantaColor(R.color.zenith_surface),
                16,
                vantaColor(R.color.zenith_border),
                1
            )
            setPadding(dp(14), dp(11), dp(14), dp(11))
        }
        shizukuIcon = ImageView(this).apply {
            setImageResource(Icons.res("ic_shizuku"))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        row.addView(
            shizukuIcon,
            LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(9) }
        )
        shizukuStatus = makeText(
            "",
            12.5f,
            vantaColor(R.color.zenith_text_secondary),
            bold = true
        )
        row.addView(shizukuStatus)
        return row
    }

    private fun refreshShizukuStatus() {
        val granted = Shell.granted()
        val ping = Shell.ping()
        val textRes = when {
            granted -> R.string.status_shizuku_ready
            ping -> R.string.status_shizuku_grant
            else -> R.string.status_shizuku_off
        }
        val colorRes = when {
            granted -> R.color.zenith_accent_emerald_glow
            ping -> R.color.zenith_status_warning
            else -> R.color.zenith_accent_purple_glow
        }
        shizukuStatus.text = getString(textRes)
        shizukuStatus.setTextColor(vantaColor(colorRes))
        shizukuIcon.setColorFilter(vantaColor(colorRes))
    }

    private fun makeField(hint: String, type: Int, initial: String): EditText =
        EditText(this).apply {
            this.hint = hint
            setHintTextColor(vantaColor(R.color.zenith_text_muted))
            setTextColor(vantaColor(R.color.zenith_text_primary))
            textSize = 14.5f
            isSingleLine = true
            gravity = Gravity.CENTER_VERTICAL
            inputType = type
            background = cardBg(
                vantaColor(R.color.zenith_surface_high),
                14,
                vantaColor(R.color.zenith_border),
                1
            )
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setText(initial)
        }

    private fun quickChip(label: String, onClick: () -> Unit): TextView =
        makeText(
            label,
            12f,
            vantaColor(R.color.zenith_accent_purple_glow),
            bold = true
        ).apply {
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = cardBg(
                vantaColor(R.color.zenith_surface_high),
                14,
                vantaColor(R.color.zenith_border),
                1
            )
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun pillButton(label: String, primary: Boolean, onClick: () -> Unit): TextView =
        makeText(
            label,
            13.5f,
            if (primary) Color.WHITE else vantaColor(R.color.zenith_text_primary),
            bold = true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(13), dp(14), dp(13))
            maxLines = 1
            background = if (primary) {
                gradientBg(
                    vantaColor(R.color.zenith_accent_purple),
                    vantaColor(R.color.zenith_gradient_end),
                    18,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            } else {
                cardBg(
                    vantaColor(R.color.zenith_surface_high),
                    18,
                    vantaColor(R.color.zenith_border),
                    1
                )
            }
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun buttonRow(
        applyLabel: String,
        onApply: () -> Unit,
        resetLabel: String,
        onReset: () -> Unit
    ): LinearLayout {
        val row = hBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }
        row.addView(
            pillButton(applyLabel, true, onApply),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        row.addView(
            pillButton(resetLabel, false, onReset),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(10)
            }
        )
        return row
    }

    // ---------------------------------------------------------------------
    // Refresh rate / FPS target
    // ---------------------------------------------------------------------

    private fun supportedRates(): List<Int> {
        val rates = ArrayList<Int>()
        try {
            val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
            display?.supportedModes?.forEach { mode ->
                val r = Math.round(mode.refreshRate).toInt()
                if (r in 30..240) rates.add(r)
            }
        } catch (t: Throwable) {
            // Fall back to 60 Hz below.
        }
        if (rates.isEmpty()) rates.add(60)
        return rates.distinct().sorted()
    }

    private fun buildHzCard(): LinearLayout {
        val card = tuningCard()
        addCardHeader(
            card,
            getString(R.string.tuning_hz_title),
            getString(R.string.tuning_hz_desc)
        )
        val decimal = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        minHzInput = makeField("60", decimal, prefs.manualMinHz ?: "")
        maxHzInput = makeField("120", decimal, prefs.manualPeakHz ?: "")

        val fields = hBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        val minCol = vBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            }
        }
        minCol.addView(
            makeText(
                getString(R.string.tuning_min_hz),
                11f,
                vantaColor(R.color.zenith_text_secondary),
                bold = true
            )
        )
        minCol.addView(
            minHzInput,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
        val maxCol = vBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
        }
        maxCol.addView(
            makeText(
                getString(R.string.tuning_max_hz),
                11f,
                vantaColor(R.color.zenith_text_secondary),
                bold = true
            )
        )
        maxCol.addView(
            maxHzInput,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
        fields.addView(minCol)
        fields.addView(maxCol)
        card.addView(fields)

        val rateScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        val rateHost = hBox()
        for (rate in supportedRates()) {
            rateHost.addView(
                quickChip("$rate Hz") {
                    minHzInput.setText(rate.toString())
                    maxHzInput.setText(rate.toString())
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            )
        }
        rateScroll.addView(
            rateHost,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        card.addView(rateScroll)

        card.addView(
            buttonRow(
                getString(R.string.apply),
                { applyHz() },
                getString(R.string.tuning_reset),
                { resetHz() }
            )
        )
        return card
    }

    private fun fmtHz(value: Float): String =
        if (value == value.toInt().toFloat()) value.toInt().toString()
        else String.format(Locale.US, "%.1f", value)

    private fun applyHz() {
        val minV = minHzInput.text.toString().trim().replace(',', '.').toFloatOrNull()
        val maxV = maxHzInput.text.toString().trim().replace(',', '.').toFloatOrNull()
        if (minV == null || maxV == null || minV <= 0f || maxV <= 0f || minV > maxV || maxV > 240f) {
            showNotice(
                "ic_warn",
                getString(R.string.tuning_invalid_value),
                getString(R.string.tuning_hz_desc),
                vantaColor(R.color.zenith_status_warning)
            )
            return
        }
        val minS = fmtHz(minV)
        val maxS = fmtHz(maxV)
        runCommands(
            listOf(
                "settings put system min_refresh_rate $minS",
                "settings put system peak_refresh_rate $maxS"
            ),
            getString(R.string.tuning_applied)
        ) {
            prefs.manualMinHz = minS
            prefs.manualPeakHz = maxS
            prefs.log("Manual Hz $minS-$maxS")
        }
    }

    private fun resetHz() {
        runCommands(
            listOf(
                "settings delete system min_refresh_rate",
                "settings delete system peak_refresh_rate"
            ),
            getString(R.string.tuning_reset_done)
        ) {
            prefs.manualMinHz = null
            prefs.manualPeakHz = null
            minHzInput.setText("")
            maxHzInput.setText("")
            prefs.log("Manual Hz reset")
        }
    }

    // ---------------------------------------------------------------------
    // Animation scale
    // ---------------------------------------------------------------------

    private fun buildAnimCard(): LinearLayout {
        val card = tuningCard()
        addCardHeader(
            card,
            getString(R.string.tuning_anim_title),
            getString(R.string.tuning_anim_desc)
        )
        val decimal = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        animInput = makeField("1.0", decimal, prefs.manualAnimScale ?: "1.0")
        val fieldCol = vBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        fieldCol.addView(
            makeText(
                getString(R.string.tuning_anim_value),
                11f,
                vantaColor(R.color.zenith_text_secondary),
                bold = true
            )
        )
        fieldCol.addView(
            animInput,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
        card.addView(fieldCol)

        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        val chipHost = hBox()
        for (label in listOf("0.0", "0.5", "1.0", "1.5", "2.0")) {
            chipHost.addView(
                quickChip("${label}x") { animInput.setText(label) },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            )
        }
        chipScroll.addView(
            chipHost,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        card.addView(chipScroll)

        card.addView(
            buttonRow(
                getString(R.string.apply),
                { applyAnim() },
                getString(R.string.tuning_reset),
                { resetAnim() }
            )
        )
        return card
    }

    private fun applyAnim() {
        val v = animInput.text.toString().trim().replace(',', '.').toFloatOrNull()
        if (v == null || v < 0f || v > 2f) {
            showNotice(
                "ic_warn",
                getString(R.string.tuning_invalid_value),
                getString(R.string.tuning_anim_desc),
                vantaColor(R.color.zenith_status_warning)
            )
            return
        }
        val s = String.format(Locale.US, "%.1f", v)
        runCommands(
            listOf(
                "settings put global window_animation_scale $s",
                "settings put global transition_animation_scale $s",
                "settings put global animator_duration_scale $s"
            ),
            getString(R.string.tuning_applied)
        ) {
            prefs.manualAnimScale = s
            prefs.log("Manual animation scale $s")
        }
    }

    private fun resetAnim() {
        runCommands(
            listOf(
                "settings put global window_animation_scale 1.0",
                "settings put global transition_animation_scale 1.0",
                "settings put global animator_duration_scale 1.0"
            ),
            getString(R.string.tuning_reset_done)
        ) {
            prefs.manualAnimScale = null
            animInput.setText("1.0")
            prefs.log("Manual animation scale reset")
        }
    }

    // ---------------------------------------------------------------------
    // DPI
    // ---------------------------------------------------------------------

    private fun buildDpiCard(): LinearLayout {
        val card = tuningCard()
        val current = resources.displayMetrics.densityDpi
        addCardHeader(
            card,
            getString(R.string.tuning_dpi_title),
            getString(R.string.tuning_dpi_desc, current)
        )
        dpiInput = makeField(
            current.toString(),
            InputType.TYPE_CLASS_NUMBER,
            prefs.manualDpi ?: current.toString()
        )
        val fieldCol = vBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        fieldCol.addView(
            makeText(
                getString(R.string.tuning_dpi_value),
                11f,
                vantaColor(R.color.zenith_text_secondary),
                bold = true
            )
        )
        fieldCol.addView(
            dpiInput,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
        card.addView(fieldCol)

        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        val chipHost = hBox()
        for (dpi in listOf(320, 400, 420, 480, current).distinct().sorted()) {
            chipHost.addView(
                quickChip(dpi.toString()) { dpiInput.setText(dpi.toString()) },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            )
        }
        chipScroll.addView(
            chipHost,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        card.addView(chipScroll)

        card.addView(
            buttonRow(
                getString(R.string.apply),
                { applyDpi() },
                getString(R.string.tuning_reset),
                { resetDpi() }
            )
        )
        return card
    }

    private fun applyDpi() {
        val n = dpiInput.text.toString().trim().toIntOrNull()
        if (n == null || n < 120 || n > 720) {
            showNotice(
                "ic_warn",
                getString(R.string.tuning_invalid_value),
                getString(R.string.tuning_dpi_desc, resources.displayMetrics.densityDpi),
                vantaColor(R.color.zenith_status_warning)
            )
            return
        }
        runCommands(listOf("wm density $n"), getString(R.string.tuning_applied)) {
            prefs.manualDpi = n.toString()
            prefs.log("Manual DPI $n")
        }
    }

    private fun resetDpi() {
        runCommands(listOf("wm density reset"), getString(R.string.tuning_reset_done)) {
            prefs.manualDpi = null
            dpiInput.setText(resources.displayMetrics.densityDpi.toString())
            prefs.log("Manual DPI reset")
        }
    }

    // ---------------------------------------------------------------------
    // Settings-table editor
    // ---------------------------------------------------------------------

    private fun buildEditorCard(): LinearLayout {
        val card = tuningCard()
        addCardHeader(
            card,
            getString(R.string.tuning_editor_title),
            getString(R.string.tuning_editor_desc)
        )

        val tableRow = hBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        for (table in listOf("system", "secure", "global")) {
            val chip = quickChip(table) {
                if (selectedTable != table) {
                    selectedTable = table
                    styleTableChips()
                    loadSettings()
                }
            }
            chip.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
            tableChips[table] = chip
            tableRow.addView(chip)
        }
        card.addView(tableRow)
        styleTableChips()

        editorSearch = makeField(
            getString(R.string.tuning_search_hint),
            InputType.TYPE_CLASS_TEXT,
            ""
        ).apply {
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setStartIcon(
                this@TuningActivity,
                "ic_search",
                vantaColor(R.color.zenith_text_muted),
                17,
                8
            )
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    editorQuery = s?.toString() ?: ""
                    renderEditorList()
                }
            })
        }
        card.addView(
            editorSearch,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )

        editorCountView = makeText(
            "",
            11f,
            vantaColor(R.color.zenith_text_muted),
            bold = true
        ).apply { setPadding(0, dp(10), 0, dp(4)) }
        card.addView(editorCountView)

        editorListHost = vBox()
        card.addView(
            editorListHost,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        return card
    }

    private fun styleTableChips() {
        for ((table, chip) in tableChips) {
            val selected = table == selectedTable
            chip.setTextColor(
                if (selected) Color.WHITE else vantaColor(R.color.zenith_text_secondary)
            )
            chip.background = if (selected) {
                gradientBg(
                    vantaColor(R.color.zenith_accent_purple),
                    vantaColor(R.color.zenith_gradient_end),
                    14,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            } else {
                cardBg(
                    vantaColor(R.color.zenith_surface_high),
                    14,
                    vantaColor(R.color.zenith_border),
                    1
                )
            }
        }
    }

    private fun loadSettings() {
        val host = editorListHost
        if (!Shell.granted()) {
            editorEntries = ArrayList()
            host.removeAllViews()
            editorCountView.text = ""
            host.addView(
                makeText(
                    getString(R.string.tuning_shizuku_needed),
                    12.5f,
                    vantaColor(R.color.zenith_text_secondary)
                ).apply {
                    setLineSpacing(dp(3).toFloat(), 1f)
                    setPadding(0, dp(8), 0, dp(8))
                }
            )
            return
        }
        val table = selectedTable
        editorCountView.text = getString(R.string.tool_processing)
        Thread {
            val res = Shell.exec("settings list $table")
            val entries = ArrayList<Pair<String, String>>()
            if (res.ok) {
                for (line in res.output.lines()) {
                    val idx = line.indexOf('=')
                    if (idx > 0) {
                        entries.add(line.substring(0, idx) to line.substring(idx + 1))
                    }
                }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed || table != selectedTable) return@runOnUiThread
                if (!res.ok) {
                    editorEntries = ArrayList()
                    renderEditorList()
                    showNotice(
                        "ic_warn",
                        getString(R.string.tuning_apply_failed),
                        res.output.take(120),
                        vantaColor(R.color.zenith_status_offline)
                    )
                } else {
                    editorEntries = entries
                    renderEditorList()
                }
            }
        }.start()
    }

    private fun renderEditorList() {
        val host = editorListHost
        host.removeAllViews()
        val q = editorQuery.trim().lowercase(Locale.getDefault())
        val filtered = if (q.isEmpty()) {
            editorEntries
        } else {
            editorEntries.filter { it.first.lowercase(Locale.getDefault()).contains(q) }
        }
        editorCountView.text = getString(R.string.tuning_entries, filtered.size)
        if (!Shell.granted()) {
            host.addView(
                makeText(
                    getString(R.string.tuning_shizuku_needed),
                    12.5f,
                    vantaColor(R.color.zenith_text_secondary)
                ).apply {
                    setLineSpacing(dp(3).toFloat(), 1f)
                    setPadding(0, dp(8), 0, dp(8))
                }
            )
            return
        }
        if (filtered.isEmpty()) {
            host.addView(
                makeText(
                    getString(R.string.no_results),
                    12.5f,
                    vantaColor(R.color.zenith_text_secondary)
                ).apply { setPadding(0, dp(10), 0, dp(10)) }
            )
            return
        }
        for (pair in filtered.take(40)) {
            val row = vBox().apply {
                background = cardBg(
                    vantaColor(R.color.zenith_surface_high),
                    12,
                    vantaColor(R.color.zenith_border),
                    1
                )
                setPadding(dp(12), dp(10), dp(12), dp(10))
                isClickable = true
                setOnClickListener { openEditDialog(pair.first, pair.second) }
            }
            row.addView(
                makeText(
                    pair.first,
                    12.5f,
                    vantaColor(R.color.zenith_text_primary),
                    bold = true
                ).apply { maxLines = 1 }
            )
            row.addView(
                makeText(
                    pair.second.ifEmpty { "—" },
                    11.5f,
                    vantaColor(R.color.zenith_text_secondary)
                ).apply {
                    setPadding(0, dp(3), 0, 0)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }
            )
            host.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            )
        }
    }

    private fun openEditDialog(key: String, value: String) {
        VantaDialog.input(
            this,
            "ic_tune",
            getString(R.string.tuning_edit_title),
            "$selectedTable · $key",
            value,
            getString(R.string.apply),
            getString(R.string.cancel)
        ) { newValue ->
            saveSetting(key, newValue)
        }
    }

    private fun saveSetting(key: String, value: String) {
        if (!key.matches(Regex("[A-Za-z0-9_.-]+"))) {
            showNotice(
                "ic_warn",
                getString(R.string.tuning_invalid_value),
                key,
                vantaColor(R.color.zenith_status_warning)
            )
            return
        }
        val clean = value.replace("\r", "").replace("\n", "")
        val cmd = if (clean.isEmpty()) {
            "settings delete $selectedTable $key"
        } else {
            "settings put $selectedTable $key ${shellQuote(clean)}"
        }
        runCommands(listOf(cmd), getString(R.string.tuning_saved)) {
            prefs.log("Settings $selectedTable/$key updated")
            loadSettings()
        }
    }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    // ---------------------------------------------------------------------
    // Shell execution + VANTA banner
    // ---------------------------------------------------------------------

    private fun runCommands(
        commands: List<String>,
        successTitle: String,
        onSuccess: (() -> Unit)? = null
    ) {
        if (!Shell.granted()) {
            showNotice(
                "ic_warn",
                getString(R.string.tuning_shizuku_needed),
                getString(R.string.status_shizuku_off),
                vantaColor(R.color.zenith_status_warning)
            )
            return
        }
        Thread {
            val results = commands.map { Shell.exec(it) }
            val failed = results.firstOrNull { !it.ok }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                refreshShizukuStatus()
                if (failed == null) {
                    onSuccess?.invoke()
                    showNotice(
                        "ic_check",
                        successTitle,
                        getString(R.string.notif_shizuku_note),
                        vantaColor(R.color.zenith_accent_emerald_glow)
                    )
                } else {
                    showNotice(
                        "ic_warn",
                        getString(R.string.tuning_apply_failed),
                        failed.output.take(120),
                        vantaColor(R.color.zenith_status_offline)
                    )
                }
            }
        }.start()
    }

    private fun showNotice(icon: String, title: String, subtitle: String, accent: Int) {
        val host = rootOverlay
        bannerHandler.removeCallbacks(bannerHideRunnable)
        bannerView?.let { (it.parent as? ViewGroup)?.removeView(it) }

        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(14), dp(12))
            background = cardBg(vantaColor(R.color.zenith_surface_elevated), 18, accent, 1)
            elevation = dp(10).toFloat()
            isClickable = true
            setOnClickListener { hideBanner() }
        }
        banner.addView(
            iconTile(
                icon,
                36,
                19,
                accent,
                vantaColor(R.color.zenith_surface_high),
                11,
                vantaColor(R.color.zenith_border)
            )
        )
        val col = vBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(11)
            }
        }
        col.addView(
            makeText(title, 13.5f, vantaColor(R.color.zenith_text_primary), bold = true).apply {
                maxLines = 2
            }
        )
        if (subtitle.isNotBlank()) {
            col.addView(
                makeText(subtitle, 11.5f, vantaColor(R.color.zenith_text_secondary)).apply {
                    setLineSpacing(dp(2).toFloat(), 1f)
                    setPadding(0, dp(2), 0, 0)
                    maxLines = 2
                }
            )
        }
        banner.addView(col)

        val lp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        ).apply {
            leftMargin = dp(18)
            rightMargin = dp(18)
            topMargin = dp(8)
        }
        banner.alpha = 0f
        banner.translationY = -dp(16).toFloat()
        host.addView(banner, lp)
        bannerView = banner
        banner.animate().alpha(1f).translationY(0f).setDuration(180).start()
        banner.announceForAccessibility(if (subtitle.isBlank()) title else "$title. $subtitle")
        bannerHandler.postDelayed(bannerHideRunnable, 3200L)
    }

    private fun hideBanner() {
        val banner = bannerView ?: return
        bannerView = null
        banner.animate()
            .alpha(0f)
            .translationY(-dp(12).toFloat())
            .setDuration(150)
            .withEndAction {
                (banner.parent as? ViewGroup)?.removeView(banner)
            }
            .start()
    }
}
