package com.thesunnahrevival.sunnahassistant.recitation

import com.thesunnahrevival.sunnahassistant.audio.AudioProvider

/** One recording for each word of the Quran. They are only streamed. */
object WordRecordings {

    val provider = AudioProvider.QURAN_FOUNDATION

    private const val BASE_URL = "https://audio.qurancdn.com/wbw"

    fun getUrl(word: QuranWord): String {
        val numbers = listOf(word.surahId, word.ayahNumber, WordSource.WORD_RECORDINGS.getNumber(word))
        return "$BASE_URL/${numbers.joinToString("_") { it.toString().padStart(3, '0') }}.mp3"
    }
}
