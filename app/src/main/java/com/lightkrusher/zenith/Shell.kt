package com.lightkrusher.zenith

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

/**
 * Shizuku bridge. Uses Shizuku's ADB-shell process so LIGHT Zenith can run
 * privileged commands without root. Falls back to a local shell when Shizuku
 * is unavailable (read-only/limited commands only).
 */
object Shell {
    data class Result(val ok: Boolean, val output: String)

    fun ping(): Boolean = try {
        Shizuku.pingBinder()
    } catch (t: Throwable) {
        false
    }

    fun granted(): Boolean = try {
        ping() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (t: Throwable) {
        false
    }

    fun available(): Boolean = granted()

    fun exec(cmd: String): Result {
        if (granted()) {
            try {
                val stringArray = emptyArray<String>()::class.java
                val method = Shizuku::class.java.getDeclaredMethod(
                    "newProcess",
                    stringArray,
                    stringArray,
                    String::class.java
                )
                method.isAccessible = true
                val process = method.invoke(
                    null,
                    arrayOf("sh", "-c", cmd),
                    null,
                    null
                ) as Process
                return collect(process)
            } catch (t: Throwable) {
                // Fall through to the local shell below.
            }
        }
        return try {
            collect(ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start())
        } catch (t: Throwable) {
            Result(false, t.message ?: "exec failed")
        }
    }

    private fun collect(process: Process): Result {
        val out = try {
            process.inputStream.bufferedReader().use { it.readText() }.trim()
        } catch (t: Throwable) {
            ""
        }
        val code = try {
            process.waitFor()
        } catch (t: Throwable) {
            -1
        }
        return Result(code == 0, out.ifEmpty { if (code == 0) "ok" else "exit $code" })
    }
}

/**
 * Applies feature toggles through Shizuku when available and records the result
 * in the activity log. Feature state itself is always stored locally.
 */
object Engine {
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "zenith-engine").apply { isDaemon = true }
    }

    private fun commandsFor(key: String, on: Boolean): List<String> = when (key) {
        "f_anim" -> scales(if (on) "0.5" else "1.0")
        "f_zeroanim" -> scales(if (on) "0.0" else "1.0")
        "f_noblur" -> listOf("settings put global disable_window_blur ${if (on) 1 else 0}")
        "f_freemem" -> if (on) listOf("am kill-all") else emptyList()
        "f_cleancache", "f_l_bigcache" ->
            if (on) listOf("pm trim-caches 999999999999") else emptyList()
        "f_a_nosys" ->
            listOf("settings put system sound_effects_enabled ${if (on) 0 else 1}")
        "f_l_sounds" ->
            listOf("settings put system sound_effects_enabled ${if (on) 0 else 1}")
        "f_nohaptic" ->
            listOf("settings put system haptic_feedback_enabled ${if (on) 0 else 1}")
        "f_n_noscan" -> listOf(
            "settings put global wifi_scan_always_enabled ${if (on) 0 else 1}",
            "settings put global ble_scan_always_enabled ${if (on) 0 else 1}"
        )
        "f_n_wifiwake" ->
            listOf("settings put global wifi_wakeup_enabled ${if (on) 0 else 1}")
        "f_n_noprobe" ->
            listOf("settings put global captive_portal_mode ${if (on) 0 else 1}")
        "f_l_doze" ->
            listOf(if (on) "dumpsys deviceidle force-idle" else "dumpsys deviceidle unforce")
        "f_fstrim" ->
            if (on) listOf("sm fstrim") else emptyList()
        else -> emptyList()
    }

    private fun scales(value: String): List<String> = listOf(
        "settings put global window_animation_scale $value",
        "settings put global transition_animation_scale $value",
        "settings put global animator_duration_scale $value"
    )

    private val defaults = listOf(
        "settings put global window_animation_scale 1.0",
        "settings put global transition_animation_scale 1.0",
        "settings put global animator_duration_scale 1.0",
        "settings put global disable_window_blur 0",
        "settings put system sound_effects_enabled 1",
        "settings delete system min_refresh_rate",
        "settings delete system peak_refresh_rate",
        "wm density reset",
        "settings put system haptic_feedback_enabled 1",
        "settings put global wifi_scan_always_enabled 1",
        "settings put global ble_scan_always_enabled 1",
        "settings put global wifi_wakeup_enabled 1",
        "settings put global captive_portal_mode 1",
        "dumpsys deviceidle unforce"
    )

    fun affectsSystem(key: String): Boolean = commandsFor(key, true).isNotEmpty()

    fun onFeature(context: Context, key: String, on: Boolean) {
        val prefs = Prefs(context)
        if (!prefs.master) return
        val cmds = commandsFor(key, on)
        if (cmds.isEmpty()) return
        val app = context.applicationContext
        executor.execute {
            if (!Shell.available()) return@execute
            val output = cmds.map { Shell.exec(it) }
                .joinToString(" · ") { it.output.take(48) }
            Prefs(app).log("${if (on) "ON" else "OFF"} ${key.removePrefix("f_")}: $output")
        }
    }

    fun onMaster(context: Context, on: Boolean) {
        val app = context.applicationContext
        val prefs = Prefs(app)
        if (!on) {
            executor.execute {
                if (Shell.available()) {
                    defaults.forEach { Shell.exec(it) }
                    Prefs(app).log("Engine standby · system defaults restored")
                } else {
                    Prefs(app).log("Engine standby")
                }
            }
            return
        }
        val keys = prefs.enabled()
        val manual = ArrayList<String>()
        prefs.manualMinHz?.let { manual.add("settings put system min_refresh_rate $it") }
        prefs.manualPeakHz?.let { manual.add("settings put system peak_refresh_rate $it") }
        prefs.manualAnimScale?.let { manual.addAll(scales(it)) }
        prefs.manualDpi?.let { manual.add("wm density $it") }
        val cmds = (keys.flatMap { commandsFor(it, true) } + manual).distinct()
        executor.execute {
            if (!Shell.available()) {
                Prefs(app).log("Engine armed · ${keys.size} features stored (waiting for Shizuku)")
                return@execute
            }
            cmds.forEach { Shell.exec(it) }
            Prefs(app).log("Engine applied · ${keys.size} features")
        }
    }
}
