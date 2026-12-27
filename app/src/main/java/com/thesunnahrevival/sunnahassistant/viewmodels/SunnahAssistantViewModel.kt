package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.media.RingtoneManager
import android.os.Build
import android.widget.Toast
import androidx.annotation.ArrayRes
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
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SunnahAssistantRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SunnahAssistantRepository.Companion.getInstance
import com.thesunnahrevival.sunnahassistant.data.repositories.TRACK_READ_SURAH_PREFIX
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY
import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import com.thesunnahrevival.sunnahassistant.utilities.ReminderManager
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORTED_LOCALES
import com.thesunnahrevival.sunnahassistant.utilities.TemplateToDos
import com.thesunnahrevival.sunnahassistant.utilities.generateLocalDatefromDate
import com.thesunnahrevival.sunnahassistant.utilities.getAutomaticSunnahToDos
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import java.util.TreeSet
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
import java.util.Locale


class SunnahAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val mRepository: SunnahAssistantRepository = getInstance(application)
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

    private val _toDosVersion = MutableStateFlow(0)

    /** Changes when to-dos are added or deleted. */
    val toDosVersion: StateFlow<Int> = _toDosVersion.asStateFlow()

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

    private fun onToDosChanged() {
        refreshScheduledReminders()
        _toDosVersion.value++
    }

    fun insertToDo(toDo: ToDo) {
        viewModelScope.launch(Dispatchers.IO) {
            // A form or Undo from before a language change still has the old name.
            val category = getCategoryTranslations(getLocale().language)[toDo.category]
            mRepository.insertToDo(if (category == null) toDo else toDo.copy(category = category))
            withContext(Dispatchers.Main) {
                onToDosChanged()
            }
        }
    }

    /** Keeps the suggested to-dos that already exist. */
    fun createAutomaticSunnahToDos(settings: AppSettings) {
        viewModelScope.launch(Dispatchers.IO) {
            getAutomaticSunnahToDos(getContext(), settings)
                .filter { mRepository.getToDoById(it.id) == null }
                .forEach(::insertToDo)
        }
    }

    fun updateToDo(toDo: ToDo) {
        viewModelScope.launch(Dispatchers.IO) {
            mRepository.updateToDo(toDo)
        }
    }

    fun deleteToDo(toDo: ToDo) {
        viewModelScope.launch(Dispatchers.IO) {
            mRepository.deleteToDo(toDo)
            withContext(Dispatchers.Main) {
                onToDosChanged()
            }
        }
    }

    fun deleteRepeatingToDo(
        toDo: ToDo,
        deletion: RepeatingToDoDeletion,
        shownDate: LocalDate
    ) {
        val date = shownDate.toString()
        when (deletion) {
            RepeatingToDoDeletion.ONLY_THIS_DATE ->
                insertToDo(toDo.copy(deletedDates = TreeSet(toDo.deletedDates).apply { add(date) }))
            RepeatingToDoDeletion.FUTURE_REPETITIONS -> insertToDo(toDo.copy(endsOnDate = date))
            RepeatingToDoDeletion.ALL -> deleteToDo(toDo)
        }
    }

    fun deleteListOfToDos(toDos: List<ToDo>) {
        viewModelScope.launch(Dispatchers.IO) {
            mRepository.deleteListOfToDos(toDos)
            withContext(Dispatchers.Main) {
                onToDosChanged()
            }
        }
    }

    fun thereToDosOnDay(dayOfWeek: String, dayOfMonth: Int, month: Int, year: Int): Boolean {
        val excludePrayer = getContext().getString(R.string.prayer)
        return mRepository.thereToDosOnDay(excludePrayer, dayOfWeek, dayOfMonth, month, year)
    }

    fun getToDoLiveData(id: Int) = mRepository.getToDoLiveData(id)

    suspend fun getToDoById(id: Int) = mRepository.getToDoById(id)

    fun getTemplateToDoIds() = mRepository.getTemplateToDoIds()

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
                    mRepository.getIncompleteToDosOnDay(Date(dateOfReminders), category)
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
                    mRepository.getCompleteToDosOnDay(Date(dateOfReminders), category)
                }
            ).flow
        }
        .cachedIn(viewModelScope)

    fun getSunriseTime(settings: AppSettings, date: LocalDate): Long =
        mRepository.getSunriseTime(settings, date)

    fun getAdhanTimes(settings: AppSettings, date: LocalDate): AdhanTimes =
        mRepository.getAdhanTimes(settings, date)

    fun updatePrayerTimeDetails(oldPrayerDetails: ToDo, newPrayerDetails: ToDo) {
        viewModelScope.launch(Dispatchers.IO) {
            mRepository.updatePrayerDetails(oldPrayerDetails, newPrayerDetails)
            withContext(Dispatchers.Main) {
                refreshScheduledReminders()
            }
        }
    }

    fun updateDeletedCategories(deletedCategories: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            if (deletedCategories.isNotEmpty()) {
                mRepository.updateDeletedCategories(
                    deletedCategories,
                    getContext().resources.getStringArray(R.array.categories)[0]
                )
            }
        }
    }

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
            val toDo = getToDoById(id) ?: return@launch
            val settings = settingsRepository.getSettings() ?: return@launch

            val notificationManager =
                getContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (toDo.isAutomaticPrayerTime() &&
                settings.doNotDisturbMinutes > 0 &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                notificationManager.isNotificationPolicyAccessGranted
            ) {
                //Disable the already enabled dnd. It will be re-enabled
                // when snoozed notification triggers
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            }

            val notificationTitle = if (toDo.isAutomaticToDo) {
                getContext().getString(R.string.suggested)
            } else {
                getContext().getString(R.string.reminder)
            }

            ReminderManager.getInstance().scheduleReminder(
                getContext(),
                notificationTitle,
                mapOf(Pair(id, "${getContext().getString(R.string.snooze)}: ${toDo.name}")),
                mapOf(Pair(id, toDo.category ?: "Uncategorized")),
                System.currentTimeMillis() + (timeInMinutes * 60 * 1000),
                settings.notificationToneUri ?: RingtoneManager.getActualDefaultRingtoneUri(
                    getContext(), RingtoneManager.TYPE_NOTIFICATION
                ),
                settings.isVibrate,
                settings.doNotDisturbMinutes,
                useReliableAlarms = settings.useReliableAlarms,
                calculateDelayFromMidnight = false,
                isSnooze = true
            )
            // It comes back at the chosen time. Android only clears it by itself on a tap outside its buttons.
            notificationManager.cancel(id)

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    getContext(),
                    getContext().getString(R.string.notification_successfully_snoozed),
                    Toast.LENGTH_SHORT
                ).show()
            }

        }
    }

    fun refreshScheduledReminders() {
        viewModelScope.launch(Dispatchers.IO) {
            ReminderManager.getInstance().refreshScheduledReminders(getContext())
        }
    }

    private fun getContext() = getApplication<Application>().applicationContext

    val isDeviceOffline: Boolean
        get() = networkManager.isOffline

    /** Brings what is stored in line with the app's language, and counts the launch if it is one. */
    suspend fun onAppOpened(isNewLaunch: Boolean): AppSettings? = backupRepository.withRestoresPaused {
        val savedSettings = settingsRepository.getSettings() ?: return@withRestoresPaused null
        val language = getLocale().language
        val isLanguageChanged = isStoredInOtherLanguage(savedSettings, language)
        if (isLanguageChanged) translateStoredNames(language)

        val settings = settingsRepository.update {
            it.copy(
                numberOfLaunches = it.numberOfLaunches + if (isNewLaunch) 1 else 0,
                language = language,
                categories = if (isLanguageChanged) {
                    translateCategories(it.categories.orEmpty(), language)
                } else {
                    it.categories
                }
            )
        }
        if (isLanguageChanged) refreshScheduledReminders()
        settings
    }

    /**
     * The stored language alone is not enough to go by: older versions could save it without the
     * categories, or with the categories of both languages.
     */
    private fun isStoredInOtherLanguage(settings: AppSettings, language: String): Boolean {
        val categories = settings.categories.orEmpty()
        return settings.language != language ||
            !categories.containsAll(getRequiredCategories(language)) ||
            categories.any { it in getCategoryTranslations(language) }
    }

    /** The default categories and the prayer names are stored as text with every to-do. */
    private suspend fun translateStoredNames(language: String) {
        for (oldLanguage in SUPPORTED_LOCALES.filter { it != language }) {
            mRepository.updatePrayerNames(
                getStringArray(R.array.prayer_names, oldLanguage),
                getStringArray(R.array.prayer_names, language)
            )
        }
        val translations = getCategoryTranslations(language)
        translations.forEach { (old, new) -> mRepository.updateCategory(old, new) }
        translations[categoryToDisplay]?.let { setToDoParameters(category = it) }
    }

    private fun translateCategories(categories: Set<String>, language: String): TreeSet<String> {
        val translations = getCategoryTranslations(language)
        return categories.mapTo(TreeSet(getRequiredCategories(language))) { translations[it] ?: it }
    }

    /** "Uncategorized" and "Prayer", which cannot be deleted. */
    private fun getRequiredCategories(language: String): List<String> =
        getStringArray(R.array.categories, language).let { listOf(it[0], it[2]) }

    /** From the default categories in the other languages to the ones in [language]. */
    private fun getCategoryTranslations(language: String): Map<String, String> {
        val categories = getStringArray(R.array.categories, language)
        return SUPPORTED_LOCALES.filter { it != language }
            .flatMap { getStringArray(R.array.categories, it).zip(categories) }
            .toMap()
    }

    private fun getStringArray(@ArrayRes id: Int, language: String): Array<String> {
        val configuration = Configuration(getContext().resources.configuration)
        configuration.setLocale(Locale(language))
        return getContext().createConfigurationContext(configuration).resources.getStringArray(id)
    }

    fun getTemplateToDos() = TemplateToDos().getTemplateToDos(getContext())

    suspend fun onRestartedAfterRestore() = backupRepository.onAppRestarted()
}

enum class RepeatingToDoDeletion { ONLY_THIS_DATE, FUTURE_REPETITIONS, ALL }

/** What a banner above the to-dos asks the user to do. */
enum class AppBannerType { FIX_NOTIFICATIONS, HELP_TRANSLATE, SEND_FEEDBACK, SHARE_APP }
