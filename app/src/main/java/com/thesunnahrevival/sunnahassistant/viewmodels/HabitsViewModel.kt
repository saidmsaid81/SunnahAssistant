package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.model.dto.HABIT_TEMPLATE_IDS
import com.thesunnahrevival.sunnahassistant.data.model.dto.getSuggestedHabitTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.PrayerTimesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoEditor
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoTemplateRepository
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.toToDoSeconds
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private const val SELECTIONS_KEY = "changedSelections"
private const val TIMES_KEY = "changedTimes"
private val PRESELECTED_IDS =
    setOf(READING_MORNING_ADHKAAR_ID, READING_QURAN_ID, READING_EVENING_ADHKAAR_ID)

/** [time] is null while none is chosen. */
data class HabitChoice(val template: ToDo, val isSelected: Boolean, val time: LocalTime?)

/** [areTimesSuggested] is true when the times follow the prayers and the user did not choose them. */
data class HabitChoices(val habits: List<HabitChoice>, val areTimesSuggested: Boolean)

/** The Sunnah habits that are not a to-do yet. */
class HabitsViewModel(
    private val savedState: SavedStateHandle,
    settingsRepository: SettingsRepository,
    private val prayerTimesRepository: PrayerTimesRepository,
    private val templateRepository: ToDoTemplateRepository,
    private val toDoRepository: ToDoRepository,
    private val toDoEditor: ToDoEditor,
    private val usageAnalytics: UsageAnalytics
) : ViewModel() {

    private val changedSelections = savedState.getStateFlow(SELECTIONS_KEY, emptyMap<Int, Boolean>())

    /** In seconds of the day, which can be saved. */
    private val changedTimes = savedState.getStateFlow(TIMES_KEY, emptyMap<Int, Int>())

    /** Read once, so that the list stays as it is while the chosen habits are being added. */
    private val addedIds = flow { emit(toDoRepository.getAddedTemplateIds().first()) }

    /** Null until everything has been read. */
    val choices: StateFlow<HabitChoices?> = combine(
        settingsRepository.settings.filterNotNull(), addedIds, changedSelections, changedTimes
    ) { settings, addedIds, selections, times ->
        val suggestedTimes = getSuggestedTimes(settings)
        val templates = templateRepository.getTemplates()
        val habits = (HABIT_TEMPLATE_IDS - addedIds.toSet()).mapNotNull { id ->
            val template = templates[id]?.second ?: return@mapNotNull null
            HabitChoice(
                template = template,
                isSelected = selections[id] ?: (suggestedTimes != null && id in PRESELECTED_IDS),
                time = times[id]?.let(LocalTime::fromSecondOfDay) ?: suggestedTimes?.get(id)
            )
        }
        HabitChoices(habits, areTimesSuggested = suggestedTimes != null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setSelected(id: Int, isSelected: Boolean) {
        savedState[SELECTIONS_KEY] = changedSelections.value + (id to isSelected)
    }

    /** Also selects the habit. */
    fun setTime(id: Int, time: LocalTime) {
        savedState[TIMES_KEY] = changedTimes.value + (id to time.toSecondOfDay())
        setSelected(id, true)
    }

    /** Returns the to-dos that are added. One without a time has no reminder. */
    fun addSelected(): List<ToDo> {
        val toDos = choices.value?.habits.orEmpty().filter { it.isSelected }.map { habit ->
            habit.template.copy(
                timeInSeconds = habit.time.toToDoSeconds(),
                isReminderEnabled = habit.time != null
            )
        }
        toDoEditor.saveAll(toDos)
        if (toDos.isNotEmpty()) usageAnalytics.countUsed(AppFeature.ADD_HABIT)
        return toDos
    }

    /** Null while prayer alerts are off, or when the prayers have no time today. */
    private fun getSuggestedTimes(settings: AppSettings): Map<Int, LocalTime>? {
        if (!settings.isAutomaticPrayerAlertsEnabled) return null
        val prayerTimes =
            prayerTimesRepository.getAdhanTimes(settings, today())?.getPrayerTimes() ?: return null
        val sunriseMillis = prayerTimesRepository.getSunriseTime(settings, today()) ?: return null
        val sunrise = Instant.fromEpochMilliseconds(sunriseMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault()).time
        return getSuggestedHabitTimes(prayerTimes, sunrise)
    }
}
