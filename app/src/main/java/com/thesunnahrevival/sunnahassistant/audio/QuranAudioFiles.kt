package com.thesunnahrevival.sunnahassistant.audio

/**
 * The recordings on the phone. A file has the id of its ayah as its number, or [BASMALAH]. They stay
 * inside the app, as Quran Foundation asks.
 */
interface QuranAudioFiles {

    /** Null if it is not on the phone. */
    fun getSavedFile(reciter: Reciter, fileNumber: Int): String?

    fun getUrl(reciter: Reciter, fileNumber: Int, index: QuranIndex): String {
        if (fileNumber == BASMALAH) return reciter.getUrl(surahId = 1, ayahNumber = 1)
        val position = index.getPosition(fileNumber)
        return reciter.getUrl(position.surah.id, position.number)
    }

    suspend fun getSavedFileNumbers(reciter: Reciter): Set<Int>

    /** Returns whether the whole file was saved. */
    suspend fun download(reciter: Reciter, fileNumber: Int, url: String): Boolean

    suspend fun delete(reciter: Reciter, fileNumbers: Iterable<Int>)

    /** The size of each file in KB. The first one is the basmalah, and then the ayahs by id. */
    suspend fun getSizes(reciter: Reciter): List<Int>

    /** The downloads that were not finished when the app was closed. */
    suspend fun readPendingDownloads(): List<AudioDownload>

    suspend fun savePendingDownloads(downloads: List<AudioDownload>)

    companion object {
        const val BASMALAH = 0
    }
}
