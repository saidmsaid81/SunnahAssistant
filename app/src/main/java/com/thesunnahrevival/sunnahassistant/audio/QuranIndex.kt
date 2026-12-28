package com.thesunnahrevival.sunnahassistant.audio

import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah

/** The ayah with the [number] in the [surah]. */
data class AyahPosition(val surah: Surah, val number: Int)

/** Finds ayahs by their id, which counts from the first ayah of the Quran to the last. */
class QuranIndex(surahs: List<Surah>) {

    val surahs: List<Surah> = surahs.sortedBy { it.id }

    private val firstAyahIds: List<Int> =
        this.surahs.runningFold(1) { ayahId, surah -> ayahId + surah.verseCount }

    val lastAyahId: Int = firstAyahIds.last() - 1

    fun getSurah(surahId: Int): Surah = surahs[surahId - 1]

    fun getAyahId(surahId: Int, number: Int): Int = firstAyahIds[surahId - 1] + number - 1

    fun getAyahIds(surahId: Int): IntRange =
        firstAyahIds[surahId - 1] until firstAyahIds[surahId]

    fun getPosition(ayahId: Int): AyahPosition {
        val surah = surahs[firstAyahIds.indexOfLast { it <= ayahId }]
        return AyahPosition(surah, ayahId - firstAyahIds[surah.id - 1] + 1)
    }

    /** Al-Fatihah has the basmalah as its first ayah, and At-Tawbah has none. */
    fun opensWithBasmalah(ayahId: Int): Boolean {
        val position = getPosition(ayahId)
        return position.number == 1 && position.surah.id != AL_FATIHAH && position.surah.id != AT_TAWBAH
    }

    /** The ayahs of each surah that are in [plan]. */
    fun splitBySurah(plan: ListeningPlan): Map<Int, IntRange> = buildMap {
        surahs.forEach { surah ->
            val surahAyahs = getAyahIds(surah.id)
            plan.ranges.forEach { range ->
                val first = maxOf(range.first, surahAyahs.first)
                val last = minOf(range.last, surahAyahs.last)
                if (first <= last) put(surah.id, first..last)
            }
        }
    }

    private companion object {
        const val AL_FATIHAH = 1
        const val AT_TAWBAH = 9
    }
}
