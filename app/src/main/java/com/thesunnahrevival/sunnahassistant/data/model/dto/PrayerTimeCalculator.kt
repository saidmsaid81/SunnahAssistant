package com.thesunnahrevival.sunnahassistant.data.model.dto

import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.CalculationMethod
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.Madhab
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.TIME_NOT_SET_SECONDS
import com.thesunnahrevival.sunnahassistant.utilities.getTimestampInSeconds
import java.lang.Integer.parseInt
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import com.batoulapps.adhan2.CalculationMethod as AdhanCalculationMethod
import com.batoulapps.adhan2.Madhab as AdhanMadhab

/**
 * The only place that knows the prayer times library.
 *
 * In the far north and south the sun does not rise or set on some days, and then nothing can be
 * calculated: only prayers with a custom time have a time on such a day.
 */
class PrayerTimeCalculator(
    private val settings: AppSettings,
    private val prayerNames: Array<String>,
    private val categoryName: String
) {
    private val customTimes = listOf(
        settings.fajrCustomTime, settings.dhuhrCustomTime, settings.asrCustomTime,
        settings.maghribCustomTime, settings.ishaCustomTime
    )

    /**
     * @return [ArrayList] of prayer time [ToDo] for the given date based on [day], [month] and [year].
     * A prayer that has no time that day is included, without a time and with its reminder off.
     * @param day is the day of the month
     * @param month should be 0 based. That is January is 0 and December is 11
     * @param year should be between 1970 and 2069
     * @param enablePrayerTimeAlertsFor [BooleanArray] of size 5 with index 0 being Fajr Prayer and ndex 4 being isha prayer
     * @param offsetInMinutes [IntArray] of size 5 with index 0 being Fajr Prayer and ndex 4 being isha prayer
     * @throws IllegalArgumentException
     */
    fun getPrayerTimeToDos(
        day: Int,
        month: Int,
        year: Int,
        enablePrayerTimeAlertsFor: BooleanArray,
        offsetInMinutes: IntArray
    ): ArrayList<ToDo> {
        when {
            year !in 1970..2069 ->
                throw IllegalArgumentException("Year should be between 1970 and 2069")
            month !in 0..11 ->
                throw IllegalArgumentException(
                    "Month should be from 0 to 11. 0 being January and 11 being December "
                )
            else -> {
                val lengthOfMonth = LocalDate.of(year, month + 1, 1).lengthOfMonth()
                if (day !in 1..lengthOfMonth) {
                    throw IllegalArgumentException(
                        "Invalid day. Day of Month for Month $month cannot be $day. " +
                                "Valid days are from 1 to $lengthOfMonth "
                    )
                }
            }
        }

        val toDos = arrayListOf<ToDo>()
        val prayerTimesStrings = prayerTimeStrings(day, month, year)

        for ((index, prayerTimeString) in prayerTimesStrings.withIndex()) {
            val isEnabled =
                prayerTimeString != null && enablePrayerTimeAlertsFor.getOrElse(index) { true }
            val offset =
                if (prayerTimeString != null) offsetInMinutes.getOrElse(index) { 0 } else 0
            val toDo =
                createToDo(index, day, month, year, prayerTimeString, isEnabled, offset)
            toDos.add(toDo)

        }

        return toDos
    }

    /** Null when it cannot be calculated for that day. */
    fun getSunrise(day: Int, month: Int, year: Int): Long? =
        getPrayerTimes(year, month, day)?.sunrise?.toEpochMilliseconds()

    /** Null when they cannot be calculated for that day. */
    fun getAdhanTimes(day: Int, month: Int, year: Int): AdhanTimes? {
        val calculated = getPrayerTimes(year, month, day)?.toMillis() ?: return null
        val date = LocalDate.of(year, month + 1, day)
        val previousDay = date.minusDays(1)
        val previousDayIsha = getPrayerTimes(
            previousDay.year, previousDay.month.ordinal, previousDay.dayOfMonth
        )?.isha?.toEpochMilliseconds()
        val formatter = SimpleDateFormat("HH:mm", Locale.ENGLISH)
        val differences = calculated.mapIndexed { index, adhan ->
            customMinusAdhanMinutes(
                customTimes[index], formatter.format(adhan), wrapsMidnight = index == ISHA_INDEX
            )
        }
        // Drop the seconds so the countdown agrees with the HH:mm shown on the row
        val adhanAtMinute = calculated.map(::truncateToMinute)
        return AdhanTimes(
            adhanAtMillis = adhanAtMinute,
            previousDayIshaMillis = truncateToMinute(
                // Without a calculated Isha, this day's Fajr is next from midnight on
                previousDayIsha ?: date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            ),
            customMinusAdhanMinutes = differences
        )
    }

    private fun prayerTimeStrings(day: Int, month: Int, year: Int): List<String?> {
        val calculated = getPrayerTimes(year, month, day)?.toMillis()
        val formatter = SimpleDateFormat("HH:mm", Locale.ENGLISH)
        return customTimes.mapIndexed { index, customTime ->
            customTime ?: calculated?.let { formatter.format(it[index]) }
        }
    }

    private fun getPrayerTimes(
        year: Int,
        month: Int,
        day: Int
    ): PrayerTimes? {
        val coordinates = Coordinates(settings.latitude.toDouble(), settings.longitude.toDouble())
        val date = DateComponents(year, month + 1, day)
        return try {
            PrayerTimes(coordinates, date, settings.toCalculationParameters())
        } catch (_: IllegalStateException) {
            null // How the library says that there are no times on this day
        }
    }

    private fun createToDo(
        index: Int,
        day: Int,
        month: Int,
        year: Int,
        prayerTimeString: String?,
        isEnabled: Boolean,
        offsetInMinutes: Int
    ): ToDo {

        val prefixForAvoidingIdCollisions = if (day < 10) "4" else ""

        return ToDo(
            prayerNames[index],
            "",
            prayerTimeString?.let(::getTimestampInSeconds) ?: TIME_NOT_SET_SECONDS,
            categoryName,
            Frequency.Daily,
            isEnabled,
            day,
            month,
            year,
            id = parseInt("-$prefixForAvoidingIdCollisions$day$month$year$index"),
            offsetInMinutes = offsetInMinutes
        )
    }
}

private const val ISHA_INDEX = 4
private const val MINUTES_IN_DAY = 24 * 60
private const val MINUTES_IN_HALF_DAY = 12 * 60
private const val MINUTE_MILLIS = 60_000L

/** In the order of the prayers, so without the sunrise. */
private fun PrayerTimes.toMillis(): List<Long> =
    listOf(fajr, dhuhr, asr, maghrib, isha).map { it.toEpochMilliseconds() }

private fun AppSettings.toCalculationParameters(): CalculationParameters =
    calculationMethod.toAdhanMethod().parameters.copy(
        madhab = asrCalculationMethod.toAdhanMadhab(),
        highLatitudeRule = toAdhanHighLatitudeRule(latitudeAdjustmentMethod)
    )

private fun CalculationMethod.toAdhanMethod(): AdhanCalculationMethod = when (this) {
    CalculationMethod.MUSLIM_WORLD_LEAGUE -> AdhanCalculationMethod.MUSLIM_WORLD_LEAGUE
    CalculationMethod.EGYPTIAN -> AdhanCalculationMethod.EGYPTIAN
    CalculationMethod.KARACHI -> AdhanCalculationMethod.KARACHI
    CalculationMethod.UMM_AL_QURA -> AdhanCalculationMethod.UMM_AL_QURA
    CalculationMethod.DUBAI -> AdhanCalculationMethod.DUBAI
    CalculationMethod.MOON_SIGHTING_COMMITTEE -> AdhanCalculationMethod.MOON_SIGHTING_COMMITTEE
    CalculationMethod.NORTH_AMERICA -> AdhanCalculationMethod.NORTH_AMERICA
    CalculationMethod.KUWAIT -> AdhanCalculationMethod.KUWAIT
    CalculationMethod.QATAR -> AdhanCalculationMethod.QATAR
    CalculationMethod.SINGAPORE -> AdhanCalculationMethod.SINGAPORE
}

private fun Madhab.toAdhanMadhab(): AdhanMadhab = when (this) {
    Madhab.SHAFI -> AdhanMadhab.SHAFI
    Madhab.HANAFI -> AdhanMadhab.HANAFI
}

/** [savedNumber] is the position in the `latitude_options` list. The last one is the default. */
private fun toAdhanHighLatitudeRule(savedNumber: Int): HighLatitudeRule = when (savedNumber) {
    0 -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
    1 -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
    else -> HighLatitudeRule.TWILIGHT_ANGLE
}

private fun truncateToMinute(timeMillis: Long) = timeMillis - timeMillis % MINUTE_MILLIS

private fun customMinusAdhanMinutes(
    customTime: String?,
    adhanTime: String,
    wrapsMidnight: Boolean
): Int? {
    if (customTime.isNullOrBlank()) return null
    val custom = getTimestampInSeconds(customTime)
    val adhan = getTimestampInSeconds(adhanTime)
    if (custom == TIME_NOT_SET_SECONDS || adhan == TIME_NOT_SET_SECONDS) return null

    var minutes = ((custom - adhan) / 60).toInt()
    // Only Isha wraps midnight (e.g. 23:50 adhan, 00:15 custom); AM/PM slips on other prayers stay negative
    if (wrapsMidnight) {
        if (minutes < -MINUTES_IN_HALF_DAY) minutes += MINUTES_IN_DAY
        if (minutes > MINUTES_IN_HALF_DAY) minutes -= MINUTES_IN_DAY
    }
    return minutes
}
