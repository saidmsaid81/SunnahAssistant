package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.content.Context
import android.util.Patterns
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.daySuffixes
import com.thesunnahrevival.sunnahassistant.utilities.formatTime
import com.thesunnahrevival.sunnahassistant.utilities.getFormattedOffset
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoForm
import com.thesunnahrevival.sunnahassistant.views.utilities.CUSTOM_OFFSET_OPTION
import com.thesunnahrevival.sunnahassistant.views.utilities.getNotifyOption
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.GregorianCalendar

/** The options of "Mark as Complete" are No and Yes. */
const val COMPLETE_OPTION = 1

/** Turns a [ToDo] and what is filled in for it into what [ToDoDetailsScreen] shows. */
class ToDoDetailsMapper(private val context: Context) {
    private val resources = context.resources
    private val frequencyOptions = resources.getStringArray(R.array.frequency).toList()
    private val notifyOptions = resources.getStringArray(R.array.notify_options).toList()
    private val beforeAndAfterLabels = resources.getStringArray(R.array.offset_options)
    private val markAsCompleteOptions =
        resources.getStringArray(R.array.mark_as_complete_options).toList()

    fun toUiState(
        toDo: ToDo,
        form: ToDoForm,
        categoryOptions: List<String>,
        snackbarMessage: SnackbarMessage?
    ) = ToDoDetailsUiState(
        name = form.name,
        additionalInfo = form.additionalInfo,
        frequency = form.frequency,
        frequencyOptions = frequencyOptions,
        category = form.category,
        categoryOptions = categoryOptions,
        dateLabel = getDateLabel(form),
        selectedDaysLabel = getSelectedDaysLabel(form),
        timeLabel = formatTime(context, form.time),
        isTimeSet = form.time != null,
        notifyLabel = getNotifyLabel(form),
        notifyOptions = notifyOptions,
        selectedNotifyOptionIndex = form.notifyOption,
        isComplete = form.isComplete,
        markAsCompleteOptions = markAsCompleteOptions,
        isAutomaticPrayerTime = toDo.isAutomaticPrayerTime(),
        tipText = getTipText(toDo),
        isTipClickable = toDo.isAutomaticPrayerTime() || toDo.hasTipLink,
        snackbarMessage = snackbarMessage
    )

    fun getShareText(form: ToDoForm): String {
        val date = when (form.frequency) {
            Frequency.OneTime, Frequency.Monthly -> getDateLabel(form)
            Frequency.Daily -> frequencyOptions[form.frequency.ordinal]
            Frequency.Weekly -> getSelectedDaysLabel(form)
        }
        val completed = markAsCompleteOptions[if (form.isComplete) COMPLETE_OPTION else 0]
        val promotion = resources.getString(
            R.string.app_promotional_message,
            getSunnahAssistantAppLink(utmCampaign = "Share-To-Do")
        )
        return "${resources.getString(R.string.to_do)}: ${form.name}\n" +
            "${resources.getString(R.string.to_do_category)}: ${form.category}\n" +
            "${resources.getString(R.string.date)}: $date\n" +
            "${resources.getString(R.string.time_label)}: ${formatTime(context, form.time)}\n" +
            "${resources.getString(R.string.completed)}: $completed\n\n" +
            promotion
    }

    private val ToDoForm.notifyOption: Int
        get() = getNotifyOption(hasReminder, reminderOffsetInMinutes)

    private fun getNotifyLabel(form: ToDoForm): String {
        if (form.notifyOption != CUSTOM_OFFSET_OPTION) return notifyOptions[form.notifyOption]
        return getFormattedOffset(
            form.offsetInMinutes,
            beforeAndAfterLabels,
            resources.getString(R.string.hours),
            resources.getString(R.string.minutes),
            ontimeLabel = ""
        )
    }

    private fun getDateLabel(form: ToDoForm): String {
        val day = daySuffixes[form.day.coerceIn(0, daySuffixes.lastIndex)]
        return when (form.frequency) {
            Frequency.OneTime -> {
                val date = GregorianCalendar(form.year, form.month, form.day).time
                val monthAndYear = SimpleDateFormat("MMM, yyyy", getLocale()).format(date)
                resources.getString(R.string.one_time_frequency_display, "$day $monthAndYear")
            }
            Frequency.Monthly -> resources.getString(R.string.monthly_frequency_display, day)
            Frequency.Daily, Frequency.Weekly -> ""
        }
    }

    private fun getSelectedDaysLabel(form: ToDoForm): String {
        if (form.frequency != Frequency.Weekly) return ""
        val shortWeekdays = DateFormatSymbols.getInstance(getLocale()).shortWeekdays
        return form.customScheduleDays.sorted()
            .mapNotNull { day -> shortWeekdays.getOrNull(day)?.takeIf { it.isNotBlank() } }
            .joinToString(", ")
            .ifEmpty { resources.getString(R.string.select_atleast_one_day) }
    }

    private fun getTipText(toDo: ToDo): String {
        if (!toDo.isAutomaticPrayerTime()) return toDo.predefinedToDoInfo
        val time = GregorianCalendar.getInstance()
            .apply { set(toDo.year, toDo.month, toDo.day) }
            .timeInMillis
        val date = SimpleDateFormat("EEEE d MMMM, yyyy", getLocale()).format(Date(time))
        return resources.getString(R.string.automatic_prayer_time_info, toDo.name.orEmpty(), date)
    }
}

val ToDo.hasTipLink: Boolean
    get() = predefinedToDoInfo.isNotBlank() && Patterns.WEB_URL.matcher(predefinedToDoLink).matches()
