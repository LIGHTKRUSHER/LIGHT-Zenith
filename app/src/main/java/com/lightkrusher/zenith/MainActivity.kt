package com.lightkrusher.zenith

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.messaging.FirebaseMessaging
import rikka.shizuku.Shizuku
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private data class ProfileDef(
        val key: String,
        val icon: String,
        val nameRes: Int,
        val descRes: Int
    )

    private val infoOnlyTools = setOf(
        "plugins", "modules", "scripts", "brevent", "crash", "gameview",
        "network", "ramhogs", "labs", "proof", "memory", "google", "screen"
    )

    private val profileDefs = listOf(
        ProfileDef("extreme", "ic_bolt", R.string.profile_extreme, R.string.profile_extreme_desc),
        ProfileDef("balanced", "ic_sync", R.string.profile_balanced, R.string.profile_balanced_desc),
        ProfileDef("battery", "ic_saver", R.string.profile_battery, R.string.profile_battery_desc),
        ProfileDef("custom", "ic_palette", R.string.profile_custom, R.string.profile_custom_desc)
    )

    private lateinit var prefs: Prefs
    private lateinit var catalog: ZenithCatalog

    private var currentTab = "home"
    private var activeGroup = -1
    private var searchQuery = ""
    private var pendingHud = false

    private lateinit var rootOverlay: FrameLayout
    private lateinit var headerHost: LinearLayout
    private lateinit var contentHost: FrameLayout
    private lateinit var bottomNavHost: LinearLayout
    private var statusPill: TextView? = null

    private var featuresStatsView: TextView? = null
    private var featuresListHost: LinearLayout? = null
    private var chipsHost: LinearLayout? = null
    private var activeChipView: TextView? = null

    private var bannerView: View? = null
    private val bannerHandler = Handler(Looper.getMainLooper())
    private val bannerHideRunnable = Runnable { hideBanner() }
    private var updateChecking = false
    private var inForeground = false
    private var installAfterPermission = false

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (id <= 0L || id != prefs.updateDownloadId) return
            handleDownloadFinished(id)
        }
    }

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_REQUEST) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            prefs.log(if (granted) "Shizuku permission granted" else "Shizuku permission denied")
            if (granted && prefs.master) Engine.onMaster(this, true)
            runOnUiThread {
                refreshHeader()
                showNotification(
                    if (granted) "ic_shield" else "ic_warn",
                    getString(if (granted) R.string.status_shizuku_ready else R.string.status_shizuku_off),
                    getString(if (granted) R.string.notif_shizuku_note else R.string.status_shizuku_grant),
                    vantaColor(
                        if (granted) R.color.zenith_accent_emerald_glow
                        else R.color.zenith_status_warning
                    )
                )
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        runOnUiThread { refreshHeader() }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        runOnUiThread { refreshHeader() }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        catalog = Catalog.load(this, LocaleHelper.catalogCode(this))

        window.statusBarColor = vantaColor(R.color.zenith_bg_primary)
        window.navigationBarColor = vantaColor(R.color.zenith_bg_secondary)

        buildRoot()
        render()
        initFcm()

        try {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
            Shizuku.addBinderReceivedListener(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
        } catch (t: Throwable) {
            // Shizuku provider not available on this device.
        }

        try {
            ContextCompat.registerReceiver(
                this,
                downloadReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (t: Throwable) {
            // Download receiver unavailable.
        }

        window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed) checkForUpdates(false)
        }, 1500L)
    }

    override fun onResume() {
        super.onResume()
        inForeground = true
        if (pendingHud && Settings.canDrawOverlays(this)) {
            pendingHud = false
            startHud()
        }
        refreshHeader()
        if (installAfterPermission) {
            installAfterPermission = false
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls()) {
                installUpdateApk()
            }
        }
        checkPendingUpdateDownload()
        if (prefs.updateReadyPending) showUpdateReadyDialog()
    }

    override fun onPause() {
        inForeground = false
        super.onPause()
    }

    override fun onDestroy() {
        bannerHandler.removeCallbacks(bannerHideRunnable)
        try {
            unregisterReceiver(downloadReceiver)
        } catch (t: Throwable) {
            // Receiver not registered.
        }
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
        } catch (t: Throwable) {
            // Ignore cleanup failures.
        }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (currentTab != "home") {
            showTab("home")
        } else {
            super.onBackPressed()
        }
    }

    // ---------------------------------------------------------------------
    // Root shell: overlay banner, header, content, bottom navigation
    // ---------------------------------------------------------------------

    private fun buildRoot() {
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

        headerHost = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(10))
        }
        root.addView(headerHost, matchParams())
        buildHeader()

        contentHost = FrameLayout(this)
        root.addView(
            contentHost,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0
            ).apply { weight = 1f }
        )

        val divider = View(this).apply {
            setBackgroundColor(vantaColor(R.color.zenith_border))
        }
        root.addView(divider, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))

        bottomNavHost = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(10))
        }
        root.addView(bottomNavHost, matchParams())
    }

    /** VANTA heads-up banner for confirmations, toggles and status changes. */
    private fun showNotification(icon: String, title: String, subtitle: String, accent: Int) {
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

    private fun buildHeader() {
        headerHost.removeAllViews()

        val logo = ImageView(this).apply {
            setImageResource(Icons.res("ic_bolt"))
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(9), dp(9), dp(9), dp(9))
            background = gradientBg(
                vantaColor(R.color.zenith_gradient_start),
                vantaColor(R.color.zenith_gradient_end),
                14,
                vantaColor(R.color.zenith_accent_purple_glow)
            )
        }
        headerHost.addView(logo, LinearLayout.LayoutParams(dp(40), dp(40)))

        val titleCol = vBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }
        titleCol.addView(
            makeText(getString(R.string.home_title), 15f, vantaColor(R.color.zenith_text_primary), bold = true, spacing = 0.06f)
        )
        titleCol.addView(
            makeText(getString(R.string.home_badge), 8.5f, vantaColor(R.color.zenith_accent_purple_glow), bold = true, spacing = 0.16f).apply {
                setPadding(0, dp(2), 0, 0)
            }
        )
        headerHost.addView(titleCol)

        val pill = makeText("", 10.5f, vantaColor(R.color.zenith_text_secondary), bold = true).apply {
            setPadding(dp(11), dp(8), dp(11), dp(8))
            background = cardBg(vantaColor(R.color.zenith_surface_elevated), 20, vantaColor(R.color.zenith_border), 1)
            maxLines = 1
            setOnClickListener { onShizukuClick() }
        }
        statusPill = pill
        headerHost.addView(pill)
    }

    private fun refreshHeader() {
        val pill = statusPill ?: return
        val ping = Shell.ping()
        val granted = Shell.granted()
        val textRes = when {
            granted -> R.string.status_shizuku_ready
            ping -> R.string.status_shizuku_grant
            else -> R.string.status_shizuku_off
        }
        val colorRes = when {
            granted -> R.color.zenith_accent_emerald
            ping -> R.color.zenith_status_warning
            else -> R.color.zenith_accent_purple_glow
        }
        pill.text = getString(textRes)
        pill.setTextColor(vantaColor(colorRes))
    }

    private fun onShizukuClick() {
        if (Shell.granted()) {
            showNotification(
                "ic_shield",
                getString(R.string.status_shizuku_ready),
                getString(R.string.home_badge),
                vantaColor(R.color.zenith_accent_emerald_glow)
            )
            return
        }
        if (!Shell.ping()) {
            showNotification(
                "ic_warn",
                getString(R.string.status_shizuku_off),
                getString(R.string.status_shizuku_grant),
                vantaColor(R.color.zenith_status_warning)
            )
            val guide = catalog.tools.firstOrNull { it.id == "guide" }
            showInfoDialog(
                "ic_tip",
                guide?.name ?: getString(R.string.nav_tools),
                getString(R.string.guide_body)
            )
            return
        }
        try {
            Shizuku.requestPermission(SHIZUKU_REQUEST)
        } catch (t: Throwable) {
            showNotification(
                "ic_warn",
                getString(R.string.status_shizuku_off),
                t.message ?: "",
                vantaColor(R.color.zenith_status_warning)
            )
        }
    }

    private fun render() {
        featuresStatsView = null
        featuresListHost = null
        chipsHost = null
        activeChipView = null
        refreshHeader()
        renderBottomNav()
        when (currentTab) {
            "features" -> renderFeatures()
            "tools" -> renderTools()
            "settings" -> renderSettings()
            else -> renderHome()
        }
    }

    private fun renderBottomNav() {
        bottomNavHost.removeAllViews()
        val items = listOf(
            Triple("home", "ic_home", R.string.nav_home),
            Triple("features", "ic_games", R.string.nav_features),
            Triple("tools", "ic_tools", R.string.nav_tools),
            Triple("settings", "ic_tune", R.string.nav_settings)
        )
        for ((tab, iconName, labelRes) in items) {
            val selected = currentTab == tab
            val tint = if (selected) vantaColor(R.color.zenith_accent_purple_glow) else vantaColor(R.color.zenith_text_muted)
            val item = vBox().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(4), 0, dp(4))
                isClickable = true
                setOnClickListener { showTab(tab) }
            }
            val indicator = View(this).apply {
                background = gradientBg(
                    vantaColor(R.color.zenith_accent_purple_glow),
                    vantaColor(R.color.zenith_accent_purple),
                    2
                )
                alpha = if (selected) 1f else 0f
            }
            item.addView(indicator, LinearLayout.LayoutParams(dp(24), dp(3)))
            item.addView(
                ImageView(this).apply {
                    setImageResource(Icons.res(iconName))
                    setColorFilter(tint)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                    topMargin = dp(8)
                    gravity = Gravity.CENTER_HORIZONTAL
                }
            )
            item.addView(
                makeText(
                    getString(labelRes),
                    10.5f,
                    tint,
                    bold = selected,
                    spacing = 0.04f
                ).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, 0)
                    maxLines = 1
                }
            )
            bottomNavHost.addView(item, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun showTab(tab: String) {
        currentTab = tab
        render()
    }

    private fun scrollContent(): Pair<ScrollView, LinearLayout> {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            setBackgroundColor(Color.TRANSPARENT)
        }
        val col = vBox().apply {
            setPadding(dp(20), dp(10), dp(20), dp(34))
        }
        scroll.addView(
            col,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        contentHost.removeAllViews()
        contentHost.addView(
            scroll,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        return scroll to col
    }

    private fun card(
        fill: Int = vantaColor(R.color.zenith_surface),
        radius: Int = 22,
        stroke: Int? = vantaColor(R.color.zenith_border),
        strokeDp: Int = 1
    ): LinearLayout = vBox().apply {
        background = cardBg(fill, radius, stroke, strokeDp)
    }

    private fun cardLp(bottomDp: Int = 14): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(bottomDp) }

    // ---------------------------------------------------------------------
    // HOME
    // ---------------------------------------------------------------------

    private fun renderHome() {
        val (_, col) = scrollContent()

        // Hero card
        val hero = card(
            vantaColor(R.color.zenith_surface_elevated),
            26,
            vantaColor(R.color.zenith_border_glow),
            1
        ).apply {
            setPadding(dp(22), dp(22), dp(22), dp(22))
        }
        hero.addView(
            makeText(getString(R.string.home_badge), 10.5f, vantaColor(R.color.zenith_accent_purple_glow), bold = true, spacing = 0.18f)
        )
        hero.addView(
            makeText(getString(R.string.home_title), 28f, vantaColor(R.color.zenith_text_primary), bold = true, spacing = 0.03f).apply {
                setPadding(0, dp(8), 0, 0)
            }
        )
        hero.addView(
            makeText(getString(R.string.home_tagline), 13.5f, vantaColor(R.color.zenith_text_secondary)).apply {
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(8), 0, 0)
            }
        )

        val active = prefs.master
        val statusRow = hBox().apply {
            setPadding(0, dp(16), 0, 0)
        }
        val dot = View(this).apply {
            background = gradientBg(
                if (active) vantaColor(R.color.zenith_accent_emerald_glow) else vantaColor(R.color.zenith_text_muted),
                if (active) vantaColor(R.color.zenith_accent_emerald) else vantaColor(R.color.zenith_border),
                4
            )
        }
        statusRow.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)))
        statusRow.addView(
            makeText(
                getString(if (active) R.string.status_ready else R.string.status_standby),
                12.5f,
                if (active) vantaColor(R.color.zenith_accent_emerald_glow) else vantaColor(R.color.zenith_text_secondary),
                bold = true
            ).apply { setPadding(dp(8), 0, 0, 0) }
        )
        hero.addView(statusRow)

        val totalFeatures = catalog.features.size
        hero.addView(
            makeText(getString(R.string.stats_enabled, prefs.enabled().size, totalFeatures), 12.5f, vantaColor(R.color.zenith_accent_purple_glow), bold = true).apply {
                setPadding(0, dp(10), 0, 0)
                setLineSpacing(dp(2).toFloat(), 1f)
            }
        )

        val masterBtn = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = if (active) {
                cardBg(vantaColor(R.color.zenith_surface_high), 20, vantaColor(R.color.zenith_accent_purple), 1)
            } else {
                gradientBg(
                    vantaColor(R.color.zenith_gradient_start),
                    vantaColor(R.color.zenith_gradient_end),
                    20,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            }
            isClickable = true
            setOnClickListener { toggleMaster() }
        }
        masterBtn.addView(
            ImageView(this).apply {
                setImageResource(Icons.res(if (active) "ic_power" else "ic_bolt"))
                setColorFilter(Color.WHITE)
                scaleType = ImageView.ScaleType.FIT_CENTER
            },
            LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(9) }
        )
        masterBtn.addView(
            makeText(
                if (active) getString(R.string.master_off) else getString(R.string.master_on),
                14.5f,
                Color.WHITE,
                bold = true,
                spacing = 0.08f
            )
        )
        hero.addView(
            masterBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(18)
            }
        )
        col.addView(hero, cardLp(24))

        // Profiles
        col.addView(sectionLabel(getString(R.string.profiles_title)))
        col.addView(spacer(12))
        for (p in profileDefs) {
            val selected = prefs.profile == p.key
            val name = getString(p.nameRes)
            val profileCard = card(
                if (selected) vantaColor(R.color.zenith_surface_elevated) else vantaColor(R.color.zenith_surface),
                22,
                if (selected) vantaColor(R.color.zenith_accent_purple) else vantaColor(R.color.zenith_border),
                1
            ).apply {
                setPadding(dp(18), dp(18), dp(18), dp(18))
                isClickable = true
                setOnClickListener { applyProfile(p.key) }
            }
            val row = hBox()
            row.addView(
                iconTile(
                    p.icon,
                    44,
                    22,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            )
            val mid = vBox().apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(14)
                    marginEnd = dp(10)
                }
            }
            mid.addView(makeText(name, 15.5f, vantaColor(R.color.zenith_text_primary), bold = true))
            mid.addView(
                makeText(getString(p.descRes), 12.5f, vantaColor(R.color.zenith_text_secondary)).apply {
                    setLineSpacing(dp(3).toFloat(), 1f)
                    setPadding(0, dp(5), 0, 0)
                }
            )
            row.addView(mid)
            if (selected) {
                row.addView(iconView("ic_check", 22, vantaColor(R.color.zenith_accent_purple_glow)))
            } else {
                row.addView(radioRing(vantaColor(R.color.zenith_border), 18))
            }
            profileCard.addView(row)
            col.addView(profileCard, cardLp(12))
        }

        col.addView(spacer(18))

        // Quick tools
        col.addView(sectionLabel(getString(R.string.tools_title)))
        col.addView(spacer(12))
        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val quickTools = listOf("hud", "touch", "editor")
        for ((idx, toolId) in quickTools.withIndex()) {
            val tool = catalog.tools.firstOrNull { it.id == toolId } ?: continue
            val quickCard = card(vantaColor(R.color.zenith_surface), 22, vantaColor(R.color.zenith_border), 1).apply {
                setPadding(dp(16), dp(16), dp(16), dp(16))
                isClickable = true
                setOnClickListener { openTool(toolId) }
            }
            quickCard.addView(
                iconTile(
                    tool.icon,
                    44,
                    22,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            )
            quickCard.addView(
                makeText(tool.name, 13f, vantaColor(R.color.zenith_text_primary), bold = true).apply {
                    setPadding(0, dp(10), 0, 0)
                    maxLines = 2
                }
            )
            quickCard.addView(
                makeText(tool.desc, 11f, vantaColor(R.color.zenith_text_secondary)).apply {
                    setLineSpacing(dp(2).toFloat(), 1f)
                    setPadding(0, dp(4), 0, 0)
                    maxLines = 3
                }
            )
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx != quickTools.lastIndex) marginEnd = dp(12)
            }
            quickRow.addView(quickCard, lp)
        }
        col.addView(quickRow)
        col.addView(spacer(22))

        // Device snapshot
        val deviceCard = card().apply {
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        addInfoRow(deviceCard, getString(R.string.device_model), "${Build.MANUFACTURER} ${Build.MODEL}", false)
        addInfoRow(deviceCard, getString(R.string.device_android), "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", true)
        addInfoRow(deviceCard, getString(R.string.device_cpu), "${Runtime.getRuntime().availableProcessors()} cores", true)
        addInfoRow(deviceCard, getString(R.string.device_ram), freeRamText(), true)
        addInfoRow(deviceCard, getString(R.string.device_temp), batteryTempText(), true)
        col.addView(deviceCard, cardLp(26))

        col.addView(
            makeText(getString(R.string.footer), 10.5f, vantaColor(R.color.zenith_text_muted)).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
    }

    private fun addInfoRow(parent: LinearLayout, label: String, value: String, topPadding: Boolean) {
        val row = hBox().apply {
            if (topPadding) setPadding(0, dp(12), 0, 0)
        }
        row.addView(
            makeText(label, 12.5f, vantaColor(R.color.zenith_text_secondary)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        row.addView(
            makeText(value, 12.5f, vantaColor(R.color.zenith_text_primary), bold = true).apply {
                gravity = Gravity.END
            }
        )
        parent.addView(row)
    }

    private fun toggleMaster() {
        val on = !prefs.master
        prefs.master = on
        prefs.log(if (on) "Engine ON" else "Engine OFF")
        Engine.onMaster(this, on)
        val total = catalog.features.size
        val activeCount = prefs.enabled().size
        val subtitle = if (on) {
            val link = if (Shell.granted()) getString(R.string.notif_shizuku_note) else getString(R.string.notif_local_note)
            getString(R.string.stats_enabled, activeCount, total) + " · " + link
        } else {
            getString(R.string.status_standby)
        }
        showNotification(
            if (on) "ic_bolt" else "ic_power",
            getString(if (on) R.string.master_on_toast else R.string.master_off_toast),
            subtitle,
            vantaColor(
                if (on) R.color.zenith_accent_emerald_glow
                else R.color.zenith_accent_purple_glow
            )
        )
        if (currentTab == "home") render() else refreshHeader()
    }

    private fun applyProfile(key: String) {
        val def = profileDefs.firstOrNull { it.key == key } ?: return
        val name = getString(def.nameRes)
        if (key == "custom") {
            prefs.profile = "custom"
            prefs.log("Profile custom selected")
            showNotification(
                def.icon,
                getString(R.string.profile_applied, name),
                getString(R.string.profile_custom_desc),
                vantaColor(R.color.zenith_accent_purple_glow)
            )
            render()
            return
        }
        val keys = keysForProfile(key)
        prefs.setEnabled(keys)
        prefs.profile = key
        prefs.master = true
        prefs.log("Profile $key · ${keys.size} features")
        Engine.onMaster(this, true)
        showNotification(
            def.icon,
            getString(R.string.profile_applied, name),
            getString(R.string.stats_enabled, keys.size, catalog.features.size),
            vantaColor(R.color.zenith_accent_emerald_glow)
        )
        render()
    }

    private fun keysForProfile(profile: String): Set<String> {
        val custom = setOf(
            "f_freemem", "f_compact", "f_quiet", "f_cleancache", "f_adaptive",
            "f_gpsoff", "f_heat", "f_thermal", "f_hzmatch"
        )
        return catalog.features.filter { f ->
            when (profile) {
                "extreme" -> true
                "balanced" -> f.group in 0..1 || f.group == 5 || f.group == 6 || f.key in custom
                "battery" ->
                    f.group in 2..3 || f.group in 6..7 ||
                        f.key.startsWith("f_l_") || f.key.startsWith("f_q_") || f.key.startsWith("f_c_") ||
                        f.key in custom
                else -> false
            }
        }.map { it.key }.toSet()
    }

    // ---------------------------------------------------------------------
    // FEATURES
    // ---------------------------------------------------------------------

    private fun renderFeatures() {
        val (_, col) = scrollContent()

        col.addView(makeText(getString(R.string.features_title), 24f, vantaColor(R.color.zenith_text_primary), bold = true, spacing = 0.04f))
        col.addView(
            makeText(getString(R.string.features_subtitle), 13f, vantaColor(R.color.zenith_text_secondary)).apply {
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(6), 0, 0)
            }
        )

        val search = EditText(this).apply {
            hint = getString(R.string.search_hint)
            setHintTextColor(vantaColor(R.color.zenith_text_muted))
            setTextColor(vantaColor(R.color.zenith_text_primary))
            textSize = 14.5f
            isSingleLine = true
            gravity = Gravity.CENTER_VERTICAL
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = cardBg(vantaColor(R.color.zenith_surface), 16, vantaColor(R.color.zenith_border), 1)
            setStartIcon(this@MainActivity, "ic_search", vantaColor(R.color.zenith_text_muted), 18, 10)
            setPadding(dp(14), 0, dp(14), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply { topMargin = dp(16) }
            setText(searchQuery)
            setSelection(text.length)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    searchQuery = s?.toString() ?: ""
                    renderFeatureList()
                }
            })
        }
        col.addView(search)

        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }
        chipsHost = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        chipScroll.addView(
            chipsHost,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        col.addView(chipScroll)

        val stats = makeText("", 12f, vantaColor(R.color.zenith_accent_purple_glow), bold = true).apply {
            setPadding(0, dp(14), 0, 0)
        }
        featuresStatsView = stats
        col.addView(stats)
        col.addView(
            actionCard(
                "ic_tune",
                getString(R.string.tuning_title),
                getString(R.string.tuning_short),
                vantaColor(R.color.zenith_accent_purple)
            ) { startActivity(Intent(this, TuningActivity::class.java)) },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
                bottomMargin = dp(4)
            }
        )

        val listHost = vBox().apply {
            setPadding(0, dp(6), 0, 0)
        }
        featuresListHost = listHost
        col.addView(
            listHost,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        buildChips()
        renderFeatureList()
    }

    private fun buildChips() {
        val host = chipsHost ?: return
        host.removeAllViews()
        activeChipView = null

        addChip(host, "ic_tools", getString(R.string.tab_all), activeGroup == -1) {
            activeGroup = -1
            buildChips()
            renderFeatureList()
        }
        val activeChip = addChip(
            host,
            "ic_check",
            "${getString(R.string.filter_active)} (${prefs.enabled().size})",
            activeGroup == -2
        ) {
            activeGroup = -2
            buildChips()
            renderFeatureList()
        }
        activeChipView = activeChip
        for (g in catalog.groups) {
            addChip(host, g.icon, g.name, activeGroup == g.id) {
                activeGroup = g.id
                buildChips()
                renderFeatureList()
            }
        }
    }

    private fun addChip(
        host: LinearLayout,
        iconName: String,
        label: String,
        selected: Boolean,
        onClick: () -> Unit
    ): TextView {
        val chip = makeText(
            label,
            12.5f,
            if (selected) Color.WHITE else vantaColor(R.color.zenith_text_secondary),
            bold = selected
        ).apply {
            setStartIcon(
                this@MainActivity,
                iconName,
                if (selected) Color.WHITE else vantaColor(R.color.zenith_accent_purple_glow),
                15,
                6
            )
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = if (selected) {
                gradientBg(
                    vantaColor(R.color.zenith_accent_purple),
                    vantaColor(R.color.zenith_gradient_end),
                    20,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            } else {
                cardBg(vantaColor(R.color.zenith_surface), 20, vantaColor(R.color.zenith_border), 1)
            }
            setOnClickListener { onClick() }
        }
        host.addView(
            chip,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
        )
        return chip
    }

    private fun groupHeader(name: String, count: Int, first: Boolean): LinearLayout =
        hBox().apply {
            setPadding(dp(2), if (first) dp(4) else dp(14), dp(2), dp(8))
            addView(
                View(this@MainActivity).apply {
                    background = gradientBg(
                        vantaColor(R.color.zenith_accent_purple_glow),
                        vantaColor(R.color.zenith_accent_purple),
                        2
                    )
                },
                LinearLayout.LayoutParams(dp(3), dp(13)).apply { marginEnd = dp(8) }
            )
            addView(
                makeText(
                    name.uppercase(Locale.getDefault()),
                    11f,
                    vantaColor(R.color.zenith_accent_purple_glow),
                    bold = true,
                    spacing = 0.14f
                ).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
            )
            addView(
                makeText(
                    getString(R.string.category_features, count),
                    11f,
                    vantaColor(R.color.zenith_text_muted),
                    bold = true
                )
            )
        }

    private fun renderFeatureList() {
        val host = featuresListHost ?: return
        host.removeAllViews()

        val total = catalog.features.size
        val enabled = prefs.enabled()
        featuresStatsView?.text = getString(R.string.stats_enabled, enabled.size, total)
        activeChipView?.text = "${getString(R.string.filter_active)} (${enabled.size})"

        val q = searchQuery.trim().lowercase(Locale.getDefault())
        val list = catalog.features.filter { f ->
            val inGroup = when (activeGroup) {
                -1 -> true
                -2 -> f.key in enabled
                else -> f.group == activeGroup
            }
            val matches = q.isEmpty() ||
                f.name.lowercase(Locale.getDefault()).contains(q) ||
                f.desc.lowercase(Locale.getDefault()).contains(q) ||
                f.key.lowercase(Locale.getDefault()).contains(q)
            inGroup && matches
        }

        if (list.isEmpty()) {
            val message = if (activeGroup == -2 && q.isEmpty()) {
                getString(R.string.active_only_empty)
            } else {
                getString(R.string.no_results)
            }
            host.addView(
                makeText(message, 13f, vantaColor(R.color.zenith_text_secondary)).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(40), 0, dp(40))
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            return
        }

        var lastGroup = -1
        for (f in list) {
            val isOn = f.key in enabled
            if (activeGroup == -1 && f.group != lastGroup) {
                val first = lastGroup == -1
                lastGroup = f.group
                val g = catalog.groups.firstOrNull { it.id == f.group }
                val count = catalog.features.count { it.group == f.group }
                host.addView(groupHeader(g?.name ?: "", count, first))
            }

            val featureCard = card(
                vantaColor(if (isOn) R.color.zenith_surface_elevated else R.color.zenith_surface),
                22,
                vantaColor(if (isOn) R.color.zenith_border_glow else R.color.zenith_border),
                1
            ).apply {
                setPadding(dp(16), dp(16), dp(16), dp(16))
                isClickable = true
                setOnClickListener { showFeatureDialog(f) }
            }
            val row = hBox()
            row.addView(
                iconTile(
                    f.icon,
                    42,
                    22,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            )

            val mid = vBox().apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(14)
                }
            }
            mid.addView(
                makeText(f.name, 15.5f, vantaColor(R.color.zenith_text_primary), bold = true).apply {
                    setLineSpacing(dp(2).toFloat(), 1f)
                }
            )
            if (f.desc.isNotBlank()) {
                mid.addView(
                    makeText(f.desc, 12.5f, vantaColor(R.color.zenith_text_secondary)).apply {
                        setLineSpacing(dp(3).toFloat(), 1f)
                        setPadding(0, dp(6), 0, 0)
                    }
                )
            }
            val status = makeText(
                getString(if (isOn) R.string.enabled else R.string.disabled),
                10.5f,
                if (isOn) vantaColor(R.color.zenith_accent_emerald_glow) else vantaColor(R.color.zenith_text_muted),
                bold = true
            ).apply {
                setPadding(dp(8), dp(3), dp(8), dp(3))
                background = cardBg(
                    vantaColor(if (isOn) R.color.zenith_surface_high else R.color.zenith_surface),
                    10,
                    vantaColor(if (isOn) R.color.zenith_accent_emerald else R.color.zenith_border),
                    1
                )
            }
            mid.addView(status, wrapParams(top = 8))
            row.addView(mid)

            val sw = ZenithSwitch(this).apply {
                this.isOn = isOn
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(14) }
            }
            sw.onCheckedChange = { on ->
                onFeatureToggled(f, on)
                status.text = getString(if (on) R.string.enabled else R.string.disabled)
                status.setTextColor(
                    vantaColor(if (on) R.color.zenith_accent_emerald_glow else R.color.zenith_text_muted)
                )
                status.background = cardBg(
                    vantaColor(if (on) R.color.zenith_surface_high else R.color.zenith_surface),
                    10,
                    vantaColor(if (on) R.color.zenith_accent_emerald else R.color.zenith_border),
                    1
                )
                featureCard.background = cardBg(
                    vantaColor(if (on) R.color.zenith_surface_elevated else R.color.zenith_surface),
                    22,
                    vantaColor(if (on) R.color.zenith_border_glow else R.color.zenith_border),
                    1
                )
            }
            row.addView(sw)
            featureCard.addView(row)
            host.addView(featureCard, cardLp(14))
        }
    }

    private fun onFeatureToggled(f: ZenithFeature, on: Boolean) {
        prefs.setFeature(f.key, on)
        prefs.log("${if (on) "ON" else "OFF"} ${f.name}")
        if (prefs.master) Engine.onFeature(this, f.key, on)
        val total = catalog.features.size
        val count = prefs.enabled().size
        featuresStatsView?.text = getString(R.string.stats_enabled, count, total)
        activeChipView?.text = "${getString(R.string.filter_active)} ($count)"

        val subtitle = when {
            !prefs.master -> getString(R.string.notif_standby_note)
            Shell.granted() -> getString(R.string.notif_shizuku_note)
            else -> getString(R.string.notif_local_note)
        }
        showNotification(
            if (on) "ic_check" else "ic_x",
            getString(if (on) R.string.notif_enabled else R.string.notif_disabled, f.name),
            subtitle,
            vantaColor(
                if (on) R.color.zenith_accent_emerald_glow
                else R.color.zenith_accent_purple_glow
            )
        )
    }

    private fun showFeatureDialog(f: ZenithFeature) {
        val on = prefs.isEnabled(f.key)
        val groupName = catalog.groups.firstOrNull { it.id == f.group }?.name ?: ""
        val shizuku = when {
            Shell.granted() -> getString(R.string.status_shizuku_ready)
            Shell.ping() -> getString(R.string.status_shizuku_grant)
            else -> getString(R.string.status_shizuku_off)
        }
        val note = buildString {
            append(getString(R.string.detail_group)).append(": ").append(groupName).append('\n')
            append(getString(R.string.detail_status)).append(": ")
                .append(getString(if (on) R.string.enabled else R.string.disabled)).append('\n')
            append(getString(R.string.detail_id)).append(": ").append(f.key).append('\n')
            append("Shizuku: ").append(shizuku).append("\n\n")
            append(
                getString(
                    if (Engine.affectsSystem(f.key)) R.string.feature_note_applied
                    else R.string.feature_note_local
                )
            )
        }
        VantaDialog.info(
            this,
            f.icon,
            f.name,
            f.desc,
            noteTitle = getString(R.string.note_title),
            note = note,
            positiveLabel = getString(if (on) R.string.action_disable else R.string.action_enable),
            onPositive = {
                onFeatureToggled(f, !on)
                renderFeatureList()
            }
        )
    }

    // ---------------------------------------------------------------------
    // TOOLS
    // ---------------------------------------------------------------------

    private fun renderTools() {
        val (_, col) = scrollContent()
        col.addView(makeText(getString(R.string.tools_title), 24f, vantaColor(R.color.zenith_text_primary), bold = true, spacing = 0.04f))
        col.addView(
            makeText(getString(R.string.tools_subtitle), 13f, vantaColor(R.color.zenith_text_secondary)).apply {
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(6), 0, 0)
            }
        )
        col.addView(spacer(18))

        for (t in catalog.tools) {
            val toolCard = card().apply {
                setPadding(dp(16), dp(16), dp(16), dp(16))
                isClickable = true
                setOnClickListener { openTool(t.id) }
            }
            val row = hBox()
            row.addView(
                iconTile(
                    t.icon,
                    46,
                    24,
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            )
            val mid = vBox().apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(14)
                    marginEnd = dp(8)
                }
            }
            mid.addView(makeText(t.name, 15f, vantaColor(R.color.zenith_text_primary), bold = true))
            if (t.desc.isNotBlank()) {
                mid.addView(
                    makeText(t.desc, 12f, vantaColor(R.color.zenith_text_secondary)).apply {
                        setLineSpacing(dp(3).toFloat(), 1f)
                        setPadding(0, dp(5), 0, 0)
                    }
                )
            }
            if (t.id == "hud") {
                val hudOn = prefs.hudRunning
                mid.addView(
                    makeText(
                        getString(if (hudOn) R.string.enabled else R.string.disabled),
                        10.5f,
                        if (hudOn) vantaColor(R.color.zenith_accent_emerald_glow) else vantaColor(R.color.zenith_text_muted),
                        bold = true
                    ).apply {
                        setPadding(dp(8), dp(3), dp(8), dp(3))
                        background = cardBg(
                            vantaColor(if (hudOn) R.color.zenith_surface_high else R.color.zenith_surface),
                            10,
                            vantaColor(if (hudOn) R.color.zenith_accent_emerald else R.color.zenith_border),
                            1
                        )
                    },
                    wrapParams(top = 8)
                )
            }
            if (t.id in infoOnlyTools) {
                mid.addView(
                    makeText(
                        getString(R.string.tool_info_only),
                        10.5f,
                        vantaColor(R.color.zenith_text_muted),
                        bold = true
                    ).apply {
                        setPadding(dp(8), dp(3), dp(8), dp(3))
                        background = cardBg(
                            vantaColor(R.color.zenith_surface_high),
                            10,
                            vantaColor(R.color.zenith_border),
                            1
                        )
                    },
                    wrapParams(top = 8)
                )
            }
            row.addView(mid)
            row.addView(iconView("ic_chevron_right", 22, vantaColor(R.color.zenith_accent_purple_glow)))
            toolCard.addView(row)
            col.addView(toolCard, cardLp(14))
        }
    }

    private fun showToolDialog(tool: ZenithTool) {
        val shizuku = when {
            Shell.granted() -> getString(R.string.status_shizuku_ready)
            Shell.ping() -> getString(R.string.status_shizuku_grant)
            else -> getString(R.string.status_shizuku_off)
        }
        VantaDialog.info(
            this,
            tool.icon,
            tool.name,
            tool.desc.ifBlank { getString(R.string.tools_subtitle) },
            noteTitle = getString(R.string.note_title),
            note = getString(
                if (tool.id in infoOnlyTools) R.string.tool_info_note else R.string.tool_note,
                shizuku
            )
        )
    }

    private fun openTool(id: String) {
        val tool = catalog.tools.firstOrNull { it.id == id }
        when (id) {
            "hud" -> toggleHud()
            "touch" -> startActivity(Intent(this, TouchTestActivity::class.java))
            "editor" -> startActivity(Intent(this, TuningActivity::class.java))
            "heat" -> showInfoDialog(
                tool?.icon ?: "ic_thermal",
                tool?.name ?: getString(R.string.heat_title),
                deviceReport() + "\n\n" + (tool?.desc ?: "")
            )
            "report" -> showInfoDialog(
                tool?.icon ?: "ic_report",
                tool?.name ?: getString(R.string.log_title),
                deviceReport()
            )
            "log" -> showLogDialog()
            "emergency" -> confirmReset()
            "uninstall" -> confirmUninstall(tool)
            "guide" -> showInfoDialog(
                "ic_tip",
                tool?.name ?: getString(R.string.nav_tools),
                getString(R.string.guide_body)
            )
            "about" -> showAboutDialog()
            "dev" -> showDevProfileDialog(tool)
            else -> {
                if (tool == null) return
                showToolDialog(tool)
            }
        }
    }

    private fun toggleHud() {
        if (prefs.hudRunning) {
            stopHud()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            pendingHud = true
            showNotification(
                "ic_warn",
                getString(R.string.hud_permission),
                getString(R.string.hud_permission_denied),
                vantaColor(R.color.zenith_status_warning)
            )
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (t: Throwable) {
                pendingHud = false
                showNotification(
                    "ic_warn",
                    getString(R.string.hud_permission_denied),
                    t.message ?: "",
                    vantaColor(R.color.zenith_status_offline)
                )
            }
            return
        }
        startHud()
    }

    private fun startHud() {
        if (!Settings.canDrawOverlays(this)) {
            showNotification(
                "ic_warn",
                getString(R.string.hud_permission_denied),
                getString(R.string.hud_permission),
                vantaColor(R.color.zenith_status_warning)
            )
            return
        }
        prefs.hudRunning = true
        try {
            startService(Intent(this, HudService::class.java))
        } catch (t: Throwable) {
            prefs.hudRunning = false
            showNotification(
                "ic_warn",
                getString(R.string.hud_permission_denied),
                t.message ?: "",
                vantaColor(R.color.zenith_status_offline)
            )
            return
        }
        prefs.log("HUD on")
        val tool = catalog.tools.firstOrNull { it.id == "hud" }
        showNotification(
            tool?.icon ?: "ic_stat",
            getString(R.string.hud_on),
            getString(R.string.hud_desc),
            vantaColor(R.color.zenith_accent_emerald_glow)
        )
        if (currentTab == "tools") render()
    }

    private fun stopHud() {
        stopService(Intent(this, HudService::class.java))
        prefs.hudRunning = false
        prefs.log("HUD off")
        val tool = catalog.tools.firstOrNull { it.id == "hud" }
        showNotification(
            tool?.icon ?: "ic_stat",
            getString(R.string.hud_off),
            getString(R.string.status_standby),
            vantaColor(R.color.zenith_accent_purple_glow)
        )
        if (currentTab == "tools") render()
    }

    private fun confirmReset() {
        VantaDialog.info(
            this,
            "ic_warn",
            getString(R.string.emergency_title),
            getString(R.string.emergency_desc),
            positiveLabel = getString(R.string.apply),
            onPositive = { performReset() },
            negativeLabel = getString(R.string.cancel)
        )
    }

    private fun performReset() {
        stopService(Intent(this, HudService::class.java))
        prefs.resetAll()
        prefs.hudRunning = false
        prefs.log("All changes restored")
        Engine.onMaster(this, false)
        showNotification(
            "ic_refresh",
            getString(R.string.reset_done),
            getString(R.string.status_standby),
            vantaColor(R.color.zenith_accent_purple_glow)
        )
        render()
    }

    private fun confirmUninstall(tool: ZenithTool?) {
        VantaDialog.info(
            this,
            tool?.icon ?: "ic_delete",
            tool?.name ?: "",
            tool?.desc ?: "",
            positiveLabel = getString(R.string.apply),
            onPositive = {
                stopService(Intent(this, HudService::class.java))
                prefs.resetAll()
                prefs.hudRunning = false
                try {
                    startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")))
                } catch (t: Throwable) {
                    showNotification(
                        "ic_warn",
                        t.message ?: "",
                        getString(R.string.status_standby),
                        vantaColor(R.color.zenith_status_warning)
                    )
                }
            },
            negativeLabel = getString(R.string.cancel)
        )
    }

    private fun showLogDialog() {
        val logs = prefs.logs()
        val message = if (logs.isEmpty()) {
            getString(R.string.log_empty)
        } else {
            logs.asReversed().joinToString("\n")
        }
        VantaDialog.info(this, "ic_c_logs", getString(R.string.log_title), message)
    }

    // ---------------------------------------------------------------------
    // APP UPDATE (GitHub Releases + DownloadManager)
    // ---------------------------------------------------------------------

    private fun downloadStatus(id: Long): Int {
        val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        var status = DownloadManager.STATUS_FAILED
        try {
            dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    if (idx >= 0) status = c.getInt(idx)
                }
            }
        } catch (t: Throwable) {
            // Treat as failed.
        }
        return status
    }

    private fun checkForUpdates(manual: Boolean) {
        if (updateChecking) {
            if (manual) {
                showNotification(
                    "ic_sync",
                    getString(R.string.update_checking),
                    getString(R.string.update_checking_note),
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
            }
            return
        }
        updateChecking = true
        if (manual) {
            showNotification(
                "ic_sync",
                getString(R.string.update_checking),
                getString(R.string.update_checking_note),
                vantaColor(R.color.zenith_accent_purple_glow)
            )
        }
        UpdateChecker.fetchLatest { release, error ->
            updateChecking = false
            if (isFinishing || isDestroyed) return@fetchLatest
            if (release == null) {
                if (manual) {
                    VantaDialog.info(
                        this,
                        "ic_warn",
                        getString(R.string.update_failed_title),
                        getString(R.string.update_failed_body),
                        noteTitle = if (!error.isNullOrBlank()) "GitHub" else null,
                        note = error
                    )
                }
                return@fetchLatest
            }
            val current = appVersion()
            if (UpdateChecker.isNewer(release.version, current)) {
                if (!manual && prefs.skippedUpdateVersion == release.version) return@fetchLatest
                showUpdateAvailableDialog(release, current)
            } else if (manual) {
                VantaDialog.info(
                    this,
                    "ic_check",
                    getString(R.string.update_up_to_date_title),
                    getString(R.string.update_up_to_date_body, current)
                )
            }
        }
    }

    private fun plainReleaseNotes(raw: String): String = raw.lines()
        .map { it.trim().trimStart('#').trim().replace("**", "").replace("`", "") }
        .filter { it.isNotBlank() }
        .joinToString("\n")

    private fun showUpdateAvailableDialog(release: ZenithRelease, current: String) {
        val notes = plainReleaseNotes(release.notes)
        val message = buildString {
            append(getString(R.string.update_available_body, release.tag, current))
            if (notes.isNotBlank()) {
                append("\n\n")
                append(notes)
            }
        }
        VantaDialog.info(
            this,
            "ic_sync",
            getString(R.string.update_available_title),
            message,
            positiveLabel = getString(R.string.update_download),
            onPositive = { startUpdateDownload(release) },
            negativeLabel = getString(R.string.update_later),
            onNegative = { prefs.skippedUpdateVersion = release.version }
        )
    }

    private fun startUpdateDownload(release: ZenithRelease) {
        val fileName = release.apkName ?: "LIGHT-Zenith-v${release.version}.apk"
        if (release.apkUrl.isNullOrBlank()) {
            VantaDialog.info(
                this,
                "ic_warn",
                getString(R.string.update_failed_title),
                getString(R.string.update_no_apk_body)
            )
            return
        }
        val target = UpdateChecker.downloadedApkFile(this, fileName)
        if (target.exists() && prefs.updateDownloadVersion == release.version) {
            prefs.updateDownloadFile = fileName
            showUpdateReadyDialog()
            return
        }
        val existingId = prefs.updateDownloadId
        if (existingId > 0L) {
            val status = downloadStatus(existingId)
            if (status == DownloadManager.STATUS_RUNNING ||
                status == DownloadManager.STATUS_PENDING ||
                status == DownloadManager.STATUS_PAUSED
            ) {
                showNotification(
                    "ic_sync",
                    getString(R.string.update_downloading_title),
                    getString(R.string.update_downloading_body, fileName),
                    vantaColor(R.color.zenith_accent_purple_glow)
                )
                return
            }
        }
        try {
            if (target.exists()) target.delete()
            val id = UpdateChecker.startDownload(this, release, fileName)
            if (id <= 0L) throw IllegalStateException("download enqueue failed")
            prefs.updateDownloadId = id
            prefs.updateDownloadVersion = release.version
            prefs.updateDownloadFile = fileName
            prefs.updateReadyPending = false
            showNotification(
                "ic_sync",
                getString(R.string.update_started_title),
                getString(R.string.update_started_body, fileName),
                vantaColor(R.color.zenith_accent_purple_glow)
            )
        } catch (t: Throwable) {
            VantaDialog.info(
                this,
                "ic_warn",
                getString(R.string.update_failed_title),
                getString(R.string.update_download_failed_body)
            )
        }
    }

    private fun handleDownloadFinished(id: Long) {
        val status = downloadStatus(id)
        if (status == DownloadManager.STATUS_SUCCESSFUL) {
            prefs.updateDownloadId = -1L
            prefs.updateReadyPending = true
            if (inForeground) showUpdateReadyDialog()
        } else if (status == DownloadManager.STATUS_FAILED) {
            prefs.updateDownloadId = -1L
            prefs.updateReadyPending = false
            showNotification(
                "ic_warn",
                getString(R.string.update_failed_title),
                getString(R.string.update_download_failed_body),
                vantaColor(R.color.zenith_status_offline)
            )
        }
    }

    private fun checkPendingUpdateDownload() {
        val id = prefs.updateDownloadId
        if (id <= 0L) return
        val status = downloadStatus(id)
        if (status == DownloadManager.STATUS_SUCCESSFUL || status == DownloadManager.STATUS_FAILED) {
            handleDownloadFinished(id)
        }
    }

    private fun showUpdateReadyDialog() {
        if (!prefs.updateDownloadFile.isNotBlank()) {
            prefs.updateReadyPending = false
            return
        }
        prefs.updateReadyPending = false
        VantaDialog.info(
            this,
            "ic_sync",
            getString(R.string.update_ready_title),
            getString(R.string.update_ready_body, prefs.updateDownloadFile),
            positiveLabel = getString(R.string.update_install),
            onPositive = { installUpdateApk() },
            negativeLabel = getString(R.string.update_later),
            onNegative = null
        )
    }

    private fun installUpdateApk() {
        val fileName = prefs.updateDownloadFile
        if (fileName.isBlank()) return
        val file = UpdateChecker.downloadedApkFile(this, fileName)
        if (!file.exists()) {
            VantaDialog.info(
                this,
                "ic_warn",
                getString(R.string.update_failed_title),
                getString(R.string.update_download_failed_body)
            )
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            VantaDialog.info(
                this,
                "ic_shield",
                getString(R.string.update_permission_title),
                getString(R.string.update_permission_body),
                positiveLabel = getString(R.string.update_open_settings),
                onPositive = {
                    installAfterPermission = true
                    try {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:$packageName")
                            )
                        )
                    } catch (t: Throwable) {
                        installAfterPermission = false
                        try {
                            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                        } catch (ignored: Throwable) {
                        }
                    }
                },
                negativeLabel = getString(R.string.update_later),
                onNegative = null
            )
            return
        }
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = android.content.ClipData.newRawUri("apk", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (t: Throwable) {
            VantaDialog.info(
                this,
                "ic_warn",
                getString(R.string.update_failed_title),
                getString(R.string.update_download_failed_body)
            )
        }
    }

    private fun showAboutDialog() {
        VantaDialog.info(
            this,
            "ic_info",
            getString(R.string.about_title),
            getString(R.string.about_body, appVersion()),
            noteTitle = "LIGHTKRUSHER",
            note = "github.com/LIGHTKRUSHER/LIGHT-Zenith",
            imageRes = R.drawable.dev_photo
        )
    }

    private fun showDevProfileDialog(tool: ZenithTool?) {
        val body = listOfNotNull(
            tool?.desc?.takeIf { it.isNotBlank() },
            getString(R.string.about_body, appVersion())
        ).joinToString("\n\n")
        val links = listOf(
            VantaLink(
                "ic_brand_telegram",
                getString(R.string.link_telegram),
                "t.me/lightkrushercommunity",
                "https://t.me/lightkrushercommunity"
            ),
            VantaLink(
                "ic_module",
                getString(R.string.link_magisk),
                "magiskmodule.com/author/lightkrusher",
                "https://www.magiskmodule.com/author/lightkrusher"
            ),
            VantaLink(
                "ic_brand_github",
                getString(R.string.link_github),
                "github.com/LIGHTKRUSHER",
                "https://github.com/LIGHTKRUSHER"
            )
        )
        VantaDialog.info(
            this,
            tool?.icon ?: "ic_brand_github",
            tool?.name ?: "LIGHTKRUSHER",
            body,
            noteTitle = "LIGHTKRUSHER",
            note = "github.com/LIGHTKRUSHER/LIGHT-Zenith",
            imageRes = R.drawable.dev_photo,
            links = links
        )
    }

    private fun showInfoDialog(iconName: String, title: String, message: String) {
        VantaDialog.info(this, iconName, title, message)
    }

    private fun deviceReport(): String {
        val sb = StringBuilder()
        sb.append(getString(R.string.device_model)).append(": ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append('\n')
        sb.append(getString(R.string.device_android)).append(": Android ").append(Build.VERSION.RELEASE)
            .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
        sb.append(getString(R.string.device_cpu)).append(": ").append(Runtime.getRuntime().availableProcessors()).append(" cores\n")
        sb.append(getString(R.string.device_ram)).append(": ").append(freeRamText()).append('\n')
        sb.append(getString(R.string.device_temp)).append(": ").append(batteryTempText()).append('\n')
        sb.append(getString(R.string.stats_enabled, prefs.enabled().size, catalog.features.size))
        return sb.toString()
    }

    // ---------------------------------------------------------------------
    // SETTINGS
    // ---------------------------------------------------------------------

    private fun renderSettings() {
        val (_, col) = scrollContent()
        col.addView(makeText(getString(R.string.settings_title), 24f, vantaColor(R.color.zenith_text_primary), bold = true, spacing = 0.04f))
        col.addView(spacer(18))

        val devTool = catalog.tools.firstOrNull { it.id == "dev" }
        col.addView(
            actionCard(
                devTool?.icon ?: "ic_brand_github",
                devTool?.name ?: "LIGHTKRUSHER",
                devTool?.desc ?: getString(R.string.about_body, appVersion()),
                vantaColor(R.color.zenith_accent_purple)
            ) { showDevProfileDialog(devTool) },
            cardLp(14)
        )

        val currentLang = ZENITH_LANGUAGES.firstOrNull { it.tag == prefs.language } ?: ZENITH_LANGUAGES.first()
        col.addView(
            actionCard(
                "ic_tune",
                getString(R.string.tuning_title),
                getString(R.string.tuning_short),
                vantaColor(R.color.zenith_accent_purple)
            ) { startActivity(Intent(this, TuningActivity::class.java)) },
            cardLp(14)
        )
        col.addView(
            actionCard(
                "ic_lang",
                getString(R.string.language_title),
                if (currentLang.tag == "system") getString(R.string.language_system) else currentLang.nativeName,
                vantaColor(R.color.zenith_border)
            ) { showLanguageDialog() },
            cardLp(14)
        )

        col.addView(
            actionCard(
                "ic_sync",
                getString(R.string.update_title),
                getString(R.string.update_subtitle, appVersion()),
                vantaColor(R.color.zenith_accent_purple_glow)
            ) { checkForUpdates(true) },
            cardLp(14)
        )

        col.addView(
            actionCard(
                "ic_info",
                getString(R.string.about_title),
                getString(R.string.about_version, appVersion()),
                vantaColor(R.color.zenith_border)
            ) { showAboutDialog() },
            cardLp(14)
        )

        val lastLog = prefs.logs().lastOrNull() ?: getString(R.string.log_empty)
        col.addView(
            actionCard(
                "ic_c_logs",
                getString(R.string.log_title),
                lastLog,
                vantaColor(R.color.zenith_border)
            ) { showLogDialog() },
            cardLp(14)
        )

        col.addView(
            actionCard(
                "ic_refresh",
                getString(R.string.reset_title),
                getString(R.string.reset_desc),
                vantaColor(R.color.zenith_status_offline)
            ) { confirmReset() },
            cardLp(28)
        )

        col.addView(
            makeText(getString(R.string.footer), 10.5f, vantaColor(R.color.zenith_text_muted)).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        col.addView(
            makeText(getString(R.string.about_version, appVersion()), 11f, vantaColor(R.color.zenith_text_muted)).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
    }

    private fun actionCard(
        iconName: String,
        title: String,
        subtitle: String,
        stroke: Int,
        onClick: () -> Unit
    ): LinearLayout {
        val card = card(vantaColor(R.color.zenith_surface), 22, stroke, 1).apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            setOnClickListener { onClick() }
        }
        val row = hBox()
        row.addView(
            iconTile(
                iconName,
                44,
                22,
                vantaColor(R.color.zenith_accent_purple_glow)
            )
        )
        val mid = vBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(14)
                marginEnd = dp(8)
            }
        }
        mid.addView(makeText(title, 15f, vantaColor(R.color.zenith_text_primary), bold = true))
        mid.addView(
            makeText(subtitle, 12f, vantaColor(R.color.zenith_text_secondary)).apply {
                setLineSpacing(dp(2).toFloat(), 1f)
                setPadding(0, dp(5), 0, 0)
                maxLines = 3
            }
        )
        row.addView(mid)
        row.addView(iconView("ic_chevron_right", 22, vantaColor(R.color.zenith_accent_purple_glow)))
        card.addView(row)
        return card
    }

    private fun showLanguageDialog() {
        val labels = ZENITH_LANGUAGES.map { opt ->
            if (opt.tag == "system") getString(R.string.language_system) else opt.nativeName
        }
        val checked = ZENITH_LANGUAGES.indexOfFirst { it.tag == prefs.language }.coerceAtLeast(0)
        VantaDialog.list(
            this,
            "ic_lang",
            getString(R.string.language_picker_title),
            labels,
            checked
        ) { which ->
            val tag = ZENITH_LANGUAGES[which].tag
            if (tag != prefs.language) {
                prefs.language = tag
                prefs.log("Language → $tag")
                recreate()
            }
        }
    }

    // ---------------------------------------------------------------------
    // Device helpers
    // ---------------------------------------------------------------------

    // ---------------------------------------------------------------------
    // FCM (Firebase Cloud Messaging)
    // ---------------------------------------------------------------------

    private fun initFcm() {
        try {
            ZenithMessagingService.ensureChannel(this)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                !prefs.fcmPermissionAsked
            ) {
                prefs.fcmPermissionAsked = true
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    FCM_NOTIFICATION_REQUEST
                )
            }
            val messaging = FirebaseMessaging.getInstance()
            messaging.subscribeToTopic(ZenithMessagingService.TOPIC_UPDATES)
            messaging.token.addOnSuccessListener { token ->
                if (token.isNotBlank() && prefs.fcmToken != token) {
                    prefs.fcmToken = token
                    prefs.log("FCM token updated")
                }
            }
        } catch (t: Throwable) {
            // Firebase / Google Play services unavailable.
        }
    }

    private fun appVersion(): String = try {
        val info = packageManager.getPackageInfo(packageName, 0)
        info.versionName ?: "2.6.0"
    } catch (t: Throwable) {
        "2.6.0"
    }

    private fun freeRamText(): String {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val gb = mi.availMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f GB", gb)
    }

    private fun batteryTempText(): String {
        return try {
            val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent == null) return "—"
            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "—"
            val tempStr = if (temp == Int.MIN_VALUE) "—" else String.format(Locale.US, "%.1f °C", temp / 10f)
            "$tempStr · $pct"
        } catch (t: Throwable) {
            "—"
        }
    }

    companion object {
        private const val SHIZUKU_REQUEST = 4101
        private const val FCM_NOTIFICATION_REQUEST = 4102
    }
}
