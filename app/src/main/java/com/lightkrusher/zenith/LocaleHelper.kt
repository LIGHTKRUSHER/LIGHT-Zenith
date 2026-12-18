package com.lightkrusher.zenith

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

data class LangOption(
    val tag: String,
    val nativeName: String,
    val catalogCode: String?
)

val ZENITH_LANGUAGES = listOf(
    LangOption("system", "", null),
    LangOption("en", "English", "en"),
    LangOption("in", "Bahasa Indonesia", "id"),
    LangOption("pt", "Português", "pt"),
    LangOption("es", "Español", "es"),
    LangOption("ru", "Русский", "ru"),
    LangOption("zh-CN", "中文", "zh"),
    LangOption("vi", "Tiếng Việt", "vi"),
    LangOption("tr", "Türkçe", "tr"),
    LangOption("ar", "العربية", "ar")
)

object LocaleHelper {
    const val PREFS = "zenith_prefs"
    const val KEY_LANGUAGE = "language"

    fun currentTag(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, "system") ?: "system"

    fun wrap(base: Context): Context {
        val tag = currentTag(base)
        if (tag == "system") return base
        // "id" is the modern BCP-47 code for Indonesian and resolves to values-in.
        val languageTag = if (tag == "in") "id" else tag
        val locale = Locale.forLanguageTag(languageTag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun catalogCode(context: Context): String {
        val tag = currentTag(context)
        if (tag != "system") {
            return ZENITH_LANGUAGES.firstOrNull { it.tag == tag }?.catalogCode ?: "en"
        }
        val lang = Locale.getDefault().language
        return when {
            lang == "in" || lang == "id" -> "id"
            lang == "zh" -> "zh"
            ZENITH_LANGUAGES.any { it.catalogCode == lang && lang != "id" } -> lang
            else -> "en"
        }
    }
}
