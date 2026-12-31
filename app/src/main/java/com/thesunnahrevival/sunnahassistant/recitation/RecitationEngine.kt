package com.thesunnahrevival.sunnahassistant.recitation

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Follows a recitation on the phone itself, and points out words that may be wrong. */
interface RecitationEngine {

    val state: StateFlow<EngineState>

    /**
     * Loads it, and keeps it in memory until each [user] has released it. All files of [RecitationDownload] must
     * be on the phone.
     */
    fun prepare(user: Any)

    /**
     * Only when [state] is [EngineState.Ready]. It also notices when something else than [passage] is
     * recited. When [checksStarts], it says from which word on it is not clear that the user recites them. This
     * and the session throw [RecitationException] when something goes wrong.
     */
    suspend fun start(passage: RecitationPassage, checks: RecitationChecks, checksStarts: Boolean): EngineSession

    /** The same for finding out where in the Quran someone recites. It has no [EngineEvent.Doubt]. */
    suspend fun startSearch(): EngineSession

    /** Frees the memory, unless someone else still needs it. */
    fun release(user: Any)
}

sealed interface EngineState {
    data object NotLoaded : EngineState

    data object Loading : EngineState

    data object Ready : EngineState

    data object Failed : EngineState
}

/** What is checked besides the words themselves. */
data class RecitationChecks(
    val hasSimilarLetters: Boolean = false,
    val hasHarakat: Boolean = false
) {
    fun isOn(check: RecitationCheck): Boolean = when (check) {
        RecitationCheck.WORDS -> true
        RecitationCheck.SIMILAR_LETTERS -> hasSimilarLetters
        RecitationCheck.HARAKAT -> hasHarakat
    }
}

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

    /**
     * The words up to [word] were heard, and they started at [firstWord]. From [unclearFrom] on, the user may
     * recite something else. The same words come again as soon as they are clear.
     */
    data class Heard(val firstWord: QuranWord, val word: QuranWord, val unclearFrom: QuranWord? = null) : EngineEvent

    /**
     * It does not know the place for sure yet. The user recites one of [words], which can be all over
     * the Quran. When [isClose], there is almost no doubt.
     */
    data class Guess(val words: List<QuranWord>, val isClose: Boolean) : EngineEvent

    data object PlaceLost : EngineEvent

    /** Something may be wrong. An event with the same [id] can close it again. */
    data class Doubt(
        val id: String,
        val word: QuranWord,
        val kind: DoubtKind,
        val status: DoubtStatus,
        /** Null when it cannot be said what was heard. */
        val sound: SoundDifference? = null,
        /** Differs from [word] when more words were left out. */
        val lastWord: QuranWord = word,
        val check: RecitationCheck = RecitationCheck.WORDS
    ) : EngineEvent
}

/** What a word to check comes from. */
enum class RecitationCheck {
    /** Whether the right words are recited, which is always checked. */
    WORDS,
    SIMILAR_LETTERS, HARAKAT
}

enum class DoubtStatus {
    OPEN,

    /** The user went back and recited it again. */
    CORRECTED,

    /** The word was right after all, or it cannot be decided. */
    WITHDRAWN
}

enum class DoubtKind {
    /** Another word or another sound was heard. */
    DIFFERENT,
    MISSED,

    /** All words from this one to the last one of the doubt are missing. */
    SKIPPED,

    /** Something that is not in the ayah was heard before or after the word. */
    ADDED
}
