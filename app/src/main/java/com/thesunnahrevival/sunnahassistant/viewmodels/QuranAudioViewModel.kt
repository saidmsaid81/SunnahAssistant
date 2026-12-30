package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.audio.AudioDownloadsState
import com.thesunnahrevival.sunnahassistant.audio.AudioSource
import com.thesunnahrevival.sunnahassistant.audio.AyahPosition
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.ListeningSetup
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
    private val flagRepository: FlagRepository,
    private val usageAnalytics: UsageAnalytics
) : ViewModel() {

    private data class SheetState(
        val sheet: AudioSheet? = null,
        /** What will be played. Not used while the user listens. */
        val setup: ListeningSetup? = null,
        val index: QuranIndex? = null,
        val sizes: Map<AudioSource, List<Int>> = emptyMap(),
        /** Whose downloads are shown in [AudioSheet.SOURCE_DOWNLOADS]. */
        val openSource: AudioSource? = null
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
        get() = controller.playback.value?.setup ?: sheetState.value.setup

    /** Suggests what starts on [page], unless the user is already listening. */
    fun openSheet(page: Int) {
        usageAnalytics.countOpened(AppFeature.LISTEN)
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
            (sources + downloads.state.value.sources).filterNot { it in sheetState.value.sizes }.forEach { source ->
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
        val setup = controller.playback.value?.setup ?: return
        startNew(setup.repeats) { index -> getRestOfSurah(index, setup.plan.last + 1) }
    }

    private fun startNew(
        repeats: RepeatOptions = RepeatOptions(),
        getSelection: (QuranIndex) -> ListeningSelection
    ) {
        viewModelScope.launch {
            createSetup(getSelection(repository.getIndex()), repeats)?.let { start(it) }
        }
    }

    private suspend fun start(setup: ListeningSetup) {
        controller.start(repository.getIndex(), setup)
        usageAnalytics.countUsed(AppFeature.LISTEN)
        if (setup.meaning != null) usageAnalytics.countUsed(AppFeature.SPOKEN_TRANSLATION)
    }

    fun next() = controller.next()

    fun previous() = controller.previous()

    fun stop() = controller.stop()

    fun setReciter(reciter: Reciter) {
        controller.setReciter(reciter)
        sheetState.update { it.copy(setup = it.setup?.copy(reciter = reciter)) }
        showSheet(AudioSheet.OPTIONS)
        viewModelScope.launch { flagRepository.setFlag(Reciter.FLAG, reciter.code) }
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
        usageAnalytics.countUsed(AppFeature.AUDIO_DOWNLOAD)
    }

    fun cancelSelectionDownload() = withSelectedSurahs { sources, ayahIdsBySurah ->
        downloads.cancel(sources, ayahIdsBySurah.keys)
    }

    fun openSourceDownloads(source: AudioSource) {
        sheetState.update { it.copy(openSource = source) }
        showSheet(AudioSheet.SOURCE_DOWNLOADS)
    }

    fun deleteSource(source: AudioSource) {
        val index = sheetState.value.index ?: return
        viewModelScope.launch { downloads.delete(source, 1..index.lastAyahId) }
    }

    fun downloadSurah(surahId: Int) = withOpenSourceAndIndex { source, index ->
        downloads.download(listOf(source), mapOf(surahId to index.getAyahIds(surahId)))
        usageAnalytics.countUsed(AppFeature.AUDIO_DOWNLOAD)
    }

    fun cancelSurahDownload(surahId: Int) = withOpenSourceAndIndex { source, _ ->
        downloads.cancel(listOf(source), setOf(surahId))
    }

    fun deleteSurah(surahId: Int) = withOpenSourceAndIndex { source, index ->
        viewModelScope.launch { downloads.delete(source, index.getAyahIds(surahId)) }
    }

    private fun withSelectedSurahs(action: (List<AudioSource>, Map<Int, IntRange>) -> Unit) {
        val setup = setup ?: return
        val index = sheetState.value.index ?: return
        action(setup.sources, index.splitBySurah(setup.plan))
    }

    private fun withOpenSourceAndIndex(action: (AudioSource, QuranIndex) -> Unit) {
        val source = sheetState.value.openSource ?: return
        val index = sheetState.value.index ?: return
        action(source, index)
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
        val reciter = Reciter.ofCode(flagRepository.getIntFlag(Reciter.FLAG))
        val meaning = SpokenTranslation.ofCode(flagRepository.getIntFlag(MEANING_FLAG))
        return ListeningSetup(selection, plan, reciter, meaning, repeats)
    }

    private fun createUiState(
        playback: QuranPlayback?,
        state: SheetState,
        downloads: AudioDownloadsState
    ): QuranAudioUiState {
        val setup = playback?.setup ?: state.setup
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

        val calculator = AudioDownloadCalculator(index, state.sizes, downloads)
        val downloadedSources = downloads.sources.filter { it in state.sizes }
        val openSource = state.openSource?.takeIf { state.sheet == AudioSheet.SOURCE_DOWNLOADS && it in state.sizes }
        return uiState.copy(
            selectionDownload = calculator.getDownload(setup.sources, index.splitBySurah(setup.plan)),
            savedMegabytes = calculator.getSavedMegabytes(downloadedSources),
            sourceDownloads = if (state.sheet == AudioSheet.DOWNLOADS) {
                (setup.sources + downloadedSources).distinct().map(calculator::getSourceDownloads)
            } else {
                emptyList()
            },
            openSource = openSource?.let(calculator::getSourceDownloads),
            surahDownloads = openSource?.let(calculator::getSurahDownloads).orEmpty()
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
        val nextAyahId = playback.setup.plan.last + 1
        return if (index != null && nextAyahId <= index.lastAyahId) index.getPosition(nextAyahId) else null
    }

    private companion object {
        const val MEANING_FLAG = "quran_audio_meaning"
    }
}
