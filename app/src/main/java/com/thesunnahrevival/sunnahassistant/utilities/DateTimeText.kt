/**
 * Date and time texts that depend on the language or on the 12 or 24-hour setting of the phone. The
 * only place that formats them, because kotlinx-datetime cannot.
 */
package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import android.text.format.DateFormat
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.GregorianCalendar
import java.util.Locale

private val englishOrdinals = arrayOf(
    "0th", "1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th",
    "10th", "11th", "12th", "13th", "14th", "15th", "16th", "17th", "18th", "19th",
    "20th", "21st", "22nd", "23rd", "24th", "25th", "26th", "27th", "28th", "29th",
    "30th", "31st"
)

fun formatTimeInMilliseconds(context: Context?, timeInMilliseconds: Long): String {
    if (timeInMilliseconds == TIME_NOT_SET_SECONDS * 1000) {
        return context?.getString(R.string.time_not_set) ?: "Time Not Set"
    }
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "hh:mm a"
    return SimpleDateFormat(pattern, getLocale()).format(timeInMilliseconds)
}

/** Null when no time is set. */
fun formatTime(context: Context, time: LocalTime?): String =
    formatTimeInMilliseconds(context, time.toToDoSeconds() * 1000)

fun generateDateText(
    date: LocalDate = today(),
    includeHijriDate: Boolean = true,
    includeGregorianDate: Boolean = true
): String {
    val locale = getLocale()
    val dateTexts = buildList {
        if (includeGregorianDate) add(date.format("d MMMM, yyyy", locale))
        if (includeHijriDate) add(formatHijriDate(date, locale))
    }
    return "${date.format("EEEE", locale)} ${dateTexts.joinToString(" / ")}"
}

private fun formatHijriDate(date: LocalDate, locale: Locale): String {
    val hijriDate = date.toHijriDate(locale)
    val day = formatNumber(hijriDate.day, locale)
    val year = formatNumber(hijriDate.year, locale)
    val era = if (locale.language == "ar") "هـ" else "AH"
    return "$day ${hijriDate.monthName}, $year $era"
}

/** Such as "30th". Arabic only has the number. */
fun formatDayOfMonth(day: Int, locale: Locale = getLocale()): String =
    if (locale.language == "ar") {
        formatNumber(day, locale)
    } else {
        englishOrdinals[day.coerceIn(0, englishOrdinals.lastIndex)]
    }

/** [pattern] is one of [SimpleDateFormat], such as "dd MMM yyyy". */
fun LocalDate.format(pattern: String, locale: Locale = getLocale()): String =
    SimpleDateFormat(pattern, locale).format(toJavaCalendar().time)

fun LocalDate.formatDate(): String = format("dd MMM yyyy")

/** The start of the day, for Java code that only takes a calendar. */
fun LocalDate.toJavaCalendar() = GregorianCalendar(year, toDoMonth, day)

/** The names of the days by their number in [ToDo.customScheduleDays]. The first one is empty. */
fun getWeekdayNames(locale: Locale = getLocale()): List<String> =
    DateFormatSymbols.getInstance(locale).weekdays.toList()

/** Like [getWeekdayNames], but short. */
fun getShortWeekdayNames(locale: Locale = getLocale()): List<String> =
    DateFormatSymbols.getInstance(locale).shortWeekdays.toList()

fun isReminderDisabled(toDo: ToDo): Boolean =
    toDo.timeInSeconds != TIME_NOT_SET_SECONDS && !toDo.isReminderEnabled
