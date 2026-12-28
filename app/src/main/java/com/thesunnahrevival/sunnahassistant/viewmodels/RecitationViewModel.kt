package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import com.thesunnahrevival.sunnahassistant.audio.ListeningPlan
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioController
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.audio.QuranIndex
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.Microphone
import com.thesunnahrevival.sunnahassistant.recitation.QuranPageWords
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.QuranWordRepository
import com.thesunnahrevival.sunnahassistant.recitation.Recitation
import com.thesunnahrevival.sunnahassistant.recitation.RecitationAlert
import com.thesunnahrevival.sunnahassistant.recitation.RecitationAlerter
import com.thesunnahrevival.sunnahassistant.recitation.RecitationChecks
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownload
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.RecitationEngine
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.RecitationPassage
import com.thesunnahrevival.sunnahassistant.recitation.RecitationProgress
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSetup
import com.thesunnahrevival.sunnahassistant.recitation.WordMark
import com.thesunnahrevival.sunnahassistant.recitation.WordRecordings
import com.thesunnahrevival.sunnahassistant.recitation.WordSource
import com.thesunnahrevival.sunnahassistant.recitation.findWordAt
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val WAITING_AFTER_MS = 6_000L

/** Reciting in the Quran reader, which ends when the reader is closed. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecitationViewModel(
    private val download: RecitationDownload,
    private val engine: RecitationEngine,
    private val microphone: Microphone,
    private val alerter: RecitationAlerter,
    private val clipPlayer: ClipPlayer,
    private val wordRepository: QuranWordRepository,
    private val audioRepository: QuranAudioRepository,
    private val audioFiles: QuranAudioFiles,
    private val audioController: QuranAudioController,
    private val flagRepository: FlagRepository
) : ViewModel() {

    private data class Clip(val word: QuranWord, val isWholeAyah: Boolean)

    private data class State(
        val sheet: RecitationSheet? = null,
        /** Where the arrow in [sheet] goes to. */
        val previousSheet: RecitationSheet? = null,
        val isMicrophoneBlocked: Boolean = false,
        val options: RecitationOptions = RecitationOptions(),
        val index: QuranIndex? = null,
        val selection: ListeningSelection? = null,
        val plan: ListeningPlan? = null,
        val reciter: Reciter = Reciter.DEFAULT,
        val recitation: Recitation? = null,
        val words: QuranPageWords? = null,
        /** False when the app is in the background. */
        val isVisible: Boolean = true,
        val isPaused: Boolean = false,
        val isMicrophoneBusy: Boolean = false,
        val isWaiting: Boolean = false,
        val isFinished: Boolean = false,
        val clip: Clip? = null,
        val openMark: WordMark? = null,
        /** The words of each ayah with a word to check, by the id of the ayah. */
        val wordTexts: Map<Int, List<String>> = emptyMap()
    ) {
        val isReciting: Boolean get() = recitation != null && !isFinished

        val isListening: Boolean get() = isReciting && isVisible && !isPaused && sheet == null && clip == null

        val pointsOutWords: Boolean
            get() = options.pointsOutWords || recitation?.setup?.mode == RecitationMode.HIFDH

        val checks: RecitationChecks
            get() = RecitationChecks(options.hasSimilarLetters, options.hasHarakat, options.hasShadda)
    }

    private val state = MutableStateFlow(State())
    private val progress: Flow<RecitationProgress?> =
        state.map { it.recitation }.distinctUntilChanged().flatMapLatest { it?.progress ?: flowOf(null) }

    val uiState: StateFlow<RecitationUiState> = combine(state, progress, download.state, engine.state, ::createUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, RecitationUiState())

    private val messageChannel = Channel<RecitationMessage>(Channel.BUFFERED)
    val messages: Flow<RecitationMessage> = messageChannel.receiveAsFlow()

    private var pageProfile: QuranPageProfile? = null
    private var visiblePage = 1
    private var clipJob: Job? = null

    /** What starts as soon as the engine is ready. */
    private var pendingStart: (() -> Unit)? = null

    init {
        viewModelScope.launch { loadOptions() }
        viewModelScope.launch {
            val index = audioRepository.getIndex()
            state.update { it.copy(index = index) }
        }
        viewModelScope.launch {
            engine.state.collect { if (it == EngineState.Ready) onEngineReady() }
        }
        viewModelScope.launch { download.state.collect(::onDownloadChange) }
        viewModelScope.launch {
            state.map { it.recitation to it.isListening }.distinctUntilChanged().collect { (recitation, isListening) ->
                recitation?.setListening(isListening)
            }
        }
        viewModelScope.launch {
            combine(state.map { it.isListening }, progress.map { it?.word to it?.candidates }, ::Pair).distinctUntilChanged().collectLatest {
                state.update { it.copy(isWaiting = false) }
                delay(WAITING_AFTER_MS)
                state.update { it.copy(isWaiting = true) }
            }
        }
        viewModelScope.launch { progress.collect { if (it != null) loadWordTexts(it.marks + it.correctedMarks) } }
        viewModelScope.launch {
            // Such as when an ayah is played from its translation.
            audioController.playback.map { it?.isPlaying == true }.distinctUntilChanged().collect { if (it) pause() }
        }
    }

    private suspend fun loadOptions() {
        val options = RecitationOptions(
            pointsOutWords = flagRepository.getIntFlag(POINTS_OUT_FLAG) != 0,
            alert = RecitationAlert.ofCode(flagRepository.getIntFlag(ALERT_FLAG)),
            hasSimilarLetters = flagRepository.getIntFlag(SIMILAR_LETTERS_FLAG) == 1,
            hasHarakat = flagRepository.getIntFlag(HARAKAT_FLAG) == 1,
            hasShadda = flagRepository.getIntFlag(SHADDA_FLAG) == 1
        )
        state.update { it.copy(options = options) }
    }

    fun setVisiblePage(page: Int) {
        visiblePage = page
        state.value.recitation?.visiblePage = page
    }

    /** The words are at other places on other page images. */
    fun setPageProfile(profile: QuranPageProfile) {
        pageProfile = profile
        if (state.value.recitation == null) return
        viewModelScope.launch {
            val words = wordRepository.getPageWords(profile)
            state.update { it.copy(words = words) }
        }
    }

    fun openSheet(page: Int) {
        viewModelScope.launch {
            val isDownloaded = download.isDone()
            val isDownloading = !isDownloaded && download.isStarted()
            val selection = ListeningSelection.Pages(page, page)
            val plan = audioRepository.getPlan(selection) ?: return@launch
            state.update { it.copy(selection = selection, plan = plan) }
            if (isDownloaded) engine.prepare()
            if (isDownloading) download.start()
            showSheet(
                when {
                    isDownloaded -> getSheetWhenReady()
                    isDownloading -> RecitationSheet.PREPARING
                    else -> RecitationSheet.INTRO
                }
            )
        }
    }

    private fun getSheetWhenReady() =
        if (microphone.isAllowed) RecitationSheet.MODES else RecitationSheet.MICROPHONE

    fun showSheet(sheet: RecitationSheet?) = state.update { state ->
        val previousSheet = when (sheet) {
            RecitationSheet.SURAHS, RecitationSheet.PAGES, RecitationSheet.AYAHS -> RecitationSheet.HIFDH_SETUP
            RecitationSheet.HIFDH_SETUP -> RecitationSheet.MODES
            RecitationSheet.OPTIONS -> if (state.isReciting) null else RecitationSheet.MODES
            RecitationSheet.PRIVACY ->
                if (state.sheet == RecitationSheet.PRIVACY) state.previousSheet else state.sheet
            RecitationSheet.WORD -> if (state.isFinished) RecitationSheet.RESULT else null
            else -> null
        }
        state.copy(sheet = sheet, previousSheet = previousSheet)
    }

    fun goBack() = showSheet(state.value.previousSheet)

    fun closeSheet() {
        pendingStart = null
        if (state.value.isFinished) close() else showSheet(null)
    }

    /** Downloads what is missing, and then loads it. */
    fun prepare() {
        showSheet(RecitationSheet.PREPARING)
        viewModelScope.launch { if (download.isDone()) engine.prepare() else download.start() }
    }

    fun cancelDownload() {
        download.cancel()
        closeSheet()
    }

    private fun onDownloadChange(downloadState: RecitationDownloadState) {
        if (state.value.sheet != RecitationSheet.PREPARING) return
        when (downloadState) {
            RecitationDownloadState.Done -> engine.prepare()
            // Cancelled in the notification.
            RecitationDownloadState.NotStarted -> closeSheet()
            else -> Unit
        }
    }

    private fun onEngineReady() {
        if (state.value.sheet != RecitationSheet.PREPARING) return
        val start = pendingStart
        pendingStart = null
        if (start != null) start() else showSheet(getSheetWhenReady())
    }

    fun onMicrophoneAnswer(isBlocked: Boolean) {
        state.update { it.copy(isMicrophoneBlocked = isBlocked && !microphone.isAllowed) }
        checkMicrophone()
    }

    /** The user may have allowed it in the settings of Android. */
    fun checkMicrophone() {
        if (state.value.sheet == RecitationSheet.MICROPHONE && microphone.isAllowed) showSheet(RecitationSheet.MODES)
    }

    fun setSelection(selection: ListeningSelection) {
        viewModelScope.launch {
            val plan = audioRepository.getPlan(selection) ?: return@launch
            state.update { it.copy(selection = selection, plan = plan) }
            showSheet(RecitationSheet.HIFDH_SETUP)
        }
    }

    fun startReading() = start { words ->
        val firstWord = words.getWords(visiblePage).first().word
        val start = words.getRestOfSurah(firstWord.surahId, firstWord.ayahNumber)
        RecitationSetup(RecitationMode.READ, listOf(start), isOpenEnded = true)
    }

    fun startHifdh() {
        val index = state.value.index ?: return
        val plan = state.value.plan ?: return
        val passages = index.splitBySurah(plan).map { (surahId, ayahIds) ->
            RecitationPassage(surahId, index.getPosition(ayahIds.first).number..index.getPosition(ayahIds.last).number)
        }
        start { RecitationSetup(RecitationMode.HIFDH, passages) }
    }

    /** Only the ayahs with a word to check. They stay visible if they were visible before. */
    fun repeatMarkedAyahs() {
        val recitation = state.value.recitation ?: return
        val marks = recitation.progress.value.marks
        val passages = mutableListOf<RecitationPassage>()
        marks.map { it.word }.distinctBy { it.surahId to it.ayahNumber }.forEach { word ->
            val last = passages.lastOrNull()
            if (last != null && last.surahId == word.surahId && last.ayahs.last + 1 == word.ayahNumber) {
                passages[passages.lastIndex] = last.copy(ayahs = last.ayahs.first..word.ayahNumber)
            } else {
                passages += RecitationPassage(word.surahId, word.ayahNumber..word.ayahNumber)
            }
        }
        if (passages.isNotEmpty()) start { RecitationSetup(recitation.setup.mode, passages) }
    }

    private fun start(getSetup: (QuranPageWords) -> RecitationSetup) {
        if (!microphone.isAllowed) {
            showSheet(RecitationSheet.MICROPHONE)
            return
        }
        val profile = pageProfile ?: return
        if (engine.state.value != EngineState.Ready) {
            pendingStart = { start(getSetup) }
            prepare()
            return
        }
        viewModelScope.launch {
            val words = wordRepository.getPageWords(profile)
            val reciter = Reciter.ofCode(flagRepository.getIntFlag(Reciter.FLAG))
            audioController.stop()
            close()
            val recitation = createRecitation(getSetup(words), words)
            state.update { it.copy(recitation = recitation, words = words, reciter = reciter) }
            recitation.pointsOutWords = state.value.pointsOutWords
        }
    }

    private fun createRecitation(setup: RecitationSetup, words: QuranPageWords) = Recitation(
        setup = setup,
        checks = state.value.checks,
        visiblePage = visiblePage,
        words = words,
        engine = engine,
        microphone = microphone,
        scope = viewModelScope,
        listener = object : Recitation.Listener {
            override fun onNewMark() = alerter.alert(state.value.options.alert)

            override fun onMicrophoneBusy() = state.update { it.copy(isPaused = true, isMicrophoneBusy = true) }

            override fun onEnd(hasFailed: Boolean) {
                if (hasFailed) messageChannel.trySend(RecitationMessage.RECITATION_FAILED)
                showResult()
            }
        }
    )

    private fun showResult() {
        val isAnythingHeard = state.value.recitation?.progress?.value?.word != null
        if (!isAnythingHeard || !state.value.pointsOutWords) {
            close()
            return
        }
        clipJob?.cancel()
        state.update { it.copy(isFinished = true, clip = null) }
        showSheet(RecitationSheet.RESULT)
    }

    fun pauseOrResume() = state.update { it.copy(isPaused = !it.isPaused, isMicrophoneBusy = false) }

    fun pause() {
        clipJob?.cancel()
        state.update { if (it.isReciting) it.copy(isPaused = true, clip = null) else it.copy(clip = null) }
    }

    /** The microphone is never on when the app is not visible. */
    fun setVisible(isVisible: Boolean) {
        if (!isVisible) pause()
        state.update { it.copy(isVisible = isVisible) }
    }

    fun finish() {
        state.value.recitation?.finish()
    }

    /** Leaves no marks on the page. */
    private fun close() {
        clipJob?.cancel()
        state.value.recitation?.cancel()
        state.update {
            it.copy(
                sheet = null, previousSheet = null, recitation = null, words = null, isPaused = false,
                isMicrophoneBusy = false, isFinished = false, clip = null, openMark = null, wordTexts = emptyMap()
            )
        }
    }

    fun goElsewhere() {
        state.value.recitation?.goElsewhere()
    }

    fun showHint() {
        state.value.recitation?.showHint()
    }

    /** Returns whether there was a word to check at this place of the image. */
    fun openWordAt(page: Int, imageX: Float, imageY: Float): Boolean {
        val marks = state.value.takeIf { it.isReciting && it.pointsOutWords }?.recitation?.progress?.value?.marks.orEmpty()
        val markedWords = state.value.words?.getWords(page).orEmpty().filter { word -> marks.any { it.word == word.word } }
        val word = markedWords.findWordAt(imageX, imageY) ?: return false
        openWord(word.word)
        return true
    }

    fun openWord(word: QuranWord) {
        val mark = state.value.recitation?.progress?.value?.marks?.find { it.word == word } ?: return
        clipJob?.cancel()
        state.update { it.copy(openMark = mark, clip = null) }
        showSheet(RecitationSheet.WORD)
    }

    fun acceptWord() {
        val mark = state.value.openMark ?: return
        state.value.recitation?.accept(mark.word)
        goBack()
    }

    /** The microphone is off in the meantime. The user then goes on from this word. */
    fun hearWord(isWholeAyah: Boolean) {
        val word = state.value.openMark?.word ?: return
        clipJob?.cancel()
        // Otherwise its dock would hide that the microphone is on afterwards.
        audioController.stop()
        clipJob = viewModelScope.launch {
            state.update { it.copy(clip = Clip(word, isWholeAyah), isPaused = false) }
            if (!state.value.isFinished) showSheet(null)
            val source = if (isWholeAyah) getAyahSource(word) else WordRecordings.getUrl(word)
            if (!clipPlayer.play(source)) messageChannel.trySend(RecitationMessage.AUDIO_FAILED)
            onClipEnd(word)
        }
    }

    fun stopClip() {
        val word = state.value.clip?.word ?: return
        clipJob?.cancel()
        onClipEnd(word)
    }

    private fun onClipEnd(word: QuranWord) {
        if (state.value.isReciting) state.value.recitation?.retry(word)
        state.update { it.copy(clip = null) }
    }

    private suspend fun getAyahSource(word: QuranWord): String {
        val index = audioRepository.getIndex()
        val ayahId = index.getAyahId(word.surahId, word.ayahNumber)
        val reciter = state.value.reciter
        return audioFiles.getSavedFile(reciter, ayahId) ?: audioFiles.getUrl(reciter, ayahId, index)
    }

    fun setOptions(options: RecitationOptions) {
        val previous = state.value.options
        state.update { it.copy(options = options) }
        state.value.recitation?.let {
            it.pointsOutWords = state.value.pointsOutWords
            it.checks = state.value.checks
        }
        // Lets the user feel or hear what they chose.
        if (options.alert != previous.alert) alerter.alert(options.alert)
        viewModelScope.launch {
            flagRepository.setFlag(POINTS_OUT_FLAG, if (options.pointsOutWords) 1 else 0)
            flagRepository.setFlag(ALERT_FLAG, options.alert.code)
            flagRepository.setFlag(SIMILAR_LETTERS_FLAG, if (options.hasSimilarLetters) 1 else 0)
            flagRepository.setFlag(HARAKAT_FLAG, if (options.hasHarakat) 1 else 0)
            flagRepository.setFlag(SHADDA_FLAG, if (options.hasShadda) 1 else 0)
        }
    }

    private suspend fun loadWordTexts(marks: List<WordMark>) {
        val index = audioRepository.getIndex()
        marks.map { index.getAyahId(it.word.surahId, it.word.ayahNumber) }
            .distinct()
            .filterNot { it in state.value.wordTexts }
            .forEach { ayahId ->
                val texts = wordRepository.getWordTexts(ayahId)
                state.update { it.copy(wordTexts = it.wordTexts + (ayahId to texts)) }
            }
    }

    private fun createUiState(
        state: State,
        progress: RecitationProgress?,
        downloadState: RecitationDownloadState,
        engineState: EngineState
    ): RecitationUiState {
        val uiState = RecitationUiState(
            sheet = state.sheet,
            hasPreviousSheet = state.previousSheet != null,
            downloadState = downloadState,
            engineState = engineState,
            isMicrophoneBlocked = state.isMicrophoneBlocked,
            options = state.options,
            surahs = state.index?.surahs.orEmpty(),
            selection = state.selection,
            selectedAyahCount = state.plan?.ayahCount ?: 0,
            reciter = state.reciter
        )
        val recitation = state.recitation ?: return uiState
        if (progress == null || state.words == null) return uiState

        val marks = if (state.pointsOutWords) progress.marks else emptyList()
        val nextWord = recitation.getNextWord(progress)
        val nextStart = recitation.getNextStart(progress)
        return uiState.copy(
            ongoing = OngoingRecitation(
                mode = recitation.setup.mode,
                status = getStatus(state, progress, nextStart),
                ayahNumber = (state.clip?.word ?: progress.guess ?: nextStart ?: progress.word)?.ayahNumber,
                elsewhere = progress.elsewhere?.let { word ->
                    state.index?.let { RecitedPlace(it.getSurah(word.surahId), word.ayahNumber) }
                }
            ),
            pages = getPages(state, state.words, recitation.setup, progress, nextStart, marks),
            pageToShow = if (state.isFinished) null else (nextWord ?: progress.word)?.let(state.words::getPage),
            isFinished = state.isFinished,
            wordsToCheck = marks.mapNotNull { getWordToCheck(it, state) },
            correctedWords =
                if (state.isFinished) progress.correctedMarks.mapNotNull { getWordToCheck(it, state) } else emptyList(),
            openWord = state.openMark?.let { getWordToCheck(it, state) }
        )
    }

    private fun getStatus(state: State, progress: RecitationProgress, nextStart: QuranWord?): RecitationStatus = when {
        state.clip != null ->
            if (state.clip.isWholeAyah) RecitationStatus.PLAYING_AYAH else RecitationStatus.PLAYING_WORD
        state.isMicrophoneBusy -> RecitationStatus.MICROPHONE_BUSY
        state.isPaused -> RecitationStatus.PAUSED
        progress.retryWord != null -> RecitationStatus.RETRYING
        progress.guess != null && !state.isWaiting -> RecitationStatus.LISTENING
        progress.candidates.isNotEmpty() && !state.isWaiting -> RecitationStatus.FINDING_PLACE
        nextStart != null -> RecitationStatus.STARTING
        state.isWaiting -> RecitationStatus.WAITING
        progress.word == null -> RecitationStatus.STARTING
        !progress.hasPlace -> RecitationStatus.FINDING_PLACE
        else -> RecitationStatus.LISTENING
    }

    private fun getPages(
        state: State,
        words: QuranPageWords,
        setup: RecitationSetup,
        progress: RecitationProgress,
        nextStart: QuranWord?,
        marks: List<WordMark>
    ): RecitedPages {
        val clip = state.clip
        val currentWords = when {
            clip != null && clip.isWholeAyah -> words.getAyahWords(clip.word.surahId, clip.word.ayahNumber)
            clip != null -> listOf(clip.word)
            state.isFinished -> emptyList()
            progress.guess != null -> listOf(progress.guess)
            // Shows where to start, but not when the words are hidden.
            nextStart != null -> listOf(nextStart).filterNot { setup.isHidden(it, progress) }
            !progress.hasPlace -> emptyList()
            else -> listOfNotNull(progress.retryWord ?: progress.word)
        }
        return RecitedPages(
            words = words,
            currentWords = currentWords.toSet(),
            markedWords = marks.map { it.word }.toSet(),
            isHidden = { word -> !state.isFinished && setup.isHidden(word, progress) }
        )
    }

    private fun getWordToCheck(mark: WordMark, state: State): WordToCheck? {
        val index = state.index ?: return null
        val word = mark.word
        val texts = state.wordTexts[index.getAyahId(word.surahId, word.ayahNumber)].orEmpty()
        return WordToCheck(
            word = word,
            surah = index.getSurah(word.surahId),
            kind = mark.kind,
            sound = mark.sound,
            text = texts.getOrNull(WordSource.AYAH_TEXT.getNumber(word) - 1).orEmpty()
        )
    }

    override fun onCleared() {
        state.value.recitation?.cancel()
        engine.release()
    }

    private companion object {
        const val POINTS_OUT_FLAG = "recite_points_out_words"
        const val ALERT_FLAG = "recite_alert"
        const val SIMILAR_LETTERS_FLAG = "recite_similar_letters"
        const val HARAKAT_FLAG = "recite_harakat"
        const val SHADDA_FLAG = "recite_shadda"
    }
}
