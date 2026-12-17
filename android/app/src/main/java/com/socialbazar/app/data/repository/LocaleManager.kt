package com.socialbazar.app.data.repository

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Per-app locale switcher backed by AppCompatDelegate (EN default, BN toggle).
 * Works across Android 7.0+ without recreating the task manually on Android 13+.
 */
object LocaleManager {
    const val LANG_EN = "en"
    const val LANG_BN = "bn"

    fun setLanguage(languageTag: String) {
        val localeList = LocaleListCompat.forLanguageTags(languageTag)
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    fun currentLanguage(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        val tag = if (!locales.isEmpty) locales[0]?.language else LANG_EN
        return if (tag == LANG_BN) LANG_BN else LANG_EN
    }
}
