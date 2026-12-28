package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import kotlinx.datetime.DayOfWeek
import java.util.TreeSet




class TemplateToDos {
    /**
     * @return [MutableMap] of template to-dos where the key is the id of the [ToDo] and the value is a [Pair]
     * of the icon id ([Int]) and the [ToDo]
     */
    fun getTemplateToDos(context: Context): MutableMap<Int, Pair<Int, ToDo>> {
        val sunnah = context.resources.getStringArray(R.array.categories)[1]
        val uncategorized = context.resources.getStringArray(R.array.categories)[0]
        val toDoMap = mutableMapOf<Int, Pair<Int, ToDo>>()

        toDoMap[PRAYING_DHUHA_ID] = Pair(
            R.drawable.ic_dhuha,
            createReminder(
                name = context.getString(R.string.dhuha_prayer),
                frequency = Frequency.Daily,
                category = sunnah,
                id = PRAYING_DHUHA_ID,
                predefinedReminderInfo = context.getString(R.string.read_more_on_dhuha_prayer),
                predefinedReminderLink = context.getString(R.string.dhuha_link)
            )
        )


        toDoMap[READING_MORNING_ADHKAAR_ID] = Pair(
            R.drawable.ic_dua,
            createReminder(
                id = READING_MORNING_ADHKAAR_ID,
                name = context.getString(R.string.morning_adhkaar),
                category = sunnah,
                frequency = Frequency.Daily,
                predefinedReminderInfo = context.getString(R.string.tap_here_to_read_more_on_morning_adhkaar),
                predefinedReminderLink = context.getString(R.string.adhkar_link)
            )
        )


        toDoMap[READING_EVENING_ADHKAAR_ID] = Pair(
            R.drawable.ic_dua,
            createReminder(
                id = READING_EVENING_ADHKAAR_ID,
                name = context.getString(R.string.evening_adhkaar),
                category = sunnah,
                frequency = Frequency.Daily,
                predefinedReminderInfo = context.getString(R.string.tap_here_to_read_more_on_evening_adhkaar),
                predefinedReminderLink = context.getString(R.string.adhkar_link)
            )
        )


        toDoMap[TAHAJJUD_ID] = Pair(
            R.drawable.ic_tahajjud,
            createReminder(
                id = TAHAJJUD_ID,
                name = context.getString(R.string.tahajjud),
                category = sunnah,
                frequency = Frequency.Daily,
                predefinedReminderInfo = context.getString(R.string.read_more_on_tahajjud_prayer),
                predefinedReminderLink = context.getString(R.string.tahajjud_link)
            )
        )


        toDoMap[READING_QURAN_ID] = Pair(
            R.drawable.ic_quran,
            createReminder(
                id = READING_QURAN_ID,
                name = context.getString(R.string.reading_the_quran),
                category = sunnah,
                frequency = Frequency.Daily,
                predefinedReminderInfo = context.getString(R.string.tap_here_to_read_more_on_quran),
                predefinedReminderLink = context.getString(R.string.quran_link)
            )
        )

        var listOfDays = TreeSet<Int>()
        listOfDays.add(DayOfWeek.FRIDAY.toDoDay)
        toDoMap[READING_SURATUL_KAHF_ID] = Pair(
            R.drawable.ic_quran,
            createReminder(
                id = READING_SURATUL_KAHF_ID,
                name = context.getString(R.string.reading_suratul_kahf),
                category = sunnah,
                frequency = Frequency.Weekly,
                customScheduleList = listOfDays,
                predefinedReminderInfo = context.getString(R.string.read_more_on_suratul_kahf),
                predefinedReminderLink = context.getString(R.string.kahf_link)
            )
        )


        listOfDays = TreeSet<Int>()
        listOfDays.add(DayOfWeek.SUNDAY.toDoDay)
        listOfDays.add(DayOfWeek.WEDNESDAY.toDoDay)
        toDoMap[FASTING_MONDAYS_THURSDAYS_ID] = Pair(
            R.drawable.ic_fasting,
            createReminder(
                id = FASTING_MONDAYS_THURSDAYS_ID,
                name = context.getString(R.string.fasting_on_monday_and_thursday),
                category = sunnah,
                frequency = Frequency.Weekly,
                customScheduleList = listOfDays,
                predefinedReminderInfo = context.getString(R.string.read_more_on_fasting_mondays_and_thursdays),
                predefinedReminderLink = context.getString(R.string.fasting_link)
            )
        )

        toDoMap[READING_SURATUL_MULK_ID] = Pair(
            R.drawable.ic_quran,
            createReminder(
                id = READING_SURATUL_MULK_ID,
                name = context.getString(R.string.reading_suratul_mulk),
                category = sunnah,
                frequency = Frequency.Daily,
                predefinedReminderInfo = context.getString(R.string.read_more_on_suratul_mulk),
                predefinedReminderLink = context.getString(R.string.mulk_link)
            )
        )

        toDoMap[READING_ID] = Pair(
            R.drawable.ic_read,
            createReminder(
                id = READING_ID,
                name = context.getString(R.string.reading),
                category = uncategorized,
                frequency = Frequency.Daily
            )
        )

        toDoMap[READING_SLEEPING_ADHKAAR_ID] = Pair(
            R.drawable.ic_sleep,
            createReminder(
                id = READING_SLEEPING_ADHKAAR_ID,
                name = context.getString(R.string.sleeping),
                category = uncategorized,
                frequency = Frequency.Daily
            )
        )
        toDoMap[EXERCISE_ID] = Pair(
            R.drawable.ic_exercise,
            createReminder(
                id = EXERCISE_ID,
                name = context.getString(R.string.exercising),
                category = uncategorized,
                frequency = Frequency.Daily
            )
        )
        toDoMap[PILL_ID] = Pair(
            R.drawable.ic_pill_reminder,
            createReminder(
                id = PILL_ID,
                name = context.getString(R.string.pill),
                category = uncategorized,
                frequency = Frequency.Daily
            )
        )
        toDoMap[DRINK_WATER_ID] = Pair(
            R.drawable.ic_water,
            createReminder(
                id = DRINK_WATER_ID,
                name = context.getString(R.string.drink_water),
                category = uncategorized,
                frequency = Frequency.Daily
            )
        )
        toDoMap[READING_DAILY_HADITH_ID] = Pair(
            R.drawable.ic_read,
            createReminder(
                id = READING_DAILY_HADITH_ID,
                name = context.getString(R.string.reading_daily_hadith),
                category = sunnah,
                frequency = Frequency.Daily
            )
        )
        return toDoMap
    }

    private fun createReminder(
        name: String,
        frequency: Frequency,
        category: String,
        customScheduleList: TreeSet<Int> = TreeSet(),
        id: Int = 0,
        predefinedReminderInfo: String = "",
        predefinedReminderLink: String = ""
    ): ToDo {
        val day = if (frequency == Frequency.Daily) 0 else -1
        return ToDo(
            name = name, predefinedToDoInfo = predefinedReminderInfo,
            predefinedToDoLink = predefinedReminderLink,
            category = category, frequency = frequency, isReminderEnabled = false,
            id = id, customScheduleDays = customScheduleList, day = day, month = 12, year = 0
        )
    }
}