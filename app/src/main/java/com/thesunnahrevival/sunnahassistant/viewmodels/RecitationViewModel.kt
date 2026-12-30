package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import com.thesunnahrevival.sunnahassistant.audio.ClipResult
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioController
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackPrompter
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.recitation.Departure
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.Microphone
import com.thesunnahrevival.sunnahassistant.recitation.QuranPageWords
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.QuranWordRepository
import com.thesunnahrevival.sunnahassistant.recitation.Recitation
import com.thesunnahrevival.sunnahassistant.recitation.RecitationAlerter
import com.thesunnahrevival.sunnahassistant.recitation.RecitationChecks
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownload
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.RecitationEngine
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.RecitationOptions
import com.thesunnahrevival.sunnahassistant.recitation.RecitationOptionsRepository
import com.thesunnahrevival.sunnahassistant.recitation.RecitationPassage
import com.thesunnahrevival.sunnahassistant.recitation.RecitationProgress
import com.thesunnahrevival.sunnahassistant.recitation.RecitationResult
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSetup
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSwitches
import com.thesunnahrevival.sunnahassistant.recitation.WordMark
import com.thesunnahrevival.sunnahassistant.recitation.WordRecordings
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationDebugTools
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationLogs
import com.thesunnahrevival.sunnahassistant.recitation.findWordAt
import com.thesunnahrevival.sunnahassistant.recitation.getLeadIns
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
    private val optionsRepository: RecitationOptionsRepository,
    private val switches: RecitationSwitches,
    private val usageAnalytics: UsageAnalytics,
    private val feedbackPrompter: FeedbackPrompter,
    logs: RecitationLogs
) : ViewModel(), RecitationSetupHandler {

    private val state = MutableStateFlow(RecitationState())
    private val progress: Flow<RecitationProgress?> =
        state.map { it.recitation }.distinctUntilChanged().flatMapLatest { it?.progress ?: flowOf(null) }

    val debugTools = RecitationDebugTools(logs, clipPlayer, audioController, viewModelScope)

    val uiState: StateFlow<RecitationUiState> = combine(state, progress, download.state, engine.state, debugTools.state, ::createRecitationUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecitationUiState())

    private val messageChannel = Channel<RecitationMessage>(Channel.BUFFERED)
    val messages: Flow<RecitationMessage> = messageChannel.receiveAsFlow()

    private var pageProfile: QuranPageProfile? = null
    private var visiblePage = 1
    private var clipJob: Job? = null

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
        val options = optionsRepository.getOptions()
        val hasAgreed = optionsRepository.hasAgreedToChecks()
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
            usageAnalytics.countOpened(AppFeature.RECITE)
            setAvailableChecks(availability.checks)
            val isDownloaded = download.isDone()
            val isDownloading = !isDownloaded && download.isStarted()
            val selection = ListeningSelection.Pages(page, page)
            val plan = audioRepository.getPlan(selection) ?: return@launch
            state.update { it.copy(selection = selection, plan = plan) }
            if (isDownloaded) engine.prepare(this@RecitationViewModel)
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

    fun showSheet(sheet: RecitationSheet?) = state.update { state ->
        val previousSheet = when (sheet) {
            RecitationSheet.SURAHS, RecitationSheet.PAGES, RecitationSheet.AYAHS -> RecitationSheet.HIFDH_SETUP
            RecitationSheet.HIFDH_SETUP -> RecitationSheet.MODES
            RecitationSheet.PRIVACY, RecitationSheet.AGREEMENT -> when (state.sheet) {
                sheet -> state.previousSheet
                RecitationSheet.DEBUG_RECORDINGS ->
                    if (state.recitation == null) RecitationSheet.MODES else RecitationSheet.OPTIONS
                else -> state.sheet
            }
            RecitationSheet.DEBUG_RECORDINGS -> RecitationSheet.PRIVACY
            RecitationSheet.WORD -> if (state.isFinished) RecitationSheet.RESULT else null
            else -> null
        }
        state.copy(sheet = sheet, previousSheet = previousSheet)
    }

    fun goBack() = showSheet(state.value.previousSheet)

    override fun closeSheet() {
        pendingStart = null
        if (state.value.isFinished) close() else showSheet(null)
    }

    override fun prepare() {
        showSheet(RecitationSheet.PREPARING)
        viewModelScope.launch { if (download.isDone()) engine.prepare(this@RecitationViewModel) else download.start() }
    }

    override fun cancelDownload() {
        download.cancel()
        closeSheet()
    }

    private fun onDownloadChange(downloadState: RecitationDownloadState) {
        if (state.value.sheet != RecitationSheet.PREPARING) return
        when (downloadState) {
            RecitationDownloadState.Done -> engine.prepare(this)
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
     * before. Otherwise the ayahs after them are hidden too, and the user can go on with those. The list with what is left to check comes back afterwards.
     */
    fun repeatAyahs(word: QuranWord?) {
        val result = state.value.result ?: return
        val setup = state.value.recitation?.setup ?: return
        val marks = result.marks.filter { word == null || it.word.isInSameAyahAs(word) }
        if (marks.isEmpty()) return
        start(result) { words ->
            val passages = getPassagesToRepeat(marks, words)
            when (setup.mode) {
                RecitationMode.READ -> RecitationSetup(setup.mode, passages)
                RecitationMode.HIFDH -> RecitationSetup(
                    mode = setup.mode,
                    passages = passages,
                    testedPassages = setup.testedPassages,
                    leadIns = getLeadIns(marks, words)
                )
            }
        }
    }

    /** Only in debug builds: a recording takes the place of the user. */
    fun replayRecording(mode: RecitationMode) {
        val replay = debugTools.createReplay(mode, onEnd = ::finish) ?: return
        start(microphone = replay.microphone, getSetup = replay.getSetup)
    }

    /**
     * With the [result] of a recitation before, when its ayahs are repeated. The [microphone] is another one than
     * that of the phone in a replay.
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
            val replayPage = if (isReplay) words.getPage(setup.passages.first().firstWord) else null
            debugTools.isReplay = isReplay
            val recitation = createRecitation(setup, words, microphone, replayPage ?: visiblePage)
            state.update {
                it.copy(recitation = recitation, words = words, reciter = reciter, result = result, replayPage = replayPage)
            }
            recitation.pointsOutWords = state.value.pointsOutWords
            if (!isReplay) countRecitation(setup.mode)
        }
    }

    private fun countRecitation(mode: RecitationMode) {
        usageAnalytics.countUsed(AppFeature.RECITE)
        usageAnalytics.countUsed(
            when (mode) {
                RecitationMode.READ -> AppFeature.READ_WITH_ME
                RecitationMode.HIFDH -> AppFeature.HIFDH_TEST
            }
        )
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
                if (hasFailed) messageChannel.trySend(RecitationMessage.RECITATION_FAILED) else askForFeedback()
                showResult()
            }
        }
    )

    private fun askForFeedback() {
        val progress = state.value.recitation?.progress?.value ?: return
        if (!debugTools.isReplay) feedbackPrompter.onRecited(progress.recitedWordCount)
    }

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
        debugTools.isReplay = false
        state.value.recitation?.cancel()
        state.update {
            it.copy(
                sheet = null, previousSheet = null, recitation = null, words = null, isPaused = false,
                isMicrophoneBusy = false, isFinished = false, result = null, clip = null, openMark = null, replayPage = null,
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
        play(RecitationClip(mark, isWholeAyah))
    }

    fun hearAgain() {
        state.value.lastClip?.let(::play)
    }

    /** The microphone is off in the meantime. The user then goes on from this word. */
    private fun play(clip: RecitationClip) {
        val (mark, isWholeAyah) = clip
        val word = mark.word
        val words = state.value.words ?: return
        clipJob?.cancel()
        debugTools.stop()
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
                // Such as a call. The microphone must not come on then.
                if (result == ClipResult.INTERRUPTED) pause()
                if (result != ClipResult.PLAYED) break
            }
            onClipEnd(word)
        }
    }

    /** Only in debug builds: what the user themselves said instead of the open word to check. */
    fun hearOwnWord() {
        val mark = state.value.openMark ?: return
        stopClip()
        debugTools.playOwnWords(mark.word, mark.lastWord)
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
        viewModelScope.launch { optionsRepository.save(options) }
    }

    /** The user knows that the checks can be wrong. They are asked only once. */
    fun agreeToChecks() {
        val options = state.value.optionsToAgreeTo ?: return
        state.update { it.copy(hasAgreedToChecks = true, optionsToAgreeTo = null) }
        viewModelScope.launch { optionsRepository.agreeToChecks() }
        goBack()
        setOptions(options)
    }

    private suspend fun loadWordTexts(marks: List<WordMark>) {
        val index = audioRepository.getIndex()
        val heardAyahIds = marks.mapNotNull { mark -> mark.heardWord?.let { index.getAyahId(it) } }
        (marks.flatMap { index.getAyahId(it.word)..index.getAyahId(it.lastWord) } + heardAyahIds)
            .distinct()
            .filterNot { it in state.value.wordTexts }
            .forEach { ayahId ->
                val texts = wordRepository.getWordTexts(ayahId)
                state.update { it.copy(wordTexts = it.wordTexts + (ayahId to texts)) }
            }
    }

    override fun onCleared() {
        // Many leave the reader without finishing first.
        if (state.value.isReciting) askForFeedback()
        state.value.recitation?.cancel()
        engine.release(this)
    }
}
