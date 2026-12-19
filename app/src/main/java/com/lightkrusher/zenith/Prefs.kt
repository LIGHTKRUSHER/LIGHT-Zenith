package com.lightkrusher.zenith

import android.content.Context
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("zenith_prefs", Context.MODE_PRIVATE)

    var master: Boolean
        get() = sp.getBoolean("master", false)
        set(value) = sp.edit().putBoolean("master", value).apply()

    var profile: String
        get() = sp.getString("profile", "custom") ?: "custom"
        set(value) = sp.edit().putString("profile", value).apply()

    var language: String
        get() = sp.getString("language", "system") ?: "system"
        set(value) = sp.edit().putString("language", value).apply()

    var hudRunning: Boolean
        get() = sp.getBoolean("hud_running", false)
        set(value) = sp.edit().putBoolean("hud_running", value).apply()

    var manualMinHz: String?
        get() = sp.getString("manual_min_hz", null)
        set(value) = sp.edit().putString("manual_min_hz", value).apply()

    var manualPeakHz: String?
        get() = sp.getString("manual_peak_hz", null)
        set(value) = sp.edit().putString("manual_peak_hz", value).apply()

    var manualAnimScale: String?
        get() = sp.getString("manual_anim_scale", null)
        set(value) = sp.edit().putString("manual_anim_scale", value).apply()

    var manualDpi: String?
        get() = sp.getString("manual_dpi", null)
        set(value) = sp.edit().putString("manual_dpi", value).apply()

    var skippedUpdateVersion: String?
        get() = sp.getString("skipped_update_version", null)
        set(value) = sp.edit().putString("skipped_update_version", value).apply()

    var updateDownloadId: Long
        get() = sp.getLong("update_download_id", -1L)
        set(value) = sp.edit().putLong("update_download_id", value).apply()

    var updateDownloadVersion: String
        get() = sp.getString("update_download_version", "") ?: ""
        set(value) = sp.edit().putString("update_download_version", value).apply()

    var updateDownloadFile: String
        get() = sp.getString("update_download_file", "") ?: ""
        set(value) = sp.edit().putString("update_download_file", value).apply()

    var updateReadyPending: Boolean
        get() = sp.getBoolean("update_ready_pending", false)
        set(value) = sp.edit().putBoolean("update_ready_pending", value).apply()

    var fcmToken: String
        get() = sp.getString("fcm_token", "") ?: ""
        set(value) = sp.edit().putString("fcm_token", value).apply()

    var fcmPermissionAsked: Boolean
        get() = sp.getBoolean("fcm_permission_asked", false)
        set(value) = sp.edit().putBoolean("fcm_permission_asked", value).apply()

    fun enabled(): MutableSet<String> = sp.getStringSet("enabled", emptySet())!!.toMutableSet()

    fun setEnabled(keys: Set<String>) {
        sp.edit().putStringSet("enabled", keys.toSet()).apply()
    }

    fun isEnabled(key: String): Boolean = key in enabled()

    fun setFeature(key: String, on: Boolean) {
        val set = enabled()
        if (on) set.add(key) else set.remove(key)
        setEnabled(set)
    }

    fun toggle(key: String): Boolean {
        val on = !isEnabled(key)
        setFeature(key, on)
        return on
    }

    fun activeCount(): Int = enabled().size

    fun log(message: String) {
        val arr = JSONArray(sp.getString("log", "[]"))
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        arr.put("$stamp  $message")
        val trimmed = JSONArray()
        val start = if (arr.length() > 80) arr.length() - 80 else 0
        for (i in start until arr.length()) trimmed.put(arr.getString(i))
        sp.edit().putString("log", trimmed.toString()).apply()
    }

    fun logs(): List<String> {
        val arr = JSONArray(sp.getString("log", "[]"))
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) out.add(arr.getString(i))
        return out
    }

    fun resetAll() {
        sp.edit()
            .remove("enabled")
            .remove("log")
            .putBoolean("master", false)
            .putString("profile", "custom")
            .remove("manual_min_hz")
            .remove("manual_peak_hz")
            .remove("manual_anim_scale")
            .remove("manual_dpi")
            .apply()
    }
}
