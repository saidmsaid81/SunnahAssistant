package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranReaderTip
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.data.repositories.BookmarksRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackPrompter
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.NewFeatureGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranPageRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.recitation.PageWord
import com.thesunnahrevival.sunnahassistant.recitation.QuranWordRepository
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class QuranReaderViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val quranPageRepository: QuranPageRepository,
    private val bookmarksRepository: BookmarksRepository,
    private val flagRepository: FlagRepository,
    private val resourcesRepository: ResourcesRepository,
    private val resourcesNextActionRepository: ResourcesNextActionRepository,
    private val surahRepository: SurahRepository,
    private val audioRepository: QuranAudioRepository,
    private val wordRepository: QuranWordRepository,
    private val networkManager: NetworkManager,
    private val feedbackPrompter: FeedbackPrompter,
    private val newFeatureGuide: NewFeatureGuide,
    private val usageAnalytics: UsageAnalytics,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val isOffline: Boolean
        get() = networkManager.isOffline

    private val _pageLinesFlow = MutableStateFlow<Pair<Int, List<Line>>?>(null)
    val pageLinesFlow: StateFlow<Pair<Int, List<Line>>?> = _pageLinesFlow.asStateFlow()

    private var currentJob: Job? = null
    private var cachedHasSeenTapTutorial: Boolean? = null
    private var cachedHasSeenLongPressTutorial: Boolean? = null

    private var requestedFeature: QuranFeature? =
        savedStateHandle.remove<String>(ARG_FEATURE)?.let(QuranFeature::valueOf)

    /** The user came here to try a feature, so nothing else is offered during this visit. */
    val isOpenedForFeature = requestedFeature != null

    /** The button that the tour points at. Null when there is no tour. */
    private val _tip = MutableStateFlow<QuranReaderTip?>(null)
    val tip: StateFlow<QuranReaderTip?> = _tip.asStateFlow()

    private var isTourChosen = isOpenedForFeature
    private var isTourCounted = false

    private var firstReadPage: Int? = null

    /** The feature that the reader was asked to open, only the first time it is called. */
    fun takeRequestedFeature(): QuranFeature? = requestedFeature.also { requestedFeature = null }

    /** Starts at most once in each visit, and not while the user still learns the gestures. */
    suspend fun startTourIfDue() {
        if (isTourChosen) return
        isTourChosen = true
        if (!hasSeenTapTutorial() || !hasSeenLongPressTutorial()) return
        if (newFeatureGuide.isReaderTourDue()) _tip.value = QuranReaderTip.entries.first()
    }

    /** Counts once in each visit, and not while another dock hides the tour. */
    fun onTourVisible() {
        if (_tip.value == null || isTourCounted) return
        isTourCounted = true
        newFeatureGuide.onReaderTourShown()
    }

    /** The user has read [tip], or has used its button. Does nothing when the tour is not at it. */
    fun finishTip(tip: QuranReaderTip) {
        if (_tip.value != tip) return
        val next = QuranReaderTip.entries.getOrNull(tip.ordinal + 1)
        if (next == null) closeTour() else _tip.value = next
    }

    fun closeTour() {
        _tip.value = null
        newFeatureGuide.finishReaderTour()
    }

    /** The page that the reader was asked to open, only the first time it is called. */
    fun takeRequestedPage(): Int? =
        savedStateHandle.remove<Int>(QURAN_PAGE_FROM_NOTIFICATION)?.takeIf { it != -1 }

    /** Call it when the user has been on [pageNumber] long enough to read it. */
    fun onPageReadInFull(pageNumber: Int) = feedbackPrompter.onQuranPageRead(pageNumber)

    /** Empty while the lines of the page have not been read. */
    fun getLoadedLines(pageNumber: Int): List<Line> =
        pageLinesFlow.value?.takeIf { (page, _) -> page == pageNumber }?.second.orEmpty()

    fun getLinesByPageNumber(pageNumber: Int) {
        currentJob?.cancel()
        currentJob = viewModelScope.launch(ioDispatcher) {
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

    /** Where the words of the ayah are on [page], for the images of [profile]. */
    suspend fun getAyahWords(ayahId: Int, page: Int, profile: QuranPageProfile): List<PageWord> {
        val (surah, ayahNumber) = audioRepository.getIndex().getPosition(ayahId)
        return wordRepository.getPageWords(profile).getWords(page)
            .filter { it.word.surahId == surah.id && it.word.ayahNumber == ayahNumber }
    }

    /** Returns the profile that the page was saved for, or null if it could not be downloaded. */
    suspend fun downloadQuranPage(pageNumber: Int): QuranPageProfile? =
        quranPageRepository.downloadQuranPage(
            pageNumber, resourcesRepository.getActiveQuranPageProfile()
        )

    suspend fun getActiveQuranPageProfile(): QuranPageProfile =
        resourcesRepository.getActiveQuranPageProfile()

    fun getActiveQuranPageProfileFlow() = resourcesRepository.getActiveQuranPageProfileFlow()

    suspend fun isTallUpgradeAvailable() = resourcesRepository.isTallUpgradeAvailable()

    suspend fun isHideTallUpgradePrompt() = resourcesRepository.isHideTallUpgradePrompt()

    suspend fun isHideDownloadFilePrompt() = quranPageRepository.isHideDownloadFilePrompt()

    suspend fun isPageBookmarked(pageNumber: Int) = bookmarksRepository.isPageBookmarked(pageNumber)

    suspend fun togglePageBookmark(pageNumber: Int) {
        val isBookmarked = bookmarksRepository.togglePageBookmark(pageNumber)
        if (isBookmarked) usageAnalytics.countUsed(AppFeature.QURAN_BOOKMARK)
    }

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

    suspend fun onPageRead(page: Int) {
        // Opening the reader is not reading yet. Turning a page is, also while listening or reciting.
        val firstPage = firstReadPage ?: page.also { firstReadPage = it }
        if (page != firstPage) usageAnalytics.countUsed(AppFeature.READ_QURAN)
        resourcesNextActionRepository.onPageRead(page)
    }

    suspend fun getNextActions(page: Int): List<NextAction> =
        resourcesNextActionRepository.getNextActions(page).nextActions

    fun isQuranDataPrepopulatedFlow() = resourcesRepository.isQuranDataPrepopulatedFlow()

    suspend fun getSurahByPage(pageNumber: Int) = surahRepository.getSurahByPage(pageNumber)

    companion object {
        /** The name of a [QuranFeature] to open the reader with. */
        const val ARG_FEATURE = "quranFeature"

        private const val HAS_SEEN_TAP_TUTORIAL = "has_seen_tap_tutorial"
        private const val HAS_SEEN_LONG_PRESS_TUTORIAL = "has_seen_long_press_tutorial"
        private const val TAP_TUTORIAL_GOT_IT_COUNT = "tap_tutorial_got_it_count"
        private const val LONG_PRESS_TUTORIAL_GOT_IT_COUNT = "long_press_tutorial_got_it_count"
        private const val MAX_TUTORIAL_GOT_IT_DISMISSALS = 3
    }
}
