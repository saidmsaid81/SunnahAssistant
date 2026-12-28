package com.thesunnahrevival.sunnahassistant.recitation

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
    /** The page is visible, and the user starts anywhere. */
    READ,

    /** The words are hidden until they are recited. */
    HIFDH
}

data class RecitationSetup(
    val mode: RecitationMode,
    /** What is recited. Empty in [RecitationMode.READ]. */
    val passages: List<RecitationPassage>,
    val checks: RecitationChecks
) {
    fun isHidden(word: QuranWord, progress: RecitationProgress): Boolean =
        word !in progress.revealedWords && passages.any { word in it }
}

/**
 * One recitation, from the first sound until the user stops, or until everything is recited. It
 * belongs to [scope], and must be used on its thread.
 */
class Recitation(
    val setup: RecitationSetup,
    private val words: QuranPageWords,
    private val engine: RecitationEngine,
    private val microphone: Microphone,
    private val scope: CoroutineScope,
    private val listener: Listener
) {
    interface Listener {
        /** There is one more word to check. */
        fun onNewMark()

        /** Another app keeps the microphone. */
        fun onMicrophoneBusy()

        /** All is recited and checked, or the engine failed. */
        fun onEnd(hasFailed: Boolean)
    }

    /** False when words to check are not pointed out. */
    var pointsOutWords = true

    private val _progress = MutableStateFlow(RecitationProgress())
    val progress: StateFlow<RecitationProgress> = _progress.asStateFlow()

    /** A slow phone falls behind for a moment, but does not miss a word. */
    private val sound = Channel<FloatArray>(Channel.UNLIMITED)
    private var listening: Job? = null
    private var isFinishing = false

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

    fun accept(word: QuranWord) = _progress.update { it.accept(word) }

    /** The user goes on from [word] again. */
    fun retry(word: QuranWord) = _progress.update { it.retry(word) }

    /** What is recited after what was heard. Null at the end, and before the start in [RecitationMode.READ]. */
    fun getNextWord(progress: RecitationProgress): QuranWord? {
        progress.retryWord?.let { return it }
        val word = progress.word ?: return setup.passages.firstOrNull()?.firstWord
        val next = words.getNext(word)
        val isRecited = setup.passages.isEmpty() || setup.passages.any { next != null && next in it }
        return if (isRecited) next else setup.passages.map { it.firstWord }.find { it > word }
    }

    private suspend fun followPassages() {
        val passages: List<RecitationPassage?> = setup.passages.ifEmpty { listOf(null) }
        var carriedSound = emptyList<FloatArray>()
        passages.forEachIndexed { index, passage ->
            if (isFinishing) return
            carriedSound = follow(index, passage, carriedSound)
        }
    }

    /** Returns the sound after the last word, because the user may already have started the next surah. */
    private suspend fun follow(
        index: Int,
        passage: RecitationPassage?,
        carriedSound: List<FloatArray>
    ): List<FloatArray> = coroutineScope {
        val session = engine.start(passage, setup.checks)
        try {
            val lastWord = passage?.let { words.getAyahWords(it.surahId, it.ayahs.last).last() }
            var isLastWordHeard = false
            val events = launch(start = CoroutineStart.UNDISPATCHED) {
                session.events.collect { event ->
                    // Not when the user recites something else, that comes later in the Quran.
                    if (event is EngineEvent.Heard) {
                        isLastWordHeard = lastWord != null && lastWord in event.firstWord..event.word
                    }
                    onEvent(event, index, passage)
                }
            }
            carriedSound.forEach { session.listenTo(it) }
            val tail = mutableListOf<FloatArray>()
            for (samples in sound) {
                session.listenTo(samples)
                if (isLastWordHeard) tail += samples else tail.clear()
                if (tail.sumOf { it.size } >= TAIL_SAMPLES) break
            }
            session.finish()
            events.join()
            tail
        } finally {
            session.close()
        }
    }

    private fun onEvent(event: EngineEvent, passageIndex: Int, passage: RecitationPassage?) {
        val markCount = _progress.value.marks.size
        when (event) {
            is EngineEvent.Heard ->
                if (passage == null || event.word in passage) _progress.update { it.hear(event, words) }
            EngineEvent.PlaceLost -> _progress.update { it.losePlace() }
            is EngineEvent.Doubt ->
                if (pointsOutWords && (passage == null || event.word in passage)) {
                    // Each passage counts its doubts from the start.
                    _progress.update { it.doubt(event.copy(id = "$passageIndex/${event.id}")) }
                }
        }
        if (_progress.value.marks.size > markCount && !isFinishing) listener.onNewMark()
    }

    private companion object {
        /** Long enough to correct the last word. */
        const val TAIL_SAMPLES = 3 * Microphone.SAMPLE_RATE
    }
}
