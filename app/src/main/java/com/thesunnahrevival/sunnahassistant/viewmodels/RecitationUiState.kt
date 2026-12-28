package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.recitation.DoubtKind
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.PageWord
import com.thesunnahrevival.sunnahassistant.recitation.QuranPageWords
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.RecitationAlert
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.SoundDifference

enum class RecitationSheet {
    /** Before the download. */
    INTRO,

    /** While the engine is downloaded or loaded. */
    PREPARING,

    /** Before Android asks for the microphone. */
    MICROPHONE,
    MODES, HIFDH_SETUP, SURAHS, PAGES, AYAHS, OPTIONS, PRIVACY,

    /** One word to check. */
    WORD,

    /** At the end, all words to check. */
    RESULT
}

@Immutable
data class RecitationOptions(
    /** In [RecitationMode.READ]. Words are always pointed out in [RecitationMode.HIFDH]. */
    val pointsOutWords: Boolean = true,
    val alert: RecitationAlert = RecitationAlert.VIBRATION,
    val hasSimilarLetters: Boolean = false,
    val hasHarakat: Boolean = false,
    val hasShadda: Boolean = false
)

enum class RecitationStatus {
    STARTING, FINDING_PLACE, LISTENING,

    /** Nothing was heard for a while. */
    WAITING,

    /** The user recites again, from the word that was just played. */
    RETRYING,
    PAUSED, MICROPHONE_BUSY, PLAYING_WORD, PLAYING_AYAH;

    val isPlaying: Boolean get() = this == PLAYING_WORD || this == PLAYING_AYAH

    val isPaused: Boolean get() = this == PAUSED || this == MICROPHONE_BUSY
}

@Immutable
data class OngoingRecitation(
    val mode: RecitationMode,
    val status: RecitationStatus,
    /** The ayah that is recited or played, or the one to start with. Null when the user can start anywhere. */
    val ayahNumber: Int?,
    /** Where the user seems to recite instead. */
    val elsewhere: RecitedPlace? = null
)

@Immutable
data class RecitedPlace(val surah: Surah, val ayahNumber: Int)

@Immutable
data class WordToCheck(
    val word: QuranWord,
    val surah: Surah,
    val kind: DoubtKind,
    /** Null when it cannot be said what was heard. */
    val sound: SoundDifference?,
    /** Empty until it is loaded. */
    val text: String
)

/** What the recitation changes on the pages. */
@Immutable
data class RecitedPages(
    val words: QuranPageWords,
    private val currentWords: Set<QuranWord>,
    private val markedWords: Set<QuranWord>,
    private val isHidden: (QuranWord) -> Boolean
) {
    fun isCurrent(word: PageWord): Boolean = word.word in currentWords

    fun isMarked(word: PageWord): Boolean = word.word in markedWords

    fun isHidden(word: PageWord): Boolean = !isCurrent(word) && isHidden(word.word)
}

@Immutable
data class RecitationUiState(
    val sheet: RecitationSheet? = null,
    /** Otherwise back closes the sheet. */
    val hasPreviousSheet: Boolean = false,
    val downloadState: RecitationDownloadState = RecitationDownloadState.NotStarted,
    val engineState: EngineState = EngineState.NotLoaded,
    /** Android does not ask for the microphone again. */
    val isMicrophoneBlocked: Boolean = false,
    val options: RecitationOptions = RecitationOptions(),
    val surahs: List<Surah> = emptyList(),
    /** What is recited in [RecitationMode.HIFDH]. */
    val selection: ListeningSelection? = null,
    val selectedAyahCount: Int = 0,
    /** Null when the user is not reciting. */
    val ongoing: OngoingRecitation? = null,
    val pages: RecitedPages? = null,
    /** The page of the word that comes next. */
    val pageToShow: Int? = null,
    /** Everything is recited, and the words to check are shown. */
    val isFinished: Boolean = false,
    val wordsToCheck: List<WordToCheck> = emptyList(),
    /** What the user recited again by themselves. */
    val correctedWords: List<WordToCheck> = emptyList(),
    /** Only in [RecitationSheet.WORD]. */
    val openWord: WordToCheck? = null,
    /** Recites the whole ayah. */
    val reciter: Reciter = Reciter.DEFAULT
)

enum class RecitationMessage { AUDIO_FAILED, RECITATION_FAILED }
