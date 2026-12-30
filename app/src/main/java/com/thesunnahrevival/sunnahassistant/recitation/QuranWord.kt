package com.thesunnahrevival.sunnahassistant.recitation

/** The word with the [number] in an ayah. It counts from 1. */
data class QuranWord(val surahId: Int, val ayahNumber: Int, val number: Int) : Comparable<QuranWord> {

    override fun compareTo(other: QuranWord): Int =
        compareValuesBy(this, other, QuranWord::surahId, QuranWord::ayahNumber, QuranWord::number)

    fun isInSameAyahAs(other: QuranWord): Boolean =
        surahId == other.surahId && ayahNumber == other.ayahNumber
}

/** Ayahs of one surah that follow each other. */
data class RecitationPassage(val surahId: Int, val ayahs: IntRange) {

    val firstWord: QuranWord get() = QuranWord(surahId, ayahs.first, 1)

    operator fun contains(word: QuranWord): Boolean = word.surahId == surahId && word.ayahNumber in ayahs
}

/**
 * Two short words that are written as one in some places, such as "ma li". The app always counts them
 * as two, like the engine that follows the recitation.
 */
internal enum class WordSource(private val joinedWords: List<QuranWord>) {
    AYAH_TEXT(listOf(QuranWord(15, 7, 1), QuranWord(27, 20, 4), QuranWord(36, 22, 1))),
    WORD_RECORDINGS(listOf(QuranWord(2, 181, 3), QuranWord(8, 6, 4), QuranWord(13, 37, 8)));

    /** The number that [word] has in this source. */
    fun getNumber(word: QuranWord): Int {
        val isAfterJoined = joinedWords.any { it.isInSameAyahAs(word) && it.number < word.number }
        return if (isAfterJoined) word.number - 1 else word.number
    }
}
