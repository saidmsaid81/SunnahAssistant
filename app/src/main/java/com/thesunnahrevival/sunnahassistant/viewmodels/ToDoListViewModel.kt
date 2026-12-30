package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.cachedIn
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackPrompter
import com.thesunnahrevival.sunnahassistant.data.repositories.PrayerTimesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.RepeatingToDoDeletion
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoEditor
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import java.util.TreeSet
import kotlin.time.Duration.Companion.seconds

private const val PAGE_SIZE = 15

/** Completing this many to-dos of today is a good moment to ask how the app works. */
private const val COMPLETED_TO_DOS_BEFORE_FEEDBACK = 3

/** The question moves the list down, so it waits until the user is done with it. */
private val DELAY_BEFORE_FEEDBACK = 3.seconds

/**
 * The to-dos of one day. Today and Calendar share one instance, which lasts as long as the
 * activity: every tap on a tab opens that screen anew, and the list must be there at once.
 */
class ToDoListViewModel(
    private val session: ToDoSession,
    private val toDoRepository: ToDoRepository,
    private val prayerTimesRepository: PrayerTimesRepository,
    private val toDoEditor: ToDoEditor,
    private val usageAnalytics: UsageAnalytics,
    private val feedbackPrompter: FeedbackPrompter,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private var feedbackJob: Job? = null

    val filter: StateFlow<ToDoListFilter> = session.listFilter

    val incompleteToDos: Flow<PagingData<ToDo>> = createToDosFlow(toDoRepository::getIncompleteToDosOnDay)

    val completeToDos: Flow<PagingData<ToDo>> = createToDosFlow(toDoRepository::getCompleteToDosOnDay)

    /** Changes when to-dos are added or deleted on any screen. */
    val toDosVersion: StateFlow<Int> = toDoEditor.version

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun createToDosFlow(
        getToDos: (LocalDate, String) -> PagingSource<Int, ToDo>
    ): Flow<PagingData<ToDo>> = session.listFilter
        .flatMapLatest { (date, category) ->
            Pager(PagingConfig(PAGE_SIZE), pagingSourceFactory = { getToDos(date, category) }).flow
        }
        .cachedIn(viewModelScope)

    fun showDate(date: LocalDate) = session.showDate(date)

    fun showCategory(category: String) = session.showCategory(category)

    fun getSunriseTime(settings: AppSettings, date: LocalDate): Long? =
        prayerTimesRepository.getSunriseTime(settings, date)

    fun getAdhanTimes(settings: AppSettings, date: LocalDate): AdhanTimes? =
        prayerTimesRepository.getAdhanTimes(settings, date)

    suspend fun getDatesWithToDos(dates: List<LocalDate>): Set<LocalDate> = withContext(ioDispatcher) {
        dates.filterTo(mutableSetOf()) { date ->
            ensureActive()
            toDoRepository.areThereToDosOnDay(date)
        }
    }

    suspend fun hasMalformedToDos(): Boolean = toDoRepository.getMalformedToDos().first().isNotEmpty()

    /** Returns the changed to-do. */
    fun setComplete(toDo: ToDo, date: LocalDate, isComplete: Boolean): ToDo {
        if (isComplete && !toDo.isAutomaticPrayerTime()) usageAnalytics.countUsed(AppFeature.COMPLETE_TO_DO)
        val completedDates = TreeSet(toDo.completedDates).apply {
            if (isComplete) add(date.toString()) else remove(date.toString())
        }
        if (isComplete && date == today()) askForFeedbackLater(date)
        return toDo.copy(completedDates = completedDates).also(toDoEditor::saveCompletion)
    }

    private fun askForFeedbackLater(date: LocalDate) {
        feedbackJob?.cancel()
        feedbackJob = viewModelScope.launch(ioDispatcher) {
            delay(DELAY_BEFORE_FEEDBACK)
            val completedCount = toDoRepository.getToDosOnDayValue(date).count { it.isComplete(date) }
            if (completedCount >= COMPLETED_TO_DOS_BEFORE_FEEDBACK) feedbackPrompter.onToDosCompleted()
        }
    }

    fun delete(toDo: ToDo) = toDoEditor.delete(toDo)

    fun deleteRepeating(toDo: ToDo, deletion: RepeatingToDoDeletion, date: LocalDate) =
        toDoEditor.deleteRepeating(toDo, deletion, date)

    /** [toDo] is the to-do as it was before it was deleted. */
    fun undoDelete(toDo: ToDo) = toDoEditor.save(toDo)
}
