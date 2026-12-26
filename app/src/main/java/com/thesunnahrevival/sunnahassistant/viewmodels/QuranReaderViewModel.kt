package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.data.repositories.BookmarksRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranPageRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import com.thesunnahrevival.sunnahassistant.utilities.getQuranPageFile
import com.thesunnahrevival.sunnahassistant.utilities.getQuranPagesDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

class QuranReaderViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val quranPageRepository = QuranPageRepository.getInstance(getApplication())
    private val bookmarksRepository = BookmarksRepository.getInstance(getApplication())
    private val flagRepository = FlagRepository.getInstance(getApplication())
    private val resourcesRepository = ResourcesRepository.getInstance(getApplication())
    private val resourcesNextActionRepository = ResourcesNextActionRepository.getInstance(getApplication())
    private val surahRepository = SurahRepository.getInstance(getApplication())

    private val _pageLinesFlow = MutableStateFlow<Pair<Int, List<Line>>?>(null)
    val pageLinesFlow: StateFlow<Pair<Int, List<Line>>?> = _pageLinesFlow.asStateFlow()

    private var currentJob: Job? = null
    private var cachedHasSeenTapTutorial: Boolean? = null
    private var cachedHasSeenLongPressTutorial: Boolean? = null

    /** The page that the reader was asked to open, only the first time it is called. */
    fun takeRequestedPage(): Int? =
        savedStateHandle.remove<Int>(QURAN_PAGE_FROM_NOTIFICATION)?.takeIf { it != -1 }

    /** Empty while the lines of the page have not been read. */
    fun getLoadedLines(pageNumber: Int): List<Line> =
        pageLinesFlow.value?.takeIf { (page, _) -> page == pageNumber }?.second.orEmpty()

    fun getLinesByPageNumber(pageNumber: Int) {
        currentJob?.cancel()
        currentJob = viewModelScope.launch(Dispatchers.IO) {
            repeat(3) { attempt ->
                val result = quranPageRepository.getLinesByPageNumber(pageNumber)
                if (result.isNotEmpty() || attempt == 2) {
                    _pageLinesFlow.value = pageNumber to result
                    return@launch
                }
                if (attempt < 2) {
                    delay(50)
                }
            }
        }
    }

    suspend fun getLinesByAyahId(ayahId: Int) = quranPageRepository.getLinesByAyahId(ayahId)

    suspend fun downloadQuranPage(pageNumber: Int): QuranPageProfile? {
        val activeProfile = resourcesRepository.getActiveQuranPageProfile()
        val result = quranPageRepository.downloadQuranPage(pageNumber, activeProfile)
        val response = result.response

        if (response?.isSuccessful == true) {
            resourcesRepository.ensureQuranLinesForProfile(result.profile)
            val quranPagesDir = getQuranPagesDir(getApplication(), result.profile)
            if (!quranPagesDir.exists()) {
                quranPagesDir.mkdirs()
            }
            val file = getQuranPageFile(getApplication(), pageNumber, result.profile)

            response.body()?.let { responseBody ->
                FileOutputStream(file).use { output ->
                    responseBody.byteStream().use { input ->
                        input.copyTo(output)
                    }
                }
                return result.profile
            }
        }

        return null
    }

    suspend fun getActiveQuranPageProfile(): QuranPageProfile =
        resourcesRepository.getActiveQuranPageProfile()

    fun getActiveQuranPageProfileFlow() = resourcesRepository.getActiveQuranPageProfileFlow()

    suspend fun isTallUpgradeAvailable() = resourcesRepository.isTallUpgradeAvailable()

    suspend fun isHideTallUpgradePrompt() = resourcesRepository.isHideTallUpgradePrompt()

    suspend fun isHideDownloadFilePrompt() = quranPageRepository.isHideDownloadFilePrompt()

    suspend fun isPageBookmarked(pageNumber: Int) = bookmarksRepository.isPageBookmarked(pageNumber)

    suspend fun togglePageBookmark(pageNumber: Int) = bookmarksRepository.togglePageBookmark(pageNumber)

    suspend fun hasSeenTapTutorial(): Boolean {
        cachedHasSeenTapTutorial?.let { return it }
        val seen = flagRepository.getIntFlag(HAS_SEEN_TAP_TUTORIAL) == 1
        cachedHasSeenTapTutorial = seen
        return seen
    }

    suspend fun setHasSeenTapTutorial() {
        if (cachedHasSeenTapTutorial == true) return
        cachedHasSeenTapTutorial = true
        withContext(NonCancellable) {
            flagRepository.setFlag(HAS_SEEN_TAP_TUTORIAL, 1)
        }
    }

    suspend fun recordTapTutorialGotIt() {
        if (cachedHasSeenTapTutorial == true) return
        withContext(NonCancellable) {
            val newCount = (flagRepository.getIntFlag(TAP_TUTORIAL_GOT_IT_COUNT) ?: 0) + 1
            flagRepository.setFlag(TAP_TUTORIAL_GOT_IT_COUNT, newCount)
            if (newCount >= MAX_TUTORIAL_GOT_IT_DISMISSALS) {
                cachedHasSeenTapTutorial = true
                flagRepository.setFlag(HAS_SEEN_TAP_TUTORIAL, 1)
            }
        }
    }

    suspend fun hasSeenLongPressTutorial(): Boolean {
        cachedHasSeenLongPressTutorial?.let { return it }
        val seen = flagRepository.getIntFlag(HAS_SEEN_LONG_PRESS_TUTORIAL) == 1
        cachedHasSeenLongPressTutorial = seen
        return seen
    }

    suspend fun setHasSeenLongPressTutorial() {
        if (cachedHasSeenLongPressTutorial == true) return
        cachedHasSeenLongPressTutorial = true
        withContext(NonCancellable) {
            flagRepository.setFlag(HAS_SEEN_LONG_PRESS_TUTORIAL, 1)
        }
    }

    suspend fun recordLongPressTutorialGotIt() {
        if (cachedHasSeenLongPressTutorial == true) return
        withContext(NonCancellable) {
            val newCount = (flagRepository.getIntFlag(LONG_PRESS_TUTORIAL_GOT_IT_COUNT) ?: 0) + 1
            flagRepository.setFlag(LONG_PRESS_TUTORIAL_GOT_IT_COUNT, newCount)
            if (newCount >= MAX_TUTORIAL_GOT_IT_DISMISSALS) {
                cachedHasSeenLongPressTutorial = true
                flagRepository.setFlag(HAS_SEEN_LONG_PRESS_TUTORIAL, 1)
            }
        }
    }

    suspend fun getNextAction(page: Int): NextAction? {
        val nextActions = resourcesNextActionRepository.getNextActions(page)
        return nextActions.nextActions.firstOrNull()
    }

    fun isQuranDataPrepopulatedFlow() = resourcesRepository.isQuranDataPrepopulatedFlow()

    suspend fun getSurahByPage(pageNumber: Int) = surahRepository.getSurahByPage(pageNumber)

    companion object {
        private const val HAS_SEEN_TAP_TUTORIAL = "has_seen_tap_tutorial"
        private const val HAS_SEEN_LONG_PRESS_TUTORIAL = "has_seen_long_press_tutorial"
        private const val TAP_TUTORIAL_GOT_IT_COUNT = "tap_tutorial_got_it_count"
        private const val LONG_PRESS_TUTORIAL_GOT_IT_COUNT = "long_press_tutorial_got_it_count"
        private const val MAX_TUTORIAL_GOT_IT_DISMISSALS = 3
    }
}
