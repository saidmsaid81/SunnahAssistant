package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.getLengthOfMonth
import com.thesunnahrevival.sunnahassistant.utilities.toDoMonth
import com.thesunnahrevival.sunnahassistant.utilities.toLocalTime
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.io.Serializable

/** What the user has filled in for a to-do. [month] counts from 0, like [ToDo.month]. */
@Immutable
data class ToDoForm(
    val name: String,
    val additionalInfo: String,
    val frequency: Frequency,
    val category: String,
    val day: Int,
    val month: Int,
    val year: Int,
    val customScheduleDays: Set<Int>,
    /** Null when no time is set. */
    val time: LocalTime?,
    val isReminderEnabled: Boolean,
    val offsetInMinutes: Int,
    val isComplete: Boolean
) : Serializable {

    /** There is nothing to remind of without a time. */
    val hasReminder: Boolean
        get() = time != null && isReminderEnabled

    val reminderOffsetInMinutes: Int
        get() = if (hasReminder) offsetInMinutes else 0

    val error: ToDoFormError?
        get() = when {
            frequency == Frequency.Weekly && customScheduleDays.isEmpty() -> ToDoFormError.NO_DAYS
            name.isBlank() -> ToDoFormError.NO_NAME
            else -> null
        }

    fun withFrequency(frequency: Frequency): ToDoForm =
        copy(frequency = frequency).withDate(day, month, year)

    /** Keeps the parts of the date that the frequency uses, and replaces what is not a real date. */
    fun withDate(day: Int, month: Int, year: Int): ToDoForm {
        val today = today()
        return when (frequency) {
            Frequency.OneTime -> {
                if (year < 1970) {
                    return copy(day = today.day, month = today.toDoMonth, year = today.year)
                }
                val validMonth = if (month in 0..11) month else today.toDoMonth
                val lengthOfMonth = getLengthOfMonth(year, validMonth)
                copy(day = if (day in 1..lengthOfMonth) day else 1, month = validMonth, year = year)
            }
            Frequency.Monthly -> copy(day = if (day in 1..31) day else today.day)
            Frequency.Daily, Frequency.Weekly -> this
        }
    }

    /** Setting a time for the first time also turns the reminder on. */
    fun withTime(time: LocalTime): ToDoForm =
        if (this.time == null) copy(time = time).withReminder(0) else copy(time = time)

    fun withReminder(offsetInMinutes: Int): ToDoForm =
        copy(isReminderEnabled = true, offsetInMinutes = offsetInMinutes)

    fun withoutReminder(): ToDoForm = copy(isReminderEnabled = false, offsetInMinutes = 0)
}

enum class ToDoFormError { NO_DAYS, NO_NAME }

/** [date] is the day for which the form shows whether the to-do is complete. */
fun ToDo.toForm(date: LocalDate): ToDoForm {
    val today = today()
    val isNew = id == 0
    return ToDoForm(
        name = name.orEmpty(),
        additionalInfo = additionalInfo.orEmpty(),
        frequency = frequency ?: Frequency.OneTime,
        category = category.orEmpty(),
        day = today.day,
        month = today.toDoMonth,
        year = today.year,
        customScheduleDays = customScheduleDays.orEmpty().toSet(),
        time = toLocalTime(timeInSeconds),
        isReminderEnabled = !isNew && (isReminderEnabled || offsetInMinutes != 0),
        offsetInMinutes = if (isNew) 0 else offsetInMinutes,
        isComplete = isComplete(date)
    ).withDate(day, month, year)
}
