package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.audio.AudioSource
import com.thesunnahrevival.sunnahassistant.audio.AyahPosition
import com.thesunnahrevival.sunnahassistant.audio.ListeningPlan
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.QuranPlayback
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.audio.RepeatOptions
import com.thesunnahrevival.sunnahassistant.audio.SpokenTranslation
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah

enum class AudioSheet {
    OPTIONS, RECITERS, MEANINGS, SELECTION,

    /** Everyone whose recordings are on the phone. */
    DOWNLOADS,

    /** The surahs of one of them. */
    SOURCE_DOWNLOADS
}

@Immutable
data class ListeningSetup(
    val selection: ListeningSelection,
    val plan: ListeningPlan,
    val reciter: Reciter,
    /** Null when only the Quran is played. */
    val meaning: SpokenTranslation?,
    val repeats: RepeatOptions
) {
    /** What has to be on the phone to listen without internet. */
    val sources: List<AudioSource> get() = listOfNotNull(reciter, meaning)
}

@Immutable
data class AudioDownloadUiState(
    val status: Status = Status.NOT_SAVED,
    val megabytes: Int = 0,
    val percentage: Int = 0
) {
    enum class Status { NOT_SAVED, PARTLY_SAVED, WAITING, RUNNING, STOPPED, SAVED }
}

/** All that is on the phone from one [source]. */
@Immutable
data class SourceDownloadsUiState(
    val source: AudioSource,
    /** Also counts the surahs that are only partly on the phone. */
    val surahCount: Int,
    val megabytes: Int,
    val isDownloading: Boolean
)

@Immutable
data class QuranAudioUiState(
    /** Null when the user is not listening. */
    val playback: QuranPlayback? = null,
    val sheet: AudioSheet? = null,
    /** Null until the sheet is opened for the first time. */
    val setup: ListeningSetup? = null,
    val surahs: List<Surah> = emptyList(),
    /** What can be played without internet. Only known in [AudioSheet.RECITERS] and [AudioSheet.MEANINGS]. */
    val savedSources: Set<AudioSource> = emptySet(),
    val selectionDownload: AudioDownloadUiState = AudioDownloadUiState(),
    /** Only in [AudioSheet.DOWNLOADS]. The ones that are selected are always there. */
    val sourceDownloads: List<SourceDownloadsUiState> = emptyList(),
    /** Whose surahs are shown in [AudioSheet.SOURCE_DOWNLOADS]. */
    val openSource: SourceDownloadsUiState? = null,
    /** One for each of the [surahs], only in [AudioSheet.SOURCE_DOWNLOADS]. */
    val surahDownloads: List<AudioDownloadUiState> = emptyList(),
    /** From everyone. */
    val savedMegabytes: Int = 0,
    /** What can be played after everything has been played. Null at the end of the Quran. */
    val whatFollows: AyahPosition? = null
)
