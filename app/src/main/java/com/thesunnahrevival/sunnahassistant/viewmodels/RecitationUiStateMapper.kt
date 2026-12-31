package com.thesunnahrevival.sunnahassistant.viewmodels

import com.thesunnahrevival.sunnahassistant.audio.QuranIndex
import com.thesunnahrevival.sunnahassistant.recitation.Departure
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.QuranPageWords
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.RecitationCheck
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.RecitationProgress
import com.thesunnahrevival.sunnahassistant.recitation.RecitationResult
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSetup
import com.thesunnahrevival.sunnahassistant.recitation.WordMark
import com.thesunnahrevival.sunnahassistant.recitation.WordSource
import com.thesunnahrevival.sunnahassistant.recitation.getShown
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationDebugState
import com.thesunnahrevival.sunnahassistant.utilities.withAyahMarker

internal fun createRecitationUiState(
    state: RecitationState,
    progress: RecitationProgress?,
    downloadState: RecitationDownloadState,
    engineState: EngineState,
    debugState: RecitationDebugState?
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
        debug = debugState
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
        pageToShow = if (state.isFinished) null else (nextWord ?: progress.word)?.let(state.words::getPage) ?: state.replayPage,
        isFinished = state.isFinished,
        openWord = state.openMark?.let { state.getWordToCheck(it, state.words) }
    ).withResult(state, state.words)
}

private fun RecitationUiState.withResult(state: RecitationState, words: QuranPageWords): RecitationUiState {
    val result = state.result?.takeIf { state.isFinished } ?: return this
    return copy(
        ayahsToCheck = state.getMarks(null).groupBy { it.word.surahId to it.word.ayahNumber }.values
            .mapNotNull { state.getAyahToCheck(it, words) },
        departures = result.departures.mapNotNull { state.getDepartureToCheck(it) },
        roundCount = result.rounds.size,
        correctedWords = result.correctedMarks.getShown(state.checks).mapNotNull { state.getWordToCheck(it, words) },
        checkSummaries = getCheckSummaries(state, result),
        playedWord = state.clip?.mark?.word
    )
}

private fun getCheckSummaries(state: RecitationState, result: RecitationResult): List<CheckSummary> {
    val summaries = RecitationCheck.entries.map { check ->
        CheckSummary(
            check = check,
            isOn = state.checks.isOn(check),
            toCheckCount = result.marks.count { it.check == check },
            acceptedCount = result.acceptedMarks.count { it.check == check }
        )
    }.filter { state.finishedChecks.isOn(it.check) || it.isOn || it.toCheckCount + it.acceptedCount > 0 }
    return if (summaries.size > 1) summaries else emptyList()
}

private fun getStatus(state: RecitationState, progress: RecitationProgress, nextStart: QuranWord?): RecitationStatus = when {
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
    state: RecitationState,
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

private fun RecitationState.getPlace(word: QuranWord): RecitedPlace? =
    index?.let { RecitedPlace(it.getSurah(word.surahId), word.ayahNumber) }

private fun RecitationState.getDepartureToCheck(departure: Departure): DepartureToCheck? =
    getPlace(departure.to)?.let { DepartureToCheck(departure, it) }

private fun RecitationState.getAyahToCheck(marks: List<WordMark>, words: QuranPageWords): AyahToCheck? {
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

private fun RecitationState.getWordToCheck(mark: WordMark, words: QuranPageWords): WordToCheck? {
    val markedWords = words.getRange(mark.word, mark.lastWord)
    return WordToCheck(
        word = mark.word,
        surah = index?.getSurah(mark.word.surahId) ?: return null,
        kind = mark.kind,
        sound = mark.sound,
        text = if (mark.isWholeAyahs(words)) getTextWithMarkers(markedWords) else getText(markedWords),
        heardText = mark.heardWord?.let { getText(it) }.orEmpty().trim(),
        skipped = when {
            mark.isWholeAyahs(words) -> SkippedPart.Ayahs(mark.word.ayahNumber..mark.lastWord.ayahNumber)
            markedWords.size > 1 -> SkippedPart.Words(markedWords.size)
            else -> null
        },
        rounds = if (isFinished) result?.getRounds(mark, checks).orEmpty() else emptyList(),
        check = mark.check
    )
}

private fun RecitationState.getTextWithMarkers(words: List<QuranWord>): String =
    words.groupBy { it.ayahNumber }
        .map { (ayahNumber, ayahWords) -> getText(ayahWords).let { if (it.isEmpty()) it else it.withAyahMarker(ayahNumber) } }
        .joinToString(" ").trim()

/** Two words that are written as one are there once. */
private fun RecitationState.getText(words: List<QuranWord>): String =
    words.distinctBy { it.copy(number = WordSource.AYAH_TEXT.getNumber(it)) }.joinToString(" ") { getText(it) }.trim()

/** Empty until it is loaded. */
private fun RecitationState.getText(word: QuranWord): String {
    val texts = index?.let { wordTexts[it.getAyahId(word)] }.orEmpty()
    return texts.getOrNull(WordSource.AYAH_TEXT.getNumber(word) - 1).orEmpty()
}

internal fun QuranIndex.getAyahId(word: QuranWord): Int = getAyahId(word.surahId, word.ayahNumber)
