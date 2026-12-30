package com.thesunnahrevival.sunnahassistant.recitation

import kotlin.math.abs

/** One letter that was heard. [chances] says how surely it was that letter, or another one. */
data class HeardLetter(val letter: Char, val chances: Map<Char, Float>)

private val SIMILAR_LETTERS = listOf(
    "قك", "كط", "قط", "صس", "شس", "ثس", "ضد", "ضظ", "ظذ", "ظز", "ذز", "طت", "دت", "هح", "هخ", "هء", "حخ", "حء", "خء",
    "خغ", "عء"
)

internal fun soundsLike(first: Char, second: Char): Boolean = SIMILAR_LETTERS.any { first in it && second in it }

/** The letters of each word, as they are pronounced. Each line of [text] is an ayah, such as "112:1 قل هو له ءحد". */
class QuranLetters(text: String) {

    private val lines: Map<String, String> = text.lineSequence()
        .filter { it.isNotEmpty() }
        .associate { it.substringBefore(' ') to it.substringAfter(' ') }

    fun getLetters(word: QuranWord): String =
        lines["${word.surahId}:${word.ayahNumber}"]?.split(' ')?.getOrNull(word.number - 1).orEmpty()

    /** The word before in the same ayah. In the first one, the last word of the ayah before. */
    fun getPrevious(word: QuranWord): QuranWord? {
        if (word.number > 1) return word.copy(number = word.number - 1)
        return getLastWord(word.surahId, word.ayahNumber - 1)
    }

    /** Null when there is no such ayah. */
    fun getLastWord(surahId: Int, ayahNumber: Int): QuranWord? =
        lines["$surahId:$ayahNumber"]?.let { line -> QuranWord(surahId, ayahNumber, line.count { it == ' ' } + 1) }

    /** The word of the same surah that has these [letters], and is the closest to [word]. Short ones say too little. */
    fun findWord(word: QuranWord, letters: String): QuranWord? {
        if (letters.length < MIN_WORD_LETTERS || letters == getLetters(word)) return null
        return generateSequence(1) { it + 1 }
            .map { ayahNumber -> lines["${word.surahId}:$ayahNumber"]?.split(' ')?.indexOf(letters) }
            .takeWhile { it != null }
            .mapIndexedNotNull { index, found ->
                if (found == null || found < 0) null else QuranWord(word.surahId, index + 1, found + 1)
            }
            .minByOrNull { abs(it.ayahNumber - word.ayahNumber) }
    }

    /** The last one of the words that start with [first], and that have [letterCount] letters together. */
    fun findLastWord(first: QuranWord, letterCount: Int): QuranWord {
        var countBefore = 0
        var word = first
        while (true) {
            val count = countBefore + getLetters(word).length
            val next = getNext(word)
            if (count >= letterCount || next == null) {
                // The joined words can have a letter more or less.
                val isBeforeCloser = word != first && letterCount - countBefore < count - letterCount
                return if (isBeforeCloser) getPrevious(word) ?: word else word
            }
            countBefore = count
            word = next
        }
    }

    /** Null after the last word of the surah. */
    private fun getNext(word: QuranWord): QuranWord? =
        listOf(word.copy(number = word.number + 1), QuranWord(word.surahId, word.ayahNumber + 1, 1))
            .find { getLetters(it).isNotEmpty() }

    private companion object {
        const val MIN_WORD_LETTERS = 3
    }
}

/** A letter of [word] that was hardly heard. [heard] is null when it is not sure what was said instead. */
data class WrongLetter(val word: QuranWord, val expected: Char, val heard: Char?)

/** Finds letters that were replaced by one that sounds like it. Each start of the engine needs a new one. */
class LetterCheck(private val quran: QuranLetters) {

    private class ExpectedLetter(val word: QuranWord, val letter: Char)

    private val heardLetters = ArrayDeque<HeardLetter>()
    private var firstWord: QuranWord? = null
    private var lastWord: QuranWord? = null
    private val checkedWords = mutableSetOf<QuranWord>()

    /** The words from [first] to [last] were recited without a gap. */
    fun moveTo(first: QuranWord, last: QuranWord) {
        val previous = lastWord
        // The user recites these again.
        if (previous != null && last < previous) checkedWords.removeAll { it >= minOf(first, last) }
        firstWord = first
        lastWord = last
    }

    /** The last word is not checked before [isEnded], because the engine may still be in the middle of it. */
    fun hear(letters: List<HeardLetter>, isEnded: Boolean): List<WrongLetter> {
        heardLetters += letters
        while (heardLetters.size > KEPT_LETTERS) heardLetters.removeFirst()

        val last = lastWord ?: return emptyList()
        val words = getRecentWords(last)
        val newWords = words.filter { it !in checkedWords && (isEnded || it < last) }
        if (newWords.isEmpty()) return emptyList()
        checkedWords += newWords

        val expected = words.flatMap { word -> quran.getLetters(word).map { ExpectedLetter(word, it) } }
        val unheardCount = if (isEnded) 0 else quran.getLetters(last).length
        val pairs = pair(expected, heardLetters.toList(), unheardCount).groupBy { (letter, _) -> letter.word }
        return newWords.flatMap { word -> findWrongLetters(word, pairs[word].orEmpty()) }
    }

    private fun getRecentWords(last: QuranWord): List<QuranWord> {
        val first = firstWord ?: last
        return generateSequence(last, quran::getPrevious).takeWhile { it >= first }.take(RECENT_WORDS).toList().reversed()
    }

    private fun findWrongLetters(word: QuranWord, pairs: List<Pair<ExpectedLetter, HeardLetter>>): List<WrongLetter> {
        // Otherwise something else was said, and not this word with another letter.
        val isRecognised = pairs.size == quran.getLetters(word).length &&
            pairs.any { (expected, heard) -> expected.letter == heard.letter }
        if (!isRecognised) return emptyList()
        return pairs.mapNotNull { (expected, heard) -> findWrongLetter(expected, heard) }
    }

    private fun findWrongLetter(expected: ExpectedLetter, heard: HeardLetter): WrongLetter? {
        val expectedChance = heard.getChance(expected.letter)
        // Even when the engine takes it for a third letter, such as a hamzah.
        val swapped = getSwappedLetter(expected.letter)?.takeIf {
            heard.getChance(it) >= LIKELY_SWAPPED && heard.getChance(it) > SWAPPED_RATIO * expectedChance
        }
        val isWrong = soundsLike(expected.letter, heard.letter) &&
            expectedChance < HARDLY_HEARD && heard.getChance(heard.letter) >= CLEARLY_HEARD
        val wrongLetter = swapped ?: heard.letter.takeIf { isWrong } ?: return null
        return WrongLetter(expected.word, expected.letter, wrongLetter.takeIf { heard.getChance(it) >= SURELY_HEARD })
    }

    /** These two are told apart so well that even a faint sound says which one it was. */
    private fun getSwappedLetter(letter: Char): Char? = when (letter) {
        'ق' -> 'ك'
        'ك' -> 'ق'
        else -> null
    }

    private fun HeardLetter.getChance(letter: Char): Float = chances[letter] ?: 0f

    /**
     * Matches the letters in their order. What was heard before the first word does not matter. Up to [unheardCount] of
     * the last letters may still have to come.
     */
    private fun pair(
        expected: List<ExpectedLetter>,
        heard: List<HeardLetter>,
        unheardCount: Int
    ): List<Pair<ExpectedLetter, HeardLetter>> {
        val costs = Array(expected.size + 1) { FloatArray(heard.size + 1) }
        for (i in 1..expected.size) costs[i][0] = i.toFloat()
        fun replacing(i: Int, j: Int) = costs[i - 1][j - 1] + getCost(expected[i - 1].letter, heard[j - 1].letter)
        for (i in 1..expected.size) {
            // Letters after the last word belong to the next one, which the engine does not know yet.
            val addedCost = if (i == expected.size) LATER_LETTER_COST else 1f
            for (j in 1..heard.size) {
                costs[i][j] = minOf(replacing(i, j), costs[i - 1][j] + 1, costs[i][j - 1] + addedCost)
            }
        }
        val pairs = mutableListOf<Pair<ExpectedLetter, HeardLetter>>()
        var i = (expected.size downTo expected.size - unheardCount).minBy { costs[it][heard.size] }
        var j = heard.size
        while (i > 0 && j > 0) {
            when (costs[i][j]) {
                replacing(i, j) -> pairs += expected[--i] to heard[--j]
                costs[i - 1][j] + 1 -> i--
                else -> j--
            }
        }
        return pairs.reversed()
    }

    private fun getCost(expected: Char, heard: Char): Float = when {
        expected == heard -> 0f
        soundsLike(expected, heard) -> 0.7f
        else -> 1.3f
    }

    private companion object {
        /** Limits that separated the letters that were swapped on purpose from those that were right. */
        const val HARDLY_HEARD = 0.2f
        const val CLEARLY_HEARD = 0.5f
        const val SURELY_HEARD = 0.7f

        /** In 425 of these letters that were recited correctly, also with noise, no other letter came this close. */
        const val LIKELY_SWAPPED = 0.25f
        const val SWAPPED_RATIO = 3

        const val RECENT_WORDS = 8
        const val KEPT_LETTERS = 60
        const val LATER_LETTER_COST = 0.3f
    }
}
