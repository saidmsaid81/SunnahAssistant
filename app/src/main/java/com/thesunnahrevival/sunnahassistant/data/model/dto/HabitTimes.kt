package com.thesunnahrevival.sunnahassistant.data.model.dto

import com.thesunnahrevival.sunnahassistant.utilities.PRAYING_DHUHA_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_DAILY_HADITH_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_KAHF_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_MULK_ID
import kotlinx.datetime.LocalTime

private const val MINUTES_IN_DAY = 24 * 60
private const val ROUND_TO_MINUTES = 5

/** The templates in the list of Sunnah habits, in the order in which they are shown. */
val HABIT_TEMPLATE_IDS = listOf(
    READING_MORNING_ADHKAAR_ID,
    READING_QURAN_ID,
    PRAYING_DHUHA_ID,
    READING_EVENING_ADHKAAR_ID,
    READING_SURATUL_KAHF_ID,
    READING_SURATUL_MULK_ID,
    READING_DAILY_HADITH_ID
)

/**
 * A time for every habit by its template id, going by [prayerTimes], which start with Fajr. Dhuha
 * has none on a day when the usual time for it is not between Fajr and Dhuhr.
 */
fun getSuggestedHabitTimes(prayerTimes: List<LocalTime>): Map<Int, LocalTime> {
    val (fajr, dhuhr, asr, _, isha) = prayerTimes
    val dhuha = LocalTime(8, 0)
    return buildMap {
        put(READING_MORNING_ADHKAAR_ID, fajr.plusMinutesRoundedUp(25))
        put(READING_QURAN_ID, fajr.plusMinutesRoundedUp(30))
        if (dhuha in fajr..dhuhr) put(PRAYING_DHUHA_ID, dhuha)
        put(READING_EVENING_ADHKAAR_ID, asr.plusMinutesRoundedUp(25))
        put(READING_SURATUL_KAHF_ID, fajr.plusMinutesRoundedUp(45))
        put(READING_SURATUL_MULK_ID, isha.plusMinutesRoundedUp(30))
        put(READING_DAILY_HADITH_ID, LocalTime(20, 0))
    }
}

/** Ends on a multiple of five minutes, so 5:34 plus 25 is 6:00. */
private fun LocalTime.plusMinutesRoundedUp(minutes: Int): LocalTime {
    val exact = hour * 60 + minute + minutes
    val rounded = (exact + ROUND_TO_MINUTES - 1) / ROUND_TO_MINUTES * ROUND_TO_MINUTES % MINUTES_IN_DAY
    return LocalTime(rounded / 60, rounded % 60)
}
