package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.PrayerTimeCalculator
import com.thesunnahrevival.sunnahassistant.utilities.EXERCISE_ID
import com.thesunnahrevival.sunnahassistant.utilities.FASTING_MONDAYS_THURSDAYS_ID
import com.thesunnahrevival.sunnahassistant.utilities.PRAYING_DHUHA_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_DAILY_HADITH_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SLEEPING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_KAHF_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_MULK_ID
import com.thesunnahrevival.sunnahassistant.utilities.TAHAJJUD_ID
import com.thesunnahrevival.sunnahassistant.utilities.TemplateToDos
import com.thesunnahrevival.sunnahassistant.utilities.getPrayerTimes
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

const val NUDGE_DISMISSED_DATE_KEY = "nudge-dismissed-date"

class ToDoNudgeRepository private constructor(
    private val applicationContext: Context
) {

    companion object {
        @Volatile
        private var instance: ToDoNudgeRepository? = null

        fun getInstance(context: Context): ToDoNudgeRepository {
            return instance ?: synchronized(this) {
                instance ?: ToDoNudgeRepository(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    private val toDoRepository = ToDoRepository.getInstance(applicationContext)
    private val settingsRepository = SettingsRepository.getInstance(applicationContext)
    private val flagRepository = FlagRepository.getInstance(applicationContext)

    // Read every time, because the app's language can change while it runs.
    private val templateToDos
        get() = TemplateToDos().getTemplateToDos(applicationContext)

    fun getNudge(
        isPrayerAlertsEnabled: Boolean,
        hasLocation: Boolean
    ): Flow<Nudge?> {
        val templateToDoIdsFlow = toDoRepository.getTemplateToDoIdsFlow()
        val dismissedDateFlow = flagRepository.getLongFlagFlow(NUDGE_DISMISSED_DATE_KEY)

        return combine(templateToDoIdsFlow, dismissedDateFlow) { existingTemplateIds, dismissedDate ->
            val isDismissedToday = dismissedDate == today().toEpochDays()
            if (isDismissedToday) {
                null
            } else {
                buildNudge(isPrayerAlertsEnabled, hasLocation, existingTemplateIds)
            }
        }
    }

    private suspend fun buildNudge(
        isPrayerAlertsEnabled: Boolean,
        hasLocation: Boolean,
        existingTemplateIds: List<Int>
    ): Nudge? {
        if (!isPrayerAlertsEnabled || !hasLocation) {
            return Nudge(
                textResId = R.string.nudge_enable_prayer_alerts,
                actionType = NudgeActionType.NavigateToPrayerSettings
            )
        }

        val missingTemplates = templateToDos.filter { !existingTemplateIds.contains(it.key) }
        val appropriateTemplates = missingTemplates.filter {
            withContext(Dispatchers.IO) {
                isAppropriateTimeForTemplate(it.key)
            }
        }

        if (appropriateTemplates.isNotEmpty()) {
            val randomMissing = appropriateTemplates.entries.random()
            val templateName = randomMissing.value.second.name ?: return null
            return Nudge(
                textResId = R.string.nudge_add_template_todo,
                textArg = templateName,
                actionType = NudgeActionType.NavigateToToDoDetails,
                toDoId = randomMissing.key
            )
        }

        return null
    }

    private suspend fun isAppropriateTimeForTemplate(templateId: Int): Boolean {
        return when (templateId) {
            PRAYING_DHUHA_ID -> isDhuhaTime()
            READING_MORNING_ADHKAAR_ID -> isFajrToSunrise()
            READING_EVENING_ADHKAAR_ID -> isEveningAdhkaarTime(applicationContext, toDoRepository)
            TAHAJJUD_ID, READING_SURATUL_MULK_ID, READING_SLEEPING_ADHKAAR_ID ->
                isNightTime(applicationContext, toDoRepository)
            READING_SURATUL_KAHF_ID -> isSuratulKahfTime(applicationContext, toDoRepository)
            FASTING_MONDAYS_THURSDAYS_ID -> isSundayOrWednesday()
            READING_QURAN_ID, READING_DAILY_HADITH_ID, READING_ID, EXERCISE_ID -> true
            else -> false
        }
    }

    private suspend fun isDhuhaTime(): Boolean {
        val sunrise = getSunrise() ?: return false
        val dhuhrTime = getPrayerTimes(applicationContext, toDoRepository)
            .getPrayerTime(DHUHR_INDEX) ?: return false
        return Clock.System.now() in (sunrise + 20.minutes)..(dhuhrTime - 20.minutes)
    }

    private suspend fun isFajrToSunrise(): Boolean {
        val sunrise = getSunrise() ?: return false
        return isMorningAdhkaarTime(applicationContext, toDoRepository, sunrise)
    }

    private fun isSundayOrWednesday(): Boolean {
        val day = today().dayOfWeek
        return day == DayOfWeek.SUNDAY || day == DayOfWeek.WEDNESDAY
    }

    private suspend fun getPrayerTimesCalculator(): PrayerTimeCalculator? {
        val settings = settingsRepository.getSettings() ?: return null
        return PrayerTimeCalculator(
            settings = settings,
            prayerNames = applicationContext.resources.getStringArray(R.array.categories),
            categoryName = applicationContext.resources.getStringArray(R.array.categories)[2]
        )
    }

    private suspend fun getSunrise(): Instant? {
        val prayerTimeCalculator = getPrayerTimesCalculator() ?: return null

        return prayerTimeCalculator.getSunrise(today())?.let(Instant::fromEpochMilliseconds)
    }

    suspend fun dismissNudgesForToday() {
        flagRepository.setFlag(NUDGE_DISMISSED_DATE_KEY, today().toEpochDays())
    }

    data class Nudge(
        val textResId: Int,
        val textArg: String? = null,
        val actionType: NudgeActionType,
        val toDoId: Int? = null
    )

    sealed class NudgeActionType {
        data object NavigateToPrayerSettings : NudgeActionType()
        data object NavigateToToDoDetails : NudgeActionType()
    }
}
