package com.argorice.repairflow.data.prefs

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class ThemeMode { System, Light, Dark }

enum class AppLanguage(val tag: String?) { System(null), English("en"), Russian("ru") }

/**
 * Theme and language. Both go through AppCompat so the whole activity, window background
 * and system bars included, switches at once.
 */
class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("rf_prefs", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: "") }.getOrDefault(ThemeMode.System),
    )
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    fun applyTheme() {
        AppCompatDelegate.setDefaultNightMode(
            when (_theme.value) {
                ThemeMode.System -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemeMode.Light -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.Dark -> AppCompatDelegate.MODE_NIGHT_YES
            },
        )
    }

    fun setTheme(mode: ThemeMode) {
        if (mode == _theme.value) return
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _theme.value = mode
        applyTheme()
    }

    fun language(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return AppLanguage.System
        return when (locales[0]?.language) {
            "ru" -> AppLanguage.Russian
            "en" -> AppLanguage.English
            else -> AppLanguage.System
        }
    }

    fun setLanguage(language: AppLanguage) {
        val tag = language.tag
        AppCompatDelegate.setApplicationLocales(
            if (tag == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
        )
    }

    companion object {
        private const val KEY_THEME = "theme"

        /** Language for the Accept-Language header: the server answers errors and labels in it. */
        fun requestLanguage(): String {
            val locales = AppCompatDelegate.getApplicationLocales()
            val language = if (locales.isEmpty) Locale.getDefault().language else locales[0]?.language
            return if (language == "ru") "ru" else "en"
        }
    }
}
