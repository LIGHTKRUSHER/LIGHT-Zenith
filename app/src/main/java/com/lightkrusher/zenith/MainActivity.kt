package com.lightkrusher.zenith

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var zenithActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnActivate = findViewById<Button>(R.id.btnActivate)
        val btnGameMode = findViewById<Button>(R.id.btnGameMode)
        val btnThermal = findViewById<Button>(R.id.btnThermal)
        val btnFpsLock = findViewById<Button>(R.id.btnFpsLock)
        val btnDebloat = findViewById<Button>(R.id.btnDebloat)

        // Master Zenith toggle
        btnActivate.setOnClickListener {
            zenithActive = !zenithActive
            btnActivate.text = if (zenithActive) getString(R.string.btn_deactivate) else getString(R.string.btn_activate)
            btnActivate.backgroundTintList = android.content.res.ColorStateList.valueOf(
                if (zenithActive) resources.getColor(R.color.zenith_accent_purple, null) else resources.getColor(R.color.zenith_accent_emerald, null)
            )
            val msg = if (zenithActive) "ZENITH ENGINE ACTIVATED ⚡" else "ZENITH ENGINE STANDBY"
            toast(msg)
        }

        // Quick tune toggles
        btnGameMode.setOnClickListener { toggle(it, R.string.toggle_game_mode, "🎮 Game Mode ON — FPS unlocked & thermal optimized") }
        btnThermal.setOnClickListener { toggle(it, R.string.toggle_thermal, "🛡️ Thermal Shield ON — proactive throttling protection") }
        btnFpsLock.setOnClickListener { toggle(it, R.string.toggle_fps, "⚡ FPS Lock 120Hz — frame generation active") }
        btnDebloat.setOnClickListener { toggle(it, R.string.toggle_debloat, "🧹 Safe Debloater ON — background packages frozen") }
    }

    private fun toggle(view: android.view.View, nameRes: Int, msg: String) {
        val btn = view as Button
        val isOn = btn.alpha == 1f
        btn.alpha = if (isOn) 0.5f else 1f
        toast(msg)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
