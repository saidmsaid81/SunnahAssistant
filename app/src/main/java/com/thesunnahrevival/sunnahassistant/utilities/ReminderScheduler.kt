package com.thesunnahrevival.sunnahassistant.utilities

import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository

private const val MINUTE_IN_MILLIS = 60 * 1000L

interface ReminderScheduler {

    /** Sets the alarm for the next to-dos, and updates the widgets. Call it after a change is saved. */
    suspend fun refresh()

    /** Returns false if there is no such to-do. */
    suspend fun snooze(toDoId: Int, minutes: Int): Boolean
}

class AlarmReminderScheduler(
    private val applicationContext: Context,
    private val toDoRepository: ToDoRepository,
    private val settingsRepository: SettingsRepository
) : ReminderScheduler {

    private val reminderManager = ReminderManager.getInstance()

    override suspend fun refresh() = reminderManager.refreshScheduledReminders(applicationContext)

    override suspend fun snooze(toDoId: Int, minutes: Int): Boolean {
        val toDo = toDoRepository.getToDoById(toDoId) ?: return false
        val settings = settingsRepository.getSettings() ?: return false
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (toDo.isAutomaticPrayerTime()) turnOffDoNotDisturb(notificationManager, settings)
        scheduleAgain(toDo, settings, System.currentTimeMillis() + minutes * MINUTE_IN_MILLIS)
        // It comes back at the chosen time. Android only clears it by itself on a tap outside its buttons.
        notificationManager.cancel(toDoId)
        return true
    }

    /** It is turned on again when the snoozed notification comes back. */
    private fun turnOffDoNotDisturb(notificationManager: NotificationManager, settings: AppSettings) {
        if (settings.doNotDisturbMinutes > 0 &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            notificationManager.isNotificationPolicyAccessGranted
        ) {
            notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }
    }

    private fun scheduleAgain(toDo: ToDo, settings: AppSettings, timeInMilliseconds: Long) {
        val title = if (toDo.isAutomaticToDo) R.string.suggested else R.string.reminder
        reminderManager.scheduleReminder(
            context = applicationContext,
            title = applicationContext.getString(title),
            texts = mapOf(toDo.id to "${applicationContext.getString(R.string.snooze)}: ${toDo.name}"),
            categories = mapOf(toDo.id to (toDo.category ?: "Uncategorized")),
            timeInMilliseconds = timeInMilliseconds,
            notificationUri = settings.notificationToneUri ?: RingtoneManager.getActualDefaultRingtoneUri(
                applicationContext, RingtoneManager.TYPE_NOTIFICATION
            ),
            isVibrate = settings.isVibrate,
            doNotDisturbMinutes = settings.doNotDisturbMinutes,
            useReliableAlarms = settings.useReliableAlarms,
            calculateDelayFromMidnight = false,
            isSnooze = true
        )
    }
}
