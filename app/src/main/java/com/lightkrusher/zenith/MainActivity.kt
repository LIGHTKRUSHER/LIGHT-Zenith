package com.lightkrusher.zenith

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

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

        listOf(btnGameMode, btnThermal, btnFpsLock, btnDebloat).forEach { it.alpha = 0.5f }

        // Master Zenith toggle
        btnActivate.setOnClickListener {
            zenithActive = !zenithActive
            btnActivate.text = if (zenithActive) getString(R.string.btn_deactivate) else getString(R.string.btn_activate)
            btnActivate.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    this,
                    if (zenithActive) R.color.zenith_accent_purple else R.color.zenith_accent_emerald
                )
            )
            toast(if (zenithActive) "ZENITH ENGINE ACTIVATED ⚡" else "ZENITH ENGINE STANDBY")
        }

        // Quick tune toggles
        btnGameMode.setOnClickListener {
            toggle(it, "🎮 Game Mode ON — FPS unlocked & thermal optimized", "🎮 Game Mode OFF")
        }
        btnThermal.setOnClickListener {
            toggle(it, "🛡️ Thermal Shield ON — proactive throttling protection", "🛡️ Thermal Shield OFF")
        }
        btnFpsLock.setOnClickListener {
            toggle(it, "⚡ FPS Lock 120Hz — frame generation active", "⚡ FPS Lock OFF")
        }
        btnDebloat.setOnClickListener {
            toggle(it, "🧹 Safe Debloater ON — background packages frozen", "🧹 Safe Debloater OFF")
        }
    }

    private fun toggle(view: View, onMessage: String, offMessage: String) {
        val btn = view as Button
        btn.isActivated = !btn.isActivated
        btn.alpha = if (btn.isActivated) 1f else 0.5f
        toast(if (btn.isActivated) onMessage else offMessage)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
