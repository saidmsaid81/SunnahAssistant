package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.BackupRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.PrayerTimesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.RepeatingToDoDeletion
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.StoredNamesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoEditor
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository.Companion.getInstance
import com.thesunnahrevival.sunnahassistant.data.repositories.TRACK_READ_SURAH_PREFIX
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY
import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import com.thesunnahrevival.sunnahassistant.utilities.ReminderScheduler
import com.thesunnahrevival.sunnahassistant.utilities.TemplateToDos
import com.thesunnahrevival.sunnahassistant.utilities.generateLocalDatefromDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform
import java.time.LocalDate
import java.util.Date


class SunnahAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val mRepository: ToDoRepository = getInstance(application)
    private val flagRepository: FlagRepository = FlagRepository.getInstance(application)
    private val backupRepository: BackupRepository = BackupRepository.getInstance(application)

    private val settingsRepository: SettingsRepository = SettingsRepository.getInstance(application)
    private val networkManager: NetworkManager = KoinPlatform.getKoin().get()
    private val resourcesRepository: ResourcesRepository = ResourcesRepository.getInstance(application)

    /** What To-Do Details opens with. */
    var selectedToDo =
        ToDo(
            name = "", frequency = Frequency.OneTime,
            category = application.resources.getStringArray(R.array.categories)[0], //Uncategorized
            day = LocalDate.now().dayOfMonth,
            month = LocalDate.now().month.ordinal,
            year = LocalDate.now().year
        )
        private set

    /** True when [selectedToDo] is a suggestion or needs fixing, so that saving it always counts. */
    var isToDoTemplate = false
        private set

    private val _reminderParametersFlow =
        MutableStateFlow(Pair(System.currentTimeMillis(), ""))
    val reminderParametersFlow: StateFlow<Pair<Long, String>> =
        _reminderParametersFlow.asStateFlow()

    val selectedToDoDate: LocalDate
        get() = generateLocalDatefromDate(Date(_reminderParametersFlow.value.first))

    private val categoryToDisplay: String
        get() = _reminderParametersFlow.value.second

    private val toDoEditor: ToDoEditor = KoinPlatform.getKoin().get()
    private val storedNamesRepository: StoredNamesRepository = KoinPlatform.getKoin().get()
    private val reminderScheduler: ReminderScheduler = KoinPlatform.getKoin().get()
    private val prayerTimesRepository: PrayerTimesRepository = KoinPlatform.getKoin().get()

    val toDosVersion: StateFlow<Int> = toDoEditor.version

    private val _banner = MutableStateFlow<AppBannerType?>(null)
    val banner: StateFlow<AppBannerType?> = _banner.asStateFlow()

    val isDataRestored: StateFlow<Boolean> = backupRepository.isDataRestored
    val statusBarHeight = MutableLiveData(0)
    val navBarHeight = MutableLiveData(0)

    /** Here so that it lasts as long as this ViewModel, for all the screens of the activity. */
    val quranSession: QuranSession = KoinPlatform.getKoin().get {
        parametersOf(viewModelScope)
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            resourcesRepository.prepopulateResourcesData()
            val todayDate = LocalDate.now().toString()
            flagRepository.clearFlagsMatching(
                Regex("$TRACK_READ_SURAH_PREFIX-(?!$todayDate).*")
            )
        }
    }

    fun setToDoParameters(date: Long? = null, category: String? = null) {
        val current = _reminderParametersFlow.value
        _reminderParametersFlow.value = Pair(date ?: current.first, category ?: current.second)
    }

    fun selectToDo(toDo: ToDo, isTemplate: Boolean = false) {
        selectedToDo = toDo
        isToDoTemplate = isTemplate
    }

    /** Returns false if there is no such template. */
    fun selectTemplateToDo(templateId: Int?): Boolean {
        val template = getTemplateToDos()[templateId]?.second ?: return false
        selectToDo(template, isTemplate = true)
        return true
    }

    /** Like [selectTemplateToDo], but selects the to-do that was already made from it, if any. */
    suspend fun selectToDoFromTemplate(templateId: Int): Boolean {
        val existingToDo = getToDoById(templateId)?.takeUnless { it.isAutomaticToDo }
            ?: return selectTemplateToDo(templateId)
        selectToDo(existingToDo)
        return true
    }

    fun insertToDo(toDo: ToDo) = toDoEditor.save(toDo)

    fun createAutomaticSunnahToDos(settings: AppSettings) = toDoEditor.addAutomaticToDos(settings)

    fun updateToDo(toDo: ToDo) = toDoEditor.saveCompletion(toDo)

    fun deleteToDo(toDo: ToDo) = toDoEditor.delete(toDo)

    fun deleteRepeatingToDo(toDo: ToDo, deletion: RepeatingToDoDeletion, shownDate: LocalDate) =
        toDoEditor.deleteRepeating(toDo, deletion, shownDate)

    fun deleteListOfToDos(toDos: List<ToDo>) = toDoEditor.deleteAll(toDos)

    fun areThereToDosOnDay(date: LocalDate): Boolean = mRepository.areThereToDosOnDay(date)

    fun getToDoFlow(id: Int) = mRepository.getToDoFlow(id)

    suspend fun getToDoById(id: Int) = mRepository.getToDoById(id)

    fun getAddedTemplateIds() = mRepository.getAddedTemplateIds()

    fun getMalformedToDos() = mRepository.getMalformedToDos()

    @OptIn(ExperimentalCoroutinesApi::class)
    val incompleteToDosFlow: Flow<PagingData<ToDo>> = _reminderParametersFlow
        .distinctUntilChanged { old, new ->
            old.second == new.second &&
                generateLocalDatefromDate(Date(old.first)) == generateLocalDatefromDate(Date(new.first))
        }
        .flatMapLatest { (dateOfReminders, category) ->
            Pager(
                PagingConfig(15),
                pagingSourceFactory = {
                    mRepository.getIncompleteToDosOnDay(generateLocalDatefromDate(Date(dateOfReminders)), category)
                }
            ).flow
        }
        .cachedIn(viewModelScope)

    @OptIn(ExperimentalCoroutinesApi::class)
    val completeToDosFlow: Flow<PagingData<ToDo>> = _reminderParametersFlow
        .distinctUntilChanged { old, new ->
            old.second == new.second &&
                generateLocalDatefromDate(Date(old.first)) == generateLocalDatefromDate(Date(new.first))
        }
        .flatMapLatest { (dateOfReminders, category) ->
            Pager(
                PagingConfig(15),
                pagingSourceFactory = {
                    mRepository.getCompleteToDosOnDay(generateLocalDatefromDate(Date(dateOfReminders)), category)
                }
            ).flow
        }
        .cachedIn(viewModelScope)

    fun getSunriseTime(settings: AppSettings, date: LocalDate): Long =
        prayerTimesRepository.getSunriseTime(settings, date)

    fun getAdhanTimes(settings: AppSettings, date: LocalDate): AdhanTimes =
        prayerTimesRepository.getAdhanTimes(settings, date)

    fun updatePrayerTimeDetails(oldPrayerDetails: ToDo, newPrayerDetails: ToDo) =
        toDoEditor.savePrayer(oldPrayerDetails, newPrayerDetails)

    fun updateDeletedCategories(deletedCategories: List<String>) =
        toDoEditor.moveToUncategorized(deletedCategories)

    fun showBanner(type: AppBannerType) {
        _banner.value = type
    }

    fun dismissBanner() {
        _banner.value = null
    }

    /** Asks to turn notifications on, once the user has refused them, and stops when they are on. */
    suspend fun updateNotificationsBanner(areNotificationsAllowed: Boolean) {
        val refusedRequests = flagRepository.getLongFlag(NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY) ?: 0
        if (!areNotificationsAllowed && refusedRequests > 0) {
            showBanner(AppBannerType.FIX_NOTIFICATIONS)
        } else if (banner.value == AppBannerType.FIX_NOTIFICATIONS) {
            dismissBanner()
        }
    }

    fun incrementNotificationPermissionRequestsCount() {
        viewModelScope.launch(Dispatchers.IO) {
            var notificationPermissionRequestCount =
                flagRepository.getLongFlag(NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY) ?: 0
            if (notificationPermissionRequestCount != -1L) {
                flagRepository.setFlag(
                    NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY,
                    ++notificationPermissionRequestCount
                )
            }
        }
    }

    fun hideFixNotificationsBanner() {
        viewModelScope.launch(Dispatchers.IO) {
            flagRepository.setFlag(NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY, -1)
        }
    }

    fun snoozeNotification(id: Int, timeInMinutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!reminderScheduler.snooze(id, timeInMinutes)) return@launch
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    getContext(), R.string.notification_successfully_snoozed, Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun refreshScheduledReminders() {
        viewModelScope.launch(Dispatchers.IO) { reminderScheduler.refresh() }
    }

    private fun getContext() = getApplication<Application>().applicationContext

    val isDeviceOffline: Boolean
        get() = networkManager.isOffline

    /** Brings what is stored in line with the app's language, and counts the launch if it is one. */
    suspend fun onAppOpened(isNewLaunch: Boolean): AppSettings? = backupRepository.withRestoresPaused {
        val savedSettings = settingsRepository.getSettings() ?: return@withRestoresPaused null
        val language = storedNamesRepository.currentLanguage
        val isLanguageChanged = storedNamesRepository.isStoredInOtherLanguage(savedSettings, language)
        if (isLanguageChanged) {
            storedNamesRepository.translateToDos(language)
            setToDoParameters(
                category = storedNamesRepository.translateCategory(categoryToDisplay, language)
            )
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
        if (isLanguageChanged) refreshScheduledReminders()
        settings
    }

    fun getTemplateToDos() = TemplateToDos().getTemplateToDos(getContext())

    suspend fun onRestartedAfterRestore() = backupRepository.onAppRestarted()
}

/** What a banner above the to-dos asks the user to do. */
enum class AppBannerType { FIX_NOTIFICATIONS, HELP_TRANSLATE, SEND_FEEDBACK, SHARE_APP }
