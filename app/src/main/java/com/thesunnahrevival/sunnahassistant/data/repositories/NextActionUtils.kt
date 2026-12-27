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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

const val FAJR_INDEX = '0'
const val DHUHR_INDEX = '1'
const val ASR_INDEX = '2'
const val MAGHRIB_INDEX = '3'
const val ISHA_INDEX = '4'

const val TRACK_READ_SURAH_PREFIX = "track-read-surah"

internal const val SURATUL_MULK_FIRST_PAGE = 562
internal const val SURATUL_SAJDAH_FIRST_PAGE = 415

private fun getTrackReadSurahKey(date: LocalDate = today()): String =
    "$TRACK_READ_SURAH_PREFIX-$date"

internal val TRACK_READ_SURAH_MULK_KEY: String
    get() = "${getTrackReadSurahKey()}-mulk"

internal val TRACK_READ_SURAH_SAJDAH_KEY: String
    get() = "${getTrackReadSurahKey()}-sajdah"

internal val TRACK_READ_SLEEPING_ADHKAAR_KEY: String
    get() = "${getTrackReadSurahKey()}-sleeping-adhkaar"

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

internal fun MutableList<NextAction>.addMarkAsCompleteIfEligible(toDo: ToDo?) {
    if (toDo != null && !toDo.isAutomaticToDo && !toDo.isComplete(today())) {
        add(
            NextAction(
                titleResId = R.string.mark_as_complete,
                subtitleResId = R.string.mark_as_complete_subtitle,
                actionResId = R.string.mark_as_complete,
                actionType = ActionType.MarkAsComplete,
                toDoId = toDo.id
            )
        )
    }
}

internal fun getSleepingAdhkaarNavigateAction(): NextAction = NextAction(
    titleResId = R.string.read_adhkaar_before_sleeping,
    subtitleResId = R.string.recommended_every_night,
    actionResId = R.string.read_adhkaar_before_sleeping,
    actionType = ActionType.NavigateToAdhkaar,
    adhkaarChapterNumber = BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID
)
