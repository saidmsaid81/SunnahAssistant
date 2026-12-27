package com.thesunnahrevival.sunnahassistant.data.model.dto

import com.thesunnahrevival.sunnahassistant.utilities.BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID
import com.thesunnahrevival.sunnahassistant.utilities.EVENING_ADHKAAR_CHAPTER_ID
import com.thesunnahrevival.sunnahassistant.utilities.MORNING_ADHKAAR_CHAPTER_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_DAILY_HADITH_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SLEEPING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_KAHF_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_MULK_ID

private const val SURATUL_KAHF_PAGE = 293
private const val SURATUL_MULK_PAGE = 562

/** What a Sunnah habit is about, for those that can be read in the app. */
sealed interface HabitReading {

    data class QuranPage(val page: Int) : HabitReading

    /** Continues at the last read page. */
    data object LastReadQuranPage : HabitReading

    data class AdhkaarChapter(val chapterId: Int) : HabitReading

    data object DailyHadith : HabitReading

    companion object {

        /** Null if there is nothing to read for this to-do. */
        fun of(toDoId: Int): HabitReading? = when (toDoId) {
            READING_QURAN_ID -> LastReadQuranPage
            READING_SURATUL_KAHF_ID -> QuranPage(SURATUL_KAHF_PAGE)
            READING_SURATUL_MULK_ID -> QuranPage(SURATUL_MULK_PAGE)
            READING_MORNING_ADHKAAR_ID -> AdhkaarChapter(MORNING_ADHKAAR_CHAPTER_ID)
            READING_EVENING_ADHKAAR_ID -> AdhkaarChapter(EVENING_ADHKAAR_CHAPTER_ID)
            READING_SLEEPING_ADHKAAR_ID -> AdhkaarChapter(BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID)
            READING_DAILY_HADITH_ID -> DailyHadith
            else -> null
        }
    }
}
