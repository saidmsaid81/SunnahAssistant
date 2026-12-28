package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import androidx.annotation.StringRes
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.FASTING_MONDAYS_THURSDAYS_ID
import com.thesunnahrevival.sunnahassistant.utilities.PRAYING_DHUHA_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_KAHF_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_MULK_ID
import com.thesunnahrevival.sunnahassistant.utilities.TAHAJJUD_ID

data class SunnahFact(@StringRes val label: Int, @StringRes val text: Int)

/** Why a Sunnah habit matters, in short. The [link] is to the full article. */
enum class SunnahSummary(
    @StringRes val text: Int,
    @StringRes val source: Int,
    @StringRes val link: Int,
    val facts: List<SunnahFact> = emptyList(),
    val isVerse: Boolean = false
) {
    DHUHA(
        text = R.string.dhuha_summary,
        source = R.string.dhuha_source,
        link = R.string.dhuha_link,
        facts = listOf(
            SunnahFact(R.string.fact_when, R.string.dhuha_when),
            SunnahFact(R.string.fact_best_time, R.string.dhuha_best_time),
            SunnahFact(R.string.fact_rakahs, R.string.dhuha_rakahs)
        )
    ),
    TAHAJJUD(
        text = R.string.tahajjud_summary,
        source = R.string.tahajjud_source,
        link = R.string.tahajjud_link,
        facts = listOf(
            SunnahFact(R.string.fact_when, R.string.tahajjud_when),
            SunnahFact(R.string.fact_best_time, R.string.tahajjud_best_time),
            SunnahFact(R.string.fact_rakahs, R.string.tahajjud_rakahs),
            SunnahFact(R.string.fact_tip, R.string.tahajjud_tip)
        ),
        isVerse = true
    ),
    FASTING(
        text = R.string.fasting_summary,
        source = R.string.fasting_source,
        link = R.string.fasting_link,
        facts = listOf(
            SunnahFact(R.string.fact_why_monday, R.string.fasting_why_monday),
            SunnahFact(R.string.fact_his_habit, R.string.fasting_his_habit)
        )
    ),
    MULK(
        text = R.string.mulk_summary,
        source = R.string.mulk_source,
        link = R.string.mulk_link,
        facts = listOf(
            SunnahFact(R.string.fact_protection, R.string.mulk_protection),
            SunnahFact(R.string.fact_before_sleep, R.string.mulk_before_sleep)
        )
    ),
    MORNING_ADHKAR(
        text = R.string.morning_adhkar_summary,
        source = R.string.adhkar_source,
        link = R.string.adhkar_link,
        facts = listOf(SunnahFact(R.string.fact_when, R.string.morning_adhkar_when)),
        isVerse = true
    ),
    EVENING_ADHKAR(
        text = R.string.evening_adhkar_summary,
        source = R.string.adhkar_source,
        link = R.string.adhkar_link,
        facts = listOf(SunnahFact(R.string.fact_when, R.string.evening_adhkar_when)),
        isVerse = true
    ),
    KAHF(R.string.kahf_summary, R.string.kahf_source, R.string.kahf_link),
    QURAN(R.string.quran_summary, R.string.quran_source, R.string.quran_link);

    companion object {

        /** Null if the to-do is not one of the habits that have a summary. */
        fun of(toDoId: Int): SunnahSummary? = when (toDoId) {
            PRAYING_DHUHA_ID -> DHUHA
            TAHAJJUD_ID -> TAHAJJUD
            FASTING_MONDAYS_THURSDAYS_ID -> FASTING
            READING_SURATUL_MULK_ID -> MULK
            READING_MORNING_ADHKAAR_ID -> MORNING_ADHKAR
            READING_EVENING_ADHKAAR_ID -> EVENING_ADHKAR
            READING_SURATUL_KAHF_ID -> KAHF
            READING_QURAN_ID -> QURAN
            else -> null
        }
    }
}
