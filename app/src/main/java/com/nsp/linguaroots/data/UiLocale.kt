package com.nsp.linguaroots.data

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/**
 * The language of the app's menus and buttons, chosen inside the app. Stored in plain shared
 * preferences because it must be read before the first screen is drawn. Empty = follow the phone.
 */
object UiLocale {
    /** Language tags with a full translation in res/values-xx. */
    val SUPPORTED: List<String> = listOf("", "en", "sw", "fr", "es", "pt", "ar", "zh-CN", "da", "sv", "nb")

    /** Each language's name in that language, so people can find their own. */
    val NAMES: Map<String, String> = mapOf(
        "en" to "English",
        "sw" to "Kiswahili",
        "fr" to "Français",
        "es" to "Español",
        "pt" to "Português",
        "ar" to "العربية",
        "zh-CN" to "中文（简体）",
        "da" to "Dansk",
        "sv" to "Svenska",
        "nb" to "Norsk (bokmål)",
    )

    private const val FILE = "ui"
    private const val KEY = "locale"

    fun get(context: Context): String = try {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "")?.takeIf { it in SUPPORTED } ?: ""
    } catch (e: Exception) {
        ""
    }

    fun set(context: Context, tag: String) {
        try {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, tag.takeIf { it in SUPPORTED } ?: "").commit()
        } catch (e: Exception) {
            // Keep the current language.
        }
    }

    /** A context whose resources use the chosen language (and right-to-left layout for Arabic). */
    fun wrap(base: Context): Context {
        val tag = get(base)
        if (tag.isBlank()) return base
        return try {
            val locale = Locale.forLanguageTag(tag)
            val config = Configuration(base.resources.configuration)
            config.setLocales(LocaleList(locale))
            config.setLayoutDirection(locale)
            base.createConfigurationContext(config)
        } catch (e: Exception) {
            base
        }
    }
}
