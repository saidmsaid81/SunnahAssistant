package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.ReminderAction
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.BackupRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackPrompter
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.PrivacyNotice
import com.thesunnahrevival.sunnahassistant.data.repositories.PrivacyNoticeType
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.StoredNamesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.TRACK_READ_SURAH_PREFIX
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY
import com.thesunnahrevival.sunnahassistant.utilities.ReminderScheduler
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus

/** Stored instead of the number of requests when the user does not want to be asked again. */
private const val NEVER_ASK_AGAIN = -1L

/**
 * What belongs to the app as a whole and not to one of its screens. It lasts as long as the
 * activity, and so do the sessions that its screens share.
 */
class AppViewModel(
    private val settingsRepository: SettingsRepository,
    private val backupRepository: BackupRepository,
    private val flagRepository: FlagRepository,
    private val firstRunGuide: FirstRunGuide,
    private val resourcesRepository: ResourcesRepository,
    private val toDoRepository: ToDoRepository,
    private val storedNamesRepository: StoredNamesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val usageAnalytics: UsageAnalytics,
    private val feedbackRepository: FeedbackRepository,
    private val feedbackPrompter: FeedbackPrompter,
    private val privacyNotice: PrivacyNotice,
    val toDoSession: ToDoSession,
    createQuranSession: (CoroutineScope) -> QuranSession,
    private val ioDispatcher: CoroutineDispatcher,
    private val applicationScope: CoroutineScope
) : ViewModel() {

    val quranSession: QuranSession = createQuranSession(viewModelScope)

    private val requestBanner = MutableStateFlow<AppBannerType?>(null)

    /** News about privacy comes before anything that the app asks for. */
    val banner: StateFlow<AppBannerType?> = combine(privacyNotice.due, requestBanner) { notice, request ->
        when (notice) {
            PrivacyNoticeType.POLICY_UPDATED -> AppBannerType.PRIVACY_POLICY_UPDATED
            PrivacyNoticeType.SHARING_TURNED_OFF -> AppBannerType.SHARING_TURNED_OFF
            null -> request
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _systemBarHeights = MutableStateFlow(SystemBarHeights(top = 0, bottom = 0))
    val systemBarHeights: StateFlow<SystemBarHeights> = _systemBarHeights.asStateFlow()

    private val _snoozedNotifications = Channel<Unit>(Channel.BUFFERED)

    /** Emits once for each notification that has been snoozed. Waits while nothing collects it. */
    val snoozedNotifications: Flow<Unit> = _snoozedNotifications.receiveAsFlow()

    /** The app has to restart when this becomes true, and then call [onRestartedAfterRestore]. */
    val isDataRestored: StateFlow<Boolean> = backupRepository.isDataRestored

    init {
        viewModelScope.launch(ioDispatcher) {
            resourcesRepository.prepopulateResourcesData()
            val today = today()
            // Until Fajr, what is read still counts for yesterday.
            val yesterday = today.minus(1, DateTimeUnit.DAY)
            flagRepository.clearFlagsMatching(Regex("$TRACK_READ_SURAH_PREFIX-(?!$today|$yesterday).*"))
        }
        viewModelScope.launch(ioDispatcher) {
            feedbackPrompter.onAppOpened()
            feedbackRepository.startSendingIfNeeded()
            feedbackRepository.refreshIdeas()
        }
    }

    /** Brings what is stored in line with the app's language, and counts the launch if it is one. */
    suspend fun onAppOpened(isNewLaunch: Boolean, isDataRestored: Boolean): AppSettings? = backupRepository.withRestoresPaused {
        val savedSettings = settingsRepository.getSettings() ?: return@withRestoresPaused null
        val isSharingTurnedOff = privacyNotice.prepare(savedSettings)
        val language = storedNamesRepository.currentLanguage
        val isLanguageChanged = storedNamesRepository.isStoredInOtherLanguage(savedSettings, language)
        if (isLanguageChanged) {
            storedNamesRepository.translateToDos(language)
            toDoSession.translateCategory(language)
        }

        val settings = settingsRepository.update {
            it.copy(
                numberOfLaunches = it.numberOfLaunches + if (isNewLaunch) 1 else 0,
                language = language,
                categories = if (isLanguageChanged) {
                    storedNamesRepository.translateCategories(it.categories.orEmpty(), language)
                } else {
                    it.categories
                }
            )
        }
        if (isLanguageChanged) refreshReminders()
        settings?.let(if (isDataRestored || isSharingTurnedOff) usageAnalytics::onSharingChanged else usageAnalytics::applyChoice)
        // Only now, because sharing is still off during a restore from the Welcome screen.
        if (isDataRestored) usageAnalytics.countUsed(AppFeature.RESTORE)
        settings
    }

    fun onAppLeft() = firstRunGuide.onAppLeft()

    suspend fun onRestartedAfterRestore() = backupRepository.onAppRestarted()

    fun setSystemBarHeights(top: Int, bottom: Int) {
        _systemBarHeights.value = SystemBarHeights(top, bottom)
    }

    suspend fun getToDo(id: Int): ToDo? = toDoRepository.getToDoById(id)

    suspend fun hasReminders(): Boolean = toDoRepository.hasReminders()

    fun refreshReminders() {
        applicationScope.launch { reminderScheduler.refresh() }
    }

    fun snoozeNotification(toDoId: Int, minutes: Int) {
        applicationScope.launch {
            if (!reminderScheduler.snooze(toDoId, minutes)) return@launch
            usageAnalytics.countReminder(toDoId, ReminderAction.SNOOZED)
            _snoozedNotifications.send(Unit)
        }
    }

    fun onReminderOpened(toDoId: Int) = usageAnalytics.countReminder(toDoId, ReminderAction.OPENED)

    fun onScreenOpened(name: String) = usageAnalytics.onScreenOpened(name)

    suspend fun isFeedbackQuestionDue(): Boolean = feedbackPrompter.isQuestionDue()

    fun showBanner(type: AppBannerType) {
        requestBanner.value = type
    }

    fun dismissBanner() {
        requestBanner.value = null
    }

    fun closePrivacyNotice() = privacyNotice.close()

    /** Asks to turn notifications on, once the user has refused them, and stops when they are on. */
    suspend fun updateNotificationsBanner(areNotificationsAllowed: Boolean) {
        if (!areNotificationsAllowed && getPermissionRequestsCount() > 0) {
            showBanner(AppBannerType.FIX_NOTIFICATIONS)
        } else if (requestBanner.value == AppBannerType.FIX_NOTIFICATIONS) {
            dismissBanner()
        }
    }

    fun onNotificationPermissionRequested() {
        applicationScope.launch {
            val requestsCount = getPermissionRequestsCount()
            if (requestsCount != NEVER_ASK_AGAIN) savePermissionRequestsCount(requestsCount + 1)
        }
    }

    fun hideNotificationsBannerForever() {
        dismissBanner()
        applicationScope.launch { savePermissionRequestsCount(NEVER_ASK_AGAIN) }
    }

    private suspend fun getPermissionRequestsCount(): Long =
        flagRepository.getLongFlag(NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY) ?: 0

    private suspend fun savePermissionRequestsCount(count: Long) =
        flagRepository.setFlag(NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY, count)
}

/** What a banner above the to-dos tells the user, or asks them to do. */
enum class AppBannerType {
    PRIVACY_POLICY_UPDATED, SHARING_TURNED_OFF, FIX_NOTIFICATIONS, HELP_TRANSLATE, SHARE_APP
}

/**
 * In pixels, 0 while hidden. Not a data class: a new measurement must be noticed even if it is the
 * same, because the room around a camera cutout can have changed.
 */
class SystemBarHeights(val top: Int, val bottom: Int)
