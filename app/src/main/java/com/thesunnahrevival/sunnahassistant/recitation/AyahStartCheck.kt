package com.thesunnahrevival.sunnahassistant.recitation

/**
 * When the user goes to another place, the engine first takes what it hears for the next ayah, for up to four
 * words. This compares the letters that were heard with those of the words, at the start of each ayah and where
 * the user goes back. After [end] nothing more is recited. Each start of the engine needs a new one.
 */
class AyahStartCheck(private val quran: QuranLetters, private val end: QuranWord) {

    private val heardLetters = mutableListOf<HeardLetter>()

    /** How many of [heardLetters] there were when the engine heard the last word. */
    private var countAtLastWord = 0
    private var lastClearWord: QuranWord? = null
    private var lastWord: QuranWord? = null

    /** From this word on, it is not clear that the user recites what the engine hears. Null when all is clear. */
    var unclearFrom: QuranWord? = null
        private set

    /** The engine heard the words from [first] to [last]. */
    fun moveTo(first: QuranWord, last: QuranWord) {
        if (unclearFrom == null) {
            // The letters of a word can come just before the engine hears it.
            forgetLetters(countAtLastWord - 1)
        }
        countAtLastWord = heardLetters.size
        lastWord = last
        unclearFrom = findStart(first, last)
        check()
    }

    /** Returns whether it is clear now, and was not before. */
    fun hear(letters: List<HeardLetter>): Boolean {
        heardLetters += letters
        forgetLetters(heardLetters.size - KEPT_LETTERS)
        val wasUnclear = unclearFrom != null
        check()
        return wasUnclear && unclearFrom == null
    }

    /** The last words that the engine heard do not matter anymore. */
    fun losePlace() {
        lastWord = null
        unclearFrom = null
    }

    private fun forgetLetters(count: Int) {
        if (count <= 0) return
        heardLetters.subList(0, count).clear()
        countAtLastWord = maxOf(0, countAtLastWord - count)
    }

    /** What has to be checked, or null when the user simply goes on in the same ayah. */
    private fun findStart(first: QuranWord, last: QuranWord): QuranWord? {
        val previous = lastClearWord
        return when {
            previous != null && last < previous ->
                unclearFrom?.takeIf { it <= last } ?: getWordsUntil(last, first).take(WORDS_AFTER_GOING_BACK).last()
            previous != null && last.isInSameAyahAs(previous) -> null
            else -> maxOf(first, unclearFrom?.takeIf { it <= last } ?: last.copy(number = 1))
        }
    }

    private fun check() {
        val last = lastWord ?: return
        val start = unclearFrom
        if (start == null || isClear(start, last)) {
            unclearFrom = null
            lastClearWord = last
        }
    }

    private fun isClear(start: QuranWord, last: QuranWord): Boolean {
        val wordCount = getWordsUntil(last, start).count()
        val isBack = lastClearWord.let { it != null && last < it }
        val neededWords = when {
            isBack -> WORDS_AFTER_GOING_BACK
            last == end -> 1
            else -> WORDS_AT_START
        }
        return when {
            wordCount < neededWords -> false
            // The engine has never been wrong for so long. The user may pronounce it differently.
            wordCount > MAX_UNCLEAR_WORDS -> true
            else -> {
                val letters = getWordsUntil(last, start).toList().reversed().joinToString("", transform = quran::getLetters)
                getDifference(letters) <= MAX_DIFFERENCE
            }
        }
    }

    /** From [last] back to [first]. */
    private fun getWordsUntil(last: QuranWord, first: QuranWord): Sequence<QuranWord> =
        generateSequence(last, quran::getPrevious).takeWhile { it >= first }

    /**
     * The share of the [letters] that was not heard, in their order. What was heard before the first or after
     * the last one does not matter.
     */
    private fun getDifference(letters: String): Float {
        if (letters.isEmpty()) return 0f
        var costs = FloatArray(heardLetters.size + 1)
        letters.forEachIndexed { index, letter ->
            val previousCosts = costs
            val addedCost = if (index == letters.lastIndex) 0f else 1f
            costs = FloatArray(previousCosts.size)
            costs[0] = index + 1f
            heardLetters.forEachIndexed { i, heard ->
                costs[i + 1] = minOf(previousCosts[i] + getCost(letter, heard), previousCosts[i + 1] + 1, costs[i] + addedCost)
            }
        }
        return costs.min() / letters.length
    }

    private fun getCost(expected: Char, heard: HeardLetter): Float {
        if (expected == heard.letter) return 0f
        val cost = 1 - (heard.chances[expected] ?: 0f)
        return if (soundsLike(expected, heard.letter)) minOf(cost, SIMILAR_LETTER_COST) else cost
    }

    private companion object {
        /** The first word alone is often the start of other ayahs too. */
        const val WORDS_AT_START = 2
        const val WORDS_AFTER_GOING_BACK = 3
        const val MAX_UNCLEAR_WORDS = 5
        const val KEPT_LETTERS = 100

        /** In real recitations it was below 0.2 at the right place, and above 0.4 at a wrong one. */
        const val MAX_DIFFERENCE = 0.3f
        const val SIMILAR_LETTER_COST = 0.5f
    }
}
