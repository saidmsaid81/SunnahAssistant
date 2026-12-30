package com.thesunnahrevival.sunnahassistant.analytics

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.widgets.hasWidgets
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val FLAG_PREFIX = "usage-"
private const val LATER_FLAG_PREFIX = "${FLAG_PREFIX}later-"

/** Counts what is used in the app, if the user shares that. */
class UsageAnalytics(
    private val sender: UsageSender,
    private val settingsRepository: SettingsRepository,
    private val flagRepository: FlagRepository,
    private val getWidgetLabel: () -> String,
    private val scope: CoroutineScope
) {
    private val countLock = Mutex()

    /** Call it whenever the app opens, because a restored backup can bring other settings. */
    fun applyChoice(settings: AppSettings) {
        sender.setOn(settings.isUsageShared)
        if (!settings.isUsageShared) return
        sender.setLabels(getLabels(settings))
        scope.launch { sendEventsOfEarlierDays() }
    }

    /** The user, or a backup that they restored, has changed the choice. */
    fun onSharingChanged(settings: AppSettings) {
        applyChoice(settings)
        if (settings.isUsageShared) return
        sender.resetId()
        scope.launch { countLock.withLock { flagRepository.clearFlagsMatching(Regex("$FLAG_PREFIX.*")) } }
    }

    fun onScreenOpened(name: String) = sender.sendScreen(name)

    /** Does nothing if [event] was already counted today. */
    fun count(event: UsageEvent) {
        scope.launch {
            countLock.withLock {
                if (settingsRepository.getSettings()?.isUsageShared != true) return@withLock
                val flag = FLAG_PREFIX + event.key
                val today = today().toEpochDays()
                if (flagRepository.getLongFlag(flag) == today) return@withLock
                flagRepository.setFlag(flag, today)
                sender.send(event)
            }
        }
    }

    /**
     * Sends [event] when the app opens on another day. Google Analytics adds the time and the screen
     * to every event, which can tell what the user was reading.
     */
    fun countLater(event: UsageEvent) {
        scope.launch {
            countLock.withLock {
                if (settingsRepository.getSettings()?.isUsageShared != true) return@withLock
                flagRepository.setFlag(LATER_FLAG_PREFIX + event.key, today().toEpochDays())
            }
        }
    }

    private suspend fun sendEventsOfEarlierDays() = countLock.withLock {
        UsageEvent.nextActions.forEach { event ->
            val flag = LATER_FLAG_PREFIX + event.key
            val day = flagRepository.getLongFlag(flag) ?: return@forEach
            if (day == today().toEpochDays()) return@forEach
            flagRepository.clearLongFlag(flag)
            sender.send(event)
        }
    }

    fun countOpened(feature: AppFeature) = count(UsageEvent.opened(feature))

    fun countUsed(feature: AppFeature) = count(UsageEvent.used(feature))

    fun countReminder(toDoId: Int, action: ReminderAction) {
        UsageEvent.reminder(toDoId, action)?.let(::count)
    }

    private fun getLabels(settings: AppSettings) = mapOf(
        "app_language" to settings.language,
        "app_theme" to when (settings.themeMode) {
            AppSettings.THEME_MODE_LIGHT -> "light"
            AppSettings.THEME_MODE_DARK -> "dark"
            else -> "system"
        },
        "prayer_alerts" to if (settings.isAutomaticPrayerAlertsEnabled) "on" else "off",
        "widgets" to getWidgetLabel()
    )

    /** Nothing is shared before the user has made their choice on the Welcome screen. */
    private val AppSettings.isUsageShared: Boolean
        get() = shareAnonymousUsageData && !isFirstLaunch

    companion object {
        @Volatile
        private var instance: UsageAnalytics? = null

        fun getInstance(context: Context): UsageAnalytics = instance ?: synchronized(this) {
            instance ?: create(context.applicationContext).also { instance = it }
        }

        private fun create(applicationContext: Context) = UsageAnalytics(
            sender = FirebaseUsageSender(applicationContext),
            settingsRepository = SettingsRepository.getInstance(applicationContext),
            flagRepository = FlagRepository.getInstance(applicationContext),
            getWidgetLabel = { if (hasWidgets(applicationContext)) "on" else "off" },
            // Counting must never close the app, for example when the phone has no space left.
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> })
        )
    }
}
