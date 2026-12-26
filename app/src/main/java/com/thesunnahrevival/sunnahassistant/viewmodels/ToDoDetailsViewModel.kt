package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.toLocalTime
import com.thesunnahrevival.sunnahassistant.utilities.toToDoSeconds
import java.time.LocalDate
import java.util.TreeSet

/**
 * Holds what is being edited in To-Do Details, so that it survives rotation, a visit to another
 * screen and Android closing the app. The arguments are only used the first time.
 */
class ToDoDetailsViewModel(
    private val savedState: SavedStateHandle,
    selectedToDo: ToDo,
    isTemplate: Boolean,
    selectedDate: LocalDate
) : ViewModel() {

    /** As it is stored, without the changes in [form]. */
    var toDo: ToDo by mutableStateOf(getSavedOr(STATE_TO_DO, selectedToDo))
        private set

    /** The day that was open on Today or Calendar, for which the to-do can be completed or deleted. */
    val date: LocalDate = getSavedOr(STATE_DATE, selectedDate)

    /** A suggestion, or a to-do that needs fixing: saving it counts even without changes. */
    val isTemplate: Boolean = getSavedOr(STATE_IS_TEMPLATE, isTemplate)

    var form: ToDoForm by mutableStateOf(getSavedOr(STATE_FORM, toDo.toForm(date)))
        private set

    val isNew: Boolean
        get() = toDo.id == 0

    val canBeDeleted: Boolean
        get() = !isNew && !toDo.isAutomaticPrayerTime()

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

    /** Throws an [IllegalArgumentException] if [ToDo] does not accept the values of the form. */
    fun createEditedToDo(): ToDo = toDo.copy(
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
