package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import android.icu.util.TimeZone
import android.telephony.TelephonyManager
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
 * Whether the choice to share usage data can start ticked. It guesses the country without any
 * permission or location, and neither saves nor sends it. In doubt the answer is no.
 */
fun canSuggestSharingUsageData(context: Context): Boolean = try {
    val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    canSuggestSharingUsageData(
        countries = listOf(
            telephony?.simCountryIso, telephony?.networkCountryIso, getTimeZoneCountry()
        ),
        // The phone's, because a language chosen for the app says nothing about the country.
        languageRegion = LocaleManagerCompat.getSystemLocales(context)[0]?.country.orEmpty()
    )
} catch (_: RuntimeException) {
    // It runs when the app opens after an update, which must never fail because of a guess.
    false
}

/** The [languageRegion] is not enough on its own: many phones say US wherever they are. */
internal fun canSuggestSharingUsageData(countries: List<String?>, languageRegion: String): Boolean {
    val knownCountries = countries.filterNot { it.isNullOrBlank() }.map { it.orEmpty().uppercase() }
    return knownCountries.isNotEmpty() &&
        (knownCountries + languageRegion).none { it in CONSENT_COUNTRIES }
}

/** Null for a time zone that belongs to no country, such as UTC. */
private fun getTimeZoneCountry(): String? = try {
    TimeZone.getRegion(TimeZone.getDefault().id).takeIf { region -> region.all(Char::isLetter) }
} catch (exception: IllegalArgumentException) {
    null
}
