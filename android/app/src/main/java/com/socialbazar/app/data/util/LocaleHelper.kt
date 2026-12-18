package com.socialbazar.app.data.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Runtime EN / BN switcher compatible with `generateLocaleConfig = false`.
 */
object LocaleHelper {
    const val LANG_EN = "en"
    const val LANG_BN = "bn"

    fun currentLanguage(): String {
        val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return if (tag.startsWith(LANG_BN)) LANG_BN else LANG_EN
    }

    fun setLanguage(langCode: String) {
        val locales = LocaleListCompat.forLanguageTags(langCode)
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
