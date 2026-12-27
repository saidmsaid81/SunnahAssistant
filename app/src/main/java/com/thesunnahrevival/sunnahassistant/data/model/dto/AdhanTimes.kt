package com.thesunnahrevival.sunnahassistant.data.model.dto

data class AdhanTimes(
    val adhanAtMillis: List<Long>,
    /** Null when it cannot be calculated for that day. */
    val previousDayIshaMillis: Long?,
    val customMinusAdhanMinutes: List<Int?>
) {
    fun nextPrayerIndex(nowMillis: Long): Int? {
        // Wait for the previous day's Isha before this date's Fajr becomes next
        if (previousDayIshaMillis != null && nowMillis < previousDayIshaMillis) return null
        val index = adhanAtMillis.indexOfFirst { it > nowMillis }
        return if (index >= 0) index else null
    }

    fun columnFor(prayerIndex: Int, nowMillis: Long): AdhanColumn? {
        val adhanAt = adhanAtMillis.getOrNull(prayerIndex) ?: return null
        val difference = customMinusAdhanMinutes.getOrNull(prayerIndex) ?: return null
        if (difference == 0) return null
        val minutes = if (nextPrayerIndex(nowMillis) == prayerIndex) {
            minutesUntilAdhan(adhanAt, nowMillis)
        } else {
            null
        }
        return AdhanColumn(
            adhanAtMillis = adhanAt,
            isSetBeforeAdhan = difference < 0,
            minutesUntilAdhan = minutes
        )
    }

    fun hasActiveCountdown(nowMillis: Long): Boolean {
        val index = nextPrayerIndex(nowMillis) ?: return false
        val difference = customMinusAdhanMinutes.getOrNull(index) ?: return false
        return difference != 0
    }
}

data class AdhanColumn(
    val adhanAtMillis: Long,
    val isSetBeforeAdhan: Boolean,
    val minutesUntilAdhan: Int?
)

private const val MINUTE_MILLIS = 60_000L

fun minutesUntilAdhan(adhanAtMillis: Long, nowMillis: Long): Int? {
    val untilAdhan = adhanAtMillis - nowMillis
    if (untilAdhan <= 0) return null
    // Round up so it reads "in 1m" until the adhan and never "in 0m"
    return ((untilAdhan + MINUTE_MILLIS - 1) / MINUTE_MILLIS).toInt()
}
