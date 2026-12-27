package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.ActionType
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID
import com.thesunnahrevival.sunnahassistant.utilities.getDueTime
import com.thesunnahrevival.sunnahassistant.utilities.getPrayerTimes
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Instant

const val FAJR_INDEX = '0'
const val DHUHR_INDEX = '1'
const val ASR_INDEX = '2'
const val MAGHRIB_INDEX = '3'
const val ISHA_INDEX = '4'

internal const val SURATUL_MULK_FIRST_PAGE = 562
internal const val SURATUL_SAJDAH_FIRST_PAGE = 415

/** When the prayer with [index] is today. Null if it has no time. */
internal fun List<ToDo>.getPrayerTime(index: Char): Instant? =
    find { it.id.toString().endsWith(index) }?.let { getDueTime(today(), it.timeInSeconds) }

/** From Isha to Fajr. */
internal fun isNightTime(context: Context, toDoRepository: ToDoRepository): Boolean {
    val prayerTimes = getPrayerTimes(context, toDoRepository)
    val ishaTime = prayerTimes.getPrayerTime(ISHA_INDEX) ?: return false
    val fajrTime = prayerTimes.getPrayerTime(FAJR_INDEX) ?: return false
    val now = Clock.System.now()
    return now <= fajrTime || now >= ishaTime
}

/** The day on which this night began, so the day before from midnight to Fajr. */
internal fun getNightDate(context: Context, toDoRepository: ToDoRepository): LocalDate {
    val today = today()
    val fajrTime = getPrayerTimes(context, toDoRepository).getPrayerTime(FAJR_INDEX) ?: return today
    return if (Clock.System.now() <= fajrTime) today.minus(1, DateTimeUnit.DAY) else today
}

/** From Asr to Isha. */
internal fun isEveningAdhkaarTime(context: Context, toDoRepository: ToDoRepository): Boolean {
    val prayerTimes = getPrayerTimes(context, toDoRepository)
    val asrTime = prayerTimes.getPrayerTime(ASR_INDEX) ?: return false
    val ishaTime = prayerTimes.getPrayerTime(ISHA_INDEX) ?: return false
    return Clock.System.now() in asrTime..ishaTime
}

/** From Fajr to [sunrise]. */
internal fun isMorningAdhkaarTime(
    context: Context,
    toDoRepository: ToDoRepository,
    sunrise: Instant
): Boolean {
    val fajrTime = getPrayerTimes(context, toDoRepository).getPrayerTime(FAJR_INDEX) ?: return false
    return Clock.System.now() in fajrTime..sunrise
}

/** From Maghrib on Thursday to Maghrib on Friday. */
internal fun isSuratulKahfTime(context: Context, toDoRepository: ToDoRepository): Boolean {
    val day = today().dayOfWeek
    if (day != DayOfWeek.THURSDAY && day != DayOfWeek.FRIDAY) return false

    val maghribTime =
        getPrayerTimes(context, toDoRepository).getPrayerTime(MAGHRIB_INDEX) ?: return false
    val now = Clock.System.now()
    return if (day == DayOfWeek.THURSDAY) now >= maghribTime else now <= maghribTime
}

/** The night before Friday is part of it. */
internal fun getSuratulKahfDate(): LocalDate =
    today().let { if (it.dayOfWeek == DayOfWeek.THURSDAY) it.plus(1, DateTimeUnit.DAY) else it }

internal fun getSuratulMulkNavigateAction(): NextAction = NextAction(
    titleResId = R.string.read_suratul_mulk,
    subtitleResId = R.string.recommended_every_night,
    actionResId = R.string.read_suratul_mulk,
    actionType = ActionType.NavigateToSurah,
    surahPageNumber = SURATUL_MULK_FIRST_PAGE
)

internal fun getSuratulSajdahNavigateAction(): NextAction = NextAction(
    titleResId = R.string.read_suratul_sajdah,
    subtitleResId = R.string.recommended_every_night,
    actionResId = R.string.read_suratul_sajdah,
    actionType = ActionType.NavigateToSurah,
    surahPageNumber = SURATUL_SAJDAH_FIRST_PAGE
)

/** Null unless [toDo] is on the user's list on [date] and not completed yet. */
internal fun getMarkAsCompleteAction(toDo: ToDo?, date: LocalDate = today()): NextAction? {
    if (toDo == null || toDo.isAutomaticToDo || toDo.isComplete(date)) return null
    // Both are written as 2026-12-28.
    if (toDo.repeatsFromDate > date.toString()) return null
    return NextAction(
        titleResId = R.string.mark_as_complete,
        subtitleResId = when {
            date < today() -> R.string.mark_as_complete_last_night_subtitle
            date > today() -> R.string.mark_as_complete_friday_subtitle
            else -> R.string.mark_as_complete_subtitle
        },
        actionResId = R.string.mark_as_complete,
        actionType = ActionType.MarkAsComplete(date),
        toDoId = toDo.id
    )
}

internal fun getSleepingAdhkaarNavigateAction(): NextAction = NextAction(
    titleResId = R.string.read_adhkaar_before_sleeping,
    subtitleResId = R.string.recommended_every_night,
    actionResId = R.string.sleeping_adhkaar,
    actionType = ActionType.NavigateToAdhkaar,
    adhkaarChapterNumber = BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID
)
