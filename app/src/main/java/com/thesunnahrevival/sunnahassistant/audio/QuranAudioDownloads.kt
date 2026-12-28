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
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The [ayahIds] are all in the surah. */
data class AudioDownload(
    val source: AudioSource,
    val surahId: Int,
    val ayahIds: IntRange,
    val status: Status = Status.WAITING
) {
    enum class Status { WAITING, RUNNING, STOPPED }

    fun isSameSurah(other: AudioDownload) = source == other.source && surahId == other.surahId
}

data class AudioDownloadsState(
    val pending: List<AudioDownload> = emptyList(),
    val savedFiles: Map<AudioSource, Set<Int>> = emptyMap()
) {
    /** Everyone with recordings that are on the phone or will be. */
    val sources: Set<AudioSource>
        get() = savedFiles.filterValues { files -> files.any { it != QuranAudioFiles.BASMALAH } }.keys +
            pending.map { it.source }

    fun getSaved(source: AudioSource): Set<Int> = savedFiles[source].orEmpty()

    fun getPending(source: AudioSource, surahId: Int): AudioDownload? =
        pending.find { it.source == source && it.surahId == surahId }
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

    /** So that files are not deleted while they are added to the [state]. */
    private val filesMutex = Mutex()

    private val loading = scope.launch {
        val savedFiles = AudioSource.entries.associateWith { audioFiles.getSavedFileNumbers(it) }
        val pending = audioFiles.readPendingDownloads()
        _state.update { AudioDownloadsState(pending.mergedWith(it.pending), savedFiles) }
    }

    init {
        scope.launch {
            loading.join()
            state.map { it.pending }.distinctUntilChanged().drop(1).collect(audioFiles::savePendingDownloads)
        }
    }

    fun download(sources: List<AudioSource>, ayahIdsBySurah: Map<Int, IntRange>) {
        val downloads = ayahIdsBySurah.flatMap { (surahId, ayahIds) ->
            sources.map { AudioDownload(it, surahId, ayahIds) }
        }
        _state.update { it.copy(pending = it.pending.mergedWith(downloads)) }
        startInBackground()
    }

    /** What was already downloaded stays on the phone. */
    fun cancel(sources: List<AudioSource>, surahIds: Set<Int>) = _state.update { state ->
        state.copy(pending = state.pending.filterNot { it.source in sources && it.surahId in surahIds })
    }

    fun cancelAll() = _state.update { it.copy(pending = emptyList()) }

    suspend fun delete(source: AudioSource, ayahIds: IntRange) {
        loading.join()
        filesMutex.withLock {
            val before = _state.getAndUpdate { it.without(source, ayahIds) }
            audioFiles.delete(source, before.getSaved(source) - state.value.getSaved(source))
        }
    }

    private fun AudioDownloadsState.without(source: AudioSource, ayahIds: IntRange): AudioDownloadsState {
        val pending = pending.filterNot { it.source == source && it.ayahIds.first in ayahIds }
        val left = getSaved(source) - ayahIds.toSet()
        // The Basmalah is of no use without any ayah.
        val isLast = left == setOf(QuranAudioFiles.BASMALAH) && pending.none { it.source == source }
        return copy(pending = pending, savedFiles = savedFiles + (source to if (isLast) emptySet() else left))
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
        val saved = state.value.getSaved(download.source)
        val basmalah = listOf(QuranAudioFiles.BASMALAH).filter { download.source.hasBasmalah }
        val missing = (basmalah + download.ayahIds).filterNot { it in saved }
        missing.chunked(PARALLEL_DOWNLOADS).forEach { fileNumbers ->
            if (state.value.pending.none(download::isSameSurah)) return true
            val areSaved = coroutineScope {
                fileNumbers.map { async { fetchFile(download, it, index) } }.awaitAll()
            }
            if (areSaved.contains(false)) return false
        }
        return true
    }

    private suspend fun fetchFile(download: AudioDownload, fileNumber: Int, index: QuranIndex): Boolean {
        val source = download.source
        val url = audioFiles.getUrl(source, fileNumber, index)
        if (!audioFiles.download(source, fileNumber, url)) return false

        // The surah can be cancelled, deleted and asked for again in the meantime.
        filesMutex.withLock {
            if (state.value.pending.none(download::isSameSurah)) {
                audioFiles.delete(source, listOf(fileNumber))
            } else if (audioFiles.getSavedFile(source, fileNumber) != null) {
                _state.update { state ->
                    state.copy(savedFiles = state.savedFiles + (source to state.getSaved(source) + fileNumber))
                }
            }
        }
        return true
    }

    /** Unless more ayahs of the surah were asked for in the meantime. */
    private fun removeFinished(download: AudioDownload) = _state.update { state ->
        val saved = state.getSaved(download.source)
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
