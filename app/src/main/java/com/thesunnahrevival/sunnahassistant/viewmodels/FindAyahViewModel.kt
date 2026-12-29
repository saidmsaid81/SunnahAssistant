package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import com.thesunnahrevival.sunnahassistant.audio.ClipResult
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioController
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.recitation.AyahFinder
import com.thesunnahrevival.sunnahassistant.recitation.AyahSearch
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.Microphone
import com.thesunnahrevival.sunnahassistant.recitation.MicrophoneUnavailableException
import com.thesunnahrevival.sunnahassistant.recitation.QuranWordRepository
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownload
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.RecitationEngine
import com.thesunnahrevival.sunnahassistant.recitation.RecitationException
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSwitches
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationLogs
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How many of the possible places are listed. */
private const val MAX_LISTED_PLACES = 5

enum class FindAyahSheet { INTRO, PREPARING, MICROPHONE, LISTENING, FOUND }

@Immutable
data class AyahPlace(val ayahId: Int, val surah: Surah, val ayahNumber: Int, val page: Int, val text: String)

enum class ListeningStatus {
    LISTENING, NOT_FOUND_YET,

    /** Another app uses the microphone. */
    MICROPHONE_BUSY,

    /** The engine stopped by itself. */
    FAILED;

    val isStopped: Boolean get() = this == MICROPHONE_BUSY || this == FAILED
}

@Immutable
data class FindAyahUiState(
    val sheet: FindAyahSheet? = null,
    val downloadState: RecitationDownloadState = RecitationDownloadState.NotStarted,
    val engineState: EngineState = EngineState.NotLoaded,
    /** Android does not ask for the microphone again. */
    val isMicrophoneBlocked: Boolean = false,
    val status: ListeningStatus = ListeningStatus.LISTENING,
    /** Where the ayah can be. The user can already choose one. */
    val places: List<AyahPlace> = emptyList(),
    /** How many more places there are than [places]. */
    val otherPlaceCount: Int = 0,
    /** Whether all places have the same text. */
    val isSameText: Boolean = false,
    /** Only in [FindAyahSheet.FOUND]. */
    val foundPlace: AyahPlace? = null,
    val isPlaying: Boolean = false,
    /** Recites the ayah that was found. */
    val reciter: Reciter = Reciter.DEFAULT,
    val isSoundSaved: Boolean = false
)

/** Finds the ayah that is recited near the phone. */
class FindAyahViewModel(
    private val download: RecitationDownload,
    private val engine: RecitationEngine,
    private val microphone: Microphone,
    private val finder: AyahFinder,
    private val clipPlayer: ClipPlayer,
    private val wordRepository: QuranWordRepository,
    private val audioRepository: QuranAudioRepository,
    private val audioFiles: QuranAudioFiles,
    private val audioController: QuranAudioController,
    private val flagRepository: FlagRepository,
    private val switches: RecitationSwitches,
    private val usageAnalytics: UsageAnalytics,
    logs: RecitationLogs
) : ViewModel(), RecitationSetupHandler {

    private val state = MutableStateFlow(FindAyahUiState())

    val uiState: StateFlow<FindAyahUiState> =
        combine(state, download.state, engine.state, logs.isSavingSound) { state, downloadState, engineState, isSavingSound ->
            state.copy(downloadState = downloadState, engineState = engineState, isSoundSaved = isSavingSound)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FindAyahUiState())

    private val messageChannel = Channel<RecitationMessage>(Channel.BUFFERED)
    val messages: Flow<RecitationMessage> = messageChannel.receiveAsFlow()

    private var searchJob: Job? = null
    private var clipJob: Job? = null
    private var isVisible = true

    init {
        viewModelScope.launch { switches.refresh() }
        viewModelScope.launch {
            engine.state.collect { if (it == EngineState.Ready && isPreparing) listen() }
        }
        viewModelScope.launch { download.state.collect { if (isPreparing) onDownloadChange(it) } }
    }

    private val isPreparing: Boolean get() = state.value.sheet == FindAyahSheet.PREPARING

    fun open() {
        viewModelScope.launch {
            if (!switches.availability.first().isOn) {
                messageChannel.trySend(RecitationMessage.FIND_AYAH_IS_OFF)
                return@launch
            }
            usageAnalytics.countOpened(AppFeature.FIND_AYAH)
            when {
                download.isDone() || download.isStarted() -> prepare()
                else -> showSheet(FindAyahSheet.INTRO)
            }
        }
    }

    private fun showSheet(sheet: FindAyahSheet) = state.update { it.copy(sheet = sheet) }

    override fun prepare() {
        if (engine.state.value == EngineState.Ready) {
            // Otherwise it could be unloaded, because it was not needed for a moment.
            engine.prepare(this)
            listen()
            return
        }
        showSheet(FindAyahSheet.PREPARING)
        viewModelScope.launch { if (download.isDone()) engine.prepare(this@FindAyahViewModel) else download.start() }
    }

    private fun onDownloadChange(downloadState: RecitationDownloadState) = when (downloadState) {
        RecitationDownloadState.Done -> engine.prepare(this)
        // Cancelled in the notification.
        RecitationDownloadState.NotStarted -> closeSheet()
        else -> Unit
    }

    override fun cancelDownload() {
        download.cancel()
        closeSheet()
    }

    override fun onMicrophoneAnswer(isBlocked: Boolean) {
        state.update { it.copy(isMicrophoneBlocked = isBlocked && !microphone.isAllowed) }
        checkMicrophone()
    }

    override fun checkMicrophone() {
        if (state.value.sheet == FindAyahSheet.MICROPHONE && microphone.isAllowed) prepare()
    }

    override fun setVisible(isVisible: Boolean) {
        this.isVisible = isVisible
        if (!isVisible) {
            searchJob?.cancel()
            stopAudio()
        } else if (state.value.sheet == FindAyahSheet.LISTENING && searchJob?.isActive != true) {
            prepare()
        }
    }

    /** Starts from the beginning. */
    fun searchAgain() {
        stopAudio()
        prepare()
    }

    private fun listen() {
        if (!microphone.isAllowed) {
            showSheet(FindAyahSheet.MICROPHONE)
            return
        }
        searchJob?.cancel()
        state.update {
            it.copy(sheet = FindAyahSheet.LISTENING, foundPlace = null).withPlaces(ListeningStatus.LISTENING)
        }
        // It starts when the user comes back.
        if (!isVisible) return
        // Otherwise it would hear the app itself.
        audioController.stop()
        searchJob = viewModelScope.launch {
            val reciter = Reciter.ofCode(flagRepository.getIntFlag(Reciter.FLAG))
            state.update { it.copy(reciter = reciter) }
            try {
                finder.search().collect(::showSearch)
            } catch (_: MicrophoneUnavailableException) {
                state.update { it.withPlaces(ListeningStatus.MICROPHONE_BUSY) }
            } catch (_: RecitationException) {
                state.update { it.withPlaces(ListeningStatus.FAILED) }
            }
        }
    }

    private suspend fun showSearch(search: AyahSearch) = when (search) {
        AyahSearch.Listening -> state.update { it.withPlaces(ListeningStatus.LISTENING) }
        AyahSearch.NotFoundYet -> state.update { it.withPlaces(ListeningStatus.NOT_FOUND_YET) }
        is AyahSearch.Possible -> {
            val places = search.ayahIds.take(MAX_LISTED_PLACES).mapNotNull { getPlace(it) }
            state.update {
                it.withPlaces(ListeningStatus.LISTENING, places, search.ayahIds.size - places.size, search.isSameText)
            }
        }
        is AyahSearch.Found -> getPlace(search.ayahId)?.let(::showFoundPlace) ?: Unit
    }

    private fun FindAyahUiState.withPlaces(
        status: ListeningStatus,
        places: List<AyahPlace> = emptyList(),
        otherPlaceCount: Int = 0,
        isSameText: Boolean = false
    ) = copy(status = status, places = places, otherPlaceCount = otherPlaceCount, isSameText = isSameText)

    /** The user knows which one it is, before the app does. */
    fun choosePlace(place: AyahPlace) {
        searchJob?.cancel()
        showFoundPlace(place)
    }

    private fun showFoundPlace(place: AyahPlace) {
        usageAnalytics.countUsed(AppFeature.FIND_AYAH)
        state.update { it.copy(sheet = FindAyahSheet.FOUND, foundPlace = place) }
    }

    private suspend fun getPlace(ayahId: Int): AyahPlace? {
        val position = audioRepository.getIndex().getPosition(ayahId)
        return AyahPlace(
            ayahId = ayahId,
            surah = position.surah,
            ayahNumber = position.number,
            page = audioRepository.getPage(ayahId) ?: return null,
            text = wordRepository.getWordTexts(ayahId).joinToString(" ")
        )
    }

    fun playOrStop() {
        if (state.value.isPlaying) {
            stopAudio()
            return
        }
        val ayahId = state.value.foundPlace?.ayahId ?: return
        clipJob = viewModelScope.launch {
            state.update { it.copy(isPlaying = true) }
            val result = clipPlayer.play(audioFiles.getSource(state.value.reciter, ayahId, audioRepository.getIndex()))
            if (result == ClipResult.FAILED) messageChannel.trySend(RecitationMessage.AUDIO_FAILED)
            state.update { it.copy(isPlaying = false) }
        }
    }

    private fun stopAudio() {
        clipJob?.cancel()
        state.update { it.copy(isPlaying = false) }
    }

    override fun closeSheet() {
        searchJob?.cancel()
        stopAudio()
        state.update { it.copy(sheet = null) }
        engine.release(this)
    }

    override fun onCleared() = engine.release(this)
}
