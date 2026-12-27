/** Dates and times without anything of Java or Android. Text that depends on the language is in `DateTimeText.kt`. */
package com.thesunnahrevival.sunnahassistant.utilities

import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.offsetAt
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant

/** [ToDo.timeInSeconds] when no time is set. */
const val TIME_NOT_SET_SECONDS = 172800L

private const val DAYS_IN_WEEK = 7
private const val NOON_HOUR = 12
private val SAVED_TIME_DATE = LocalDate(1970, 1, 1)

val daySuffixes = arrayOf(
    "0th", "1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th",
    "10th", "11th", "12th", "13th", "14th", "15th", "16th", "17th", "18th", "19th",
    "20th", "21st", "22nd", "23rd", "24th", "25th", "26th", "27th", "28th", "29th",
    "30th", "31st"
)

fun today(
    clock: Clock = Clock.System,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): LocalDate = clock.todayIn(timeZone)

/** Without the seconds, like every time that the user can pick. */
fun timeNow(
    clock: Clock = Clock.System,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): LocalTime = clock.now().toLocalDateTime(timeZone).time.withoutSeconds()

/** Now, as exact as the database can save it. */
fun currentInstant(clock: Clock = Clock.System): Instant =
    Instant.fromEpochMilliseconds(clock.now().toEpochMilliseconds())

fun LocalDate.startOfDay(timeZone: TimeZone = TimeZone.currentSystemDefault()): Instant =
    atStartOfDayIn(timeZone)

/** As in [ToDo.customScheduleDays]: 1 for Sunday to 7 for Saturday. */
val DayOfWeek.toDoDay: Int
    get() = isoDayNumber % DAYS_IN_WEEK + 1

/** As in [ToDo.month]: 0 for January to 11 for December. */
val LocalDate.toDoMonth: Int
    get() = month.ordinal

/** [toDoMonth] counts from 0, like [ToDo.month]. */
fun getLengthOfMonth(year: Int, toDoMonth: Int): Int = YearMonth(year, toDoMonth + 1).numberOfDays

/** Reads [ToDo.timeInSeconds], which is a time on 1 January 1970. Null when no time is set. */
fun toLocalTime(
    timeInSeconds: Long,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): LocalTime? {
    if (timeInSeconds == TIME_NOT_SET_SECONDS) return null
    return Instant.fromEpochSeconds(timeInSeconds).toLocalDateTime(timeZone).time.withoutSeconds()
}

fun LocalTime?.toToDoSeconds(timeZone: TimeZone = TimeZone.currentSystemDefault()): Long {
    if (this == null) return TIME_NOT_SET_SECONDS
    return LocalDateTime(SAVED_TIME_DATE, this).toInstant(timeZone).epochSeconds
}

/**
 * When a time saved as [ToDo.timeInSeconds], with or without the offset of its reminder, is due on
 * [date]. The phone can have another offset from UTC than on 1 January 1970, so this goes by what
 * the clock shows.
 */
fun getDueTime(
    date: LocalDate,
    timeInSeconds: Long,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Instant = getDueDateTime(date, timeInSeconds, timeZone).toInstant(timeZone)

/** Like [getDueTime], but on the first day from [date] on which it is after [now]. */
fun getNextDueTime(
    date: LocalDate,
    timeInSeconds: Long,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Instant =
    generateSequence(date) { it.plus(1, DateTimeUnit.DAY) }
        .flatMap {
            val dueDateTime = getDueDateTime(it, timeInSeconds, timeZone)
            // When the clock goes back it shows an hour twice, and this can be the second time.
            sequenceOf(dueDateTime.toInstant(timeZone), dueDateTime.toInstant(timeZone.offsetAt(now)))
        }
        .first { it > now }

private fun getDueDateTime(date: LocalDate, timeInSeconds: Long, timeZone: TimeZone): LocalDateTime {
    val savedTime = Instant.fromEpochSeconds(timeInSeconds).toLocalDateTime(timeZone)
    // Not 0 for a reminder on the day before or after, or a time saved in another time zone.
    val daysFromDate = savedTime.date.toEpochDays()
    return savedTime.time.atDate(date.plus(daysFromDate, DateTimeUnit.DAY))
}

/**
 * Reads a saved prayer time such as 05:30. Older versions of the app also saved Arabic digits, and
 * text after the minutes, which only has a meaning if it is am or pm. Null if it is not a time.
 */
fun parseSavedTime(text: String): LocalTime? {
    val hourText = text.substringBefore(':', missingDelimiterValue = "").trim()
    val minuteText = text.substringAfter(':').takeWhile(Char::isDigit)
    val hour = hourText.toIntOrNull() ?: return null
    val minute = minuteText.toIntOrNull() ?: return null
    val hourOfDay = when {
        "pm" in text -> hour % NOON_HOUR + NOON_HOUR
        "am" in text -> hour % NOON_HOUR
        else -> hour
    }
    return if (hourOfDay in 0..23 && minute in 0..59) LocalTime(hourOfDay, minute) else null
}

fun LocalTime.withoutSeconds(): LocalTime = LocalTime(hour, minute)

fun getFormattedOffset(
    offsetInMinutes: Int,
    offsetOptions: Array<String>,
    hoursLabel: String,
    minutesLabel: String,
    ontimeLabel: String
): String {
    val unsignedOffsetInMinutes = if (offsetInMinutes < 0) {
        -(offsetInMinutes)
    } else if (offsetInMinutes == 0) {
        return ontimeLabel
    } else {
        offsetInMinutes
    }

    val offsetKeyword = if (offsetInMinutes < 0) offsetOptions[0] else offsetOptions[1]

    val hours = (unsignedOffsetInMinutes / 60)
    val minutes = unsignedOffsetInMinutes % 60

    val offsetString = StringBuilder()

    if (hours > 0) {
        offsetString.append("$hours $hoursLabel ")
    }
    if (minutes > 0) {
        offsetString.append(
            "$minutes $minutesLabel "
        )
    }
    offsetString.append(offsetKeyword)
    return offsetString.toString()
}
