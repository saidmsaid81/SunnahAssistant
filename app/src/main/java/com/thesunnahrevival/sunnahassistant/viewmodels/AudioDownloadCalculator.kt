package com.thesunnahrevival.sunnahassistant.viewmodels

import com.thesunnahrevival.sunnahassistant.audio.AudioDownload
import com.thesunnahrevival.sunnahassistant.audio.AudioDownloadsState
import com.thesunnahrevival.sunnahassistant.audio.AudioSource
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.QuranIndex
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioDownloadUiState.Status

private const val KB_IN_MB = 1024

/** How much is on the phone, for the screen. Only for sources that have [sizes]. */
internal class AudioDownloadCalculator(
    private val index: QuranIndex,
    /** In KB, by the number of the file. */
    private val sizes: Map<AudioSource, List<Int>>,
    private val downloads: AudioDownloadsState
) {
    /** For the recordings of all the [sources] together. */
    fun getDownload(sources: List<AudioSource>, ayahIdsBySurah: Map<Int, IntRange>): AudioDownloadUiState {
        val ayahIds = ayahIdsBySurah.values.flatten()
        val size = sources.sumOf { getSize(it, ayahIds) }
        val savedSize = sources.sumOf { source ->
            getSize(source, ayahIds.filter(downloads.getSaved(source)::contains))
        }
        return AudioDownloadUiState(
            status = when {
                sources.all { isSaved(it, ayahIds) } -> Status.SAVED
                else -> getPendingStatus(sources, ayahIdsBySurah.keys)
                    ?: if (savedSize > 0) Status.PARTLY_SAVED else Status.NOT_SAVED
            },
            megabytes = toMegabytes(size),
            percentage = (100L * savedSize / size.coerceAtLeast(1)).toInt()
        )
    }

    fun getSurahDownloads(source: AudioSource): List<AudioDownloadUiState> =
        index.surahs.map { getDownload(listOf(source), mapOf(it.id to index.getAyahIds(it.id))) }

    fun getSourceDownloads(source: AudioSource): SourceDownloadsUiState {
        val saved = downloads.getSaved(source)
        val surahCount = index.surahs.count { index.getAyahIds(it.id).any(saved::contains) }
        return SourceDownloadsUiState(
            source = source,
            surahCount = surahCount,
            // Without a surah there is at most the basmalah.
            megabytes = if (surahCount == 0) 0 else getSavedMegabytes(listOf(source)),
            isDownloading = downloads.pending.any {
                it.source == source && it.status != AudioDownload.Status.STOPPED
            }
        )
    }

    fun getSavedMegabytes(sources: Collection<AudioSource>): Int =
        toMegabytes(sources.sumOf { getSize(it, downloads.getSaved(it)) })

    private fun isSaved(source: AudioSource, ayahIds: List<Int>): Boolean {
        val saved = downloads.getSaved(source)
        return saved.containsAll(ayahIds) && (!source.hasBasmalah || QuranAudioFiles.BASMALAH in saved)
    }

    /** Null if nothing is being downloaded. */
    private fun getPendingStatus(sources: List<AudioSource>, surahIds: Set<Int>): Status? {
        val statuses = downloads.pending
            .filter { it.source in sources && it.surahId in surahIds }
            .map { it.status }
        return when {
            AudioDownload.Status.RUNNING in statuses -> Status.RUNNING
            AudioDownload.Status.WAITING in statuses -> Status.WAITING
            statuses.isNotEmpty() -> Status.STOPPED
            else -> null
        }
    }

    private fun getSize(source: AudioSource, fileNumbers: Collection<Int>): Int =
        fileNumbers.sumOf(sizes.getValue(source)::get)

    private fun toMegabytes(kilobytes: Int): Int =
        if (kilobytes == 0) 0 else (kilobytes / KB_IN_MB).coerceAtLeast(1)
}
