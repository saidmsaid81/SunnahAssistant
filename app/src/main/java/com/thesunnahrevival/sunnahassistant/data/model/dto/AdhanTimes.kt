package com.thesunnahrevival.sunnahassistant.data.model.dto

import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

data class AdhanTimes(
    val adhanAtMillis: List<Long>,
    val customMinusAdhanMinutes: List<Int?>
) {
    /** Null when the prayer has no custom time, or one that is the same as the adhan. */
    fun columnFor(prayerIndex: Int): AdhanColumn? {
        val adhanAt = adhanAtMillis.getOrNull(prayerIndex) ?: return null
        val difference = customMinusAdhanMinutes.getOrNull(prayerIndex) ?: return null
        if (difference == 0) return null
        return AdhanColumn(adhanAtMillis = adhanAt, isSetBeforeAdhan = difference < 0)
    }

    /** When each prayer is due: at its custom time, or else at the adhan. */
    fun getPrayerTimes(timeZone: TimeZone = TimeZone.currentSystemDefault()): List<LocalTime> =
        adhanAtMillis.mapIndexed { index, adhanAt ->
            val time = Instant.fromEpochMilliseconds(adhanAt).toLocalDateTime(timeZone).time
            val minutes = time.hour * 60 + time.minute + (customMinusAdhanMinutes.getOrNull(index) ?: 0)
            val minuteOfDay = minutes.mod(24 * 60)
            LocalTime(minuteOfDay / 60, minuteOfDay % 60)
        }
}

data class AdhanColumn(
    val adhanAtMillis: Long,
    val isSetBeforeAdhan: Boolean
)
