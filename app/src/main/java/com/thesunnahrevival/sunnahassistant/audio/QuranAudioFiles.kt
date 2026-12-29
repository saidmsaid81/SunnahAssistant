package com.thesunnahrevival.sunnahassistant.audio

/**
 * The recordings on the phone. A file has the id of its ayah as its number, or [BASMALAH]. They stay
 * inside the app, as Quran Foundation asks.
 */
interface QuranAudioFiles {

    /** Null if it is not on the phone. */
    fun getSavedFile(source: AudioSource, fileNumber: Int): String?

    fun getUrl(source: AudioSource, fileNumber: Int, index: QuranIndex): String {
        if (fileNumber == BASMALAH) return source.getUrl(surahId = 1, ayahNumber = 1)
        val position = index.getPosition(fileNumber)
        return source.getUrl(position.surah.id, position.number)
    }

    /** The file on the phone, or otherwise its link. */
    fun getSource(source: AudioSource, fileNumber: Int, index: QuranIndex): String =
        getSavedFile(source, fileNumber) ?: getUrl(source, fileNumber, index)

    suspend fun getSavedFileNumbers(source: AudioSource): Set<Int>

    /** Returns whether the whole file was saved. */
    suspend fun download(source: AudioSource, fileNumber: Int, url: String): Boolean

    suspend fun delete(source: AudioSource, fileNumbers: Iterable<Int>)

    /** The size of each file in KB. The first one is the basmalah, and then the ayahs by id. */
    suspend fun getSizes(source: AudioSource): List<Int>

    /** The downloads that were not finished when the app was closed. */
    suspend fun readPendingDownloads(): List<AudioDownload>

    suspend fun savePendingDownloads(downloads: List<AudioDownload>)

    companion object {
        const val BASMALAH = 0
    }
}
