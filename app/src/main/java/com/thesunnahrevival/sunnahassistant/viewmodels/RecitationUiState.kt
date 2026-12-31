package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.recitation.Departure
import com.thesunnahrevival.sunnahassistant.recitation.DoubtKind
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.PageWord
import com.thesunnahrevival.sunnahassistant.recitation.QuranPageWords
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.RecitationCheck
import com.thesunnahrevival.sunnahassistant.recitation.RecitationChecks
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.RecitationOptions
import com.thesunnahrevival.sunnahassistant.recitation.SoundDifference
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationDebugState

enum class RecitationSheet {
    /** Before the download. */
    INTRO,

    /** While the engine is downloaded or loaded. */
    PREPARING,

    /** Before Android asks for the microphone. */
    MICROPHONE,

    /** How to recite, with the options for it. */
    MODES, SURAHS, PAGES, AYAHS, PRIVACY,

    /** The saved recitations, only in debug builds. */
    DEBUG_RECORDINGS,

    /** All options, while the user recites. */
    OPTIONS,

    /** Before the first check that can be wrong is turned on. */
    AGREEMENT,

    /** One word to check. */
    WORD,

    /** At the end, all words to check. */
    RESULT
}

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
    /** Where the user seems to recite instead, and can go to. */
    val elsewhere: RecitedPlace? = null,
    /** Only in [RecitationMode.HIFDH]. */
    val lostPlace: LostPlace? = null,
    /** Only in [RecitationMode.HIFDH]. */
    val wentBack: DepartureToCheck? = null,
    /** Null when everything is recited once. */
    val round: Int? = null
)

/** The user confuses what they recite with something else. */
@Immutable
data class LostPlace(
    /** Where they are now. */
    val place: RecitedPlace,
    /** The last ayah that was right. Null when they have not started yet. */
    val lastAyah: Int?,
    val start: RecitedPlace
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
    val text: String,
    /** Of the word that was said instead. Empty when it is not known, or not loaded yet. */
    val heardText: String,
    val skipped: SkippedPart?,
    /** For each round in which the user came that far, whether it was a word to check. */
    val rounds: List<Boolean> = emptyList(),
    val check: RecitationCheck = RecitationCheck.WORDS
)

/** What one check found in the whole recitation. */
@Immutable
data class CheckSummary(
    val check: RecitationCheck,
    val isOn: Boolean,
    /** Hidden when the check is off. */
    val toCheckCount: Int,
    /** Those that the user recited correctly, as they say. */
    val acceptedCount: Int
)

/** When more than one word may have been left out. */
@Immutable
sealed interface SkippedPart {
    data class Words(val count: Int) : SkippedPart

    data class Ayahs(val numbers: IntRange) : SkippedPart
}

/** An ayah with words to check, or several that were skipped together. */
@Immutable
data class AyahToCheck(
    val surah: Surah,
    val numbers: IntRange,
    val words: List<WordToCheck>,
    /** The whole ayah. Empty when all of it was skipped, and until it is loaded. */
    val text: List<AyahWord>
)

@Immutable
data class AyahWord(val text: String, val isMarked: Boolean)

/** The user went from one place to another that they confuse it with. */
@Immutable
data class DepartureToCheck(val departure: Departure, val place: RecitedPlace) {
    val lastAyah: Int get() = departure.from.ayahNumber

    val isSameSurah: Boolean get() = departure.from.surahId == departure.to.surahId

    /** It may have been on purpose. */
    val isBack: Boolean get() = isSameSurah && departure.to < departure.from
}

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
    val availableChecks: RecitationChecks = RecitationChecks(),
    /** What the user had turned on, and is no longer available. */
    val removedChecks: RecitationChecks = RecitationChecks(),
    val surahs: List<Surah> = emptyList(),
    /** What is recited in [RecitationMode.HIFDH]. */
    val selection: ListeningSelection? = null,
    val selectedAyahCount: Int = 0,
    /** The words are hidden again after the last ayah, until the user stops. */
    val isRepeating: Boolean = false,
    /** Null when the user is not reciting. */
    val ongoing: OngoingRecitation? = null,
    val pages: RecitedPages? = null,
    /** The page of the word that comes next. */
    val pageToShow: Int? = null,
    /** Everything is recited, and the words to check are shown. */
    val isFinished: Boolean = false,
    val ayahsToCheck: List<AyahToCheck> = emptyList(),
    val departures: List<DepartureToCheck> = emptyList(),
    /** 0 when everything was recited once. */
    val roundCount: Int = 0,
    /** What the user recited again by themselves. */
    val correctedWords: List<WordToCheck> = emptyList(),
    /** Empty when only the words themselves were checked. */
    val checkSummaries: List<CheckSummary> = emptyList(),
    /** The one of [ayahsToCheck] that is played now. */
    val playedWord: QuranWord? = null,
    /** Only in [RecitationSheet.WORD]. */
    val openWord: WordToCheck? = null,
    /** Recites the whole ayah. */
    val reciter: Reciter = Reciter.DEFAULT,
    /** Null in the version for the public. */
    val debug: RecitationDebugState? = null
)

enum class RecitationMessage { AUDIO_FAILED, RECITATION_FAILED, RECITE_IS_OFF, FIND_AYAH_IS_OFF }
