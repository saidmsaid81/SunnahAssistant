package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import com.thesunnahrevival.sunnahassistant.audio.ClipResult
import com.thesunnahrevival.sunnahassistant.audio.ListeningPlan
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioController
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.audio.QuranIndex
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.recitation.Departure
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
import com.thesunnahrevival.sunnahassistant.recitation.RecitationLogs
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.RecitationPassage
import com.thesunnahrevival.sunnahassistant.recitation.RecitationProgress
import com.thesunnahrevival.sunnahassistant.recitation.RecitationResult
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSetup
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSwitches
import com.thesunnahrevival.sunnahassistant.recitation.RecordingMicrophone
import com.thesunnahrevival.sunnahassistant.recitation.SavedRecording
import com.thesunnahrevival.sunnahassistant.recitation.SoundSaving
import com.thesunnahrevival.sunnahassistant.recitation.WordMark
import com.thesunnahrevival.sunnahassistant.recitation.WordRecordings
import com.thesunnahrevival.sunnahassistant.recitation.WordSource
import com.thesunnahrevival.sunnahassistant.recitation.findWordAt
import com.thesunnahrevival.sunnahassistant.recitation.getPassagesToRepeat
import com.thesunnahrevival.sunnahassistant.recitation.toResult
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
import kotlinx.coroutines.flow.first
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
    private val flagRepository: FlagRepository,
    private val switches: RecitationSwitches,
    private val logs: RecitationLogs
) : ViewModel(), RecitationSetupHandler {

    private data class Clip(val mark: WordMark, val isWholeAyah: Boolean)

    private data class State(
        val sheet: RecitationSheet? = null,
        /** Where the arrow in [sheet] goes to. */
        val previousSheet: RecitationSheet? = null,
        val isMicrophoneBlocked: Boolean = false,
        val options: RecitationOptions = RecitationOptions(),
        val hasAgreedToChecks: Boolean = false,
        /** Chosen when the user agrees. */
        val optionsToAgreeTo: RecitationOptions? = null,
        val availableChecks: RecitationChecks = RecitationChecks(),
        /** What was on when the sheet was opened, and is no longer available. */
        val removedChecks: RecitationChecks = RecitationChecks(),
        val index: QuranIndex? = null,
        val selection: ListeningSelection? = null,
        val plan: ListeningPlan? = null,
        val isRepeating: Boolean = false,
        val reciter: Reciter = Reciter.DEFAULT,
        val recitation: Recitation? = null,
        val words: QuranPageWords? = null,
        /** False when the app is in the background. */
        val isVisible: Boolean = true,
        val isPaused: Boolean = false,
        val isMicrophoneBusy: Boolean = false,
        val isWaiting: Boolean = false,
        val isFinished: Boolean = false,
        /** While the ayahs to check are recited again, it is the one from before. */
        val result: RecitationResult? = null,
        val clip: Clip? = null,
        val lastClip: Clip? = null,
        val openMark: WordMark? = null,
        val openRecording: SavedRecording? = null,
        val isOwnSoundPlaying: Boolean = false,
        /** Where a recording starts, until the first word is heard. */
        val startPage: Int? = null,
        /** The words of each ayah with a word to check, by the id of the ayah. */
        val wordTexts: Map<Int, List<String>> = emptyMap()
    ) {
        val isReciting: Boolean get() = recitation != null && !isFinished

        val isListening: Boolean get() = isReciting && isVisible && !isPaused && sheet == null && clip == null

        val pointsOutWords: Boolean
            get() = options.pointsOutWords || recitation?.setup?.mode == RecitationMode.HIFDH

        /** The words that the user can open now. */
        fun getMarks(progress: RecitationProgress?): List<WordMark> = when {
            !pointsOutWords -> emptyList()
            isFinished -> result?.marks.orEmpty()
            else -> progress?.marks.orEmpty()
        }

        val checks: RecitationChecks
            get() = RecitationChecks(options.hasSimilarLetters, options.hasHarakat)
    }

    private val state = MutableStateFlow(State())
    private val progress: Flow<RecitationProgress?> =
        state.map { it.recitation }.distinctUntilChanged().flatMapLatest { it?.progress ?: flowOf(null) }

    val uiState: StateFlow<RecitationUiState> = combine(state, progress, download.state, engine.state, logs.soundSaving, ::createUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, RecitationUiState())

    val isShown: StateFlow<Boolean> = switches.isShown.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val messageChannel = Channel<RecitationMessage>(Channel.BUFFERED)
    val messages: Flow<RecitationMessage> = messageChannel.receiveAsFlow()

    private var pageProfile: QuranPageProfile? = null
    private var visiblePage = 1
    private var clipJob: Job? = null
    private var ownSoundJob: Job? = null

    /** What starts as soon as the engine is ready. */
    private var pendingStart: (() -> Unit)? = null

    init {
        viewModelScope.launch { loadOptions() }
        viewModelScope.launch { switches.refresh() }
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
            val whatIsHeard = progress.map { Triple(it?.word, it?.candidates, it?.elsewhere) }
            combine(state.map { it.isListening }, whatIsHeard, ::Pair).distinctUntilChanged().collectLatest {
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
            hasHarakat = flagRepository.getIntFlag(HARAKAT_FLAG) == 1
        )
        val hasAgreed = flagRepository.getIntFlag(AGREED_FLAG) == 1
        state.update { it.copy(options = options, hasAgreedToChecks = hasAgreed) }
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
            val availability = switches.availability.first()
            if (!availability.isOn) {
                messageChannel.trySend(RecitationMessage.RECITE_IS_OFF)
                return@launch
            }
            setAvailableChecks(availability.checks)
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

    /** What is no longer available stays off when it comes back, until the user turns it on. */
    private fun setAvailableChecks(available: RecitationChecks) {
        val options = state.value.options
        val removed = RecitationChecks(
            hasSimilarLetters = options.hasSimilarLetters && !available.hasSimilarLetters,
            hasHarakat = options.hasHarakat && !available.hasHarakat
        )
        state.update { it.copy(availableChecks = available, removedChecks = removed) }
        setOptions(
            options.copy(
                hasSimilarLetters = options.hasSimilarLetters && available.hasSimilarLetters,
                hasHarakat = options.hasHarakat && available.hasHarakat
            )
        )
    }

    private fun getSheetWhenReady() =
        if (microphone.isAllowed) RecitationSheet.MODES else RecitationSheet.MICROPHONE

    fun showSheet(sheet: RecitationSheet?) {
        stopOwnSound()
        if (sheet == RecitationSheet.PRIVACY || sheet == RecitationSheet.RECORDINGS) logs.updateRecordings()
        state.update { it.withSheet(sheet) }
    }

    private fun State.withSheet(newSheet: RecitationSheet?): State {
        val previousSheet = when (newSheet) {
            RecitationSheet.SURAHS, RecitationSheet.PAGES, RecitationSheet.AYAHS -> RecitationSheet.HIFDH_SETUP
            RecitationSheet.HIFDH_SETUP, RecitationSheet.ALERTS -> RecitationSheet.MODES
            RecitationSheet.RECORDINGS -> RecitationSheet.PRIVACY
            RecitationSheet.RECORDING -> RecitationSheet.RECORDINGS
            RecitationSheet.PRIVACY, RecitationSheet.AGREEMENT -> when (sheet) {
                newSheet -> previousSheet
                RecitationSheet.RECORDINGS -> if (recitation == null) RecitationSheet.MODES else RecitationSheet.OPTIONS
                else -> sheet
            }
            RecitationSheet.WORD -> if (isFinished) RecitationSheet.RESULT else null
            else -> null
        }
        return copy(sheet = newSheet, previousSheet = previousSheet)
    }

    fun goBack() = showSheet(state.value.previousSheet)

    override fun closeSheet() {
        pendingStart = null
        if (state.value.isFinished) close() else showSheet(null)
    }

    override fun prepare() {
        showSheet(RecitationSheet.PREPARING)
        viewModelScope.launch { if (download.isDone()) engine.prepare() else download.start() }
    }

    override fun cancelDownload() {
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

    override fun onMicrophoneAnswer(isBlocked: Boolean) {
        state.update { it.copy(isMicrophoneBlocked = isBlocked && !microphone.isAllowed) }
        checkMicrophone()
    }

    override fun checkMicrophone() {
        if (state.value.sheet == RecitationSheet.MICROPHONE && microphone.isAllowed) showSheet(RecitationSheet.MODES)
    }

    fun setSelection(selection: ListeningSelection) {
        viewModelScope.launch {
            val plan = audioRepository.getPlan(selection) ?: return@launch
            state.update { it.copy(selection = selection, plan = plan) }
            showSheet(RecitationSheet.HIFDH_SETUP)
        }
    }

    fun setRepeating(isRepeating: Boolean) = state.update { it.copy(isRepeating = isRepeating) }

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
        val isRepeating = state.value.isRepeating
        start { RecitationSetup(RecitationMode.HIFDH, passages, isRepeating = isRepeating) }
    }

    /**
     * Only the ayah of [word], or all that have a word to check. They stay visible if they were visible
     * before. The list with what is left to check comes back afterwards.
     */
    fun repeatAyahs(word: QuranWord?) {
        val result = state.value.result ?: return
        val mode = state.value.recitation?.setup?.mode ?: return
        val marks = result.marks.filter { word == null || it.word.isInSameAyahAs(word) }
        if (marks.isEmpty()) return
        start(result) { words -> RecitationSetup(mode, getPassagesToRepeat(marks, words)) }
    }

    fun openRecording(recording: SavedRecording) {
        state.update { it.copy(openRecording = recording) }
        showSheet(RecitationSheet.RECORDING)
    }

    /** The app hears the open recording as if the user recites it now. */
    fun replayRecording(mode: RecitationMode) {
        val recording = state.value.openRecording ?: return
        val passage = recording.passage ?: return
        start(microphone = RecordingMicrophone(recording, logs, clipPlayer, onEnd = ::finish)) { words ->
            when (mode) {
                RecitationMode.READ -> {
                    val rest = words.getRestOfSurah(passage.surahId, passage.ayahs.first)
                    RecitationSetup(mode, listOf(rest), isOpenEnded = true)
                }
                RecitationMode.HIFDH -> RecitationSetup(mode, listOf(passage))
            }
        }
    }

    /**
     * With the [result] of a recitation before, when its ayahs are repeated. Another [microphone] than the one of
     * the phone plays a recording.
     */
    private fun start(
        result: RecitationResult? = null,
        microphone: Microphone = this.microphone,
        getSetup: (QuranPageWords) -> RecitationSetup
    ) {
        if (!microphone.isAllowed) {
            showSheet(RecitationSheet.MICROPHONE)
            return
        }
        val profile = pageProfile ?: return
        if (engine.state.value != EngineState.Ready) {
            pendingStart = { start(result, microphone, getSetup) }
            prepare()
            return
        }
        viewModelScope.launch {
            val words = wordRepository.getPageWords(profile)
            val reciter = Reciter.ofCode(flagRepository.getIntFlag(Reciter.FLAG))
            audioController.stop()
            close()
            val setup = getSetup(words)
            val isReplay = microphone != this@RecitationViewModel.microphone
            val startPage = if (isReplay) words.getPage(setup.passages.first().firstWord) else null
            logs.isReplay = isReplay
            val recitation = createRecitation(setup, words, microphone, startPage ?: visiblePage)
            state.update {
                it.copy(recitation = recitation, words = words, reciter = reciter, result = result, startPage = startPage)
            }
            recitation.pointsOutWords = state.value.pointsOutWords
        }
    }

    private fun createRecitation(
        setup: RecitationSetup,
        words: QuranPageWords,
        microphone: Microphone,
        visiblePage: Int
    ) = Recitation(
        setup = setup,
        checks = state.value.checks,
        visiblePage = visiblePage,
        words = words,
        engine = engine,
        microphone = microphone,
        scope = viewModelScope,
        listener = object : Recitation.Listener {
            override fun onNewMark() = alerter.alert(state.value.options.alert)

            override fun onPlaceLeft() = alerter.alert(state.value.options.alert)

            override fun onMicrophoneBusy() = state.update { it.copy(isPaused = true, isMicrophoneBusy = true) }

            override fun onEnd(hasFailed: Boolean) {
                if (hasFailed) messageChannel.trySend(RecitationMessage.RECITATION_FAILED)
                showResult()
            }
        }
    )

    private fun showResult() {
        val progress = state.value.recitation?.progress?.value
        val previousResult = state.value.result
        val isAnythingHeard = progress != null && (progress.word != null || progress.rounds.isNotEmpty())
        if (progress == null || !isAnythingHeard && previousResult == null || !state.value.pointsOutWords) {
            close()
            return
        }
        clipJob?.cancel()
        val result = previousResult?.repeat(progress) ?: progress.toResult()
        state.update { it.copy(isFinished = true, result = result, clip = null) }
        showSheet(RecitationSheet.RESULT)
        viewModelScope.launch { loadWordTexts(result.marks + result.correctedMarks) }
    }

    fun pauseOrResume() = state.update { it.copy(isPaused = !it.isPaused, isMicrophoneBusy = false) }

    fun pause() {
        clipJob?.cancel()
        state.update { if (it.isReciting) it.copy(isPaused = true, clip = null) else it.copy(clip = null) }
    }

    override fun setVisible(isVisible: Boolean) {
        if (!isVisible) pause()
        state.update { it.copy(isVisible = isVisible) }
    }

    fun finish() {
        state.value.recitation?.finish()
    }

    /** Leaves no marks on the page. */
    private fun close() {
        clipJob?.cancel()
        stopOwnSound()
        logs.isReplay = false
        state.value.recitation?.cancel()
        state.update {
            it.copy(
                sheet = null, previousSheet = null, recitation = null, words = null, isPaused = false,
                isMicrophoneBusy = false, isFinished = false, result = null, clip = null, openMark = null, startPage = null,
                wordTexts = emptyMap()
            )
        }
    }

    fun goElsewhere() {
        state.value.recitation?.goElsewhere()
    }

    /** The user went back on purpose. */
    fun acceptGoingBack() {
        state.value.recitation?.acceptGoingBack()
    }

    /** The same, afterwards. */
    fun acceptDeparture(departure: Departure) = state.update { it.copy(result = it.result?.accept(departure)) }

    fun showHint() {
        state.value.recitation?.showHint()
    }

    /** Returns whether there was a word to check at this place of the image. */
    fun openWordAt(page: Int, imageX: Float, imageY: Float): Boolean {
        if (!state.value.isReciting) return false
        val marks = state.value.getMarks(state.value.recitation?.progress?.value)
        val markedWords =
            state.value.words?.getWords(page).orEmpty().filter { word -> marks.any { word.word in it.openWords } }
        val word = markedWords.findWordAt(imageX, imageY)?.word ?: return false
        marks.find { word in it.openWords }?.let(::openMark)
        return true
    }

    fun openWord(word: QuranWord) {
        findMark(word)?.let(::openMark)
    }

    private fun findMark(word: QuranWord): WordMark? =
        state.value.getMarks(state.value.recitation?.progress?.value).find { it.word == word }

    private fun openMark(mark: WordMark) {
        clipJob?.cancel()
        state.update { it.copy(openMark = mark, clip = null) }
        showSheet(RecitationSheet.WORD)
    }

    fun acceptWord() {
        val mark = state.value.openMark ?: return
        state.value.recitation?.accept(mark)
        clipJob?.cancel()
        state.update { it.copy(result = it.result?.accept(mark), clip = null) }
        goBack()
    }

    fun hearWord(word: QuranWord, isWholeAyah: Boolean) {
        val mark = state.value.openMark?.takeIf { it.word == word } ?: findMark(word) ?: return
        play(Clip(mark, isWholeAyah))
    }

    fun hearAgain() {
        state.value.lastClip?.let(::play)
    }

    /** The microphone is off in the meantime. The user then goes on from this word. */
    private fun play(clip: Clip) {
        val (mark, isWholeAyah) = clip
        val word = mark.word
        val words = state.value.words ?: return
        clipJob?.cancel()
        stopOwnSound()
        // Otherwise its dock would hide that the microphone is on afterwards.
        audioController.stop()
        clipJob = viewModelScope.launch {
            state.update { it.copy(clip = clip, lastClip = clip, isPaused = false) }
            if (!state.value.isFinished) showSheet(null)
            val sources = if (isWholeAyah) {
                (word.ayahNumber..mark.lastWord.ayahNumber).map { getAyahSource(word.surahId, it) }
            } else {
                words.getRange(word, mark.lastWord).map(WordRecordings::getUrl).distinct()
            }
            for (source in sources) {
                val result = clipPlayer.play(source)
                if (result == ClipResult.FAILED) messageChannel.trySend(RecitationMessage.AUDIO_FAILED)
                if (result != ClipResult.PLAYED) break
            }
            onClipEnd(word)
        }
    }

    /** What the user recited instead of the open word to check. */
    fun hearOwnWord() {
        val mark = state.value.openMark ?: return
        playOwnSound { logs.saveOwnClip(mark.word, mark.lastWord) }
    }

    fun hearRecording() {
        val name = state.value.openRecording?.name ?: return
        playOwnSound { logs.saveClip(name, 0..Long.MAX_VALUE / 2) }
    }

    /** The sheet stays open, so the microphone is off. */
    private fun playOwnSound(getSource: suspend () -> String?) {
        stopClip()
        stopOwnSound()
        audioController.stop()
        ownSoundJob = viewModelScope.launch {
            state.update { it.copy(isOwnSoundPlaying = true) }
            val source = getSource()
            val result = source?.let { clipPlayer.play(it) }
            if (result == null || result == ClipResult.FAILED) messageChannel.trySend(RecitationMessage.OWN_SOUND_MISSING)
            state.update { it.copy(isOwnSoundPlaying = false) }
        }
    }

    fun stopOwnSound() {
        ownSoundJob?.cancel()
        state.update { it.copy(isOwnSoundPlaying = false) }
    }

    fun stopClip() {
        val word = state.value.clip?.mark?.word ?: return
        clipJob?.cancel()
        onClipEnd(word)
    }

    private fun onClipEnd(word: QuranWord) {
        if (state.value.isReciting) state.value.recitation?.retry(word)
        state.update { it.copy(clip = null) }
    }

    private suspend fun getAyahSource(surahId: Int, ayahNumber: Int): String {
        val index = audioRepository.getIndex()
        return audioFiles.getSource(state.value.reciter, index.getAyahId(surahId, ayahNumber), index)
    }

    fun setOptions(options: RecitationOptions) {
        val previous = state.value.options
        val turnsCheckOn = options.hasSimilarLetters && !previous.hasSimilarLetters ||
            options.hasHarakat && !previous.hasHarakat
        if (turnsCheckOn && !state.value.hasAgreedToChecks) {
            state.update { it.copy(optionsToAgreeTo = options) }
            showSheet(RecitationSheet.AGREEMENT)
            return
        }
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
        }
    }

    /** The user knows that the checks can be wrong. They are asked only once. */
    fun agreeToChecks() {
        val options = state.value.optionsToAgreeTo ?: return
        state.update { it.copy(hasAgreedToChecks = true, optionsToAgreeTo = null) }
        viewModelScope.launch { flagRepository.setFlag(AGREED_FLAG, 1) }
        goBack()
        setOptions(options)
    }

    fun setSoundSaving(isOn: Boolean) = logs.setSoundSaving(isOn)

    fun deleteSounds() = logs.deleteSounds()

    private suspend fun loadWordTexts(marks: List<WordMark>) {
        val index = audioRepository.getIndex()
        marks.flatMap { index.getAyahId(it.word) .. index.getAyahId(it.lastWord) }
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
        engineState: EngineState,
        soundSaving: SoundSaving?
    ): RecitationUiState {
        val uiState = RecitationUiState(
            sheet = state.sheet,
            hasPreviousSheet = state.previousSheet != null,
            downloadState = downloadState,
            engineState = engineState,
            isMicrophoneBlocked = state.isMicrophoneBlocked,
            options = state.options,
            availableChecks = state.availableChecks,
            removedChecks = state.removedChecks,
            surahs = state.index?.surahs.orEmpty(),
            selection = state.selection,
            selectedAyahCount = state.plan?.ayahCount ?: 0,
            isRepeating = state.isRepeating,
            reciter = state.reciter,
            soundSaving = soundSaving,
            openRecording = state.openRecording,
            isOwnSoundPlaying = state.isOwnSoundPlaying
        )
        val recitation = state.recitation ?: return uiState
        if (progress == null || state.words == null) return uiState

        val marks = state.getMarks(progress)
        val nextWord = recitation.getNextWord(progress)
        val nextStart = recitation.getNextStart(progress)
        val elsewhere = progress.elsewhere?.let { state.getPlace(it) }
        val isHifdh = recitation.setup.mode == RecitationMode.HIFDH
        return uiState.copy(
            ongoing = OngoingRecitation(
                mode = recitation.setup.mode,
                status = getStatus(state, progress, nextStart),
                ayahNumber = (state.clip?.mark?.word ?: progress.guess ?: nextStart ?: progress.word)?.ayahNumber,
                elsewhere = elsewhere.takeUnless { isHifdh },
                lostPlace = if (elsewhere != null && isHifdh) {
                    state.getPlace(recitation.setup.passages.first().firstWord)
                        ?.let { start -> LostPlace(elsewhere, progress.word?.ayahNumber, start) }
                } else {
                    null
                },
                wentBack = progress.wentBack?.let { state.getDepartureToCheck(it) },
                round = if (recitation.setup.isRepeating) progress.rounds.size + 1 else null
            ),
            pages = getPages(state, state.words, recitation.setup, progress, nextStart, marks),
            pageToShow = if (state.isFinished) null else (nextWord ?: progress.word)?.let(state.words::getPage) ?: state.startPage,
            isFinished = state.isFinished,
            openWord = state.openMark?.let { state.getWordToCheck(it, state.words) }
        ).withResult(state, state.words)
    }

    private fun RecitationUiState.withResult(state: State, words: QuranPageWords): RecitationUiState {
        val result = state.result?.takeIf { state.isFinished } ?: return this
        return copy(
            ayahsToCheck = result.marks.groupBy { it.word.surahId to it.word.ayahNumber }.values
                .mapNotNull { state.getAyahToCheck(it, words) },
            departures = result.departures.mapNotNull { state.getDepartureToCheck(it) },
            roundCount = result.rounds.size,
            correctedWords = result.correctedMarks.mapNotNull { state.getWordToCheck(it, words) },
            playedWord = state.clip?.mark?.word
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
            clip != null && clip.isWholeAyah -> (clip.mark.word.ayahNumber..clip.mark.lastWord.ayahNumber)
                .flatMap { words.getAyahWords(clip.mark.word.surahId, it) }
            clip != null -> words.getRange(clip.mark.word, clip.mark.lastWord)
            state.isFinished -> emptyList()
            progress.guess != null -> listOf(progress.guess).filterNot { setup.isHidden(it, progress) }
            // Shows where to start, but not when the words are hidden.
            nextStart != null -> listOf(nextStart).filterNot { setup.isHidden(it, progress) }
            !progress.hasPlace -> emptyList()
            else -> listOfNotNull(progress.retryWord ?: progress.word)
        }
        return RecitedPages(
            words = words,
            currentWords = currentWords.toSet(),
            markedWords = marks.flatMap { words.getRange(it.openWords.start, it.lastWord) }.toSet(),
            isHidden = { word -> !state.isFinished && setup.isHidden(word, progress) }
        )
    }

    private fun State.getPlace(word: QuranWord): RecitedPlace? =
        index?.let { RecitedPlace(it.getSurah(word.surahId), word.ayahNumber) }

    private fun State.getDepartureToCheck(departure: Departure): DepartureToCheck? =
        getPlace(departure.to)?.let { DepartureToCheck(departure, it) }

    private fun State.getAyahToCheck(marks: List<WordMark>, words: QuranPageWords): AyahToCheck? {
        val word = marks.first().word
        val isSkipped = marks.any { it.isWholeAyahs(words) }
        return AyahToCheck(
            surah = index?.getSurah(word.surahId) ?: return null,
            numbers = word.ayahNumber..marks.maxOf { it.lastWord.ayahNumber },
            words = marks.mapNotNull { getWordToCheck(it, words) },
            text = if (isSkipped) {
                emptyList()
            } else {
                // Two words that are written as one are there once.
                words.getAyahWords(word.surahId, word.ayahNumber).groupBy(WordSource.AYAH_TEXT::getNumber).values
                    .map { same ->
                        AyahWord(getText(same.first()), isMarked = marks.any { mark -> same.any { it in mark.word..mark.lastWord } })
                    }
            }
        )
    }

    private fun State.getWordToCheck(mark: WordMark, words: QuranPageWords): WordToCheck? {
        val markedWords = words.getRange(mark.word, mark.lastWord)
        return WordToCheck(
            word = mark.word,
            surah = index?.getSurah(mark.word.surahId) ?: return null,
            kind = mark.kind,
            sound = mark.sound,
            text = markedWords.distinctBy { it.copy(number = WordSource.AYAH_TEXT.getNumber(it)) }.joinToString(" ") { getText(it) }.trim(),
            skipped = when {
                mark.isWholeAyahs(words) -> SkippedPart.Ayahs(mark.word.ayahNumber..mark.lastWord.ayahNumber)
                markedWords.size > 1 -> SkippedPart.Words(markedWords.size)
                else -> null
            },
            rounds = if (isFinished) result?.getRounds(mark).orEmpty() else emptyList()
        )
    }

    /** Empty until it is loaded. */
    private fun State.getText(word: QuranWord): String {
        val texts = index?.let { wordTexts[it.getAyahId(word)] }.orEmpty()
        return texts.getOrNull(WordSource.AYAH_TEXT.getNumber(word) - 1).orEmpty()
    }

    private fun QuranIndex.getAyahId(word: QuranWord): Int = getAyahId(word.surahId, word.ayahNumber)

    override fun onCleared() {
        state.value.recitation?.cancel()
        engine.release()
    }

    private companion object {
        const val POINTS_OUT_FLAG = "recite_points_out_words"
        const val ALERT_FLAG = "recite_alert"
        const val SIMILAR_LETTERS_FLAG = "recite_similar_letters"
        const val HARAKAT_FLAG = "recite_harakat"
        const val AGREED_FLAG = "recite_agreed_to_checks"
    }
}
