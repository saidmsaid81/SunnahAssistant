package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.PrayerTimeCalculator
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import java.util.TreeSet

private const val MINUTE_IN_SECONDS = 60L
private const val OCCURRENCES = 3

/**
 * The to-dos suggested when prayer alerts are turned on, at times that follow today's prayers.
 * Empty when one of those prayers has no time today.
 */
fun getAutomaticSunnahToDos(context: Context, settings: AppSettings): List<ToDo> {
    val today = today()
    val prayerTimes = getPrayerTimesInSeconds(context, settings, today) ?: return emptyList()
    val templateToDos = TemplateToDos().getTemplateToDos(context)
    val (fajr, dhuhr, asr, maghrib, isha) = prayerTimes

    val timeByTemplateId = buildMap {
        put(READING_QURAN_ID, fajr + 30 * MINUTE_IN_SECONDS)
        put(FASTING_MONDAYS_THURSDAYS_ID, maghrib + 30 * MINUTE_IN_SECONDS)
        put(READING_MORNING_ADHKAAR_ID, fajr + 25 * MINUTE_IN_SECONDS)
        put(READING_EVENING_ADHKAAR_ID, asr + 25 * MINUTE_IN_SECONDS)
        put(READING_SURATUL_KAHF_ID, fajr + 45 * MINUTE_IN_SECONDS)
        put(READING_SURATUL_MULK_ID, isha + 30 * MINUTE_IN_SECONDS)
        val dhuha = LocalTime(8, 0).toToDoSeconds()
        if (dhuha in fajr..dhuhr) put(PRAYING_DHUHA_ID, dhuha)
    }

    return timeByTemplateId.mapNotNull { (templateId, timeInSeconds) ->
        val template = templateToDos[templateId]?.second ?: return@mapNotNull null
        template.copy(
            timeInSeconds = timeInSeconds,
            isReminderEnabled = true,
            offsetInMinutes = 0,
            repeatsFromDate = today.toString(),
            endsOnDate = getEndDate(today, template).toString(),
            completedDates = TreeSet(),
            deletedDates = TreeSet(),
            isAutomaticToDo = true
        )
    }
}

private fun getPrayerTimesInSeconds(
    context: Context,
    settings: AppSettings,
    date: LocalDate
): List<Long>? {
    val prayerNames = context.resources.getStringArray(R.array.prayer_names)
    val categoryName = context.resources.getStringArray(R.array.categories)[2]
    return PrayerTimeCalculator(settings, prayerNames, categoryName)
        .getPrayerTimeToDos(
            date,
            BooleanArray(5) { true },
            IntArray(5)
        )
        .map { it.timeInSeconds }
        .takeIf { it.size == 5 && TIME_NOT_SET_SECONDS !in it }
}

/** The day of the third repetition, so that a suggestion the user ignores goes away. */
private fun getEndDate(startDate: LocalDate, toDo: ToDo): LocalDate {
    val days = toDo.customScheduleDays
    if (toDo.frequency != Frequency.Weekly || days.isNullOrEmpty()) return startDate.plus(2, DateTimeUnit.DAY)
    return generateSequence(startDate) { it.plus(1, DateTimeUnit.DAY) }
        .filter { it.dayOfWeek.toDoDay in days }
        .elementAt(OCCURRENCES - 1)
}
