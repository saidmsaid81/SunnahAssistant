package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.annotation.ArrayRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.dto.GeocodingData
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Ayah
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SunnahAssistantRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SunnahAssistantRepository.Companion.getInstance
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.TRACK_READ_SURAH_PREFIX
import com.thesunnahrevival.sunnahassistant.utilities.DB_NAME
import com.thesunnahrevival.sunnahassistant.utilities.DB_NAME_TEMP
import com.thesunnahrevival.sunnahassistant.utilities.Encryption
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY
import com.thesunnahrevival.sunnahassistant.utilities.RETRY_AFTER_KEY
import com.thesunnahrevival.sunnahassistant.utilities.ReminderManager
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORTED_LOCALES
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORT_EMAIL
import com.thesunnahrevival.sunnahassistant.utilities.TemplateToDos
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.generateLocalDatefromDate
import com.thesunnahrevival.sunnahassistant.utilities.getAutomaticSunnahToDos
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import java.util.TreeSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import javax.crypto.BadPaddingException
import kotlin.math.roundToLong


class SunnahAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val mRepository: SunnahAssistantRepository = getInstance(application)
    private val flagRepository: FlagRepository = FlagRepository.getInstance(application)

    private val resourcesRepository: ResourcesRepository = ResourcesRepository.getInstance(application)

    private val quranTranslationRepository = QuranTranslationRepository.getInstance(getApplication())

    private val surahRepository: SurahRepository = SurahRepository.getInstance(application)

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

    var settingsValue: AppSettings? = null
    private val _locationUpdate = MutableStateFlow<LocationUpdate>(LocationUpdate.Idle)
    val locationUpdate: StateFlow<LocationUpdate> = _locationUpdate.asStateFlow()
    private var locationUpdateJob: Job? = null
    var isPrayerSettingsUpdated = false

    @Volatile
    private var settingsSave: Job? = null

    val isSavingSettings: Boolean
        get() = settingsSave?.isActive == true
    var hasShownTallQuranUpgradePromptThisSession = false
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

    val isDataRestored: StateFlow<Boolean> = mRepository.isDataRestored
    val statusBarHeight = MutableLiveData(0)
    val navBarHeight = MutableLiveData(0)

    private val _selectedAyahId: MutableLiveData<Int?> = MutableLiveData()
    val selectedAyahId: LiveData<Int?> = _selectedAyahId

    private var _currentQuranPage: Int? = null
    val selectedSurah: MutableLiveData<Surah> = MutableLiveData()

    var quranBookmarksSelectedTabIndex by mutableIntStateOf(0)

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

    fun addCategory(name: String) {
        val settings = settingsValue ?: return
        val updated = settings.copy(categories = TreeSet(settings.categories ?: emptySet()).apply { add(name) })
        settingsValue = updated
        updateSettings(updated)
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

    fun getSunriseTime(
        settings: AppSettings? = settingsValue,
        date: LocalDate = selectedToDoDate
    ): Long? {
        if (settings != null) {
            return mRepository.getSunriseTime(
                settings = settings,
                date.dayOfMonth,
                date.month.ordinal,
                date.year
            )
        }
        return null
    }

    fun getAdhanTimes(
        settings: AppSettings? = settingsValue,
        date: LocalDate = selectedToDoDate
    ): AdhanTimes? {
        if (settings == null || !settings.isAutomaticPrayerAlertsEnabled) return null
        return mRepository.getAdhanTimes(
            settings = settings,
            date.dayOfMonth,
            date.month.ordinal,
            date.year
        )
    }

    fun updatePrayerTimeDetails(oldPrayerDetails: ToDo, newPrayerDetails: ToDo) {
        viewModelScope.launch(Dispatchers.IO) {
            mRepository.updatePrayerDetails(oldPrayerDetails, newPrayerDetails)
            withContext(Dispatchers.Main) {
                refreshScheduledReminders()
            }
        }
    }

    fun updatePrayerTimesData() {
        val pendingSave = settingsSave
        viewModelScope.launch(Dispatchers.IO) {
            // The prayer times are calculated from the saved settings.
            pendingSave?.join()
            val settings = getAppSettingsValue()
            if (settings?.formattedAddress?.isNotBlank() == true) {
                if (settings.isAutomaticPrayerAlertsEnabled) {
                    mRepository.updatePrayerReminders(
                        getContext().resources.getStringArray(R.array.prayer_names),
                        getContext().resources.getStringArray(R.array.categories)[2]
                    )
                } else
                    mRepository.deletePrayerTimesData()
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

    fun observeSettings(): Flow<AppSettings?> = mRepository.getAppSettings()

    suspend fun getAppSettingsValue(): AppSettings? {
        return mRepository.getAppSettingsValue()
    }

    /**
     * Saves one at a time, so that the last change is also the one that stays. After a restore,
     * screens that are still open must not put the old settings back.
     */
    @Synchronized
    fun updateSettings(settings: AppSettings) {
        val previousSave = settingsSave
        settingsSave = viewModelScope.launch(Dispatchers.IO) {
            previousSave?.join()
            if (!isDataRestored.value) mRepository.updateAppSettings(settings)
        }
    }

    /** Forgets the last result, and stops the update if it is still running. */
    fun resetLocationUpdate() {
        locationUpdateJob?.cancel()
        _locationUpdate.value = LocationUpdate.Idle
    }

    fun updateLocation(address: String) {
        if (address.isBlank()) {
            _locationUpdate.value =
                LocationUpdate.Failed(getContext().getString(R.string.location_cannot_be_empty))
            return
        }
        if (isDeviceOffline) {
            _locationUpdate.value =
                LocationUpdate.Failed(getContext().getString(R.string.error_updating_location))
            return
        }
        val unavailableLocationString =
            getContext().getString(R.string.unavailable_location)
        val serverError: String =
            getContext().getString(R.string.server_error_occured)
        val noNetworkString =
            getContext().getString(R.string.error_updating_location)
        val tooManyRequestString = getContext().getString(R.string.too_many_requests)
        val anErrorOccurred = getContext().getString(R.string.an_error_occurred, SUPPORT_EMAIL)
        val pleaseUpdateApp = getContext().getString(R.string.update_app)

        locationUpdateJob?.cancel()
        _locationUpdate.value = LocationUpdate.InProgress
        locationUpdateJob = viewModelScope.launch(Dispatchers.IO) {
            var isSaved = false
            var message = ""
            val clientRetryFromTimeMilliseconds = flagRepository.getLongFlag(RETRY_AFTER_KEY) ?: 0

            if (System.currentTimeMillis() < clientRetryFromTimeMilliseconds) {
                message = String.format(
                    tooManyRequestString,
                    formatTimeInMilliseconds(getContext(), clientRetryFromTimeMilliseconds),
                    SUPPORT_EMAIL
                )
            } else {
                val response =
                    mRepository.getGeocodingData(address, settingsValue?.language ?: "en")
                val data = response.body()

                when {
                    listOf(401, 404, 500).contains(response.code()) -> message = anErrorOccurred
                    response.code() == 429 -> {
                        //Too many requests. At the time of writing only 15 requests were allowed per hour.
                        // Check the backend code here https://github.com/saidmsaid81/Sunnah-Assistant-Backend
                        val oneHourInMilliseconds = (60 * 60 * 1000).toLong()
                        var clientRetryFromTimeMilliseconds =
                            System.currentTimeMillis() + oneHourInMilliseconds
                        response.headers().get("Retry-After")?.let {
                            val retryAfterMilliSecondsHeader =
                                (it.toFloatOrNull()?.times(1000))?.roundToLong()
                                    ?: oneHourInMilliseconds
                            clientRetryFromTimeMilliseconds =
                                System.currentTimeMillis() + retryAfterMilliSecondsHeader

                            flagRepository.setFlag(RETRY_AFTER_KEY, clientRetryFromTimeMilliseconds)
                        }
                        message = String.format(
                            tooManyRequestString,
                            formatTimeInMilliseconds(getContext(), clientRetryFromTimeMilliseconds),
                            SUPPORT_EMAIL
                        )
                    }

                    response.code() == 426 -> message = pleaseUpdateApp
                    data != null && data.results.isNotEmpty() -> {
                        updateLocationDetails(data)
                        isSaved = true
                    }
                    data != null -> {
                        message = if (data.status == "ZERO_RESULTS") {
                            unavailableLocationString
                        } else {
                            serverError
                        }
                    }

                    else -> {
                        message = noNetworkString
                    }
                }
            }

            withContext(Dispatchers.Main) {
                _locationUpdate.value =
                    if (isSaved) LocationUpdate.Saved else LocationUpdate.Failed(message)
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
            if (settingsValue == null)
                settingsValue = getAppSettingsValue()
            val settings = settingsValue ?: return@launch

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

    private suspend fun updateLocationDetails(data: GeocodingData) {
        val tempSettings = settingsValue ?: return
        val result = data.results[0]
        val updatedSettings = tempSettings.copy(
            formattedAddress = result.formattedAddress,
            latitude = result.geometry.location.lat,
            longitude = result.geometry.location.lng
        )
        settingsValue = updatedSettings
        mRepository.updateAppSettings(updatedSettings)
        isPrayerSettingsUpdated = true
    }

    fun refreshScheduledReminders() {
        viewModelScope.launch(Dispatchers.IO) {
            ReminderManager.getInstance().refreshScheduledReminders(getContext())
        }
    }

    private fun getContext() = getApplication<Application>().applicationContext

    val isDeviceOffline: Boolean
        get() {
            val connectivityManager = getContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val activeNetwork = connectivityManager.activeNetwork
                val networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
                activeNetwork == null || networkCapabilities == null ||
                        !networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } else {
                connectivityManager.activeNetworkInfo == null ||
                        !connectivityManager.activeNetworkInfo!!.isConnected
            }
        }

    /** Brings what is stored in line with the app's language, and counts the launch if it is one. */
    suspend fun onAppOpened(isNewLaunch: Boolean): AppSettings? = mRepository.restoreLock.withLock {
        settingsSave?.join()
        val initialValue = settingsValue
        val savedSettings = getAppSettingsValue() ?: return@withLock null
        val language = getLocale().language
        val isLanguageChanged = isStoredInOtherLanguage(savedSettings, language)
        if (isLanguageChanged) translateStoredNames(language)

        // A screen can have changed a setting in the meantime. Nothing below may suspend.
        val latestSettings = settingsValue?.takeIf { it !== initialValue } ?: savedSettings
        val settings = latestSettings.copy(
            numberOfLaunches = savedSettings.numberOfLaunches + if (isNewLaunch) 1 else 0,
            language = language,
            categories = if (isLanguageChanged) {
                translateCategories(latestSettings.categories.orEmpty(), language)
            } else {
                latestSettings.categories
            }
        )
        settingsValue = settings
        updateSettings(settings)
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

    fun backupPlainData(dataUri: Uri?): Pair<Boolean, String> {
        return doBackup(dataUri, readDatabaseFile())
    }

    fun backupEncryptedData(dataUri: Uri?, password: String): Pair<Boolean, String> {
        return doBackup(dataUri, Encryption().encrypt(readDatabaseFile(), password))
    }

    /** Closes the database only if it has to, because open screens stop updating after that. */
    private fun readDatabaseFile(): ByteArray {
        if (!mRepository.flushDBToFile()) mRepository.closeDB()
        return getContext().getDatabasePath(DB_NAME).readBytes()
    }

    private fun doBackup(dataUri: Uri?, inputData: Any): Pair<Boolean, String> {
        return try {
            val outputStream =
                dataUri?.let { getContext().contentResolver.openOutputStream(it) }
                    ?: return Pair(false, "")

            if (inputData is ByteArray) { //Plain Text
                outputStream.use {
                    it.write(inputData)
                }
            } else { //Encrypted
                ObjectOutputStream(outputStream).use {
                    it.writeObject(inputData)
                }
            }

            Pair(true, getContext().getString(R.string.backup_successful))
        } catch (exception: Exception) {
            Log.e("Back up Exception", exception.message.toString())
            Pair(false, getContext().getString(R.string.backup_failed))
        }
    }

    /** Returns null instead of whether it worked if the file is not a database, so may be encrypted. */
    suspend fun restorePlainData(dataUri: Uri?): Pair<Boolean?, String> {
        val backupInputStream =
            dataUri?.let { getContext().contentResolver.openInputStream(it) }
                ?: return Pair(false, "")

        return mRepository.restoreLock.withLock {
            val backup = backupInputStream.use { it.readBytes() }
            // Checked before the database is replaced, because open screens still read it.
            if (backup.isSQLiteDatabase()) doRestore(backup) else Pair(null, "")
        }
    }

    suspend fun restoreEncryptedData(dataUri: Uri?, password: String): Pair<Boolean, String> {
        val backupInputStream =
            dataUri?.let { getContext().contentResolver.openInputStream(it) }
                ?: return Pair(false, "")

        return withContext(Dispatchers.IO) {
            mRepository.restoreLock.withLock {
                try {
                    ObjectInputStream(backupInputStream).use {
                        when (val data = it.readObject()) {
                            is Map<*, *> -> {
                                if (data.containsKey("iv") && data.containsKey("salt") && data.containsKey(
                                        "encrypted"
                                    )
                                ) {
                                    val iv = data["iv"]
                                    val salt = data["salt"]
                                    val encrypted = data["encrypted"]

                                    val decrypted =
                                        if (iv is ByteArray && salt is ByteArray && encrypted is ByteArray) {
                                            Encryption().decrypt(
                                                hashMapOf(
                                                    "iv" to iv,
                                                    "salt" to salt,
                                                    "encrypted" to encrypted
                                                ), password
                                            )
                                        } else
                                            null
                                    // A few wrong passwords decrypt to garbage without an error.
                                    if (decrypted?.isSQLiteDatabase() == false) {
                                        throw BadPaddingException()
                                    }
                                    if (decrypted != null)
                                        return@withContext doRestore(decrypted)

                                }
                            }
                        }
                    }
                    return@withContext Pair(
                        false,
                        getContext().getString(R.string.restore_failed_invalid_file)
                    )
                } catch (exception: Exception) {
                    Log.e("Decryption Exception", exception.toString())
                    when (exception) {
                        is BadPaddingException -> {
                            return@withContext Pair(
                                false,
                                getContext().getString(R.string.restore_failed_incorrect_password)
                            )
                        }
                        else -> return@withContext Pair(
                            false,
                            getContext().getString(R.string.restore_failed_invalid_file)
                        )
                    }
                }
            }
        }
    }

    private suspend fun doRestore(dataToRestore: ByteArray): Pair<Boolean, String> {
        return withContext(Dispatchers.IO) {
            // Checked first: open screens stop updating once the database is closed.
            if (!isAppBackup(dataToRestore)) {
                return@withContext Pair(
                    false,
                    getContext().getString(R.string.restore_failed_invalid_file)
                )
            }
            settingsSave?.join()
            val existingDataTempFile = getContext().getDatabasePath(DB_NAME_TEMP)
            val databaseFile = getContext().getDatabasePath(DB_NAME)
            try {
                //The temp db file will be used if restoring fails
                mRepository.runWhileDBClosed {
                    databaseFile.copyTo(existingDataTempFile, overwrite = true)
                }
            } catch (exception: IOException) {
                Log.e("Restore Exception", exception.toString())
                existingDataTempFile.delete()
                return@withContext Pair(false, getContext().getString(R.string.restore_failed))
            }

            val restoredSettings = try {
                mRepository.runWhileDBClosed { databaseFile.writeBytes(dataToRestore) }
                getAppSettingsValue()
            } catch (exception: Exception) {
                Log.e("Restore Exception", exception.toString())
                null
            }

            if (restoredSettings == null) {
                mRepository.runWhileDBClosed {
                    existingDataTempFile.copyTo(databaseFile, overwrite = true)
                }
                existingDataTempFile.delete()
                return@withContext Pair(
                    false,
                    getContext().getString(R.string.restore_failed_invalid_file)
                )
            }
            mRepository.updateAppSettings(
                restoredSettings.copy(
                    notificationToneUri = RingtoneManager.getActualDefaultRingtoneUri(
                        getContext(), RingtoneManager.TYPE_NOTIFICATION
                    )
                )
            )
            QuranTranslationRepository.getInstance(getContext()).resetUpdateCheckCache()
            existingDataTempFile.delete()
            mRepository.setDataRestored(true)
            Pair(true, getContext().getString(R.string.restore_successful))
        }
    }

    fun onRestartedAfterRestore() = mRepository.setDataRestored(false)

    /** False for another app's database, a damaged file and a backup from a newer app version. */
    private fun isAppBackup(data: ByteArray): Boolean {
        val copy = File(getContext().cacheDir, "backup_to_check.db")
        return try {
            copy.writeBytes(data)
            SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READWRITE).use {
                it.version <= mRepository.getDBVersion() &&
                    DatabaseUtils.queryNumEntries(it, "app_settings") > 0
            }
        } catch (exception: Exception) {
            Log.e("Restore Exception", exception.toString())
            false
        } finally {
            SQLiteDatabase.deleteDatabase(copy)
        }
    }

    private fun ByteArray.isSQLiteDatabase(): Boolean {
        val header = "SQLite format 3\u0000".toByteArray()
        return size > header.size && copyOf(header.size).contentEquals(header)
    }

    fun setSelectedAyahId(ayahId: Int?) {
        _selectedAyahId.value = ayahId
    }

    fun refreshSelectedAyahId() {
        _selectedAyahId.value = _selectedAyahId.value
    }

    fun nextAyah() {
        val nextAyahId = selectedAyahId.value?.plus(1)

        nextAyahId?.let {
            _selectedAyahId.value = it
        }
    }

    fun previousAyah() {
        val previousAyahId = selectedAyahId.value?.minus(1)
        previousAyahId?.let {
            _selectedAyahId.value = it
        }
    }

    suspend fun toggleAyahBookmark(ayah: Ayah) {
        quranTranslationRepository.toggleAyahBookmarkStatus(ayah.id)
    }

    /** False until a page is opened, such as when the system restores the reader after closing the app. */
    val hasCurrentQuranPage: Boolean
        get() = _currentQuranPage != null

    fun getCurrentQuranPage() = _currentQuranPage ?: 1

    fun updateCurrentPage(page: Int, updateLastReadPage: Boolean = true) {
        _currentQuranPage = page
        if (updateLastReadPage) {
            settingsValue?.copy(lastReadPage = page)?.let { settings ->
                settingsValue = settings
                updateSettings(settings)
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            val surah = surahRepository.getSurahByPage(page)
            surah?.let {
                withContext(Dispatchers.Main) {
                    selectedSurah.value = it
                }
            }
        }
    }
}

sealed interface LocationUpdate {
    data object Idle : LocationUpdate
    data object InProgress : LocationUpdate
    data object Saved : LocationUpdate
    data class Failed(val message: String) : LocationUpdate
}

enum class RepeatingToDoDeletion { ONLY_THIS_DATE, FUTURE_REPETITIONS, ALL }

/** What a banner above the to-dos asks the user to do. */
enum class AppBannerType { FIX_NOTIFICATIONS, HELP_TRANSLATE, SEND_FEEDBACK, SHARE_APP }
