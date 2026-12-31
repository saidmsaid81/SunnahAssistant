package com.thesunnahrevival.sunnahassistant.recitation

import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RecitationMode {
    /** The page is visible, and the user recites from there on. */
    READ,

    /** The words are hidden until they are recited. */
    HIFDH
}

data class RecitationSetup(
    val mode: RecitationMode,
    /** What is recited. */
    val passages: List<RecitationPassage>,
    /** True when [passages] is only the start, and the user goes on for as long as they like. */
    val isOpenEnded: Boolean = false,
    /** After the last ayah everything is hidden again, and the user starts over. */
    val isRepeating: Boolean = false,
    /** All that the user is tested on. When [passages] are only the ayahs to repeat, they can go on with the rest of it. */
    val testedPassages: List<RecitationPassage> = passages,
    /** The ayahs before those that were skipped. They are visible, because they say where to start. */
    val leadIns: List<RecitationPassage> = emptyList()
) {
    fun isHidden(word: QuranWord, progress: RecitationProgress): Boolean =
        mode == RecitationMode.HIFDH && !progress.isRevealed(word) && isTested(word)

    /** Not one that only comes after the ayahs to repeat. */
    fun isRepeated(word: QuranWord): Boolean = passages.any { word in it }

    private fun isTested(word: QuranWord): Boolean = when {
        leadIns.any { word in it } -> false
        isRepeated(word) -> true
        else -> word > passages.first().firstWord && testedPassages.any { word in it }
    }

    /** What the user can go on with after [passage], up to the end of the surah or of the test. */
    fun getRestAfter(passage: RecitationPassage): RecitationPassage? = testedPassages.firstNotNullOfOrNull { tested ->
        when {
            tested.surahId > passage.surahId -> tested
            tested.surahId < passage.surahId || tested.ayahs.last <= passage.ayahs.last -> null
            else -> tested.copy(ayahs = maxOf(tested.ayahs.first, passage.ayahs.last + 1)..tested.ayahs.last)
        }
    }
}

/** One time that the engine started, to follow [passage]. The next time, all of this starts again. */
private class FollowedPassage(
    val passage: RecitationPassage,
    /** The first place that was heard since the engine started. */
    var firstHeardWord: QuranWord? = null,
    /** The engine hears the last sound a second time. */
    var isCatchingUp: Boolean = false,
    /** What was recited before the engine started, which it does not know. */
    var wordsBeforeStart: Set<QuranWord> = emptySet()
) {
    /** The last word that was probably recited, before the engine is sure of the place. */
    var likelyWord: QuranWord? = null

    /** The engine expects the first word of the next ayah, and is not sure that it was recited. */
    var unsureEvent: EngineEvent.Heard? = null

    /** What the engine doubts about words that it is not sure of. */
    val unsureDoubts = mutableListOf<EngineEvent.Doubt>()

    /** What seems to be left out, until enough is heard of the ayah after it. */
    var possibleSkip: ClosedRange<QuranWord>? = null

    /** Set when the user goes on after the ayahs that are repeated. */
    var restToFollow: RecitationPassage? = null

    /** How many times in a row the user was heard in the passage that comes next. */
    var nextPassageCount = 0

    /** The user starts over, before the last passage. */
    var isBackAtStart = false
}

/**
 * One recitation, from the first sound until the user stops, or until everything is recited. It
 * belongs to [scope], and must be used on its thread.
 */
class Recitation(
    val setup: RecitationSetup,
    checks: RecitationChecks,
    /** The page that the user looks at. */
    var visiblePage: Int,
    private val words: QuranPageWords,
    private val engine: RecitationEngine,
    private val microphone: Microphone,
    private val scope: CoroutineScope,
    private val listener: Listener
) {
    interface Listener {
        /** There is one more word to check. */
        fun onNewMark()

        /** The user recites something else than what they chose, or went far back. */
        fun onPlaceLeft()

        /** Another app keeps the microphone. */
        fun onMicrophoneBusy()

        /** All is recited and checked, or the engine failed. */
        fun onEnd(hasFailed: Boolean)
    }

    /** False when words to check are not pointed out. */
    var pointsOutWords = true

    /** Can change halfway. */
    var checks: RecitationChecks = checks
        set(value) {
            if (field == value) return
            field = value
            val current = newPassage ?: passage
            val progress = _progress.value
            val word = listOfNotNull(progress.word, progress.retryWord).minOrNull()
            newPassage = when {
                word == null || word !in current -> current
                word == current.lastWord && progress.retryWord == null -> getPassageAfter(current) ?: newPassage
                // The user can still go back.
                !setup.isOpenEnded -> current
                else -> current.copy(ayahs = word.ayahNumber..current.ayahs.last)
            }
        }

    private val _progress = MutableStateFlow(RecitationProgress())
    val progress: StateFlow<RecitationProgress> = _progress.asStateFlow()

    /** A slow phone falls behind for a moment, but does not miss a word. */
    private val sound = Channel<FloatArray>(Channel.UNLIMITED)
    private var listening: Job? = null
    private var isFinishing = false

    /** What the engine follows now, and what was heard since it started. */
    private var following = FollowedPassage(setup.passages.first())
    private val passage get() = following.passage

    /** What the engine follows instead, from the next sound on. */
    private var newPassage: RecitationPassage? = null

    /** The engine still follows the place that the user has left. It starts again at the new place. */
    private var isMoving = false

    /** The first word that was heard at the new place. */
    private var newPlaceStart: QuranWord? = null

    /** Each time that the engine starts, it counts its doubts from the start. */
    private var startCount = 0

    /** From the first to the last word, when the user recites them again and again. */
    private val round: ClosedRange<QuranWord>? =
        if (setup.isRepeating) setup.passages.first().firstWord..setup.passages.last().lastWord else null

    /** How many times in a row the user was heard somewhere else. */
    private var elsewhereCount = 0

    private val job: Job = scope.launch {
        val hasFailed = try {
            followPassages()
            false
        } catch (_: RecitationException) {
            true
        }
        setListening(false)
        listener.onEnd(hasFailed)
    }

    fun setListening(isListening: Boolean) {
        if (!isListening) {
            listening?.cancel()
            listening = null
        } else if (listening?.isActive != true && !isFinishing) {
            listening = scope.launch { listen() }
        }
    }

    private suspend fun listen() {
        try {
            microphone.listen().collect(sound::send)
        } catch (_: MicrophoneUnavailableException) {
            listener.onMicrophoneBusy()
        }
    }

    /** The [listener] hears of it when the last words are checked. */
    fun finish() {
        if (isFinishing) return
        isFinishing = true
        setListening(false)
        sound.close()
    }

    /** Stops without a result. */
    fun cancel() {
        setListening(false)
        job.cancel()
    }

    /** The next word, or the rest of the ayah if that word is already shown. */
    fun showHint() {
        val current = _progress.value
        val next = (if (current.wentBack != null) current.leftAt?.let(::getWordAfter) else getNextWord(current)) ?: return
        _progress.update { progress ->
            val hint = if (progress.isRevealed(next)) words.getAyahWords(next.surahId, next.ayahNumber) else listOf(next)
            progress.reveal(hint)
        }
    }

    fun accept(mark: WordMark) = _progress.update { it.accept(mark, words) }

    /** The user goes back on purpose. */
    fun acceptGoingBack() = _progress.update { it.acceptGoingBack(words) }

    /** The user goes on from [word] again. */
    fun retry(word: QuranWord) {
        _progress.update { it.retry(word) }
        if (word !in (newPassage ?: passage)) newPassage = getPassageFrom(word)
    }

    private fun getPassageFrom(word: QuranWord): RecitationPassage = if (setup.isOpenEnded) {
        words.getRestOfSurah(word.surahId, word.ayahNumber)
    } else {
        (setup.passages + setup.testedPassages).first { word in it }
    }

    /** Follows the user to where they recite now. */
    fun goElsewhere() {
        _progress.value.elsewhere?.let { moveTo(it, it) }
    }

    private fun moveTo(firstWord: QuranWord, word: QuranWord) {
        elsewhereCount = 0
        _progress.update { it.moveTo(word) }
        startAgainFrom(firstWord)
    }

    private fun startAgainFrom(firstWord: QuranWord) {
        newPassage = words.getRestOfSurah(firstWord.surahId, firstWord.ayahNumber)
        newPlaceStart = firstWord
        isMoving = true
    }

    /** What is recited after what was heard. Null at the end, and when the user can start anywhere. */
    fun getNextWord(progress: RecitationProgress): QuranWord? {
        progress.retryWord?.let { return it }
        val word = progress.word ?: return if (setup.isOpenEnded) null else setup.passages.first().firstWord
        return getWordAfter(word)
    }

    private fun getWordAfter(word: QuranWord): QuranWord? {
        val next = words.getNext(word)
        // The user can go on after the ayahs that are repeated.
        val passages = if (setup.isRepeated(word)) setup.passages else setup.testedPassages
        val isRecited = setup.isOpenEnded || passages.any { next != null && next in it }
        if (isRecited) return next
        return setup.passages.map { it.firstWord }.find { it > word }
            ?: next?.takeIf { setup.testedPassages.any { tested -> it in tested } }
    }

    /** Where the user has to start now, when that does not simply follow on what was heard. */
    fun getNextStart(progress: RecitationProgress): QuranWord? {
        if (progress.retryWord != null) return null
        return getNextWord(progress)?.takeIf { it != progress.word?.let(words::getNext) }
    }

    private suspend fun followPassages() {
        var next: RecitationPassage? = passage
        var carriedSound = emptyList<FloatArray>()
        while (next != null && !isFinishing) {
            carriedSound = follow(next, carriedSound)
            next = newPassage ?: following.restToFollow
                ?: getPassageAfter(next).takeUnless { following.isBackAtStart } ?: startNextRound()
            newPassage = null
        }
    }

    private fun startNextRound(): RecitationPassage? {
        if (!setup.isRepeating || isFinishing) return null
        _progress.update { it.startRound() }
        return setup.passages.first()
    }

    private fun endWith(event: EngineEvent.Heard) =
        _progress.update { it.endWith(event.word, words.getRange(event.firstWord, event.word)) }

    private fun getPassageAfter(passage: RecitationPassage): RecitationPassage? = if (setup.isOpenEnded) {
        words.getNext(passage.lastWord)?.let { words.getRestOfSurah(it.surahId, it.ayahNumber) }
    } else {
        setup.passages.find { it.firstWord > passage.lastWord }
    }

    private val RecitationPassage.lastWord get() = words.getAyahWords(surahId, ayahs.last).last()

    /**
     * Returns the sound that is not followed yet: after the last word the user may already have started
     * the next surah.
     */
    private suspend fun follow(passage: RecitationPassage, carriedSound: List<FloatArray>): List<FloatArray> = coroutineScope {
        startCount++
        following = FollowedPassage(
            passage = passage,
            firstHeardWord = newPlaceStart,
            isCatchingUp = isMoving,
            wordsBeforeStart = _progress.value.revealedWords
        )
        isMoving = false
        newPlaceStart = null
        if (!setup.isOpenEnded) _progress.update { it.keepPlace() }
        val session = engine.start(passage, checks, checksStarts = setup.mode == RecitationMode.HIFDH)
        try {
            val lastWord = passage.lastWord
            var isAtEnd = false
            var isLastWordHeard = false
            var samplesAtEnd = 0
            // Everything since the last word that belongs to this passage.
            var tail = emptyList<FloatArray>()
            val events = launch(start = CoroutineStart.UNDISPATCHED) {
                session.events.collect { event ->
                    // Not when the user recites something else, that comes later in the Quran.
                    if (event is EngineEvent.Heard) {
                        val isClear = event.unclearFrom == null
                        if (event.word in passage && isClear && !isLastWordHeard) tail = emptyList()
                        val wasAtEnd = isAtEnd
                        val wasLastWordHeard = isLastWordHeard
                        isAtEnd = lastWord in event.firstWord..event.word
                        isLastWordHeard = isAtEnd && isClear
                        if (isAtEnd && !wasAtEnd || isLastWordHeard && !wasLastWordHeard) samplesAtEnd = 0
                    }
                    onEvent(event)
                }
            }
            // For when the user turns out to be somewhere else.
            var lastSound = carriedSound
            carriedSound.forEach { session.listenTo(it) }
            following.isCatchingUp = false
            for (samples in sound) {
                if (newPassage != null) {
                    tail = if (isMoving) lastSound + samples else listOf(samples)
                    break
                }
                session.listenTo(samples)
                tail = tail + samples
                lastSound = (lastSound + samples).takeLastSamples(MAX_TAIL_SAMPLES)
                samplesAtEnd += samples.size
                if (isLastWordHeard && samplesAtEnd >= getTailSamples(passage)) break
                if (following.nextPassageCount >= SURE_AFTER_COUNT) break
                if (isAtEnd && samplesAtEnd >= MAX_TAIL_SAMPLES) {
                    // It never became clear, so the sound may still belong to the last word.
                    tail = emptyList()
                    break
                }
                tail = tail.takeLastSamples(MAX_TAIL_SAMPLES)
            }
            // The place that the user has left does not matter anymore.
            if (isMoving) events.cancel() else session.finish()
            events.join()
            // Nothing comes after it that could make it sure.
            if (newPassage == null) following.unsureEvent?.takeIf { it.word == passage.lastWord }?.let {
                checkUnsureDoubts()
                endWith(it)
            }
            tail
        } finally {
            session.close()
        }
    }

    private fun onEvent(event: EngineEvent) {
        if (isMoving || following.isCatchingUp && isKnownAlready(event)) return
        when (event) {
            is EngineEvent.Heard -> hearSomewhere(event)
            is EngineEvent.Guess -> guess(event)
            EngineEvent.PlaceLost -> _progress.update { it.losePlace() }
            is EngineEvent.Doubt -> doubt(event)
        }
    }

    private fun hearSomewhere(event: EngineEvent.Heard) {
        val next = findNextPassage(event.word)
        when {
            isBasmalaOfNextSurah(event.word) -> Unit
            isExpected(event.word) -> hear(event)
            next != null -> hearNextPassage(next, event)
            isRoundStart(event.word) -> {
                hearNextPassage(setup.passages.first(), event)
                following.isBackAtStart = following.nextPassageCount >= SURE_AFTER_COUNT
            }
            setup.isOpenEnded -> hearElsewhere(event)
            else -> leavePlace(event)
        }
    }

    /** Of what it hears a second time, only what comes after the word that was already shown is new. */
    private fun isKnownAlready(event: EngineEvent): Boolean = when (event) {
        is EngineEvent.Doubt -> false
        is EngineEvent.Heard -> _progress.value.word?.let { event.word <= it || !it.isShortlyBefore(event.word) } == true
        else -> true
    }

    /** The user started further down the page than its first ayah. */
    private fun isLateStart(event: EngineEvent.Heard): Boolean = setup.isOpenEnded && following.firstHeardWord == null &&
        event.word in passage && event.firstWord.ayahNumber > passage.ayahs.first

    private fun hear(event: EngineEvent.Heard) {
        // Otherwise the engine keeps looking for the ayahs before, and only points out words at the very end.
        if (isLateStart(event)) startAgainFrom(event.firstWord)
        val isGoingOn = elsewhereCount == 0 && following.firstHeardWord != null
        elsewhereCount = 0
        following.restToFollow = null
        following.nextPassageCount = 0
        following.firstHeardWord = minOf(event.firstWord, following.firstHeardWord ?: event.firstWord)
        if (isGuessWhileRetrying(event)) return
        val sureWord = getSureWord(event)
        val previous = _progress.value
        if (sureWord != null && previous.word != null && sureWord < previous.word) {
            // These are still about the place that the user has left.
            following.unsureEvent = null
            checkUnsureDoubts()
        }
        following.unsureEvent = event.takeIf { it.word != sureWord }
        if (sureWord != null) {
            val isClear = setup.mode == RecitationMode.HIFDH
            _progress.update { it.hear(event.copy(word = sureWord), words, isClear, round) }
            onPlaceChange(previous, _progress.value)
            checkSkip(event, sureWord, previous.word.takeIf { isGoingOn && previous.retryWord == null })
        }
        if (following.unsureEvent == null) checkUnsureDoubts()
    }

    /** After a word was played, the user goes back to it or to the start of its ayah. The engine needs a few words for that. */
    private fun isGuessWhileRetrying(event: EngineEvent.Heard): Boolean {
        val progress = _progress.value
        val retryWord = progress.retryWord ?: return false
        val leftAt = progress.word ?: return false
        return when {
            event.word > leftAt ->
                event.word != passage.lastWord && words.getRange(leftAt, event.word).size <= MAX_WORDS_AHEAD + 1
            // It only says again where the user was before.
            event.word == leftAt -> leftAt != retryWord && !event.firstWord.isInSameAyahAs(retryWord)
            event.word < retryWord && !event.word.isInSameAyahAs(retryWord) ->
                words.getRange(event.firstWord, event.word).size < SURE_AFTER_COUNT
            else -> false
        }
    }

    /**
     * The user went on from [previous] with the start of a later ayah. The engine only says so some ayahs later,
     * and sometimes takes it back.
     */
    private fun checkSkip(event: EngineEvent.Heard, sureWord: QuranWord, previous: QuranWord?) {
        val start = event.firstWord
        if (previous != null && start > previous && start.number == 1) {
            val skipped = words.getRange(previous, start).drop(1).dropLast(1)
            if (skipped.size >= MIN_SKIPPED_WORDS) following.possibleSkip = skipped.first()..skipped.last()
        }
        val skip = following.possibleSkip ?: return
        if (words.getNext(skip.endInclusive) != start || sureWord < start) {
            following.possibleSkip = null
        } else if (words.getRange(start, sureWord).size >= SURE_AFTER_COUNT) {
            following.possibleSkip = null
            val id = "skip-${skip.start}"
            if (pointsOutWords) {
                showDoubt(EngineEvent.Doubt(id, skip.start, DoubtKind.SKIPPED, DoubtStatus.OPEN, lastWord = skip.endInclusive))
            }
        }
    }

    private fun onPlaceChange(previous: RecitationProgress, current: RecitationProgress) {
        if (previous.wentBack == null && current.wentBack != null && !isFinishing) listener.onPlaceLeft()
        // All words are tested again.
        if (previous.rounds.size < current.rounds.size) following.wordsBeforeStart = emptySet()
    }

    /**
     * After the last word of an ayah the engine expects the next one, and takes almost anything for its first
     * words. When the words are hidden, that would tell the user how the ayah starts.
     */
    private fun getSureWord(event: EngineEvent.Heard): QuranWord? {
        val unclearFrom = event.unclearFrom ?: return event.word
        val isBack = _progress.value.word.let { it != null && event.word < it }
        return if (isBack) null else words.getPrevious(unclearFrom)?.takeIf { it >= event.firstWord }
    }

    /**
     * The same words are often at several places in the Quran, so the engine can need a whole ayah to be
     * sure. The page that is open says much sooner which one it is.
     */
    private fun guess(event: EngineEvent.Guess) {
        val word = event.words.filter(::isLikely).distinct().singleOrNull()
        val isSure = event.isClose || !setup.isOpenEnded ||
            word != null && following.likelyWord?.isShortlyBefore(word) == true
        following.likelyWord = word
        _progress.update { it.guess(event.words, word.takeIf { isSure }) }
    }

    private fun isLikely(word: QuranWord): Boolean =
        if (setup.isOpenEnded) {
            words.getPage(word) == visiblePage
        } else {
            getNextWord(_progress.value)?.isInSameAyahAs(word) == true
        }

    private fun QuranWord.isShortlyBefore(other: QuranWord): Boolean =
        this < other && surahId == other.surahId && other.ayahNumber - ayahNumber <= 1

    /** When the user goes on for as long as they like, the page only turns by itself to the one before or after. */
    private fun isExpected(word: QuranWord): Boolean {
        if (word !in passage) return false
        if (!setup.isOpenEnded) return true
        val place = _progress.value.run { retryWord ?: this.word } ?: passage.firstWord
        return abs(words.getPage(word) - words.getPage(place)) <= 1
    }

    /** The user went on after the last ayah. Its last word may still be in doubt, or was left out. */
    private fun findNextPassage(word: QuranWord): RecitationPassage? {
        val isInLastAyah = _progress.value.word?.isInSameAyahAs(passage.lastWord) == true
        return if (isInLastAyah) getPassagesToFollow().find { isStartOf(it, word) } else null
    }

    /**
     * After the last one comes the first one, when the user repeats them. When only some ayahs are repeated, the user
     * can also go on with those that follow.
     */
    private fun getPassagesToFollow(): List<RecitationPassage> {
        val next = getPassageAfter(passage) ?: setup.passages.first().takeIf { setup.isRepeating }
        return listOfNotNull(next, setup.getRestAfter(passage))
    }

    /** The first ayah can be a single word. */
    private fun isStartOf(passage: RecitationPassage, word: QuranWord): Boolean =
        word in passage && (word.isInSameAyahAs(passage.firstWord) || passage.getCountUntil(word) <= MAX_START_WORDS)

    private fun RecitationPassage.getCountUntil(word: QuranWord): Int = words.getRange(firstWord, word).size

    /** It is also the first ayah of al-Fatihah, which the user has just finished. */
    private fun isBasmalaOfNextSurah(word: QuranWord): Boolean = word.surahId == 1 && word.ayahNumber == 1 &&
        _progress.value.word?.isInSameAyahAs(passage.lastWord) == true && getPassageAfter(passage) != null

    private fun hearNextPassage(next: RecitationPassage, event: EngineEvent.Heard) {
        if (event.unclearFrom != null) return
        following.restToFollow = next.takeIf { it !in setup.passages }
        following.nextPassageCount++
        // Then the words are sure, however many events they came with.
        if (setup.mode == RecitationMode.HIFDH) {
            following.nextPassageCount = maxOf(following.nextPassageCount, next.getCountUntil(event.word))
        }
    }

    /** Only used for words outside of [passage]. */
    private fun isRoundStart(word: QuranWord): Boolean =
        round != null && !isBasmala(word) && isStartOf(setup.passages.first(), word)

    /** It does not go there by itself, unless the user has that page open. */
    private fun hearElsewhere(event: EngineEvent.Heard) {
        val word = event.word
        val isOnVisiblePage = words.getPage(word) == visiblePage
        elsewhereCount++
        // Then the words are sure, however many events they came with.
        if (isOnVisiblePage) elsewhereCount = maxOf(elsewhereCount, words.getRange(event.firstWord, word).size)
        // The page that is open can start with another surah than the one that the user recites.
        val isStart = isOnVisiblePage && _progress.value.word == null
        if (elsewhereCount < SURE_AFTER_COUNT && !isStart) return
        if (isOnVisiblePage) moveTo(event.firstWord, word) else _progress.update { it.hearElsewhere(word) }
    }

    /** The user confuses the ayahs with others. It only says so, because they have to find the way back themselves. */
    private fun leavePlace(event: EngineEvent.Heard) {
        if (setup.mode != RecitationMode.HIFDH || isBasmala(event.word) || isGoingOn(event) || isRunUp(event.word)) return
        following.unsureEvent = null
        following.unsureDoubts.clear()
        elsewhereCount++
        val word = getSureWord(event) ?: return
        val isNew = _progress.value.elsewhere == null
        if (isNew && words.getRange(event.firstWord, word).size < SURE_AFTER_COUNT) return
        _progress.update { it.leave(event.firstWord, word) }
        if (isNew && !isFinishing) listener.onPlaceLeft()
    }

    /** After the last ayah that the user is tested on. */
    private fun isGoingOn(event: EngineEvent.Heard): Boolean =
        words.getNext(passage.lastWord)?.isInSameAyahAs(event.word) == true ||
            event.word > passage.lastWord && passage.lastWord in event.firstWord..event.word

    /** The user starts one or two ayahs before the first one, to remember how it goes on. */
    private fun isRunUp(word: QuranWord): Boolean {
        val start = passage.firstWord
        val isAtStart = _progress.value.word.let { it == null || it < start || it.isInSameAyahAs(start) }
        return isAtStart && word < start && word.surahId == start.surahId && start.ayahNumber - word.ayahNumber <= RUN_UP_AYAHS
    }

    /** Recited before a surah, without being a part of it. */
    private fun isBasmala(word: QuranWord): Boolean =
        word.surahId == 1 && word.ayahNumber == 1 || word.surahId == 27 && word.ayahNumber == 30

    private fun doubt(event: EngineEvent.Doubt) {
        if (!pointsOutWords || event.word !in passage) return
        if (isUnsure(event)) following.unsureDoubts += event else showDoubt(event)
    }

    /** What seems to be left out before an unclear word may only be so because the user is somewhere else. */
    private fun isUnsure(event: EngineEvent.Doubt): Boolean {
        val unclearFrom = following.unsureEvent?.unclearFrom ?: return false
        val word = _progress.value.word
        return event.lastWord >= unclearFrom || event.kind.isMissing && word != null && event.word > word
    }

    private fun checkUnsureDoubts() {
        following.unsureDoubts.forEach(::showDoubt)
        following.unsureDoubts.clear()
    }

    /** Null when all of it was recited before the user went back. */
    private fun withoutRecitedBefore(event: EngineEvent.Doubt): EngineEvent.Doubt? {
        if (event.kind != DoubtKind.SKIPPED) return event
        val firstWord = words.getRange(event.word, event.lastWord).find { !_progress.value.isRecitedBefore(it) }
        return firstWord?.let { event.copy(word = it) }
    }

    private fun showDoubt(doubt: EngineEvent.Doubt) {
        // The engine still checks what the user has just turned off, until it starts again.
        if (!checks.isOn(doubt.check) && doubt.status == DoubtStatus.OPEN) return
        val event = (if (doubt.status == DoubtStatus.OPEN) withoutRecitedBefore(doubt) else doubt) ?: return
        val word = following.unsureEvent?.word ?: _progress.value.word
        // The engine can be confused for a moment when the user goes somewhere else.
        val isConfused = elsewhereCount > 0 || word == null || event.lastWord.isInLaterAyahThan(word)
        // On a page that is visible, the user can start anywhere. The words before were not left out.
        val isBeforeStart = setup.isOpenEnded && following.firstHeardWord.let { it == null || event.word < it }
        val isKnown = event.kind.isMissing && event.word in following.wordsBeforeStart
        // Then the user was already told.
        val isMarked = event.kind.isMissing &&
            _progress.value.marks.any { it.kind == DoubtKind.SKIPPED && event.word in it.openWords && event.lastWord in it.openWords }
        val isIgnored = isConfused || isBeforeStart || isKnown || isMarked || isLeftOutOnPurpose(event)
        if (isIgnored && event.status == DoubtStatus.OPEN) return

        val markCount = _progress.value.marks.getShown(checks).size
        _progress.update { it.doubt(event.copy(id = "$startCount/${event.id}")) }
        if (_progress.value.marks.getShown(checks).size > markCount && !isFinishing) listener.onNewMark()
    }

    /** When ayahs are repeated, the user can leave out the one before them, and what is between them. */
    private fun isLeftOutOnPurpose(event: EngineEvent.Doubt): Boolean {
        if (!event.kind.isMissing) return false
        val isLeadIn = setup.leadIns.any { event.word in it && event.lastWord in it }
        val next = words.getNext(event.lastWord)
        return isLeadIn || !setup.isRepeated(event.word) && setup.passages.any { it.firstWord == next }
    }

    /** Longer when the user can go on, because they may only take a breath. */
    private fun getTailSamples(passage: RecitationPassage): Int =
        if (setup.passages != setup.testedPassages && setup.getRestAfter(passage) != null) LONG_TAIL_SAMPLES else TAIL_SAMPLES

    private fun List<FloatArray>.takeLastSamples(count: Int): List<FloatArray> =
        if (sumOf { it.size } > count) drop(1) else this

    private fun QuranWord.isInLaterAyahThan(other: QuranWord): Boolean = this > other && !isInSameAyahAs(other)

    private companion object {
        /** After a word was played, the engine can take what is recited again for up to this many of the next words. */
        const val MAX_WORDS_AHEAD = 6

        /** Long enough to correct the last word. */
        const val TAIL_SAMPLES = 3 * Microphone.SAMPLE_RATE
        const val LONG_TAIL_SAMPLES = 5 * Microphone.SAMPLE_RATE

        /** Enough for the first words of the next surah. The rest is silence. */
        const val MAX_TAIL_SAMPLES = 10 * Microphone.SAMPLE_RATE

        /** Of a passage that starts with very short ayahs. */
        const val MAX_START_WORDS = 8

        /** The engine itself is quick enough to point out fewer words. */
        const val MIN_SKIPPED_WORDS = 3

        /** One or two words can sound like another place. */
        const val SURE_AFTER_COUNT = 3
    }
}
