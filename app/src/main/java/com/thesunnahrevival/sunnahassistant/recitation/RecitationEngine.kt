package com.thesunnahrevival.sunnahassistant.recitation

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Follows a recitation on the phone itself, and points out words that may be wrong. */
interface RecitationEngine {

    val state: StateFlow<EngineState>

    /** Whether it has been ready before, so that nothing has to be downloaded. */
    suspend fun isDownloaded(): Boolean

    /** Downloads what is missing, and loads it. It carries on when the screen is closed. */
    fun prepare()

    fun cancelDownload()

    /**
     * Only when [state] is [EngineState.Ready]. Without a [passage] it finds the place in the Quran by
     * itself. This and the session throw [RecitationException] when something goes wrong.
     */
    suspend fun start(passage: RecitationPassage?, checks: RecitationChecks): EngineSession

    /** Frees the memory. */
    fun release()
}

sealed interface EngineState {
    data object NotLoaded : EngineState

    /** [progress] goes from 0 to 1. */
    data class Downloading(val progress: Float) : EngineState

    data object Loading : EngineState

    data object Ready : EngineState

    data object Failed : EngineState
}

/** What is checked besides the words themselves. */
data class RecitationChecks(val hasSimilarLetters: Boolean = false, val hasHarakat: Boolean = false)

/** The engine stopped by itself. */
class RecitationException(cause: Throwable) : Exception("The recitation cannot be followed", cause)

/** The sound of one recitation goes in with [listenTo], and [events] come out. */
interface EngineSession {

    /** Completes after [finish] or [close]. Collect it before the first sound. */
    val events: Flow<EngineEvent>

    /** Sound with [Microphone.SAMPLE_RATE] and one channel. It may stop for a while, to carry on later. */
    suspend fun listenTo(samples: FloatArray)

    /** Decides about all words that are still in doubt. */
    suspend fun finish()

    fun close()
}

sealed interface EngineEvent {

    /** The words up to [word] were heard, and they started at [firstWord]. */
    data class Heard(val firstWord: QuranWord, val word: QuranWord) : EngineEvent

    data object PlaceLost : EngineEvent

    /** Something may be wrong. An event with the same [id] can take it back. */
    data class Doubt(
        val id: String,
        val word: QuranWord,
        val kind: DoubtKind,
        val certainty: DoubtCertainty
    ) : EngineEvent
}

enum class DoubtCertainty {
    /** The user may still be about to correct it. */
    LIKELY,
    CERTAIN,

    /** The word was right after all, or it cannot be decided. */
    WITHDRAWN
}

enum class DoubtKind {
    /** Another word or another sound was heard. */
    DIFFERENT,
    MISSED,

    /** More than one word is missing, from this word on. */
    SKIPPED,

    /** Something that is not in the ayah was heard before or after the word. */
    ADDED
}
