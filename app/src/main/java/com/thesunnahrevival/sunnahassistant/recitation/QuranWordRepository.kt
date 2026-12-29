package com.thesunnahrevival.sunnahassistant.recitation

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface QuranWordRepository {

    /** Where the words are on the pages of [profile]. */
    suspend fun getPageWords(profile: QuranPageProfile): QuranPageWords

    /** Each word of the ayah, with the pause marks that follow it. */
    suspend fun getWordTexts(ayahId: Int): List<String>
}

class DefaultQuranWordRepository(
    private val applicationContext: Context,
    private val ioDispatcher: CoroutineDispatcher
) : QuranWordRepository {

    /** They are loaded only once. */
    private val mutex = Mutex()
    private var loadedWords: Pair<QuranPageProfile, QuranPageWords>? = null

    override suspend fun getPageWords(profile: QuranPageProfile): QuranPageWords = mutex.withLock {
        loadedWords?.let { (loadedProfile, words) -> if (loadedProfile == profile) return words }
        withContext(ioDispatcher) {
            QuranPageWords(applicationContext.assets.open(profile.wordsAssetName).use { it.readBytes() })
        }.also { loadedWords = profile to it }
    }

    override suspend fun getWordTexts(ayahId: Int): List<String> {
        // Asked for every time, because restoring a backup closes the database.
        val text = SunnahAssistantDatabase.getInstance(applicationContext).ayahDao().getArabicText(ayahId)
        return splitIntoWords(text.orEmpty())
    }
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
