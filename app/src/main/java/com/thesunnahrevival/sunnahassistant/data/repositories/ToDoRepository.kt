package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.paging.PagingSource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.local.AppSettingsDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.local.ToDoDao
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.dto.PrayerTimeCalculator
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.startOfDay
import com.thesunnahrevival.sunnahassistant.utilities.toDoDay
import com.thesunnahrevival.sunnahassistant.utilities.toDoMonth
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import java.util.TreeSet

/** Everything that reads or changes to-dos shares this one instance. */
interface ToDoRepository {

    suspend fun insertToDo(toDo: ToDo)

    suspend fun updateToDo(toDo: ToDo)

    suspend fun deleteToDo(toDo: ToDo)

    suspend fun deleteListOfToDos(toDos: List<ToDo>)

    /** Prayers and suggestions do not count. */
    fun areThereToDosOnDay(date: LocalDate): Boolean

    /** Emits null while there is no such to-do. */
    fun getToDoFlow(id: Int): Flow<ToDo?>

    suspend fun getToDoById(id: Int): ToDo?

    suspend fun hasReminders(): Boolean

    /** Emits null while there is no such to-do. */
    fun getOneTimeToDoFlow(name: String, date: LocalDate): Flow<ToDo?>

    fun getMalformedToDos(): Flow<List<ToDo>>

    /** The templates that the user has added, so without the ones that are only suggested. */
    fun getAddedTemplateIds(): Flow<List<Int>>

    fun getTemplateToDoIdsFlow(): Flow<List<Int>>

    fun getIncompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo>

    fun getCompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo>

    fun getToDosOnDayValue(date: LocalDate): List<ToDo>

    suspend fun getNextTimeForToDosForDay(offsetFromMidnight: Long, date: LocalDate): Long?

    suspend fun getNextScheduledToDosForDay(timeForToDos: Long, date: LocalDate): List<ToDo>

    /** For [date] only. */
    suspend fun setComplete(id: Int, date: LocalDate, isComplete: Boolean)

    suspend fun disableReminder(id: Int)

    suspend fun disableAllAutomaticToDos()

    suspend fun updatePrayerDetails(oldPrayerDetails: ToDo, newPrayerDetails: ToDo)

    fun getPrayerTimesValue(date: LocalDate, categoryName: String): List<ToDo>

    suspend fun updatePrayerNames(oldPrayerNames: Array<String>, newPrayerNames: Array<String>)

    suspend fun updateCategory(oldCategory: String, newCategory: String)

    companion object {
        @Volatile
        private var instance: DefaultToDoRepository? = null

        @JvmStatic
        fun getInstance(context: Context): ToDoRepository = getDefaultInstance(context)

        /** Belongs to the same instance as [getInstance]. */
        fun getPrayerTimesRepository(context: Context): PrayerTimesRepository =
            getDefaultInstance(context)

        private fun getDefaultInstance(context: Context): DefaultToDoRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultToDoRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultToDoRepository(
    private val applicationContext: Context
) : ToDoRepository, PrayerTimesRepository {
    private val mToDoDao: ToDoDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).toDoDao()

    private val appSettingsDao: AppSettingsDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).appSettingsDao()

    // Read every time, because the app's language can change while it runs.
    private val prayerNames: Array<String>
        get() = applicationContext.resources.getStringArray(R.array.prayer_names)
    private val prayerCategory: String
        get() = applicationContext.resources.getStringArray(R.array.categories)[2]

    override suspend fun insertToDo(toDo: ToDo) {
        mToDoDao.insertToDo(toDo)
    }

    override suspend fun updateToDo(toDo: ToDo) = mToDoDao.updateToDo(toDo)

    override suspend fun deleteToDo(toDo: ToDo) = mToDoDao.deleteToDo(toDo)

    override suspend fun deleteListOfToDos(toDos: List<ToDo>) = mToDoDao.deleteListOfToDos(toDos)

    override fun areThereToDosOnDay(date: LocalDate): Boolean {
        val excludedCategory = applicationContext.getString(R.string.prayer)
        return mToDoDao.thereToDosOnDay(
            excludedCategory, date.weekDayNumber, date.day, date.toDoMonth, date.year
        )
    }

    override fun getToDoFlow(id: Int) = mToDoDao.getToDoFlow(id)

    override suspend fun getToDoById(id: Int) = mToDoDao.getToDoById(id)

    override suspend fun hasReminders() = mToDoDao.hasReminders()

    override fun getOneTimeToDoFlow(name: String, date: LocalDate) =
        mToDoDao.getOneTimeToDoFlow(name, date.day, date.toDoMonth, date.year)

    override fun getMalformedToDos() = mToDoDao.getMalformedToDos()

    override fun getAddedTemplateIds() = mToDoDao.getAddedTemplateIds()

    override fun getTemplateToDoIdsFlow() = mToDoDao.getTemplateToDoIdsFlow()

    override fun getIncompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo> {
        generatePrayerTimesInBackground(date)
        return mToDoDao.getIncompleteToDosOnDay(
            date.weekDayNumber, date.day, date.toDoMonth, date.year, category, date.toString()
        )
    }

    override fun getCompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo> {
        generatePrayerTimesInBackground(date)
        return mToDoDao.getCompleteToDosOnDay(
            date.weekDayNumber, date.day, date.toDoMonth, date.year, category, date.toString()
        )
    }

    override fun getToDosOnDayValue(date: LocalDate): List<ToDo> {
        generatePrayerTimes(date)
        return mToDoDao.getToDosOnDayValue(date.weekDayNumber, date.day, date.toDoMonth, date.year)
    }

    override suspend fun getNextTimeForToDosForDay(
        offsetFromMidnight: Long,
        date: LocalDate
    ): Long? {
        generatePrayerTimes(date)
        return mToDoDao.getNextTimeForToDoForDay(
            offsetFromMidnight, date.weekDayNumber, date.day, date.toDoMonth, date.year
        )
    }

    override suspend fun getNextScheduledToDosForDay(
        timeForToDos: Long,
        date: LocalDate
    ) = mToDoDao.getNextScheduledToDosForDay(
        timeForToDos, date.weekDayNumber, date.day, date.toDoMonth, date.year
    )

    override suspend fun setComplete(id: Int, date: LocalDate, isComplete: Boolean) {
        val toDo = mToDoDao.getToDoById(id) ?: return
        val completedDates = TreeSet(toDo.completedDates).apply {
            if (isComplete) add(date.toString()) else remove(date.toString())
        }
        updateToDo(toDo.copy(completedDates = completedDates))
    }

    override suspend fun disableReminder(id: Int) = mToDoDao.disableReminder(id)

    override suspend fun disableAllAutomaticToDos() = mToDoDao.disableAllAutomaticToDos()

    override suspend fun updatePrayerDetails(oldPrayerDetails: ToDo, newPrayerDetails: ToDo) {
        mToDoDao.updatePrayerTimeDetails(
            newPrayerDetails.additionalInfo,
            newPrayerDetails.offsetInMinutes,
            newPrayerDetails.isReminderEnabled,
            newPrayerDetails.completedDates,
            oldPrayerDetails.id
        )
    }

    override fun getPrayerTimesValue(date: LocalDate, categoryName: String): List<ToDo> {
        generatePrayerTimes(date)
        return mToDoDao.getPrayerTimesValue(date.day, date.toDoMonth, date.year, categoryName)
    }

    /** The list updates by itself once they are saved. */
    private fun generatePrayerTimesInBackground(date: LocalDate) {
        CoroutineScope(Dispatchers.IO).launch { generatePrayerTimes(date) }
    }

    private fun generatePrayerTimes(date: LocalDate) {
        val settings = appSettingsDao.getSettingsValue()
        if (settings != null && settings.isAutomaticPrayerAlertsEnabled && settings.formattedAddress?.isNotBlank() == true) {
            val therePrayerToDosOnDay =
                mToDoDao.therePrayerToDosOnDay(
                    prayerCategory, date.day, date.toDoMonth, date.year
                )
            if (!therePrayerToDosOnDay && date.startOfDay() > settings.generatePrayerToDosAfter) {
                mToDoDao.insertToDosList(getPrayerToDos(settings, date))
            }
        }
    }

    override suspend fun updatePrayerTimes(settings: AppSettings) {
        if (settings.formattedAddress.isNullOrBlank()) return
        if (!settings.isAutomaticPrayerAlertsEnabled) {
            mToDoDao.deleteAllPrayerTimes()
            return
        }
        val todayDate = today()
        val upcomingPrayerDatesList = mToDoDao.getUpcomingPrayerDates(
            todayDate.day, todayDate.toDoMonth, todayDate.year
        )

        for (upcomingPrayerDate in upcomingPrayerDatesList) {
            val date = with(upcomingPrayerDate) { LocalDate(year, month + 1, day) }
            for (prayerReminder in getPrayerToDos(settings, date)) {
                mToDoDao.updateGeneratedPrayerTime(
                    prayerReminder.id,
                    prayerReminder.timeInSeconds,
                    prayerReminder.isReminderEnabled,
                    prayerReminder.offsetInMinutes
                )
            }
        }
    }

    override suspend fun updatePrayerNames(oldPrayerNames: Array<String>, newPrayerNames: Array<String>) {
        if (oldPrayerNames.size == newPrayerNames.size) {
            oldPrayerNames.forEachIndexed { index, oldPrayerName ->
                mToDoDao.updatePrayerNames(oldPrayerName, newPrayerNames[index])
            }
        }
    }

    override fun getSunriseTime(settings: AppSettings, date: LocalDate): Long? =
        createPrayerTimeCalculator(settings).getSunrise(date)?.toEpochMilliseconds()

    override fun getAdhanTimes(settings: AppSettings, date: LocalDate): AdhanTimes? =
        createPrayerTimeCalculator(settings).getAdhanTimes(date)

    private fun createPrayerTimeCalculator(settings: AppSettings) =
        PrayerTimeCalculator(settings, prayerNames, prayerCategory)

    private fun getPrayerToDos(settings: AppSettings, date: LocalDate): List<ToDo> =
        createPrayerTimeCalculator(settings).getPrayerTimeToDos(
            date, settings.enablePrayerTimeAlertsFor, settings.prayerTimeOffsetsInMinutes
        )

    private val LocalDate.weekDayNumber: String
        get() = dayOfWeek.toDoDay.toString()

    override suspend fun updateCategory(oldCategory: String, newCategory: String) =
        mToDoDao.updateCategory(oldCategory, newCategory)
}
