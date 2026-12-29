package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import com.thesunnahrevival.sunnahassistant.utilities.resolveQuranPageProfile
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * What the reader shows during one visit. The page itself is in [session], because other screens
 * follow it too.
 */
class QuranReaderState(
    private val session: QuranSession,
    private val viewModel: QuranReaderViewModel,
    private val ayahTranslationViewModel: AyahTranslationViewModel,
    private val downloadFileViewModel: DownloadFileViewModel,
    private val pageImages: QuranPageImages,
    private val mapper: QuranReaderMapper,
    private val scope: CoroutineScope,
    private val isDeviceOffline: () -> Boolean
) {
    private val sharedPage: Int
        get() = session.currentPage.coerceIn(1, TOTAL_QURAN_PAGES)

    private var readerState by mutableStateOf(
        QuranReaderUiState(
            initialPage = sharedPage,
            currentPage = sharedPage,
            isFollowingAudio = session.followedAudioPage == sharedPage
        )
    )
    private val loadedPages = mutableSetOf<Int>()
    private val tutorial = QuranReaderTutorial(
        viewModel = viewModel,
        scope = scope,
        getCurrentPage = { readerState.currentPage },
        isCurrentPageLoaded = {
            readerState.isQuranDataReady && readerState.currentPage in loadedPages
        }
    )

    val uiState by derivedStateOf {
        readerState.copy(
            activeTutorialStep = tutorial.step,
            coachHighlightPage = tutorial.pageNumber,
            coachHighlights = tutorial.highlights
        )
    }

    val pageProfile: QuranPageProfile get() = pageImages.profile

    /** While true, a tap selects an ayah and Back leaves immersive mode. */
    var isSelectingAyahs by mutableStateOf(false)
        private set

    var immersiveRequests by mutableIntStateOf(0)
        private set

    private val pagesBeingDownloaded = mutableSetOf<Int>()
    private var lastJumpRequestId = 0L

    suspend fun observeQuranData() = coroutineScope {
        launch { viewModel.isQuranDataPrepopulatedFlow().collect(::onQuranDataReadyChange) }
        launch {
            viewModel.getActiveQuranPageProfileFlow().collect { profile ->
                if (readerState.isQuranDataReady) showProfile(profile)
            }
        }
        launch {
            viewModel.pageLinesFlow.filterNotNull().collect { (pageNumber, lines) ->
                tutorial.onLinesLoaded(pageNumber, lines)
            }
        }
    }

    suspend fun observeSelectedAyah() {
        session.selectedAyahId.collectLatest { ayahId ->
            if (ayahId != null && readerState.isQuranDataReady) showAyah(ayahId)
        }
    }

    suspend fun observeFoundAyah() {
        session.foundAyahId.collectLatest { ayahId ->
            if (ayahId != null && readerState.isQuranDataReady) highlightAyah(ayahId) { session.foundAyahId.value }
        }
    }

    /** Follows a page that was changed from another screen. */
    fun onResume() {
        if (ayahTranslationViewModel.selectedAyah.value != null) {
            ayahTranslationViewModel.refreshInstalledTranslationUpdates()
        }
        if (readerState.isQuranDataReady) followSharedPage()
        refreshNextActions()
    }

    /** What comes next depends on the time, and on what is already done. */
    fun refreshNextActions() {
        readerState = readerState.copy(nextActionRevision = readerState.nextActionRevision + 1)
        updateNextAction()
    }

    suspend fun loadPageImage(pageNumber: Int) = pageImages.load(pageNumber)

    suspend fun loadPageMeta(pageNumber: Int): QuranPageMeta = withContext(Dispatchers.IO) {
        mapper.getPageMeta(
            surah = viewModel.getSurahByPage(pageNumber),
            nextActions = viewModel.getNextActions(pageNumber)
        )
    }

    fun onPageSelected(newPage: Int) {
        viewModel.getLinesByPageNumber(newPage)
        session.updateCurrentPage(newPage)

        val ayahPage = readerState.selectedAyahPage
        val isJumpingToAyah = readerState.pageJumpRequest?.pageNumber == ayahPage
        readerState = readerState.copy(currentPage = newPage)
        // Not known yet when the reader has just been opened again.
        readerState.playingAyahPage?.let { page -> setFollowingAudio(newPage == page) }
        if (ayahPage != null && ayahPage != newPage && !isJumpingToAyah) clearHighlight()

        scope.launch { updateBookmark(newPage) }
        scope.launch(Dispatchers.IO) { viewModel.onPageRead(newPage) }
        updateNextAction()
        tutorial.onPageChange(newPage)
    }

    fun onPageJumpHandled(requestId: Long) {
        if (readerState.pageJumpRequest?.requestId == requestId) {
            readerState = readerState.copy(pageJumpRequest = null)
        }
    }

    fun onPageLoaded(pageNumber: Int) {
        loadedPages.add(pageNumber)
        if (pageNumber != readerState.currentPage) return
        tutorial.showIfNeeded()
        scope.launch { viewModel.startTourIfDue() }
    }

    fun onPageTap(imageX: Float, imageY: Float) {
        val isFoundAyah = session.foundAyahId.value != null && isOnHighlight(imageX, imageY)
        if ((isSelectingAyahs || isFoundAyah) && imageX >= 0f && imageY >= 0f) {
            onPageLongPress(imageX, imageY)
            return
        }
        tutorial.onPageTap()
        if (readerState.isImmersive) leaveImmersiveMode() else enterImmersiveMode()
    }

    private fun isOnHighlight(imageX: Float, imageY: Float): Boolean =
        readerState.selectedAyahPage == readerState.currentPage && readerState.selectedAyahHighlights.any { box ->
            imageX.toInt() in box.minX..box.maxX && imageY.toInt() in box.minY..box.maxY
        }

    fun onPageLongPress(imageX: Float, imageY: Float) {
        tutorial.onPageLongPress()
        if (!isSelectingAyahs) {
            enterImmersiveMode()
            isSelectingAyahs = true
        }
        viewModel.getLoadedLines(readerState.currentPage)
            .findLineAt(imageX, imageY)
            ?.let { line -> session.selectAyah(line.ayahId) }
    }

    fun leaveImmersiveMode() {
        isSelectingAyahs = false
        readerState = readerState.copy(isImmersive = false)
        clearHighlight()
    }

    fun closeAyahTranslation() {
        session.selectAyah(null)
        ayahTranslationViewModel.clearSelectedAyah()
    }

    /** Otherwise the next visit would open at it. */
    fun forgetFoundAyah() = session.showFoundAyah(null)

    fun togglePageBookmark() {
        val pageNumber = readerState.currentPage
        scope.launch {
            viewModel.togglePageBookmark(pageNumber)
            updateBookmark(pageNumber)
        }
    }

    fun onPageNotFound(pageNumber: Int) {
        loadedPages.remove(pageNumber)
        if (!pagesBeingDownloaded.add(pageNumber)) return
        scope.launch {
            try {
                offerDownload()
                downloadPage(pageNumber)?.let { profile -> onPageDownloaded(pageNumber, profile) }
            } finally {
                pagesBeingDownloaded.remove(pageNumber)
            }
        }
    }

    private suspend fun offerDownload() {
        if (session.hasOfferedDownload || viewModel.isOpenedForFeature) return
        val shouldOffer = withContext(Dispatchers.IO) {
            !viewModel.isHideDownloadFilePrompt() && !viewModel.isTallUpgradeAvailable()
        }
        // Several pages can be missing at once, and the sheet may have been closed in the meantime.
        if (shouldOffer && !session.hasOfferedDownload && downloadFileViewModel.openSheet(DownloadSheet.OFFER)) {
            session.hasOfferedDownload = true
        }
    }

    private suspend fun downloadPage(pageNumber: Int): QuranPageProfile? = try {
        withContext(Dispatchers.IO) { viewModel.downloadQuranPage(pageNumber) }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        exception.printStackTrace()
        null
    }

    private fun onPageDownloaded(pageNumber: Int, profile: QuranPageProfile) {
        if (showProfile(profile)) return
        val revisions = readerState.pageReloadRevisions
        readerState = readerState.copy(
            pageReloadRevisions = revisions + (pageNumber to (revisions[pageNumber] ?: 0) + 1)
        )
    }

    private suspend fun onQuranDataReadyChange(isReady: Boolean) {
        if (!isReady) {
            readerState = readerState.copy(isQuranDataReady = false)
            return
        }
        val profile = withContext(Dispatchers.IO) { viewModel.getActiveQuranPageProfile() }
        if (readerState.isQuranDataReady) {
            showProfile(profile)
            followSharedPage()
            return
        }
        if (pageImages.profile != profile) pageImages.switchTo(profile)
        readerState = readerState.copy(isQuranDataReady = true, initialPage = sharedPage)
        // The pager restores its own page, which is behind when another screen has changed it.
        if (session.hasCurrentPage) requestPageJump(sharedPage, animate = false)
        session.selectedAyahId.value?.let { ayahId -> scope.launch { showAyah(ayahId) } }
        session.foundAyahId.value?.let { ayahId ->
            scope.launch { highlightAyah(ayahId) { session.foundAyahId.value } }
        }
        scope.launch { offerTallUpgrade() }
    }

    private suspend fun offerTallUpgrade() {
        if (isDeviceOffline() || session.hasShownTallUpgradePrompt || viewModel.isOpenedForFeature) return
        val shouldOffer = withContext(Dispatchers.IO) {
            viewModel.isTallUpgradeAvailable() && !viewModel.isHideTallUpgradePrompt()
        }
        if (shouldOffer && downloadFileViewModel.openSheet(DownloadSheet.OFFER_TALL_UPGRADE)) {
            session.hasShownTallUpgradePrompt = true
        }
    }

    /** Returns whether [profile] is a new one. All pages are then loaded again. */
    private fun showProfile(profile: QuranPageProfile): Boolean {
        if (pageImages.profile == profile) return false
        pageImages.switchTo(profile)
        loadedPages.clear()
        viewModel.getLinesByPageNumber(readerState.currentPage)
        readerState = readerState.copy(
            profileRevision = readerState.profileRevision + 1,
            pageReloadRevisions = emptyMap()
        )
        return true
    }

    private suspend fun showAyah(ayahId: Int) {
        if (highlightAyah(ayahId) { session.selectedAyahId.value }) ayahTranslationViewModel.loadAyah(ayahId)
    }

    /** Also turns to its page. Returns false when [getCurrentAyahId] has changed in the meantime. */
    private suspend fun highlightAyah(ayahId: Int, getCurrentAyahId: () -> Int?): Boolean {
        val lines = withContext(Dispatchers.IO) { viewModel.getLinesByAyahId(ayahId) }
        // The sheet may have been closed, or moved on to another ayah.
        if (lines.isEmpty() || getCurrentAyahId() != ayahId) return false

        val currentPage = readerState.currentPage
        val ayahPage = lines.find { it.pageNumber == currentPage }?.pageNumber
            ?: lines.first().pageNumber
        readerState = readerState.copy(
            selectedAyahPage = ayahPage,
            selectedAyahHighlights = lines
                .filter { it.pageNumber == ayahPage }
                .map { it.toHighlightBox() }
        )
        if (ayahPage != currentPage) {
            requestPageJump(ayahPage, animate = abs(currentPage - ayahPage) <= 1)
        }
        return true
    }

    /** Turns to the page of the ayah, unless the user has turned to another one. */
    suspend fun showPlayingAyah(ayahId: Int, isHighlighted: Boolean) {
        val lines = withContext(Dispatchers.IO) { viewModel.getLinesByAyahId(ayahId) }
        val page = lines.firstOrNull()?.pageNumber ?: return
        val words = if (isHighlighted) {
            withContext(Dispatchers.IO) { viewModel.getAyahWords(ayahId, page, pageProfile) }
        } else {
            emptyList()
        }
        val isOnPage = page == readerState.currentPage
        val isFollowing = readerState.isFollowingAudio || isOnPage
        readerState = readerState.copy(
            playingAyahPage = page,
            playingAyahWords = words
        )
        setFollowingAudio(isFollowing)
        if (isFollowing && !isOnPage) turnTo(page)
    }

    /** Turns to the page that is recited. */
    fun showRecitedPage(page: Int) {
        if (page != readerState.currentPage) turnTo(page)
    }

    fun clearPlayingAyah() {
        readerState = readerState.copy(playingAyahPage = null, playingAyahWords = emptyList())
    }

    /** The pages turn with what is played from now on. */
    fun followAudio() = setFollowingAudio(true)

    private fun setFollowingAudio(isFollowing: Boolean) {
        readerState = readerState.copy(isFollowingAudio = isFollowing)
        session.followedAudioPage = if (isFollowing) sharedPage else null
    }

    fun returnToPlayingAyah() {
        followAudio()
        val page = readerState.playingAyahPage
        if (page != null && page != readerState.currentPage) turnTo(page)
    }

    private fun turnTo(page: Int) =
        requestPageJump(page, animate = abs(readerState.currentPage - page) <= 1)

    private fun clearHighlight() {
        forgetFoundAyah()
        readerState = readerState.copy(selectedAyahPage = null, selectedAyahHighlights = emptyList())
    }

    private fun followSharedPage() {
        if (sharedPage != readerState.currentPage) requestPageJump(sharedPage, animate = false)
    }

    private fun requestPageJump(pageNumber: Int, animate: Boolean) {
        lastJumpRequestId++
        readerState = readerState.copy(
            pageJumpRequest = PageJumpRequest(pageNumber, animate, lastJumpRequestId)
        )
    }

    private fun enterImmersiveMode() {
        readerState = readerState.copy(isImmersive = true)
        immersiveRequests++
    }

    private fun updateNextAction() {
        val pageNumber = readerState.currentPage
        scope.launch {
            val nextActions = withContext(Dispatchers.IO) { viewModel.getNextActions(pageNumber) }
            if (readerState.currentPage != pageNumber) return@launch
            readerState = readerState.copy(currentPageNextAction = mapper.getNextAction(nextActions))
        }
    }

    private suspend fun updateBookmark(pageNumber: Int) {
        val isBookmarked = viewModel.isPageBookmarked(pageNumber)
        if (readerState.currentPage != pageNumber) return
        readerState = readerState.copy(isCurrentPageBookmarked = isBookmarked)
    }
}

@Composable
internal fun rememberQuranReaderState(
    session: QuranSession,
    viewModel: QuranReaderViewModel,
    ayahTranslationViewModel: AyahTranslationViewModel,
    downloadFileViewModel: DownloadFileViewModel,
    isDeviceOffline: () -> Boolean
): QuranReaderState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(session, viewModel, ayahTranslationViewModel, downloadFileViewModel, context) {
        // Must be known before the first frame, which would otherwise show another page.
        viewModel.takeRequestedPage()?.let { page ->
            session.updateCurrentPage(page, updateLastReadPage = false)
        }
        val appContext = context.applicationContext
        QuranReaderState(
            session = session,
            viewModel = viewModel,
            ayahTranslationViewModel = ayahTranslationViewModel,
            downloadFileViewModel = downloadFileViewModel,
            pageImages = QuranPageImages(appContext, resolveQuranPageProfile(appContext)),
            mapper = QuranReaderMapper(context),
            scope = scope,
            isDeviceOffline = isDeviceOffline
        )
    }
}
