package com.example.qrcode.utils

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import android.content.res.Configuration

object LocaleManager {
    private const val PREFS = "app_locale_prefs"
    private const val KEY_LANG = "language_tag" // ví dụ: "en", "vi", "ar", "pt-BR"

    fun setLanguage(context: Context, languageTag: String) {
        prefs(context).edit().putString(KEY_LANG, languageTag).apply()
    }

    fun getLanguage(context: Context): String {
        return prefs(context).getString(KEY_LANG, Locale.getDefault().toLanguageTag()) ?: "en"
    }

    /** Gói context với cấu hình locale mới – dùng trong attachBaseContext */
    fun wrapContext(base: Context): Context {
        val tag = getLanguage(base)
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)

        val config: Configuration = base.resources.configuration
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val localeList = LocaleList(locale)
            LocaleList.setDefault(localeList)
            config.setLocales(localeList)
            config.setLayoutDirection(locale)
            base.createConfigurationContext(config)
        } else {
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            base.createConfigurationContext(config)
        }
    }

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}