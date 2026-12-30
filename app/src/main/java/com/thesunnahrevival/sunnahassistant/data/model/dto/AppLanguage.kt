package com.thesunnahrevival.sunnahassistant.data.model.dto

/**
 * The languages of the app. A new one also needs its strings and a line in `locales_config.xml`.
 * Each has its name in the language itself, so that everyone finds their own.
 */
enum class AppLanguage(val tag: String, val displayName: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية");

    companion object {
        fun of(tag: String): AppLanguage? = entries.find { it.tag == tag }
    }
}
