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
import com.thesunnahrevival.sunnahassistant.utilities.parseSavedTime
import com.thesunnahrevival.sunnahassistant.utilities.toDoMonth
import com.thesunnahrevival.sunnahassistant.utilities.toToDoSeconds
import com.thesunnahrevival.sunnahassistant.utilities.withoutSeconds
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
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
    private val categoryName: String,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) {
    private val customTimes = listOf(
        settings.fajrCustomTime, settings.dhuhrCustomTime, settings.asrCustomTime,
        settings.maghribCustomTime, settings.ishaCustomTime
    )

    /**
     * The five prayers of [date], which should be from 1970 to 2069. One that has no time that day is
     * included, without a time and with its reminder off. In both arrays, Fajr is the first.
     */
    fun getPrayerTimeToDos(
        date: LocalDate,
        enablePrayerTimeAlertsFor: BooleanArray,
        offsetInMinutes: IntArray
    ): List<ToDo> {
        require(date.year in 1970..2069) { "Year should be between 1970 and 2069" }

        return getPrayerTimesOfDay(date).mapIndexed { index, prayerTime ->
            val isEnabled =
                prayerTime != null && enablePrayerTimeAlertsFor.getOrElse(index) { true }
            val offset = if (prayerTime != null) offsetInMinutes.getOrElse(index) { 0 } else 0
            createToDo(index, date, prayerTime, isEnabled, offset)
        }
    }

    /** Null when it cannot be calculated for that day. */
    fun getSunrise(date: LocalDate): Long? =
        calculate(date)?.sunrise?.toEpochMilliseconds()

    /** Null when they cannot be calculated for that day. */
    fun getAdhanTimes(date: LocalDate): AdhanTimes? {
        val calculated = calculate(date)?.toList() ?: return null
        val previousDayIsha = calculate(date.minus(1, DateTimeUnit.DAY))?.isha
        val differences = calculated.mapIndexed { index, adhan ->
            customMinusAdhanMinutes(
                customTimes[index], adhan.toTimeOfDay(), wrapsMidnight = index == ISHA_INDEX
            )
        }
        return AdhanTimes(
            // Drop the seconds so the countdown agrees with the HH:mm shown on the row
            adhanAtMillis = calculated.map(::truncateToMinute),
            previousDayIshaMillis = truncateToMinute(
                // Without a calculated Isha, this day's Fajr is next from midnight on
                previousDayIsha ?: date.atStartOfDayIn(timeZone)
            ),
            customMinusAdhanMinutes = differences
        )
    }

    /** A custom time goes before the calculated one. */
    private fun getPrayerTimesOfDay(date: LocalDate): List<LocalTime?> {
        val calculated = calculate(date)?.toList()
        return customTimes.mapIndexed { index, customTime ->
            if (customTime != null) parseSavedTime(customTime) else calculated?.get(index)?.toTimeOfDay()
        }
    }

    private fun Instant.toTimeOfDay(): LocalTime = toLocalDateTime(timeZone).time.withoutSeconds()

    private fun calculate(date: LocalDate): PrayerTimes? {
        val coordinates = Coordinates(settings.latitude.toDouble(), settings.longitude.toDouble())
        val dateComponents = DateComponents(date.year, date.month.number, date.day)
        return try {
            PrayerTimes(coordinates, dateComponents, settings.toCalculationParameters())
        } catch (_: IllegalStateException) {
            null // How the library says that there are no times on this day
        }
    }

    private fun createToDo(
        index: Int,
        date: LocalDate,
        prayerTime: LocalTime?,
        isEnabled: Boolean,
        offsetInMinutes: Int
    ): ToDo {
        val day = date.day
        val month = date.toDoMonth
        val year = date.year
        val prefixForAvoidingIdCollisions = if (day < 10) "4" else ""

        return ToDo(
            prayerNames[index],
            "",
            prayerTime.toToDoSeconds(timeZone),
            categoryName,
            Frequency.Daily,
            isEnabled,
            day,
            month,
            year,
            id = "-$prefixForAvoidingIdCollisions$day$month$year$index".toInt(),
            offsetInMinutes = offsetInMinutes
        )
    }
}

private const val ISHA_INDEX = 4
private const val SECONDS_IN_MINUTE = 60
private const val MINUTES_IN_DAY = 24 * 60
private const val MINUTES_IN_HALF_DAY = 12 * 60
private const val MINUTE_MILLIS = 60_000L

/** In the order of the prayers, so without the sunrise. */
private fun PrayerTimes.toList(): List<Instant> = listOf(fajr, dhuhr, asr, maghrib, isha)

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

private fun truncateToMinute(instant: Instant): Long =
    instant.toEpochMilliseconds().let { it - it % MINUTE_MILLIS }

private fun customMinusAdhanMinutes(
    customTime: String?,
    adhanTime: LocalTime,
    wrapsMidnight: Boolean
): Int? {
    val custom = customTime?.let(::parseSavedTime) ?: return null

    var minutes = (custom.toSecondOfDay() - adhanTime.toSecondOfDay()) / SECONDS_IN_MINUTE
    // Only Isha wraps midnight (e.g. 23:50 adhan, 00:15 custom); AM/PM slips on other prayers stay negative
    if (wrapsMidnight) {
        if (minutes < -MINUTES_IN_HALF_DAY) minutes += MINUTES_IN_DAY
        if (minutes > MINUTES_IN_HALF_DAY) minutes -= MINUTES_IN_DAY
    }
    return minutes
}
