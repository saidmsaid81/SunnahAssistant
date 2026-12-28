package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.audio.AudioDownload
import com.thesunnahrevival.sunnahassistant.audio.AudioDownloadsState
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
        val sizes: Map<Reciter, List<Int>> = emptyMap()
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
        val reciter = setup?.reciter ?: return
        viewModelScope.launch {
            val sizes = sheetState.value.sizes[reciter] ?: audioFiles.getSizes(reciter)
            sheetState.update { it.copy(sizes = it.sizes + (reciter to sizes)) }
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
        repository.getIndex(), setup.selection, setup.plan, setup.reciter, setup.repeats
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

    fun downloadSelection() = withSelectedSurahs { reciter, ayahIdsBySurah ->
        downloads.download(reciter, ayahIdsBySurah)
    }

    fun cancelSelectionDownload() = withSelectedSurahs { reciter, ayahIdsBySurah ->
        downloads.cancel(reciter, ayahIdsBySurah.keys)
    }

    fun downloadSurah(surahId: Int) = withReciterAndIndex { reciter, index ->
        downloads.download(reciter, mapOf(surahId to index.getAyahIds(surahId)))
    }

    fun cancelSurahDownload(surahId: Int) = withReciterAndIndex { reciter, _ ->
        downloads.cancel(reciter, setOf(surahId))
    }

    fun deleteSurah(surahId: Int) = withReciterAndIndex { reciter, index ->
        viewModelScope.launch { downloads.delete(reciter, index.getAyahIds(surahId)) }
    }

    private fun withSelectedSurahs(action: (Reciter, Map<Int, IntRange>) -> Unit) {
        val setup = setup ?: return
        val index = sheetState.value.index ?: return
        action(setup.reciter, index.splitBySurah(setup.plan))
    }

    private fun withReciterAndIndex(action: (Reciter, QuranIndex) -> Unit) {
        val setup = setup ?: return
        val index = sheetState.value.index ?: return
        action(setup.reciter, index)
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
        return ListeningSetup(selection, plan, reciter, repeats)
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
            savedReciters = getSavedReciters(state, setup, downloads),
            whatFollows = playback?.takeIf { it.status == PlaybackStatus.FINISHED }?.let { getWhatFollows(it, state.index) }
        )
        val index = state.index ?: return uiState
        val sizes = state.sizes[setup?.reciter] ?: return uiState
        if (state.sheet == null || setup == null) return uiState

        val calculator = DownloadCalculator(setup.reciter, sizes, downloads)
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

    private fun getSavedReciters(
        state: SheetState,
        setup: ListeningSetup?,
        downloads: AudioDownloadsState
    ): Set<Reciter> {
        if (state.sheet != AudioSheet.RECITERS || setup == null) return emptySet()
        return Reciter.entries.filterTo(mutableSetOf()) { reciter ->
            val saved = downloads.getSaved(reciter)
            setup.plan.ranges.all { range -> range.all(saved::contains) }
        }
    }

    private fun getWhatFollows(playback: QuranPlayback, index: QuranIndex?): AyahPosition? {
        val nextAyahId = playback.plan.last + 1
        return if (index != null && nextAyahId <= index.lastAyahId) index.getPosition(nextAyahId) else null
    }

    private fun QuranPlayback.toSetup() = ListeningSetup(selection, plan, reciter, repeats)

    private companion object {
        const val RECITER_FLAG = "quran_audio_reciter"
    }
}

private const val KB_IN_MB = 1024

private class DownloadCalculator(
    private val reciter: Reciter,
    /** In KB, by the number of the file. */
    private val sizes: List<Int>,
    private val downloads: AudioDownloadsState
) {
    private val saved = downloads.getSaved(reciter)

    val savedMegabytes: Int = toMegabytes(saved.sumOf(sizes::get))

    fun getDownload(ayahIdsBySurah: Map<Int, IntRange>): AudioDownloadUiState {
        val ayahIds = ayahIdsBySurah.values.flatten()
        val pending = ayahIdsBySurah.keys.mapNotNull { downloads.getPending(reciter, it) }
        val savedAyahs = ayahIds.filter(saved::contains)
        val size = ayahIds.sumOf(sizes::get)
        return AudioDownloadUiState(
            status = getStatus(pending, savedAyahs.size, ayahIds.size),
            ayahCount = ayahIds.size,
            savedAyahCount = savedAyahs.size,
            megabytes = toMegabytes(size),
            percentage = (100L * savedAyahs.sumOf(sizes::get) / size.coerceAtLeast(1)).toInt()
        )
    }

    private fun getStatus(pending: List<AudioDownload>, savedCount: Int, ayahCount: Int) = when {
        savedCount == ayahCount && QuranAudioFiles.BASMALAH in saved -> AudioDownloadUiState.Status.SAVED
        pending.any { it.status == AudioDownload.Status.RUNNING } -> AudioDownloadUiState.Status.RUNNING
        pending.any { it.status == AudioDownload.Status.WAITING } -> AudioDownloadUiState.Status.WAITING
        pending.isNotEmpty() -> AudioDownloadUiState.Status.STOPPED
        savedCount > 0 -> AudioDownloadUiState.Status.PARTLY_SAVED
        else -> AudioDownloadUiState.Status.NOT_SAVED
    }

    private fun toMegabytes(kilobytes: Int): Int =
        if (kilobytes == 0) 0 else (kilobytes / KB_IN_MB).coerceAtLeast(1)
}
