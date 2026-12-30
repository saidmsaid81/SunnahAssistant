package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.RepeatingToDoDeletion
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoEditor
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.utilities.toLocalTime
import com.thesunnahrevival.sunnahassistant.utilities.toToDoSeconds
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import java.util.TreeSet

/**
 * Holds what is being edited in To-Do Details, so that it survives rotation, a visit to another
 * screen and Android closing the app. What [ToDoSession] has selected is only used the first time.
 */
class ToDoDetailsViewModel(
    private val savedState: SavedStateHandle,
    session: ToDoSession,
    toDoRepository: ToDoRepository,
    private val toDoEditor: ToDoEditor,
    private val usageAnalytics: UsageAnalytics
) : ViewModel() {

    /** As it is stored, without the changes in [form]. */
    var toDo: ToDo by mutableStateOf(getSavedOr(STATE_TO_DO, session.selectedToDo))
        private set

    /** The day for which the to-do can be completed or deleted. */
    val date: LocalDate = getSavedOr(STATE_DATE, session.selectedDate)

    /** A suggestion, or a to-do that needs fixing: saving it counts even without changes. */
    val isTemplate: Boolean = getSavedOr(STATE_IS_TEMPLATE, session.isTemplate)

    var form: ToDoForm by mutableStateOf(getSavedOr(STATE_FORM, toDo.toForm(date)))
        private set

    val isNew: Boolean
        get() = toDo.id == 0

    val canBeDeleted: Boolean
        get() = !isNew && !toDo.isAutomaticPrayerTime()

    /** The to-do as it is saved now. Null if it has been deleted. */
    val savedToDo: Flow<ToDo?> = toDoRepository.getToDoFlow(toDo.id)

    fun updateForm(change: ToDoForm.() -> ToDoForm) {
        form = form.change()
        savedState[STATE_FORM] = form
    }

    /** The time of a prayer, and maybe its reminder, changes when the prayer settings do. */
    fun onPrayerTimeUpdated(updatedToDo: ToDo) {
        val isReminderChanged = updatedToDo.isReminderEnabled != toDo.isReminderEnabled ||
            updatedToDo.offsetInMinutes != toDo.offsetInMinutes
        updateForm {
            val updatedForm = copy(time = toLocalTime(updatedToDo.timeInSeconds))
            if (isReminderChanged) {
                updatedForm.copy(
                    isReminderEnabled = updatedToDo.isReminderEnabled,
                    offsetInMinutes = updatedToDo.offsetInMinutes
                )
            } else {
                updatedForm
            }
        }
        toDo = updatedToDo
        savedState[STATE_TO_DO] = updatedToDo
    }

    fun save(): ToDoSaveResult {
        form.error?.let { return ToDoSaveResult.Invalid(it) }
        val editedToDo = try {
            createEditedToDo()
        } catch (exception: IllegalArgumentException) {
            return ToDoSaveResult.Failed(exception)
        }
        val isPrayer = toDo.isAutomaticPrayerTime()
        val isChanged = if (isPrayer) isPrayerChanged(editedToDo) else isTemplate || editedToDo != toDo
        if (!isChanged) return ToDoSaveResult.Unchanged

        if (isPrayer) toDoEditor.savePrayer(toDo, editedToDo) else toDoEditor.save(editedToDo)
        val isAdded = !isPrayer && (isNew || isTemplate)
        when {
            isNew -> usageAnalytics.countUsed(AppFeature.ADD_TO_DO)
            // Not one that only needed fixing.
            isAdded && toDo.id < 0 -> usageAnalytics.countUsed(AppFeature.ADD_HABIT)
        }
        return ToDoSaveResult.Saved(editedToDo, isAdded)
    }

    /** Only what can be changed for a single prayer time counts. */
    private fun isPrayerChanged(editedToDo: ToDo): Boolean =
        editedToDo.additionalInfo != toDo.additionalInfo ||
            editedToDo.isReminderEnabled != toDo.isReminderEnabled ||
            editedToDo.offsetInMinutes != toDo.offsetInMinutes ||
            editedToDo.completedDates != toDo.completedDates

    fun delete() = toDoEditor.delete(toDo)

    fun deleteRepeating(deletion: RepeatingToDoDeletion) =
        toDoEditor.deleteRepeating(toDo, deletion, date)

    /** Throws an [IllegalArgumentException] if [ToDo] does not accept the values of the form. */
    private fun createEditedToDo(): ToDo = toDo.copy(
        name = form.name,
        additionalInfo = form.additionalInfo,
        timeInSeconds = form.time.toToDoSeconds(),
        category = form.category,
        frequency = form.frequency,
        isReminderEnabled = form.hasReminder,
        day = form.day,
        month = form.month,
        year = form.year,
        offsetInMinutes = form.reminderOffsetInMinutes,
        customScheduleDays = TreeSet(form.customScheduleDays),
        completedDates = TreeSet(toDo.completedDates).apply {
            if (form.isComplete) add(date.toString()) else remove(date.toString())
        },
        deletedDates = TreeSet(toDo.deletedDates)
    )

    private fun <T> getSavedOr(key: String, initialValue: T): T =
        savedState.get<T>(key) ?: initialValue.also { savedState[key] = it }

    private companion object {
        const val STATE_TO_DO = "to_do"
        const val STATE_DATE = "date"
        const val STATE_IS_TEMPLATE = "is_template"
        const val STATE_FORM = "form"
    }
}

sealed interface ToDoSaveResult {
    data class Invalid(val error: ToDoFormError) : ToDoSaveResult

    /** The form has a value that no to-do can have. */
    data class Failed(val exception: IllegalArgumentException) : ToDoSaveResult

    data object Unchanged : ToDoSaveResult

    data class Saved(val toDo: ToDo, val isAdded: Boolean) : ToDoSaveResult
}
