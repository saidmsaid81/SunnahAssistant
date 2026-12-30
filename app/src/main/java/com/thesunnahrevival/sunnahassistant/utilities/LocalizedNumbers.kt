package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import android.content.res.Configuration
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

private const val ARABIC_ZERO = '٠'

/** With the digits of the app's language. Numbers inside a string resource get them without this. */
fun formatNumber(number: Number, locale: Locale = getLocale(), minDecimals: Int = 0): String =
    NumberFormat.getInstance(locale).apply {
        isGroupingUsed = false
        minimumFractionDigits = minDecimals
    }.format(number)

/**
 * Arabic with the digits ٠١٢٣, like the Quran pages. Without this it depends on the country and on the
 * version of Android. Other languages stay as they are.
 */
fun Locale.withArabicDigits(): Locale =
    if (language != "ar" || DecimalFormatSymbols.getInstance(this).zeroDigit == ARABIC_ZERO) {
        this
    } else {
        Locale.Builder().setLocale(this).setUnicodeLocaleKeyword("nu", "arab").build()
    }

/** For the base context of an activity. The application does the same for its own resources. */
fun Context.withArabicDigits(): Context {
    val locale = getLocale()
    val localeWithDigits = locale.withArabicDigits()
    return if (localeWithDigits == locale) this else createLocaleContext(localeWithDigits)
}

/** Only the language is set, so that the rest, such as dark mode, still follows the phone. */
fun Context.createLocaleContext(locale: Locale): Context = createConfigurationContext(
    Configuration().apply {
        setLocale(locale)
        fontScale = 0f // Not set. Android 7 starts with 1.
    }
)
