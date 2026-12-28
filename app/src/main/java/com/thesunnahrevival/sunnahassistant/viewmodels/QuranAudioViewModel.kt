package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.audio.AudioDownload
import com.thesunnahrevival.sunnahassistant.audio.AudioDownloadsState
import com.thesunnahrevival.sunnahassistant.audio.AudioSource
import com.thesunnahrevival.sunnahassistant.audio.AyahPosition
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.PlaybackStatus
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioController
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioDownloads
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.audio.QuranIndex
import com.thesunnahrevival.sunnahassistant.audio.QuranPlayback
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.audio.RepeatOptions
import com.thesunnahrevival.sunnahassistant.audio.SpokenTranslation
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Listening in the Quran reader. The sound itself carries on without this screen. */
class QuranAudioViewModel(
    private val controller: QuranAudioController,
    private val downloads: QuranAudioDownloads,
    private val repository: QuranAudioRepository,
    private val audioFiles: QuranAudioFiles,
    private val flagRepository: FlagRepository
) : ViewModel() {

    private data class SheetState(
        val sheet: AudioSheet? = null,
        /** What will be played. Not used while the user listens. */
        val setup: ListeningSetup? = null,
        val index: QuranIndex? = null,
        val sizes: Map<AudioSource, List<Int>> = emptyMap()
    )

    private val sheetState = MutableStateFlow(SheetState())

    val uiState: StateFlow<QuranAudioUiState> =
        combine(controller.playback, sheetState, downloads.state, ::createUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                QuranAudioUiState(playback = controller.playback.value)
            )

    init {
        viewModelScope.launch {
            val index = repository.getIndex()
            sheetState.update { it.copy(index = index) }
        }
    }

    private val setup: ListeningSetup?
        get() = controller.playback.value?.toSetup() ?: sheetState.value.setup

    /** Suggests what starts on [page], unless the user is already listening. */
    fun openSheet(page: Int) {
        viewModelScope.launch {
            val index = repository.getIndex()
            if (controller.playback.value == null) {
                val ayahId = repository.getFirstAyahId(page) ?: return@launch
                val setup = createSetup(getRestOfSurah(index, ayahId)) ?: return@launch
                sheetState.update { it.copy(setup = setup) }
            }
            showSheet(AudioSheet.OPTIONS)
        }
    }

    fun showSheet(sheet: AudioSheet?) {
        sheetState.update { it.copy(sheet = sheet) }
        if (sheet != null) loadSizes()
    }

    private fun loadSizes() {
        val sources = setup?.sources ?: return
        viewModelScope.launch {
            sources.filterNot { it in sheetState.value.sizes }.forEach { source ->
                val sizes = audioFiles.getSizes(source)
                sheetState.update { it.copy(sizes = it.sizes + (source to sizes)) }
            }
        }
    }

    fun playOrPause() {
        if (controller.playback.value != null) {
            controller.togglePlaying()
            return
        }
        val setup = sheetState.value.setup ?: return
        viewModelScope.launch { start(setup) }
        showSheet(null)
    }

    fun playFrom(ayahId: Int) = startNew { index -> getRestOfSurah(index, ayahId) }

    fun repeatAyah(ayahId: Int) = startNew(RepeatOptions(selectionTimes = RepeatOptions.FOREVER)) { index ->
        val position = index.getPosition(ayahId)
        ListeningSelection.Ayahs(position.surah.id, position.number, position.number)
    }

    /** Plays what comes after everything that was played. */
    fun playWhatFollows() {
        val lastAyahId = controller.playback.value?.plan?.last ?: return
        startNew { index -> getRestOfSurah(index, lastAyahId + 1) }
    }

    private fun startNew(
        repeats: RepeatOptions = RepeatOptions(),
        getSelection: (QuranIndex) -> ListeningSelection
    ) {
        viewModelScope.launch {
            createSetup(getSelection(repository.getIndex()), repeats)?.let { start(it) }
        }
    }

    private suspend fun start(setup: ListeningSetup) = controller.start(
        repository.getIndex(), setup.selection, setup.plan, setup.reciter, setup.meaning, setup.repeats
    )

    fun next() = controller.next()

    fun previous() = controller.previous()

    fun stop() = controller.stop()

    fun setReciter(reciter: Reciter) {
        controller.setReciter(reciter)
        sheetState.update { it.copy(setup = it.setup?.copy(reciter = reciter)) }
        showSheet(AudioSheet.OPTIONS)
        viewModelScope.launch { flagRepository.setFlag(RECITER_FLAG, reciter.code) }
    }

    fun setMeaning(meaning: SpokenTranslation?) {
        controller.setMeaning(meaning)
        sheetState.update { it.copy(setup = it.setup?.copy(meaning = meaning)) }
        showSheet(AudioSheet.OPTIONS)
        viewModelScope.launch { flagRepository.setFlag(MEANING_FLAG, meaning?.code ?: 0) }
    }

    fun setRepeats(repeats: RepeatOptions) {
        controller.setRepeats(repeats)
        sheetState.update { it.copy(setup = it.setup?.copy(repeats = repeats)) }
    }

    fun setSelection(selection: ListeningSelection) {
        viewModelScope.launch {
            val plan = repository.getPlan(selection) ?: return@launch
            controller.setSelection(selection, plan)
            sheetState.update { it.copy(setup = it.setup?.copy(selection = selection, plan = plan)) }
            showSheet(AudioSheet.OPTIONS)
        }
    }

    fun downloadSelection() = withSelectedSurahs { sources, ayahIdsBySurah ->
        downloads.download(sources, ayahIdsBySurah)
    }

    fun cancelSelectionDownload() = withSelectedSurahs { sources, ayahIdsBySurah ->
        downloads.cancel(sources, ayahIdsBySurah.keys)
    }

    fun downloadSurah(surahId: Int) = withSourcesAndIndex { sources, index ->
        downloads.download(sources, mapOf(surahId to index.getAyahIds(surahId)))
    }

    fun cancelSurahDownload(surahId: Int) = withSourcesAndIndex { sources, _ ->
        downloads.cancel(sources, setOf(surahId))
    }

    fun deleteSurah(surahId: Int) = withSourcesAndIndex { sources, index ->
        viewModelScope.launch { sources.forEach { downloads.delete(it, index.getAyahIds(surahId)) } }
    }

    private fun withSelectedSurahs(action: (List<AudioSource>, Map<Int, IntRange>) -> Unit) {
        val setup = setup ?: return
        val index = sheetState.value.index ?: return
        action(setup.sources, index.splitBySurah(setup.plan))
    }

    private fun withSourcesAndIndex(action: (List<AudioSource>, QuranIndex) -> Unit) {
        val setup = setup ?: return
        val index = sheetState.value.index ?: return
        action(setup.sources, index)
    }

    /** A whole surah if [ayahId] is its first ayah. */
    private fun getRestOfSurah(index: QuranIndex, ayahId: Int): ListeningSelection {
        val (surah, number) = index.getPosition(ayahId)
        return if (number == 1) {
            ListeningSelection.Surahs(setOf(surah.id))
        } else {
            ListeningSelection.Ayahs(surah.id, number, surah.verseCount)
        }
    }

    private suspend fun createSetup(
        selection: ListeningSelection,
        repeats: RepeatOptions = RepeatOptions()
    ): ListeningSetup? {
        val plan = repository.getPlan(selection) ?: return null
        val reciter = Reciter.ofCode(flagRepository.getIntFlag(RECITER_FLAG))
        val meaning = SpokenTranslation.ofCode(flagRepository.getIntFlag(MEANING_FLAG))
        return ListeningSetup(selection, plan, reciter, meaning, repeats)
    }

    private fun createUiState(
        playback: QuranPlayback?,
        state: SheetState,
        downloads: AudioDownloadsState
    ): QuranAudioUiState {
        val setup = playback?.toSetup() ?: state.setup
        val uiState = QuranAudioUiState(
            playback = playback,
            sheet = state.sheet,
            setup = setup,
            surahs = state.index?.surahs.orEmpty(),
            savedSources = getSavedSources(state, setup, downloads),
            whatFollows = playback?.takeIf { it.status == PlaybackStatus.FINISHED }?.let { getWhatFollows(it, state.index) }
        )
        val index = state.index ?: return uiState
        if (state.sheet == null || setup == null || !state.sizes.keys.containsAll(setup.sources)) return uiState

        val calculator = DownloadCalculator(setup.sources, state.sizes, downloads)
        return uiState.copy(
            selectionDownload = calculator.getDownload(index.splitBySurah(setup.plan)),
            surahDownloads = if (state.sheet == AudioSheet.DOWNLOADS) {
                index.surahs.map { calculator.getDownload(mapOf(it.id to index.getAyahIds(it.id))) }
            } else {
                emptyList()
            },
            savedMegabytes = calculator.savedMegabytes
        )
    }

    private fun getSavedSources(
        state: SheetState,
        setup: ListeningSetup?,
        downloads: AudioDownloadsState
    ): Set<AudioSource> {
        val sources: List<AudioSource> = when (state.sheet) {
            AudioSheet.RECITERS -> Reciter.entries
            AudioSheet.MEANINGS -> SpokenTranslation.entries
            else -> emptyList()
        }
        if (setup == null) return emptySet()
        return sources.filterTo(mutableSetOf()) { source ->
            val saved = downloads.getSaved(source)
            setup.plan.ranges.all { range -> range.all(saved::contains) }
        }
    }

    private fun getWhatFollows(playback: QuranPlayback, index: QuranIndex?): AyahPosition? {
        val nextAyahId = playback.plan.last + 1
        return if (index != null && nextAyahId <= index.lastAyahId) index.getPosition(nextAyahId) else null
    }

    private fun QuranPlayback.toSetup() = ListeningSetup(selection, plan, reciter, meaning, repeats)

    private companion object {
        const val RECITER_FLAG = "quran_audio_reciter"
        const val MEANING_FLAG = "quran_audio_meaning"
    }
}

private const val KB_IN_MB = 1024

/** Counts an ayah only once it is there from all the [sources]. */
private class DownloadCalculator(
    private val sources: List<AudioSource>,
    /** In KB, by the number of the file. */
    private val sizes: Map<AudioSource, List<Int>>,
    private val downloads: AudioDownloadsState
) {
    val savedMegabytes: Int = toMegabytes(sources.sumOf { getSize(it, downloads.getSaved(it)) })

    fun getDownload(ayahIdsBySurah: Map<Int, IntRange>): AudioDownloadUiState {
        val ayahIds = ayahIdsBySurah.values.flatten()
        val savedCount = ayahIds.count { ayahId -> sources.all { ayahId in downloads.getSaved(it) } }
        val size = sources.sumOf { getSize(it, ayahIds) }
        val savedSize = sources.sumOf { source ->
            getSize(source, ayahIds.filter(downloads.getSaved(source)::contains))
        }
        return AudioDownloadUiState(
            status = getStatus(ayahIdsBySurah.keys, isAllSaved = savedCount == ayahIds.size, hasFiles = savedSize > 0),
            ayahCount = ayahIds.size,
            savedAyahCount = savedCount,
            megabytes = toMegabytes(size),
            percentage = (100L * savedSize / size.coerceAtLeast(1)).toInt()
        )
    }

    private fun getStatus(
        surahIds: Set<Int>,
        isAllSaved: Boolean,
        hasFiles: Boolean
    ): AudioDownloadUiState.Status {
        val hasBasmalah = sources.all { !it.hasBasmalah || QuranAudioFiles.BASMALAH in downloads.getSaved(it) }
        if (isAllSaved && hasBasmalah) return AudioDownloadUiState.Status.SAVED

        val pending = surahIds.flatMap { surahId -> sources.mapNotNull { downloads.getPending(it, surahId) } }
        return when {
            pending.any { it.status == AudioDownload.Status.RUNNING } -> AudioDownloadUiState.Status.RUNNING
            pending.any { it.status == AudioDownload.Status.WAITING } -> AudioDownloadUiState.Status.WAITING
            pending.isNotEmpty() -> AudioDownloadUiState.Status.STOPPED
            hasFiles -> AudioDownloadUiState.Status.PARTLY_SAVED
            else -> AudioDownloadUiState.Status.NOT_SAVED
        }
    }

    private fun getSize(source: AudioSource, fileNumbers: Collection<Int>): Int =
        fileNumbers.sumOf(sizes.getValue(source)::get)

    private fun toMegabytes(kilobytes: Int): Int =
        if (kilobytes == 0) 0 else (kilobytes / KB_IN_MB).coerceAtLeast(1)
}
