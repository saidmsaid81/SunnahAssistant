package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import android.icu.util.TimeZone
import androidx.core.app.LocaleManagerCompat

/** Where sharing data needs a clear yes: the EU with its overseas regions, the EEA, the UK and Switzerland. */
private val CONSENT_COUNTRIES = setOf(
    "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT", "LV",
    "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE",
    "AX", "GF", "GP", "MF", "MQ", "RE", "YT",
    "IS", "LI", "NO",
    "GB", "CH"
)

/**
 * Whether the choice to share usage data can start ticked. It checks only the phone's time zone
 * and system language region without any permission or location, and neither saves nor sends it.
 * In doubt the answer is no.
 */
fun canSuggestSharingUsageData(context: Context): Boolean = try {
    canSuggestSharingUsageData(
        timeZoneCountry = getTimeZoneCountry(),
        // The phone's, because a language chosen for the app says nothing about the country.
        languageRegion = LocaleManagerCompat.getSystemLocales(context)[0]?.country.orEmpty()
    )
} catch (_: RuntimeException) {
    // It runs when the app opens after an update, which must never fail because of a guess.
    false
}

/** The [languageRegion] is not enough on its own: many phones say US wherever they are. */
internal fun canSuggestSharingUsageData(timeZoneCountry: String?, languageRegion: String): Boolean {
    val country = timeZoneCountry?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return false
    val localeRegion = languageRegion.trim().uppercase()
    return country !in CONSENT_COUNTRIES && localeRegion !in CONSENT_COUNTRIES
}

/** Null for a time zone that belongs to no country, such as UTC. */
private fun getTimeZoneCountry(): String? = try {
    TimeZone.getRegion(TimeZone.getDefault().id).takeIf { region -> region.all(Char::isLetter) }
} catch (exception: IllegalArgumentException) {
    null
}
