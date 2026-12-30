package com.thesunnahrevival.sunnahassistant.recitation

/** What was heard instead of what is written, when it can be said in a few words. */
sealed interface SoundDifference {

    /** The user said another word of the surah. */
    data class Word(val heard: QuranWord) : SoundDifference

    data class Letter(val expected: Char, val heard: Char) : SoundDifference

    /** It is not sure what was heard instead. */
    data class UnclearLetter(val expected: Char) : SoundDifference

    data class Haraka(val expected: ShortVowel, val heard: ShortVowel) : SoundDifference

    /** A long vowel was heard as the short one, or the other way round. */
    data class VowelLength(val isLongExpected: Boolean) : SoundDifference
}

enum class ShortVowel { FATHA, KASRA, DAMMA }

private val SHORT_VOWELS = mapOf('a' to ShortVowel.FATHA, 'i' to ShortVowel.KASRA, 'u' to ShortVowel.DAMMA)

/** The long vowels, with the letter that they are written with. */
private val LONG_VOWELS = mapOf('ā' to 'ا', 'ī' to 'ي', 'ū' to 'و')
private val LONG_OF_SHORT = mapOf('a' to 'ā', 'i' to 'ī', 'u' to 'ū')

/** Other ways to pronounce the same letter, which are not a difference here. */
internal val SAME_LETTERS = mapOf(
    'ɫ' to 'ل', 'ʀ' to 'ر', 'ŋ' to 'ن', 'ɱ' to 'م', 'Q' to 'ق', 'T' to 'ط', 'B' to 'ب', 'J' to 'ج', 'D' to 'د'
)

/** Signs for how long or how a sound is held, without a letter of their own. */
private const val SIGNS = "§"

/** How many letters are in [sounds], without the vowels. */
internal fun countLetters(sounds: String): Int = getLetters(sounds).length

/** Without the vowels, as in [QuranLetters]. */
internal fun getLetters(sounds: String): String =
    simplify(sounds).filter { it !in SHORT_VOWELS && it !in LONG_VOWELS }

/** The one sound that was replaced by another. Null when that is not all, or not almost all, that differs. */
internal fun findSoundDifference(expected: String?, heard: String?, maxDistance: Int): SoundDifference? {
    if (expected == null || heard == null) return null
    val differences = compare(simplify(expected), simplify(heard))
    if (differences.size > maxDistance) return null
    val (expectedSound, heardSound) = differences.singleOrNull { it.first != null && it.second != null } ?: return null
    return describe(expectedSound ?: return null, heardSound ?: return null)
}

private fun describe(expected: Char, heard: Char): SoundDifference? {
    val expectedVowel = SHORT_VOWELS[expected]
    val heardVowel = SHORT_VOWELS[heard]
    val expectedLetter = LONG_VOWELS[expected]
    val heardLetter = LONG_VOWELS[heard]
    val isExpectedVowel = expectedVowel != null || expectedLetter != null
    val isHeardVowel = heardVowel != null || heardLetter != null
    return when {
        expectedVowel != null && heardVowel != null -> SoundDifference.Haraka(expectedVowel, heardVowel)
        expectedLetter != null && heardLetter != null -> SoundDifference.Letter(expectedLetter, heardLetter)
        !isExpectedVowel && !isHeardVowel -> SoundDifference.Letter(expected, heard)
        LONG_OF_SHORT[heard] == expected -> SoundDifference.VowelLength(isLongExpected = true)
        LONG_OF_SHORT[expected] == heard -> SoundDifference.VowelLength(isLongExpected = false)
        else -> null
    }
}

/** Without what does not matter here. A letter with a shadda is written twice, and counts once. */
private fun simplify(sounds: String): String {
    val letters = sounds.filterNot { it in SIGNS || it.isWhitespace() }.map { SAME_LETTERS[it] ?: it }
    return letters.filterIndexed { index, letter -> index == 0 || letters[index - 1] != letter }.joinToString("")
}

/** The fewest differences between the two. One side is null where a sound was left out or added. */
private fun compare(expected: String, heard: String): List<Pair<Char?, Char?>> {
    val distances = Array(expected.length + 1) { i -> IntArray(heard.length + 1) { j -> maxOf(i, j) } }
    for (i in 1..expected.length) {
        for (j in 1..heard.length) {
            val replaced = distances[i - 1][j - 1] + if (expected[i - 1] == heard[j - 1]) 0 else 1
            distances[i][j] = minOf(replaced, distances[i - 1][j] + 1, distances[i][j - 1] + 1)
        }
    }
    val differences = mutableListOf<Pair<Char?, Char?>>()
    var i = expected.length
    var j = heard.length
    while (i > 0 || j > 0) {
        val isSame = i > 0 && j > 0 && expected[i - 1] == heard[j - 1]
        when {
            i > 0 && j > 0 && distances[i][j] == distances[i - 1][j - 1] + (if (isSame) 0 else 1) -> {
                if (!isSame) differences += expected[i - 1] to heard[j - 1]
                i--
                j--
            }
            i > 0 && distances[i][j] == distances[i - 1][j] + 1 -> differences += expected[--i] to null
            else -> differences += null to heard[--j]
        }
    }
    return differences
}
