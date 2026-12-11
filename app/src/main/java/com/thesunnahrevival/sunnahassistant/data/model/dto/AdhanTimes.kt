package com.thesunnahrevival.sunnahassistant.data.model.dto

/**
 * The calculated (not custom) prayer times for one date, used to show the adhan column on prayer
 * rows whose time the user has customised.
 *
 * @param adhanAtMillis the calculated time of each prayer as an epoch instant, index 0 being Fajr
 * and index 4 being Isha
 * @param customMinusAdhanMinutes for each prayer, how many minutes the user's custom time is after
 * the calculated time (negative when before), or null when the prayer has no custom time
 * @param isToday whether the date is today, so a countdown to the adhan makes sense
 */
data class AdhanTimes(
    val adhanAtMillis: List<Long>,
    val customMinusAdhanMinutes: List<Int?>,
    val isToday: Boolean
) {
    /**
     * @return the adhan column for the prayer at [prayerIndex], or null when the row shows none
     */
    fun columnFor(prayerIndex: Int, nowMillis: Long): AdhanColumn? {
        val adhanAt = adhanAtMillis.getOrNull(prayerIndex) ?: return null
        val difference = customMinusAdhanMinutes.getOrNull(prayerIndex) ?: return null
        if (difference == 0) return null
        return AdhanColumn(
            adhanAtMillis = adhanAt,
            isSetBeforeAdhan = difference < 0,
            minutesUntilAdhan = if (isToday) minutesUntilAdhan(adhanAt, nowMillis) else null
        )
    }
}

/**
 * @param isSetBeforeAdhan the custom time is before the adhan, a settings problem shown in amber
 * @param minutesUntilAdhan minutes until today's adhan, or null once it has passed or on other days.
 * Only an upcoming adhan gets the third line ("in 16m"), so the cards stay the same height.
 */
data class AdhanColumn(
    val adhanAtMillis: Long,
    val isSetBeforeAdhan: Boolean,
    val minutesUntilAdhan: Int?
)

private const val MINUTE_MILLIS = 60_000L

/** Rounded up, so it reads "in 1m" until the adhan and never "in 0m". */
fun minutesUntilAdhan(adhanAtMillis: Long, nowMillis: Long): Int? {
    val untilAdhan = adhanAtMillis - nowMillis
    if (untilAdhan <= 0) return null
    return ((untilAdhan + MINUTE_MILLIS - 1) / MINUTE_MILLIS).toInt()
}
