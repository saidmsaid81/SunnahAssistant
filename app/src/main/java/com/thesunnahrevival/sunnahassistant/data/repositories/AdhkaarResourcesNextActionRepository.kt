package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.PrayerTimeCalculator
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository.AdhkaarNextActions
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository.CompletedHabit
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.ActionType
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID
import com.thesunnahrevival.sunnahassistant.utilities.EVENING_ADHKAAR_CHAPTER_ID
import com.thesunnahrevival.sunnahassistant.utilities.MORNING_ADHKAAR_CHAPTER_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SLEEPING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.LocalDate

interface AdhkaarResourcesNextActionRepository {

    /** What to suggest after reading the chapter. */
    fun getAdhkaarNextActions(chapterId: Int): Flow<AdhkaarNextActions>

    /** Remembers that the chapter has been read. Not for a chapter that is only loaded in advance. */
    suspend fun onChapterRead(chapterId: Int)

    /** [date] is the day that it is completed for. */
    suspend fun setToDoComplete(toDoId: Int, date: LocalDate, isComplete: Boolean)

    /** [completedHabit] is the habit of the chapter, if it is already done. */
    data class AdhkaarNextActions(
        val actions: List<NextAction> = emptyList(),
        val completedHabit: CompletedHabit? = null
    )

    /** [date] is the day that it was completed for. */
    data class CompletedHabit(
        val toDoId: Int,
        val nameResId: Int,
        val statusResId: Int,
        val date: LocalDate
    )

    companion object {
        @Volatile
        private var instance: AdhkaarResourcesNextActionRepository? = null

        fun getInstance(context: Context): AdhkaarResourcesNextActionRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultAdhkaarResourcesNextActionRepository(context.applicationContext).also { instance = it }
            }
    }
}

/** The to-do for reading a chapter. */
private enum class ChapterHabit(val toDoId: Int, val nameResId: Int, val reminderResId: Int) {
    MORNING(
        READING_MORNING_ADHKAAR_ID, R.string.morning_adhkaar, R.string.morning_adhkaar_daily_reminder
    ),
    EVENING(
        READING_EVENING_ADHKAAR_ID, R.string.evening_adhkaar, R.string.evening_adhkaar_daily_reminder
    ),
    SLEEPING(
        READING_SLEEPING_ADHKAAR_ID, R.string.sleeping_adhkaar, R.string.sleeping_adhkaar_daily_reminder
    )
}

private class DefaultAdhkaarResourcesNextActionRepository(
    private val applicationContext: Context
) : AdhkaarResourcesNextActionRepository {

    private val toDoRepository = ToDoRepository.getInstance(applicationContext)
    private val settingsRepository = SettingsRepository.getInstance(applicationContext)
    private val nightReadings =
        NightReadingTracker(applicationContext, toDoRepository, FlagRepository.getInstance(applicationContext))

    override fun getAdhkaarNextActions(chapterId: Int): Flow<AdhkaarNextActions> = flow {
        val nextActions = when (chapterId) {
            MORNING_ADHKAAR_CHAPTER_ID -> getNextActions(ChapterHabit.MORNING, isMorning(), today()) {
                listOf(getRemindOthersAction(ChapterHabit.MORNING, R.string.remind_others_to_read_morning_adhkaar))
            }
            EVENING_ADHKAAR_CHAPTER_ID -> getNextActions(ChapterHabit.EVENING, isEvening(), today()) {
                listOf(getRemindOthersAction(ChapterHabit.EVENING, R.string.remind_others_to_read_evening_adhkaar))
            }
            BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID -> getNextActions(
                habit = ChapterHabit.SLEEPING,
                isItsTime = isNightTime(applicationContext, toDoRepository),
                date = getNightDate(applicationContext, toDoRepository),
                getOtherActions = ::getUnreadSurahActions
            )
            else -> AdhkaarNextActions()
        }
        emit(nextActions)
    }.flowOn(Dispatchers.IO)

    /** Outside its time, a habit can only be added to the user's list. */
    private suspend fun getNextActions(
        habit: ChapterHabit,
        isItsTime: Boolean,
        date: LocalDate,
        getOtherActions: suspend () -> List<NextAction>
    ): AdhkaarNextActions {
        val toDo = toDoRepository.getToDoById(habit.toDoId)?.takeUnless { it.isAutomaticToDo }
        val habitAction = if (toDo == null) {
            getReminderAction(habit)
        } else {
            getMarkAsCompleteAction(toDo, date)?.copy(titleResId = habit.nameResId)?.takeIf { isItsTime }
        }
        return AdhkaarNextActions(
            actions = listOfNotNull(habitAction) + if (isItsTime) getOtherActions() else emptyList(),
            completedHabit = if (isItsTime) getCompletedHabit(habit, toDo, date) else null
        )
    }

    private fun getReminderAction(habit: ChapterHabit) = NextAction(
        titleResId = habit.reminderResId,
        subtitleResId = R.string.set_daily_reminder,
        actionResId = R.string.set_daily_reminder,
        actionType = ActionType.NavigateToTodo,
        toDoId = habit.toDoId
    )

    private fun getRemindOthersAction(habit: ChapterHabit, subtitleResId: Int) = NextAction(
        titleResId = R.string.remind_others,
        subtitleResId = subtitleResId,
        actionResId = R.string.remind_others,
        actionType = ActionType.ShareText,
        toDoId = habit.toDoId,
        shareTextResId = R.string.morning_evening_adhkaar_reminder_message
    )

    private suspend fun getUnreadSurahActions(): List<NextAction> = buildList {
        if (!nightReadings.isRead(NightReading.SURATUL_MULK)) add(getSuratulMulkNavigateAction())
        if (!nightReadings.isRead(NightReading.SURATUL_SAJDAH)) add(getSuratulSajdahNavigateAction())
    }

    private fun getCompletedHabit(
        habit: ChapterHabit,
        toDo: ToDo?,
        date: LocalDate
    ): CompletedHabit? {
        if (toDo?.isComplete(date) != true) return null
        return CompletedHabit(
            toDoId = habit.toDoId,
            nameResId = habit.nameResId,
            statusResId = if (date < today()) R.string.done_for_last_night else R.string.done_for_today,
            date = date
        )
    }

    override suspend fun onChapterRead(chapterId: Int) {
        if (chapterId == BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID) {
            nightReadings.markAsRead(NightReading.SLEEPING_ADHKAAR)
        }
    }

    override suspend fun setToDoComplete(toDoId: Int, date: LocalDate, isComplete: Boolean) =
        toDoRepository.setComplete(toDoId, date, isComplete)

    private suspend fun isMorning(): Boolean {
        val sunrise = getPrayerTimesCalculator()?.getSunrise(today()) ?: return false
        return isMorningAdhkaarTime(applicationContext, toDoRepository, sunrise)
    }

    private fun isEvening(): Boolean = isEveningAdhkaarTime(applicationContext, toDoRepository)

    private suspend fun getPrayerTimesCalculator(): PrayerTimeCalculator? {
        val settings = settingsRepository.getSettings() ?: return null
        return PrayerTimeCalculator(
            settings = settings,
            prayerNames = applicationContext.resources.getStringArray(R.array.categories),
            categoryName = applicationContext.resources.getStringArray(R.array.categories)[2]
        )
    }
}
