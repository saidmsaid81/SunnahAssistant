package com.thesunnahrevival.sunnahassistant.recitation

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
        val pairs = pair(expected, heardLetters.toList()).groupBy { (letter, _) -> letter.word }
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
        return pairs.mapNotNull { (expected, heard) ->
            val expectedChance = heard.chances[expected.letter] ?: 0f
            val heardChance = heard.chances[heard.letter] ?: 0f
            val isWrong = soundsLike(expected.letter, heard.letter) &&
                expectedChance < HARDLY_HEARD && heardChance >= CLEARLY_HEARD
            if (isWrong) WrongLetter(word, expected.letter, heard.letter.takeIf { heardChance >= SURELY_HEARD }) else null
        }
    }

    /** Matches the letters in their order. What was heard before the first word does not matter. */
    private fun pair(expected: List<ExpectedLetter>, heard: List<HeardLetter>): List<Pair<ExpectedLetter, HeardLetter>> {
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
        var i = expected.size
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

        const val RECENT_WORDS = 8
        const val KEPT_LETTERS = 60
        const val LATER_LETTER_COST = 0.3f
    }
}
