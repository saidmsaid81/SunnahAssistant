package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.paging.PagingSource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.local.ToDoDao
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.dto.GeocodingData
import com.thesunnahrevival.sunnahassistant.data.model.dto.PrayerTimeCalculator
import com.thesunnahrevival.sunnahassistant.data.model.dto.ToDoDate
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.remote.GeocodingInterface
import com.thesunnahrevival.sunnahassistant.utilities.generateLocalDatefromDate
import com.thesunnahrevival.sunnahassistant.utilities.retrofit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.time.LocalDate
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar


class SunnahAssistantRepository private constructor(private val applicationContext: Context) {
    private val mToDoDao: ToDoDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).toDoDao()

    private val mGeocodingRestApi: GeocodingInterface =
        retrofit.create(GeocodingInterface::class.java)

    // Read every time, because the app's language can change while it runs.
    private val prayerNames: Array<String>
        get() = applicationContext.resources.getStringArray(R.array.prayer_names)
    private val prayerCategory: String
        get() = applicationContext.resources.getStringArray(R.array.categories)[2]

    /** Held while a backup replaces the database. */
    val restoreLock = Mutex()

    private val _isDataRestored = MutableStateFlow(false)

    /** True until the app has restarted. Kept here because the user can leave during a restore. */
    val isDataRestored: StateFlow<Boolean> = _isDataRestored.asStateFlow()

    fun setDataRestored(isRestored: Boolean) {
        _isDataRestored.value = isRestored
    }

    private val settingsSaveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val settingsSaveLock = Mutex()

    @Volatile
    private var lastSettingsSave: Job? = null

    val isSavingSettings: Boolean
        get() = lastSettingsSave?.isActive == true

    /**
     * Saves one at a time, so that the last change is also the one that stays. After a restore,
     * screens that are still open must not put the old settings back.
     */
    @Synchronized
    fun saveSettings(settings: AppSettings): Job {
        val previousSave = lastSettingsSave
        val save = settingsSaveScope.launch {
            previousSave?.join()
            settingsSaveLock.withLock {
                if (!isDataRestored.value) updateAppSettings(settings)
            }
        }
        lastSettingsSave = save
        return save
    }

    /** Also waits for the ones that are added in the meantime. */
    suspend fun awaitSettingsSaves() {
        while (isSavingSettings) lastSettingsSave?.join()
    }

    /** Waits for a save that is running. The next ones wait until [action] is done. */
    suspend fun <T> withSettingsSavesPaused(action: suspend () -> T): T =
        settingsSaveLock.withLock { action() }

    suspend fun insertToDo(toDo: ToDo) = mToDoDao.insertToDo(toDo)

    suspend fun updateToDo(toDo: ToDo) = mToDoDao.updateToDo(toDo)

    suspend fun deleteToDo(toDo: ToDo) = mToDoDao.deleteToDo(toDo)

    suspend fun deleteListOfToDos(toDos: List<ToDo>) = mToDoDao.deleteListOfToDos(toDos)

    fun thereToDosOnDay(
        excludeCategory: String,
        dayOfWeek: String,
        dayOfMonth: Int,
        month: Int,
        year: Int
    ): Boolean {
        return mToDoDao.thereToDosOnDay(
            excludeCategory, dayOfWeek, dayOfMonth, month, year
        )
    }

    fun getToDoLiveData(id: Int) = mToDoDao.getToDo(id)

    suspend fun getToDoById(id: Int) = mToDoDao.getToDoById(id)

    fun getMalformedToDos() = mToDoDao.getMalformedToDos()

    fun getTemplateToDoIds() = mToDoDao.getTemplateToDoIds()

    fun getTemplateToDoIdsFlow() = mToDoDao.getTemplateToDoIdsFlow()

    fun getIncompleteToDosOnDay(date: Date, category: String): PagingSource<Int, ToDo> {
        CoroutineScope(Dispatchers.IO).launch {
            generatePrayerTimes(date)
        }

        val (day, month, year, dayOfWeek) = getToDoDate(date)
        return mToDoDao.getIncompleteToDosOnDay(
            dayOfWeek.toString(),
            day,
            month,
            year,
            category,
            generateLocalDatefromDate(date).toString()
        )
    }

    fun getCompleteToDosOnDay(date: Date, category: String): PagingSource<Int, ToDo> {
        CoroutineScope(Dispatchers.IO).launch {
            generatePrayerTimes(date)
        }

        val (day, month, year, dayOfWeek) = getToDoDate(date)
        return mToDoDao.getCompleteToDosOnDay(
            dayOfWeek.toString(),
            day,
            month,
            year,
            category,
            generateLocalDatefromDate(date).toString()
        )
    }

    fun getToDosOnDayValue(
        numberOfTheWeekDay: String,
        day: Int,
        month: Int,
        year: Int
    ): List<ToDo> {
        generatePrayerTimes(GregorianCalendar(year, month, day).time)
        return mToDoDao.getToDosOnDayValue(numberOfTheWeekDay, day, month, year)
    }

    suspend fun getNextTimeForToDosForDay(
        offsetFromMidnight: Long,
        numberOfTheWeekDay: String,
        day: Int,
        month: Int,
        year: Int
    ): Long? {
        generatePrayerTimes(GregorianCalendar(year, month, day).time)
        return mToDoDao.getNextTimeForToDoForDay(
            offsetFromMidnight,
            numberOfTheWeekDay,
            day,
            month,
            year
        )
    }

    suspend fun getNextScheduledToDosForDay(
        timeForToDos: Long,
        numberOfTheWeekDay: String,
        day: Int,
        month: Int,
        year: Int
    ) = mToDoDao.getNextScheduledToDosForDay(
        timeForToDos,
        numberOfTheWeekDay,
        day,
        month,
        year
    )

    suspend fun markAsComplete(id: Int) {
        val toDo = mToDoDao.getToDoById(id)
        val completedDates = toDo?.completedDates
        completedDates?.add(LocalDate.now().toString())
        val newToDo = completedDates?.let { toDo.copy(completedDates = it) }
        newToDo?.let { updateToDo(it) }
    }

    suspend fun disableReminder(id: Int) = mToDoDao.disableReminder(id)

    suspend fun disableAllAutomaticToDos() = mToDoDao.disableAllAutomaticToDos()

    suspend fun updatePrayerDetails(oldPrayerDetails: ToDo, newPrayerDetails: ToDo) {
        mToDoDao.updatePrayerTimeDetails(
            newPrayerDetails.additionalInfo,
            newPrayerDetails.offsetInMinutes,
            newPrayerDetails.isReminderEnabled,
            newPrayerDetails.completedDates,
            oldPrayerDetails.id
        )
    }

    suspend fun deletePrayerTimesData() =
        mToDoDao.deleteAllPrayerTimes()

    fun getPrayerTimesValue(day: Int, month: Int, year: Int, categoryName: String): List<ToDo> {
        generatePrayerTimes(GregorianCalendar(year, month, day).time)
        return mToDoDao.getPrayerTimesValue(day, month, year, categoryName)
    }

    private fun generatePrayerTimes(date: Date) {
        val settings = mToDoDao.getAppSettingsValue()
        if (settings != null && settings.isAutomaticPrayerAlertsEnabled && settings.formattedAddress?.isNotBlank() == true) {
            val (day, month, year) = getToDoDate(date)
            val therePrayerToDosOnDay =
                mToDoDao.therePrayerToDosOnDay(prayerCategory, day, month, year)
            if (!therePrayerToDosOnDay && date.after(settings.generatePrayerToDosAfter)) {
                val prayerTimes =
                    getPrayerRemindersList(
                        day,
                        month,
                        year,
                        settings,
                        prayerNames,
                        prayerCategory,
                        settings.enablePrayerTimeAlertsFor,
                        settings.prayerTimeOffsetsInMinutes
                    )
                mToDoDao.insertToDosList(prayerTimes)
            }
        }
    }

    suspend fun updatePrayerReminders(prayerNames: Array<String>, prayerCategory: String) {
        val settings = mToDoDao.getAppSettingsValue()
        if (settings != null && settings.isAutomaticPrayerAlertsEnabled) {
            val todayDate = LocalDate.now()
            val upcomingPrayerDatesList = mToDoDao.getUpcomingPrayerDates(
                todayDate.dayOfMonth, todayDate.month.ordinal, todayDate.year
            )

            for (upcomingPrayerDate in upcomingPrayerDatesList) {
                val prayerRemindersList = getPrayerRemindersList(
                    day = upcomingPrayerDate.day,
                    month = upcomingPrayerDate.month,
                    year = upcomingPrayerDate.year,
                    settings = settings,
                    prayerNames = prayerNames,
                    prayerCategory = prayerCategory,
                    enablePrayerTimeAlertsFor = settings.enablePrayerTimeAlertsFor,
                    offsetInMinutesForPrayer = settings.prayerTimeOffsetsInMinutes
                )
                for (prayerReminder in prayerRemindersList) {
                    mToDoDao.updateGeneratedPrayerTime(
                        prayerReminder.id,
                        prayerReminder.timeInSeconds,
                        prayerReminder.isReminderEnabled,
                        prayerReminder.offsetInMinutes
                    )
                }
            }
        }
    }

    suspend fun updatePrayerNames(oldPrayerNames: Array<String>, newPrayerNames: Array<String>) {
        if (oldPrayerNames.size == newPrayerNames.size) {
            oldPrayerNames.forEachIndexed { index, oldPrayerName ->
                mToDoDao.updatePrayerNames(oldPrayerName, newPrayerNames[index])
            }
        }
    }

    fun getSunriseTime(
        settings: AppSettings,
        day: Int,
        month: Int,
        year: Int
    ): Long {
        val prayerTimeCalculator = PrayerTimeCalculator(
            settings = settings,
            prayerNames = prayerNames,
            categoryName = prayerCategory
        )
        return prayerTimeCalculator.getSunrise(day, month, year)
    }

    fun getAdhanTimes(
        settings: AppSettings,
        day: Int,
        month: Int,
        year: Int
    ): AdhanTimes {
        val prayerTimeCalculator = PrayerTimeCalculator(
            settings = settings,
            prayerNames = prayerNames,
            categoryName = prayerCategory
        )
        return prayerTimeCalculator.getAdhanTimes(day, month, year)
    }

    private fun getPrayerRemindersList(
        day: Int,
        month: Int,
        year: Int,
        settings: AppSettings,
        prayerNames: Array<String>,
        prayerCategory: String,
        enablePrayerTimeAlertsFor: BooleanArray,
        offsetInMinutesForPrayer: IntArray
    ): ArrayList<ToDo> {

        val prayerTimeCalculator = PrayerTimeCalculator(
            settings = settings,
            prayerNames = prayerNames,
            categoryName = prayerCategory
        )
        return prayerTimeCalculator.getPrayerTimeToDos(
            day,
            month,
            year,
            enablePrayerTimeAlertsFor,
            offsetInMinutesForPrayer
        )
    }

    private fun getToDoDate(date: Date): ToDoDate {
        val calendar = GregorianCalendar()
        calendar.time = date
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = calendar.get(Calendar.MONTH)
        val year = calendar.get(Calendar.YEAR)
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK).toString()
        return ToDoDate(day, month, year, dayOfWeek)
    }

    suspend fun updateCategory(deletedCategory: String, newCategory: String) {
        mToDoDao.updateCategory(deletedCategory, newCategory)
    }

    suspend fun updateDeletedCategories(
        deletedCategories: List<String>,
        uncategorized: String
    ) {
        for (deletedCategory in deletedCategories) {
            mToDoDao.updateCategory(
                deletedCategory,
                uncategorized
            )
        }
    }


    /** Writes right away. Screens use [saveSettings], which keeps the order and respects a restore. */
    suspend fun updateAppSettings(settings: AppSettings) = mToDoDao.updateAppSettings(settings)

    fun getAppSettings() = mToDoDao.getAppSettings()

    suspend fun getAppSettingsValue(): AppSettings? = withContext(Dispatchers.IO) {
        mToDoDao.getAppSettingsValue()
    }

    suspend fun updateWidgetSettings(
        isShowHijriDateWidget: Boolean,
        isDisplayNextToDo: Boolean
    ) =
        mToDoDao.updateWidgetSettings(isShowHijriDateWidget, isDisplayNextToDo)

    suspend fun getGeocodingData(address: String, locale: String): Response<GeocodingData?> {
        return mGeocodingRestApi.getGeocodingData(address, locale)
    }

    companion object {
        @Volatile
        private var INSTANCE: SunnahAssistantRepository? = null

        @JvmStatic
        fun getInstance(context: Context): SunnahAssistantRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildRepository(context).also { INSTANCE = it }
            }

        private fun buildRepository(context: Context) =
            SunnahAssistantRepository(context.applicationContext)
    }
}
