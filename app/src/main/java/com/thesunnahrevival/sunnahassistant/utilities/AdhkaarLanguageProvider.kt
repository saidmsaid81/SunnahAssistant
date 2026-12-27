package com.thesunnahrevival.sunnahassistant.utilities

/** The adhkaar exist in Arabic and English. Ask each time, because the user can switch language. */
class AdhkaarLanguageProvider(private val appLanguage: () -> String) {

    fun current(): String =
        if (appLanguage().startsWith(ARABIC, ignoreCase = true)) ARABIC else ENGLISH

    private companion object {
        const val ARABIC = "ar"
        const val ENGLISH = "en"
    }
}
