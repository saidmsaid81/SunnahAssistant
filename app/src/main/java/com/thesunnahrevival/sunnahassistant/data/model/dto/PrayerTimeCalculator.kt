package com.thesunnahrevival.sunnahassistant.data.model.dto

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.TIME_NOT_SET_SECONDS
import com.thesunnahrevival.sunnahassistant.utilities.getTimestampInSeconds
import java.lang.Integer.parseInt
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.GregorianCalendar
import java.util.Locale


class PrayerTimeCalculator(
    private val settings: AppSettings,
    private val prayerNames: Array<String>,
    private val categoryName: String
) {

    /**
     * @return [ArrayList] of prayer time [ToDo] for the given date based on [day], [month] and [year]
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
            val isEnabled = enablePrayerTimeAlertsFor.getOrElse(index) { true }
            val offset = offsetInMinutes.getOrElse(index) { 0 }
            val toDo =
                createToDo(index, day, month, year, prayerTimeString, isEnabled, offset)
            toDos.add(toDo)

        }

        return toDos
    }

    fun getSunrise(day: Int, month: Int, year: Int): Long {
        val prayerTimes = getPrayerTimes(year, month, day)
        return prayerTimes.sunrise.time
    }

    /**
     * @return the calculated prayer times for the date, ignoring any custom time, and how far each
     * custom time is from them. [month] is 0 based.
     */
    fun getAdhanTimes(day: Int, month: Int, year: Int, isToday: Boolean): AdhanTimes {
        val prayerTimes = getPrayerTimes(year, month, day)
        val calculated = listOf(
            prayerTimes.fajr, prayerTimes.dhuhr, prayerTimes.asr,
            prayerTimes.maghrib, prayerTimes.isha
        )
        val customTimes = listOf(
            settings.fajrCustomTime, settings.dhuhrCustomTime, settings.asrCustomTime,
            settings.maghribCustomTime, settings.ishaCustomTime
        )
        val formatter = SimpleDateFormat("HH:mm", Locale.ENGLISH)
        val differences = calculated.mapIndexed { index, adhan ->
            customMinusAdhanMinutes(
                customTimes[index], formatter.format(adhan), wrapsMidnight = index == ISHA_INDEX
            )
        }
        // Drop the seconds so the countdown agrees with the HH:mm shown on the row
        val adhanAtMinute = calculated.map { it.time - it.time % 60_000L }
        return AdhanTimes(adhanAtMinute, differences, isToday)
    }

    private fun prayerTimeStrings(day: Int, month: Int, year: Int): Array<String> {
        val prayerTimes = getPrayerTimes(year, month, day)

        val formatter = SimpleDateFormat("HH:mm", Locale.ENGLISH)
        return arrayOf(
            settings.fajrCustomTime ?: formatter.format(prayerTimes.fajr),
            settings.dhuhrCustomTime ?: formatter.format(prayerTimes.dhuhr),
            settings.asrCustomTime ?: formatter.format(prayerTimes.asr),
            settings.maghribCustomTime ?: formatter.format(prayerTimes.maghrib),
            settings.ishaCustomTime ?: formatter.format(prayerTimes.isha)
        )
    }

    private fun getPrayerTimes(
        year: Int,
        month: Int,
        day: Int
    ): PrayerTimes {
        val dateObject = GregorianCalendar(year, month, day).time
        val coordinates = Coordinates(settings.latitude.toDouble(), settings.longitude.toDouble())
        val date = DateComponents.from(dateObject)

        val params = settings.calculationMethod.parameters
        params.madhab = settings.asrCalculationMethod
        params.highLatitudeRule = HighLatitudeRule.entries.toTypedArray()[settings.latitudeAdjustmentMethod]

        return PrayerTimes(coordinates, date, params)
    }

    private fun createToDo(
        index: Int,
        day: Int,
        month: Int,
        year: Int,
        prayerTimeString: String,
        isEnabled: Boolean,
        offsetInMinutes: Int
    ): ToDo {

        val prefixForAvoidingIdCollisions = if (day < 10) "4" else ""

        return ToDo(
            prayerNames[index],
            "",
            getTimestampInSeconds(prayerTimeString),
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

/**
 * @return how many minutes [customTime] is after [adhanTime] (negative when before), both "HH:mm"
 * or "hh:mm a", or null when there's no custom time or either can't be read.
 * @param wrapsMidnight only for Isha, whose custom time can fall on the other side of midnight
 * (e.g. adhan 23:50, custom 00:15 is 25 minutes after). Other prayers never wrap, so an AM/PM slip
 * such as 01:00 for a 13:05 Dhuhr still reads as before the adhan.
 */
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
    if (wrapsMidnight) {
        if (minutes < -MINUTES_IN_HALF_DAY) minutes += MINUTES_IN_DAY
        if (minutes > MINUTES_IN_HALF_DAY) minutes -= MINUTES_IN_DAY
    }
    return minutes
}
