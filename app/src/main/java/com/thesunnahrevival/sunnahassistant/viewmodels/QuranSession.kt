package com.thesunnahrevival.sunnahassistant.viewmodels

import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Where the user is in the Quran, for the screens that follow each other: the reader, the page
 * translation, and the lists that open them. It lasts until the app is closed with Back or by
 * Android. Only the last read page is saved. Use it on the main thread.
 */
interface QuranSession {

    /** False until a page is opened, such as when the system restores the reader after closing the app. */
    val hasCurrentPage: Boolean

    /** The first page if none was opened. */
    val currentPage: Int

    /** Follows [currentPage] once its surah has been read. Null until then. */
    val selectedSurah: StateFlow<SurahAtPage?>

    val selectedAyahId: StateFlow<Int?>

    /** The ayah that the user searched for. It is marked in the reader, until they turn the page or select another ayah. */
    val foundAyahId: StateFlow<Int?>

    val selectedBookmarksTab: StateFlow<Int>

    /** The offer comes once, not on every visit to the reader. A page that does not load has its own button. */
    var hasOfferedDownload: Boolean

    var hasShownTallUpgradePrompt: Boolean

    /** The page that last turned with the audio. Null after the user turned to another one. */
    var followedAudioPage: Int?

    /** Also saves [page] as the last read one, unless [updateLastReadPage] is false. */
    fun updateCurrentPage(page: Int, updateLastReadPage: Boolean = true)

    fun selectAyah(ayahId: Int?)

    fun showFoundAyah(ayahId: Int?)

    /** Does nothing if no ayah is selected, like [selectPreviousAyah]. */
    fun selectNextAyah()

    fun selectPreviousAyah()

    fun selectBookmarksTab(index: Int)
}

/** [page] is part of it because another page of the same [surah] is also a change. */
data class SurahAtPage(val surah: Surah, val page: Int)

/** Ends with [scope]. */
class DefaultQuranSession(
    private val surahRepository: SurahRepository,
    private val ioDispatcher: CoroutineDispatcher,
    private val scope: CoroutineScope,
    private val settingsRepository: SettingsRepository
) : QuranSession {

    private var openedPage: Int? = null
    private var readSurahJob: Job? = null

    override val hasCurrentPage: Boolean
        get() = openedPage != null

    override val currentPage: Int
        get() = openedPage ?: 1

    private val _selectedSurah = MutableStateFlow<SurahAtPage?>(null)
    override val selectedSurah: StateFlow<SurahAtPage?> = _selectedSurah.asStateFlow()

    private val _selectedAyahId = MutableStateFlow<Int?>(null)
    override val selectedAyahId: StateFlow<Int?> = _selectedAyahId.asStateFlow()

    private val _foundAyahId = MutableStateFlow<Int?>(null)
    override val foundAyahId: StateFlow<Int?> = _foundAyahId.asStateFlow()

    private val _selectedBookmarksTab = MutableStateFlow(0)
    override val selectedBookmarksTab: StateFlow<Int> = _selectedBookmarksTab.asStateFlow()

    override var hasOfferedDownload = false

    override var hasShownTallUpgradePrompt = false

    override var followedAudioPage: Int? = null

    override fun updateCurrentPage(page: Int, updateLastReadPage: Boolean) {
        openedPage = page
        if (updateLastReadPage) settingsRepository.update { it.copy(lastReadPage = page) }

        readSurahJob?.cancel()
        readSurahJob = scope.launch {
            val surah = withContext(ioDispatcher) { surahRepository.getSurahByPage(page) }
            if (surah != null) _selectedSurah.value = SurahAtPage(surah, page)
        }
    }

    override fun selectAyah(ayahId: Int?) {
        if (ayahId != null && ayahId != _foundAyahId.value) _foundAyahId.value = null
        _selectedAyahId.value = ayahId
    }

    override fun showFoundAyah(ayahId: Int?) {
        _foundAyahId.value = ayahId
    }

    override fun selectNextAyah() = moveSelectedAyah(1)

    override fun selectPreviousAyah() = moveSelectedAyah(-1)

    private fun moveSelectedAyah(offset: Int) {
        _selectedAyahId.value?.let { selectAyah(it + offset) }
    }

    override fun selectBookmarksTab(index: Int) {
        _selectedBookmarksTab.value = index
    }
}
