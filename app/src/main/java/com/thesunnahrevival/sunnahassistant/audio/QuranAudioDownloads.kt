package com.thesunnahrevival.sunnahassistant.audio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The [ayahIds] are all in the surah. */
data class AudioDownload(
    val reciter: Reciter,
    val surahId: Int,
    val ayahIds: IntRange,
    val status: Status = Status.WAITING
) {
    enum class Status { WAITING, RUNNING, STOPPED }

    fun isSameSurah(other: AudioDownload) = reciter == other.reciter && surahId == other.surahId
}

data class AudioDownloadsState(
    val pending: List<AudioDownload> = emptyList(),
    val savedFiles: Map<Reciter, Set<Int>> = emptyMap()
) {
    fun getSaved(reciter: Reciter): Set<Int> = savedFiles[reciter].orEmpty()

    fun getPending(reciter: Reciter, surahId: Int): AudioDownload? =
        pending.find { it.reciter == reciter && it.surahId == surahId }
}

/** Keeps recordings on the phone, one surah after the other. */
class QuranAudioDownloads(
    private val audioFiles: QuranAudioFiles,
    private val quranAudioRepository: QuranAudioRepository,
    /** Starts something that calls [run], also when the app is closed. */
    private val startInBackground: () -> Unit,
    private val isOffline: () -> Boolean,
    scope: CoroutineScope
) {
    private val _state = MutableStateFlow(AudioDownloadsState())
    val state: StateFlow<AudioDownloadsState> = _state.asStateFlow()

    private val loading = scope.launch {
        val savedFiles = Reciter.entries.associateWith { audioFiles.getSavedFileNumbers(it) }
        val pending = audioFiles.readPendingDownloads()
        _state.update { AudioDownloadsState(pending.mergedWith(it.pending), savedFiles) }
    }

    init {
        scope.launch {
            loading.join()
            state.map { it.pending }.distinctUntilChanged().drop(1).collect(audioFiles::savePendingDownloads)
        }
    }

    fun download(reciter: Reciter, ayahIdsBySurah: Map<Int, IntRange>) {
        val downloads = ayahIdsBySurah.map { (surahId, ayahIds) -> AudioDownload(reciter, surahId, ayahIds) }
        _state.update { it.copy(pending = it.pending.mergedWith(downloads)) }
        startInBackground()
    }

    /** What was already downloaded stays on the phone. */
    fun cancel(reciter: Reciter, surahIds: Set<Int>) = _state.update { state ->
        state.copy(pending = state.pending.filterNot { it.reciter == reciter && it.surahId in surahIds })
    }

    fun cancelAll() = _state.update { it.copy(pending = emptyList()) }

    suspend fun delete(reciter: Reciter, ayahIds: IntRange) {
        loading.join()
        val pending = state.value.pending.filterNot { it.reciter == reciter && it.ayahIds.first in ayahIds }
        val left = state.value.getSaved(reciter) - ayahIds.toSet()
        // The Basmalah is of no use without any ayah.
        val isLast = left == setOf(QuranAudioFiles.BASMALAH) && pending.none { it.reciter == reciter }
        val fileNumbers = if (isLast) ayahIds + left else ayahIds.toList()
        _state.update { state ->
            state.copy(
                pending = pending,
                savedFiles = state.savedFiles + (reciter to state.getSaved(reciter) - fileNumbers.toSet())
            )
        }
        audioFiles.delete(reciter, fileNumbers)
    }

    /**
     * Downloads everything that is waiting. Returns false if there is no internet, to call it again
     * later. After another problem everything stops, for the user to try again.
     */
    suspend fun run(): Boolean {
        loading.join()
        try {
            while (true) {
                val download = state.value.pending.find { it.status != AudioDownload.Status.STOPPED } ?: return true
                setStatus(download, AudioDownload.Status.RUNNING)
                when {
                    fetch(download) -> removeFinished(download)
                    isOffline() -> return false
                    else -> setAll(AudioDownload.Status.STOPPED)
                }
            }
        } finally {
            // Also when Android stops the work.
            if (state.value.pending.any { it.status == AudioDownload.Status.RUNNING }) {
                setAll(AudioDownload.Status.WAITING)
            }
        }
    }

    /** Returns false if a file could not be downloaded, and true when the user cancels. */
    private suspend fun fetch(download: AudioDownload): Boolean {
        val index = quranAudioRepository.getIndex()
        val saved = state.value.getSaved(download.reciter)
        val missing = (listOf(QuranAudioFiles.BASMALAH) + download.ayahIds).filterNot { it in saved }
        missing.chunked(PARALLEL_DOWNLOADS).forEach { fileNumbers ->
            if (state.value.pending.none(download::isSameSurah)) return true
            val areSaved = coroutineScope {
                fileNumbers.map { async { fetchFile(download.reciter, it, index) } }.awaitAll()
            }
            if (areSaved.contains(false)) return false
        }
        return true
    }

    private suspend fun fetchFile(reciter: Reciter, fileNumber: Int, index: QuranIndex): Boolean {
        val isSaved = audioFiles.download(reciter, fileNumber, audioFiles.getUrl(reciter, fileNumber, index))
        if (isSaved) {
            _state.update { state ->
                state.copy(savedFiles = state.savedFiles + (reciter to state.getSaved(reciter) + fileNumber))
            }
        }
        return isSaved
    }

    /** Unless more ayahs of the surah were asked for in the meantime. */
    private fun removeFinished(download: AudioDownload) = _state.update { state ->
        val saved = state.getSaved(download.reciter)
        state.copy(
            pending = state.pending.filterNot { it.isSameSurah(download) && it.ayahIds.all(saved::contains) }
        )
    }

    private fun setStatus(download: AudioDownload, status: AudioDownload.Status) = _state.update { state ->
        state.copy(pending = state.pending.map { if (it.isSameSurah(download)) it.copy(status = status) else it })
    }

    private fun setAll(status: AudioDownload.Status) = _state.update { state ->
        state.copy(pending = state.pending.map { it.copy(status = status) })
    }

    /** One download for each surah, with the ayahs of both. */
    private fun List<AudioDownload>.mergedWith(added: List<AudioDownload>): List<AudioDownload> {
        val changed = map { old ->
            val new = added.find(old::isSameSurah) ?: return@map old
            new.copy(
                ayahIds = minOf(old.ayahIds.first, new.ayahIds.first)..maxOf(old.ayahIds.last, new.ayahIds.last)
            )
        }
        return changed + added.filter { new -> none(new::isSameSurah) }
    }

    private companion object {
        const val PARALLEL_DOWNLOADS = 4
    }
}
