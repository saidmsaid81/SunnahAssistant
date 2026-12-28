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
    val isOpenEnded: Boolean = false
) {
    fun isHidden(word: QuranWord, progress: RecitationProgress): Boolean =
        mode == RecitationMode.HIFDH && word !in progress.revealedWords && passages.any { word in it }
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

        /** The user recites something else than what they chose. */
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
                else -> current.copy(ayahs = word.ayahNumber..current.ayahs.last)
            }
        }

    private val _progress = MutableStateFlow(RecitationProgress())
    val progress: StateFlow<RecitationProgress> = _progress.asStateFlow()

    /** A slow phone falls behind for a moment, but does not miss a word. */
    private val sound = Channel<FloatArray>(Channel.UNLIMITED)
    private var listening: Job? = null
    private var isFinishing = false

    /** What the engine follows now. */
    private var passage = setup.passages.first()

    /** What the engine follows instead, from the next sound on. */
    private var newPassage: RecitationPassage? = null

    /** The engine still follows the place that the user has left. */
    private var isMoving = false

    /** Each time that the engine starts, it counts its doubts from the start. */
    private var startCount = 0

    /** The first place that was heard since the engine started. */
    private var firstHeardWord: QuranWord? = null

    /** What was recited before the engine started, which it does not know. */
    private var wordsBeforeStart = emptySet<QuranWord>()

    /** The last word that was probably recited, before the engine is sure of the place. */
    private var likelyWord: QuranWord? = null

    /** The engine expects the first word of the next ayah, and is not sure that it was recited. */
    private var unsureEvent: EngineEvent.Heard? = null

    /** How many times in a row the user was heard in the passage that comes next. */
    private var nextPassageCount = 0

    /** How many times in a row the user was heard somewhere else. */
    private var elsewhereCount = 0

    private val following: Job = scope.launch {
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
        following.cancel()
    }

    /** The next word, or the rest of the ayah if that word is already shown. */
    fun showHint() {
        val next = getNextWord(_progress.value) ?: return
        _progress.update { progress ->
            val hint = if (next in progress.revealedWords) words.getAyahWords(next.surahId, next.ayahNumber) else listOf(next)
            progress.reveal(hint)
        }
    }

    fun accept(mark: WordMark) = _progress.update { it.accept(mark, words) }

    /** The user goes on from [word] again. */
    fun retry(word: QuranWord) {
        _progress.update { it.retry(word) }
        if (word !in (newPassage ?: passage)) newPassage = getPassageFrom(word)
    }

    private fun getPassageFrom(word: QuranWord): RecitationPassage = if (setup.isOpenEnded) {
        words.getRestOfSurah(word.surahId, word.ayahNumber)
    } else {
        setup.passages.first { word in it }.let { it.copy(ayahs = word.ayahNumber..it.ayahs.last) }
    }

    /** Follows the user to where they recite now. */
    fun goElsewhere() {
        _progress.value.elsewhere?.let(::moveTo)
    }

    private fun moveTo(word: QuranWord) {
        elsewhereCount = 0
        _progress.update { it.moveTo(word) }
        newPassage = words.getRestOfSurah(word.surahId, word.ayahNumber)
        isMoving = true
    }

    /** What is recited after what was heard. Null at the end, and when the user can start anywhere. */
    fun getNextWord(progress: RecitationProgress): QuranWord? {
        progress.retryWord?.let { return it }
        val word = progress.word ?: return if (setup.isOpenEnded) null else setup.passages.first().firstWord
        val next = words.getNext(word)
        val isRecited = setup.isOpenEnded || setup.passages.any { next != null && next in it }
        return if (isRecited) next else setup.passages.map { it.firstWord }.find { it > word }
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
            passage = next
            carriedSound = follow(next, carriedSound)
            next = newPassage ?: getPassageAfter(next)
            newPassage = null
        }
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
        isMoving = false
        firstHeardWord = null
        likelyWord = null
        unsureEvent = null
        nextPassageCount = 0
        wordsBeforeStart = _progress.value.revealedWords
        val session = engine.start(passage, checks)
        try {
            val lastWord = passage.lastWord
            var isLastWordHeard = false
            // Everything since the last word that belongs to this passage.
            var tail = emptyList<FloatArray>()
            val events = launch(start = CoroutineStart.UNDISPATCHED) {
                session.events.collect { event ->
                    // Not when the user recites something else, that comes later in the Quran.
                    if (event is EngineEvent.Heard) {
                        if (event.word in passage && !isLastWordHeard) tail = emptyList()
                        isLastWordHeard = lastWord in event.firstWord..event.word
                    }
                    onEvent(event)
                }
            }
            carriedSound.forEach { session.listenTo(it) }
            for (samples in sound) {
                if (newPassage != null) {
                    tail = listOf(samples)
                    break
                }
                session.listenTo(samples)
                tail = tail + samples
                val tailSize = tail.sumOf { it.size }
                if (isLastWordHeard && tailSize >= TAIL_SAMPLES || nextPassageCount >= SURE_AFTER_COUNT) break
                if (tailSize > MAX_TAIL_SAMPLES) tail = tail.drop(1)
            }
            // The place that the user has left does not matter anymore.
            if (isMoving) events.cancel() else session.finish()
            events.join()
            // Nothing comes after it that could make it sure.
            if (newPassage == null) unsureEvent?.takeIf { it.word == passage.lastWord }?.let(::endWith)
            tail
        } finally {
            session.close()
        }
    }

    private fun onEvent(event: EngineEvent) {
        if (isMoving) return
        when (event) {
            is EngineEvent.Heard -> when {
                isExpected(event.word) -> hear(event)
                isNext(event.word) -> nextPassageCount++
                setup.isOpenEnded -> hearElsewhere(event.word)
                else -> leavePlace(event)
            }
            is EngineEvent.Guess -> guess(event)
            EngineEvent.PlaceLost -> _progress.update { it.losePlace() }
            is EngineEvent.Doubt -> doubt(event)
        }
    }

    private fun hear(event: EngineEvent.Heard) {
        elsewhereCount = 0
        nextPassageCount = 0
        firstHeardWord = minOf(event.firstWord, firstHeardWord ?: event.firstWord)
        val sureWord = getSureWord(event)
        unsureEvent = event.takeIf { it.word != sureWord }
        if (sureWord != null) _progress.update { it.hear(event.copy(word = sureWord), words) }
    }

    /**
     * After the last word of an ayah the engine expects the next one, and takes almost anything for its first
     * word. When the words are hidden, that would tell the user how the ayah starts.
     */
    private fun getSureWord(event: EngineEvent.Heard): QuranWord? =
        if (setup.mode == RecitationMode.HIFDH && event.word.number == 1) {
            words.getPrevious(event.word)?.takeIf { it >= event.firstWord }
        } else {
            event.word
        }

    /**
     * The same words are often at several places in the Quran, so the engine can need a whole ayah to be
     * sure. The page that is open says much sooner which one it is.
     */
    private fun guess(event: EngineEvent.Guess) {
        val word = event.words.filter(::isLikely).distinct().singleOrNull()
        val isSure = event.isClose || !setup.isOpenEnded || word != null && likelyWord?.isShortlyBefore(word) == true
        likelyWord = word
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
    private fun isNext(word: QuranWord): Boolean {
        val isInLastAyah = _progress.value.word?.isInSameAyahAs(passage.lastWord) == true
        val next = if (isInLastAyah) getPassageAfter(passage) else null
        return next != null && word.isInSameAyahAs(next.firstWord)
    }

    /** It does not go there by itself, unless the user has that page open. */
    private fun hearElsewhere(word: QuranWord) {
        elsewhereCount++
        val isOnVisiblePage = words.getPage(word) == visiblePage
        // The page that is open can start with another surah than the one that the user recites.
        val isStart = isOnVisiblePage && _progress.value.word == null
        if (elsewhereCount < SURE_AFTER_COUNT && !isStart) return
        if (isOnVisiblePage) moveTo(word) else _progress.update { it.hearElsewhere(word) }
    }

    /** The user confuses the ayahs with others. It only says so, because they have to find the way back themselves. */
    private fun leavePlace(event: EngineEvent.Heard) {
        val isGoingOn = words.getNext(passage.lastWord)?.isInSameAyahAs(event.word) == true
        if (setup.mode != RecitationMode.HIFDH || isBasmala(event.word) || isGoingOn) return
        unsureEvent = null
        elsewhereCount++
        val word = getSureWord(event) ?: return
        val isNew = _progress.value.elsewhere == null
        if (isNew && words.getRange(event.firstWord, word).size < SURE_AFTER_COUNT) return
        _progress.update { it.leave(event.firstWord, word) }
        if (isNew && !isFinishing) listener.onPlaceLeft()
    }

    /** Recited before a surah, without being a part of it. */
    private fun isBasmala(word: QuranWord): Boolean =
        word.surahId == 1 && word.ayahNumber == 1 || word.surahId == 27 && word.ayahNumber == 30

    private fun doubt(event: EngineEvent.Doubt) {
        if (!pointsOutWords || event.word !in passage) return
        val word = unsureEvent?.word ?: _progress.value.word
        // The engine can be confused for a moment when the user goes somewhere else.
        val isConfused = elsewhereCount > 0 || word == null || event.word.isInLaterAyahThan(word)
        // On a page that is visible, the user can start anywhere. The words before were not left out.
        val isBeforeStart = setup.isOpenEnded && firstHeardWord.let { it == null || event.word < it }
        val isKnown = event.kind.isMissing && event.word in wordsBeforeStart
        if ((isConfused || isBeforeStart || isKnown) && event.status == DoubtStatus.OPEN) return

        val markCount = _progress.value.marks.size
        _progress.update { it.doubt(event.copy(id = "$startCount/${event.id}")) }
        if (_progress.value.marks.size > markCount && !isFinishing) listener.onNewMark()
    }

    private fun QuranWord.isInLaterAyahThan(other: QuranWord): Boolean = this > other && !isInSameAyahAs(other)

    private companion object {
        /** Long enough to correct the last word. */
        const val TAIL_SAMPLES = 3 * Microphone.SAMPLE_RATE

        /** Enough for the first words of the next surah. The rest is silence. */
        const val MAX_TAIL_SAMPLES = 10 * Microphone.SAMPLE_RATE

        /** One or two words can sound like another place. */
        const val SURE_AFTER_COUNT = 3
    }
}
