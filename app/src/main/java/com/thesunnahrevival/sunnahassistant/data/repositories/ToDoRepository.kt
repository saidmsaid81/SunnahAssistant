package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.paging.PagingSource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.local.AppSettingsDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.local.ToDoDao
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.dto.PrayerTimeCalculator
import com.thesunnahrevival.sunnahassistant.data.model.dto.ToDoDate
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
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

    fun getMalformedToDos(): Flow<List<ToDo>>

    /** The templates that the user has added, so without the ones that are only suggested. */
    fun getAddedTemplateIds(): Flow<List<Int>>

    fun getTemplateToDoIdsFlow(): Flow<List<Int>>

    fun getIncompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo>

    fun getCompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo>

    fun getToDosOnDayValue(numberOfTheWeekDay: String, day: Int, month: Int, year: Int): List<ToDo>

    suspend fun getNextTimeForToDosForDay(
        offsetFromMidnight: Long,
        numberOfTheWeekDay: String,
        day: Int,
        month: Int,
        year: Int
    ): Long?

    suspend fun getNextScheduledToDosForDay(
        timeForToDos: Long,
        numberOfTheWeekDay: String,
        day: Int,
        month: Int,
        year: Int
    ): List<ToDo>

    suspend fun markAsComplete(id: Int)

    suspend fun disableReminder(id: Int)

    suspend fun disableAllAutomaticToDos()

    suspend fun updatePrayerDetails(oldPrayerDetails: ToDo, newPrayerDetails: ToDo)

    fun getPrayerTimesValue(day: Int, month: Int, year: Int, categoryName: String): List<ToDo>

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
        val (day, month, year, dayOfWeek) = getToDoDate(date.toDate())
        val excludedCategory = applicationContext.getString(R.string.prayer)
        return mToDoDao.thereToDosOnDay(excludedCategory, dayOfWeek.toString(), day, month, year)
    }

    override fun getToDoFlow(id: Int) = mToDoDao.getToDoFlow(id)

    override suspend fun getToDoById(id: Int) = mToDoDao.getToDoById(id)

    override fun getMalformedToDos() = mToDoDao.getMalformedToDos()

    override fun getAddedTemplateIds() = mToDoDao.getAddedTemplateIds()

    override fun getTemplateToDoIdsFlow() = mToDoDao.getTemplateToDoIdsFlow()

    override fun getIncompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo> {
        generatePrayerTimesInBackground(date)
        val (day, month, year, dayOfWeek) = getToDoDate(date.toDate())
        return mToDoDao.getIncompleteToDosOnDay(
            dayOfWeek.toString(), day, month, year, category, date.toString()
        )
    }

    override fun getCompleteToDosOnDay(date: LocalDate, category: String): PagingSource<Int, ToDo> {
        generatePrayerTimesInBackground(date)
        val (day, month, year, dayOfWeek) = getToDoDate(date.toDate())
        return mToDoDao.getCompleteToDosOnDay(
            dayOfWeek.toString(), day, month, year, category, date.toString()
        )
    }

    override fun getToDosOnDayValue(
        numberOfTheWeekDay: String,
        day: Int,
        month: Int,
        year: Int
    ): List<ToDo> {
        generatePrayerTimes(GregorianCalendar(year, month, day).time)
        return mToDoDao.getToDosOnDayValue(numberOfTheWeekDay, day, month, year)
    }

    override suspend fun getNextTimeForToDosForDay(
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

    override suspend fun getNextScheduledToDosForDay(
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

    override suspend fun markAsComplete(id: Int) {
        val toDo = mToDoDao.getToDoById(id) ?: return
        val completedDates = TreeSet(toDo.completedDates).apply { add(LocalDate.now().toString()) }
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

    override fun getPrayerTimesValue(day: Int, month: Int, year: Int, categoryName: String): List<ToDo> {
        generatePrayerTimes(GregorianCalendar(year, month, day).time)
        return mToDoDao.getPrayerTimesValue(day, month, year, categoryName)
    }

    /** The list updates by itself once they are saved. */
    private fun generatePrayerTimesInBackground(date: LocalDate) {
        CoroutineScope(Dispatchers.IO).launch { generatePrayerTimes(date.toDate()) }
    }

    private fun LocalDate.toDate(): Date = GregorianCalendar(year, month.ordinal, dayOfMonth).time

    private fun generatePrayerTimes(date: Date) {
        val settings = appSettingsDao.getSettingsValue()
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

    override suspend fun updatePrayerTimes(settings: AppSettings) {
        if (settings.formattedAddress.isNullOrBlank()) return
        if (!settings.isAutomaticPrayerAlertsEnabled) {
            mToDoDao.deleteAllPrayerTimes()
            return
        }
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

    override suspend fun updatePrayerNames(oldPrayerNames: Array<String>, newPrayerNames: Array<String>) {
        if (oldPrayerNames.size == newPrayerNames.size) {
            oldPrayerNames.forEachIndexed { index, oldPrayerName ->
                mToDoDao.updatePrayerNames(oldPrayerName, newPrayerNames[index])
            }
        }
    }

    override fun getSunriseTime(settings: AppSettings, date: LocalDate): Long? =
        createPrayerTimeCalculator(settings).getSunrise(date.dayOfMonth, date.month.ordinal, date.year)

    override fun getAdhanTimes(settings: AppSettings, date: LocalDate): AdhanTimes? =
        createPrayerTimeCalculator(settings).getAdhanTimes(date.dayOfMonth, date.month.ordinal, date.year)

    private fun createPrayerTimeCalculator(settings: AppSettings) =
        PrayerTimeCalculator(settings, prayerNames, prayerCategory)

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

    override suspend fun updateCategory(oldCategory: String, newCategory: String) =
        mToDoDao.updateCategory(oldCategory, newCategory)
}
