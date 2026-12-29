package com.thesunnahrevival.sunnahassistant.recitation

import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile

interface QuranWordRepository {

    /** Where the words are on the pages of [profile]. */
    suspend fun getPageWords(profile: QuranPageProfile): QuranPageWords

    /** Each word of the ayah, with the pause marks that follow it. */
    suspend fun getWordTexts(ayahId: Int): List<String>
}

/** A mark that stands alone, such as a pause, goes with the word before it. */
internal fun splitIntoWords(ayahText: String): List<String> {
    val words = mutableListOf<String>()
    ayahText.split(' ', '\n').filter { it.isNotBlank() }.forEach { part ->
        when {
            part.any(Char::isLetter) -> words += part
            words.isNotEmpty() -> words[words.lastIndex] = "${words.last()} $part"
        }
    }
    return words
}
