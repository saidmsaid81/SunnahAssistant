package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.app.NotificationManager
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.getQuranPageFile
import com.thesunnahrevival.sunnahassistant.utilities.resolveQuranPageProfile
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.TranslationViewModel
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionHandler
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionSheetHost
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

class QuranReaderFragment : SunnahAssistantFragment() {

    private val viewmodel by viewModels<QuranReaderViewModel>()
    private val ayahTranslationViewModel by viewModels<AyahTranslationViewModel>()
    private val downloadFileViewModel by viewModels<DownloadFileViewModel>()
    private val nextActionViewModel by viewModels<ResourcesNextActionViewModel>()

    private var uiState by mutableStateOf(QuranReaderUiState())

    private var stayInImmersiveMode = false
    private var tapTutorialDismissedThisVisit = false
    private var longPressTutorialDismissedThisVisit = false
    private var tutorialPageNumber: Int? = null
    private var jumpRequestCounter = 0L
    private var pendingLeaveImmersiveRunnable: Runnable? = null

    @Volatile
    private var activePageProfile: QuranPageProfile = QuranPageProfile.CLASSIC

    private val loadedPages = mutableSetOf<Int>()
    private val inFlightDownloads = mutableSetOf<Int>()
    private val pageImageCache = LruCache<String, QuranPageImage>(PAGE_CACHE_MAX_ENTRIES)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        setCurrentPageFromArgumentIfAvailable()

        val appContext = requireContext().applicationContext
        activePageProfile = resolveQuranPageProfile(appContext)
        val initialPage = mainActivityViewModel.getCurrentQuranPage().coerceIn(1, TOTAL_QURAN_PAGES)
        uiState = QuranReaderUiState(
            initialPage = initialPage,
            currentPage = initialPage,
            topInsetPx = computeTopInsetPx(),
            bottomInsetPx = computeBottomInsetPx()
        )

        observeQuranDataPrepopulation()
        observeActiveQuranPageProfile()
        observePageLinesForTutorial()
        observeAyahSelection()
        handleBackPressed()

        mainActivityViewModel.statusBarHeight.observe(viewLifecycleOwner) { refreshSystemInsets() }
        mainActivityViewModel.navBarHeight.observe(viewLifecycleOwner) { refreshSystemInsets() }

        val settingsLiveData = mainActivityViewModel.getSettings()
        val nextActionHandler =
            ResourcesNextActionHandler(this, nextActionViewModel, ::refreshNextActionLabels)
        updateDockForPage(initialPage)

        return ComposeView(requireContext()).apply {
            keepScreenOn = true
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                refreshSystemInsets(insets)
                insets
            }
            setContent {
                SunnahAssistantTheme {
                    QuranReaderScreen(
                        uiState = uiState,
                        loadPageImage = ::loadPageImage,
                        loadPageMeta = ::loadPageMeta,
                        onPageSelected = ::onPageSelected,
                        onPageJumpHandled = ::onPageJumpHandled,
                        onPageLoaded = ::onPageLoaded,
                        onPageNotFound = ::onPageNotFound,
                        onPageTap = ::onPageTap,
                        onPageLongPress = ::onPageLongPress,
                        onDownloadAllPagesClick = {
                            downloadFileViewModel.openSheet(DownloadSheet.START_AT_ONCE)
                        },
                        onBackClick = {
                            requireActivity().onBackPressedDispatcher.onBackPressed()
                        },
                        onTranslationsClick = {
                            if (uiState.isQuranDataReady) {
                                findNavController().navigate(R.id.pageTranslationFragment)
                            }
                        },
                        onBookmarkClick = {
                            if (uiState.isQuranDataReady) {
                                toggleCurrentPageBookmark()
                            }
                        },
                        onSurahsClick = ::openSurahList,
                        onNextActionClick = {
                            nextActionViewModel.openForQuranPage(currentPageNumber())
                        }
                    )
                    val settings by settingsLiveData
                        .observeAsState(initial = mainActivityViewModel.settingsValue)
                    ReaderAyahTranslationSheet(settings)
                    ResourcesNextActionSheetHost(nextActionViewModel, nextActionHandler)
                    DownloadFileSheetHost(
                        viewModel = downloadFileViewModel,
                        onDismissOffline = { findNavController().navigate(R.id.resourcesFragment) }
                    )
                }
            }
        }
    }

    @Composable
    private fun ReaderAyahTranslationSheet(settings: AppSettings?) {
        val selectedAyah by ayahTranslationViewModel.selectedAyah.collectAsState()
        val translationUiState by ayahTranslationViewModel.translationUiState
            .collectAsState(initial = TranslationViewModel.TranslationUiState())

        selectedAyah?.let { ayah ->
            AyahTranslationSheet(
                ayah = ayah,
                translationUiState = translationUiState,
                visibleFootnotes = ayahTranslationViewModel.visibleFootnotes,
                settings = settings,
                onUpdateAllTranslations = {
                    ayahTranslationViewModel.updateInstalledTranslations { reloadSelectedAyah() }
                },
                onUpdateTranslation = { translation ->
                    ayahTranslationViewModel.updateSingleInstalledTranslation(translation) {
                        reloadSelectedAyah()
                    }
                },
                onTranslationToggle = { translation ->
                    ayahTranslationViewModel.toggleTranslationSelection(
                        translation,
                        translationUiState.selectedTranslations.size,
                        ::reloadSelectedAyah
                    )
                },
                onFootnoteClick = ayahTranslationViewModel::toggleFootnote,
                onBookmarkClick = {
                    viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                        mainActivityViewModel.toggleAyahBookmark(ayah.ayah)
                        reloadSelectedAyah()
                    }
                },
                onNextClick = mainActivityViewModel::nextAyah,
                onFontSettingsClick = {
                    closeAyahTranslationSheet()
                    leaveImmersiveMode()
                    findNavController().navigate(R.id.fontSettingsFragment)
                },
                onPreviousClick = mainActivityViewModel::previousAyah,
                onDismiss = ::closeAyahTranslationSheet
            )
        }
    }

    private suspend fun reloadSelectedAyah() = withContext(Dispatchers.Main) {
        mainActivityViewModel.refreshSelectedAyahId()
    }

    private fun closeAyahTranslationSheet() {
        mainActivityViewModel.setSelectedAyahId(null)
        ayahTranslationViewModel.clearSelectedAyah()
    }

    private fun refreshNextActionLabels() {
        if (view == null) return
        uiState = uiState.copy(nextActionRevision = uiState.nextActionRevision + 1)
        updateDockForPage(currentPageNumber())
    }

    override fun onResume() {
        super.onResume()
        if (ayahTranslationViewModel.selectedAyah.value != null) {
            ayahTranslationViewModel.refreshInstalledTranslationUpdates()
        }
        refreshSystemInsets()
        if (uiState.isQuranDataReady) {
            val targetPage = mainActivityViewModel.getCurrentQuranPage().coerceIn(1, TOTAL_QURAN_PAGES)
            if (targetPage != uiState.currentPage) {
                requestPageJump(targetPage, animate = false)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cancelPendingLeaveImmersive()
        loadedPages.clear()
        inFlightDownloads.clear()
        pageImageCache.evictAll()
        tutorialPageNumber = null
        tapTutorialDismissedThisVisit = false
        longPressTutorialDismissedThisVisit = false
        stayInImmersiveMode = false
        // The translation sheet stays open when only the configuration changes.
        if (activity?.isChangingConfigurations != true) closeAyahTranslationSheet()
        viewmodel.hasSeenDownloadFilesDialog = false
        leaveImmersiveMode()
    }

    // The dock replaces the top bar in the reader.
    override fun createScreenBars(default: ScreenBars) =
        default.copy(showUpArrow = false, isFullScreen = true)

    private fun computeTopInsetPx(windowInsets: WindowInsetsCompat? = null): Int {
        val topType = WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
        val fromArg = windowInsets?.getInsetsIgnoringVisibility(topType)?.top?.takeIf { it > 0 }
        if (fromArg != null) return fromArg

        val fromDecor = activity?.window?.decorView
            ?.let { ViewCompat.getRootWindowInsets(it) }
            ?.getInsetsIgnoringVisibility(topType)
            ?.top
            ?.takeIf { it > 0 }
        if (fromDecor != null) return fromDecor

        return mainActivityViewModel.statusBarHeight.value ?: 0
    }

    private fun computeBottomInsetPx(windowInsets: WindowInsetsCompat? = null): Int {
        val navType = WindowInsetsCompat.Type.navigationBars()
        val fromArg = windowInsets?.getInsetsIgnoringVisibility(navType)?.bottom?.takeIf { it > 0 }
        if (fromArg != null) return fromArg

        val fromDecor = activity?.window?.decorView
            ?.let { ViewCompat.getRootWindowInsets(it) }
            ?.getInsetsIgnoringVisibility(navType)
            ?.bottom
            ?.takeIf { it > 0 }
        if (fromDecor != null) return fromDecor

        return mainActivityViewModel.navBarHeight.value ?: 0
    }

    private fun refreshSystemInsets(windowInsets: WindowInsetsCompat? = null) {
        val measuredTop = computeTopInsetPx(windowInsets)
        val measuredBottom = computeBottomInsetPx(windowInsets)
        // Retain non-zero insets while immersive so hidden system bars never shift the Mushaf page.
        val top = if (uiState.isImmersive && measuredTop == 0 && uiState.topInsetPx > 0) {
            uiState.topInsetPx
        } else {
            measuredTop
        }
        val bottom = if (uiState.isImmersive && measuredBottom == 0 && uiState.bottomInsetPx > 0) {
            uiState.bottomInsetPx
        } else {
            measuredBottom
        }
        if (uiState.topInsetPx != top || uiState.bottomInsetPx != bottom) {
            uiState = uiState.copy(topInsetPx = top, bottomInsetPx = bottom)
        }
    }

    private suspend fun loadPageImage(pageNumber: Int): QuranPageLoadResult {
        val profile = activePageProfile
        val cacheKey = "${profile.name}_$pageNumber"
        pageImageCache.get(cacheKey)?.let { cached ->
            return QuranPageLoadResult.Loaded(cached)
        }

        val appContext = context?.applicationContext ?: return QuranPageLoadResult.NotFound
        return withContext(Dispatchers.IO) {
            val file = getQuranPageFile(appContext, pageNumber, profile)
            if (!file.exists()) {
                return@withContext QuranPageLoadResult.NotFound
            }
            val options = BitmapFactory.Options().apply {
                inScaled = false
            }
            val bitmap = try {
                BitmapFactory.decodeFile(file.absolutePath, options)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } ?: return@withContext QuranPageLoadResult.NotFound

            ensureActive()
            val image = QuranPageImage(
                bitmap = bitmap.asImageBitmap(),
                originalWidth = bitmap.width,
                originalHeight = bitmap.height
            )
            pageImageCache.put(cacheKey, image)
            QuranPageLoadResult.Loaded(image)
        }
    }

    private suspend fun loadPageMeta(pageNumber: Int): QuranPageMeta {
        val appContext = context ?: return QuranPageMeta()
        return withContext(Dispatchers.IO) {
            val surah = viewmodel.getSurahByPage(pageNumber)
            val locale = appContext.getLocale()
            val surahName = if (locale.language.equals("ar", ignoreCase = true)) {
                surah?.arabicName
            } else {
                surah?.transliteratedName
            }
            val nextAction = viewmodel.getNextAction(pageNumber)
            val nextActionLabel = nextAction?.let {
                "${appContext.getString(R.string.next)}: ${appContext.getString(it.actionResId)}"
            }
            QuranPageMeta(surahName = surahName, nextActionLabel = nextActionLabel)
        }
    }

    private fun onPageSelected(newPage: Int) {
        val previousPage = uiState.currentPage
        viewmodel.getLinesByPageNumber(newPage)
        mainActivityViewModel.updateCurrentPage(newPage)

        val isJumpingToSelectedAyah = uiState.pageJumpRequest?.pageNumber == uiState.selectedAyahPage
        val shouldClearAyahHighlight =
            uiState.selectedAyahPage != null &&
                uiState.selectedAyahPage != newPage &&
                !isJumpingToSelectedAyah
        uiState = uiState.copy(
            currentPage = newPage,
            selectedAyahPage = if (shouldClearAyahHighlight) null else uiState.selectedAyahPage,
            selectedAyahHighlights = if (shouldClearAyahHighlight) emptyList() else uiState.selectedAyahHighlights
        )

        updateDockForPage(newPage)

        val previousTutorialPage = tutorialPageNumber
        if (previousTutorialPage != null && previousTutorialPage != newPage) {
            handleTutorialPageSwipe()
        } else if (
            uiState.activeTutorialStep == QuranTutorialStep.NONE &&
            loadedPages.contains(newPage)
        ) {
            showTutorial()
        } else if (previousPage != newPage && uiState.activeTutorialStep == QuranTutorialStep.LONG_PRESS) {
            handleTutorialPageSwipe()
        }
    }

    private fun onPageJumpHandled(requestId: Long) {
        if (uiState.pageJumpRequest?.requestId == requestId) {
            uiState = uiState.copy(pageJumpRequest = null)
        }
    }

    private fun requestPageJump(pageNumber: Int, animate: Boolean) {
        val target = pageNumber.coerceIn(1, TOTAL_QURAN_PAGES)
        jumpRequestCounter += 1
        uiState = uiState.copy(
            pageJumpRequest = PageJumpRequest(
                pageNumber = target,
                animate = animate,
                requestId = jumpRequestCounter
            )
        )
    }

    private fun onPageTap(imageX: Float, imageY: Float) {
        if (stayInImmersiveMode && imageX >= 0f && imageY >= 0f) {
            onPageLongPress(imageX, imageY)
            return
        }

        when (uiState.activeTutorialStep) {
            QuranTutorialStep.TAP -> {
                dismissTapTutorial()
                viewLifecycleOwner.lifecycleScope.launch {
                    viewmodel.setHasSeenTapTutorial()
                    showLongPressTutorialIfNeeded()
                }
            }
            QuranTutorialStep.LONG_PRESS -> {
                dismissLongPressTutorial()
                longPressTutorialDismissedThisVisit = true
                viewLifecycleOwner.lifecycleScope.launch {
                    viewmodel.recordLongPressTutorialGotIt()
                }
            }
            QuranTutorialStep.NONE -> {
                viewLifecycleOwner.lifecycleScope.launch {
                    viewmodel.setHasSeenTapTutorial()
                }
            }
        }

        if (uiState.isImmersive) {
            leaveImmersiveMode()
        } else {
            enterImmersiveMode()
        }
    }

    private fun onPageLongPress(imageX: Float, imageY: Float) {
        if (uiState.activeTutorialStep == QuranTutorialStep.TAP) {
            dismissTapTutorial()
        }
        if (uiState.activeTutorialStep == QuranTutorialStep.LONG_PRESS) {
            dismissLongPressTutorial()
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewmodel.setHasSeenLongPressTutorial()
        }

        if (!stayInImmersiveMode) {
            enterImmersiveMode()
            stayInImmersiveMode = true
        }

        val currentPage = uiState.currentPage
        val lines = viewmodel.pageLinesFlow.value
            ?.takeIf { it.first == currentPage }
            ?.second
            ?: viewmodel.lines
        val selectedLine = getSelectedLine(lines, imageX, imageY)
        selectedLine?.let { mainActivityViewModel.setSelectedAyahId(it.ayahId) }
    }

    private fun onPageNotFound(pageNumber: Int) {
        loadedPages.remove(pageNumber)
        if (!inFlightDownloads.add(pageNumber)) {
            return
        }
        val shouldCheckDownloadDialog = !viewmodel.hasSeenDownloadFilesDialog
        if (shouldCheckDownloadDialog) {
            viewmodel.hasSeenDownloadFilesDialog = true
        }
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (shouldCheckDownloadDialog &&
                    !viewmodel.isHideDownloadFilePrompt() &&
                    !viewmodel.isTallUpgradeAvailable()
                ) {
                    withContext(Dispatchers.Main) {
                        downloadFileViewModel.openSheet(DownloadSheet.OFFER)
                    }
                }

                val downloadedProfile = try {
                    viewmodel.downloadQuranPage(pageNumber)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }

                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    if (downloadedProfile != null && activePageProfile != downloadedProfile) {
                        applyNewPageProfile(downloadedProfile)
                    } else if (downloadedProfile != null) {
                        val updatedRevisions = uiState.pageReloadRevisions.toMutableMap().apply {
                            this[pageNumber] = (this[pageNumber] ?: 0) + 1
                        }
                        uiState = uiState.copy(pageReloadRevisions = updatedRevisions)
                    }
                }
            } finally {
                withContext(Dispatchers.Main + NonCancellable) {
                    inFlightDownloads.remove(pageNumber)
                }
            }
        }
    }

    private fun onPageLoaded(pageNumber: Int) {
        loadedPages.add(pageNumber)
        if (pageNumber == uiState.currentPage) {
            if (uiState.activeTutorialStep == QuranTutorialStep.NONE) {
                showTutorial()
            } else if (uiState.activeTutorialStep == QuranTutorialStep.LONG_PRESS) {
                val cachedLines = viewmodel.pageLinesFlow.value
                    ?.takeIf { it.first == pageNumber }
                    ?.second
                    ?: viewmodel.lines
                anchorLongPressCoachToCurrentPage(cachedLines)
            }
        }
    }

    private fun openSurahList() {
        val navController = findNavController()
        if (!navController.popBackStack(R.id.surahList, false)) {
            navController.navigate(R.id.surahList)
        }
    }

    private fun updateDockForPage(pageNumber: Int) {
        updateBookmarkIconForPage(pageNumber)
        viewLifecycleOwner.lifecycleScope.launch {
            val nextAction = withContext(Dispatchers.IO) { viewmodel.getNextAction(pageNumber) }
            if (!isAdded || currentPageNumber() != pageNumber) return@launch
            val label = nextAction?.let {
                "${getString(R.string.next)}: ${getString(it.actionResId)}"
            }
            uiState = uiState.copy(currentPageNextActionLabel = label)
        }
    }

    private fun currentPageNumber(): Int = mainActivityViewModel.getCurrentQuranPage()

    private fun handleBackPressed() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (stayInImmersiveMode) {
                    leaveImmersiveMode()
                    stayInImmersiveMode = false
                } else {
                    isEnabled = false
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }

    private fun cancelPendingLeaveImmersive() {
        val runnable = pendingLeaveImmersiveRunnable ?: return
        (activity as? MainActivity)?.window?.decorView?.removeCallbacks(runnable)
        pendingLeaveImmersiveRunnable = null
    }

    @Suppress("DEPRECATION")
    private fun enterImmersiveMode() {
        cancelPendingLeaveImmersive()
        uiState = uiState.copy(isImmersive = true)
        val mainActivity = activity as? MainActivity ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            mainActivity.window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars())
                controller.hide(WindowInsets.Type.navigationBars())
            }
        } else {
            mainActivity.window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                )
        }
    }

    @Suppress("DEPRECATION")
    private fun leaveImmersiveMode() {
        cancelPendingLeaveImmersive()
        uiState = uiState.copy(
            isImmersive = false,
            selectedAyahPage = null,
            selectedAyahHighlights = emptyList()
        )
        val mainActivity = activity as? MainActivity ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            mainActivity.window.insetsController?.let { controller ->
                controller.show(WindowInsets.Type.statusBars())
                controller.show(WindowInsets.Type.navigationBars())
            }
        } else {
            val decorView = mainActivity.window.decorView
            val runnable = Runnable {
                pendingLeaveImmersiveRunnable = null
                var flags = (
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                }
                decorView.systemUiVisibility = flags
            }
            pendingLeaveImmersiveRunnable = runnable
            decorView.postDelayed(runnable, 100)
        }
    }

    private fun observeAyahSelection() {
        mainActivityViewModel.selectedAyahId.observe(viewLifecycleOwner) { ayahId ->
            if (ayahId == null || !uiState.isQuranDataReady) {
                return@observe
            }
            highlightSelectedAyah(ayahId)
        }
    }

    private fun highlightSelectedAyah(ayahId: Int) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val linesToHighlight = viewmodel.getLinesByAyahId(ayahId)
            if (linesToHighlight.isEmpty()) return@launch

            withContext(Dispatchers.Main) {
                // The sheet may have been closed, or moved on to another ayah.
                if (mainActivityViewModel.selectedAyahId.value != ayahId) return@withContext
                val targetPage = if (linesToHighlight.any { it.pageNumber == uiState.currentPage }) {
                    uiState.currentPage
                } else {
                    linesToHighlight.first().pageNumber
                }
                val boxes = linesToHighlight
                    .filter { it.pageNumber == targetPage }
                    .map { HighlightBox(it.minX, it.minY, it.maxX, it.maxY) }
                if (boxes.isEmpty()) return@withContext

                uiState = uiState.copy(
                    selectedAyahPage = targetPage,
                    selectedAyahHighlights = boxes
                )
                if (uiState.currentPage != targetPage) {
                    val isAdjacent = abs(uiState.currentPage - targetPage) <= 1
                    requestPageJump(targetPage, animate = isAdjacent)
                }
                ayahTranslationViewModel.loadAyah(ayahId)
            }
        }
    }

    private fun toggleCurrentPageBookmark() {
        val currentPageNumber = uiState.currentPage
        viewLifecycleOwner.lifecycleScope.launch {
            viewmodel.togglePageBookmark(currentPageNumber)
            updateBookmarkIconForPage(currentPageNumber)
        }
    }

    private fun updateBookmarkIconForPage(pageNumber: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            val isBookmarked = viewmodel.isPageBookmarked(pageNumber)
            if (!isAdded || currentPageNumber() != pageNumber) return@launch
            uiState = uiState.copy(isCurrentPageBookmarked = isBookmarked)
        }
    }

    private fun setCurrentPageFromArgumentIfAvailable() {
        val page = arguments?.getInt(QURAN_PAGE_FROM_NOTIFICATION, -1) ?: -1
        if (page != -1) {
            mainActivityViewModel.updateCurrentPage(page, false)
            val notificationId = arguments?.getInt(NOTIFICATION_ID, -1) ?: -1
            if (notificationId != -1) {
                val notificationManager =
                    requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(notificationId)
            }
        }
    }

    private fun showTutorial() {
        viewLifecycleOwner.lifecycleScope.launch {
            if (!uiState.isQuranDataReady ||
                uiState.activeTutorialStep != QuranTutorialStep.NONE ||
                !loadedPages.contains(currentPageNumber())
            ) {
                return@launch
            }

            val hasSeenTapTutorial = viewmodel.hasSeenTapTutorial()
            val hasSeenLongPressTutorial = viewmodel.hasSeenLongPressTutorial()

            if (!hasSeenTapTutorial && !tapTutorialDismissedThisVisit) {
                showTapCoach()
            } else if (!hasSeenLongPressTutorial && !longPressTutorialDismissedThisVisit) {
                showLongPressTutorialIfNeeded()
            }
        }
    }

    private suspend fun showLongPressTutorialIfNeeded() {
        if (!isAdded ||
            uiState.activeTutorialStep != QuranTutorialStep.NONE ||
            longPressTutorialDismissedThisVisit ||
            !loadedPages.contains(currentPageNumber())
        ) {
            return
        }
        if (!viewmodel.hasSeenLongPressTutorial()) {
            showLongPressCoach()
        }
    }

    private fun handleTutorialPageSwipe() {
        when (uiState.activeTutorialStep) {
            QuranTutorialStep.TAP -> {
                dismissTapTutorial()
                tapTutorialDismissedThisVisit = true
                viewLifecycleOwner.lifecycleScope.launch {
                    viewmodel.recordTapTutorialGotIt()
                    showLongPressTutorialIfNeeded()
                }
            }
            QuranTutorialStep.LONG_PRESS -> {
                dismissLongPressTutorial()
                longPressTutorialDismissedThisVisit = true
                viewLifecycleOwner.lifecycleScope.launch {
                    viewmodel.recordLongPressTutorialGotIt()
                }
            }
            QuranTutorialStep.NONE -> Unit
        }
    }

    private fun showTapCoach() {
        tutorialPageNumber = currentPageNumber()
        uiState = uiState.copy(activeTutorialStep = QuranTutorialStep.TAP)
    }

    private fun dismissTapTutorial() {
        if (uiState.activeTutorialStep == QuranTutorialStep.TAP) {
            tutorialPageNumber = null
            uiState = uiState.copy(activeTutorialStep = QuranTutorialStep.NONE)
        }
    }

    private fun showLongPressCoach() {
        val page = currentPageNumber()
        tutorialPageNumber = page
        uiState = uiState.copy(activeTutorialStep = QuranTutorialStep.LONG_PRESS)

        val currentLines = viewmodel.pageLinesFlow.value
            ?.takeIf { it.first == page }
            ?.second
            ?: viewmodel.lines
        anchorLongPressCoachToCurrentPage(currentLines)
    }

    private fun dismissLongPressTutorial() {
        if (uiState.activeTutorialStep == QuranTutorialStep.LONG_PRESS) {
            tutorialPageNumber = null
            uiState = uiState.copy(
                activeTutorialStep = QuranTutorialStep.NONE,
                coachHighlightPage = null,
                coachHighlights = emptyList()
            )
        }
    }

    private fun observePageLinesForTutorial() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewmodel.pageLinesFlow.collect { pair ->
                    val (page, lines) = pair ?: return@collect
                    if (uiState.activeTutorialStep == QuranTutorialStep.LONG_PRESS &&
                        page == currentPageNumber()
                    ) {
                        anchorLongPressCoachToCurrentPage(lines)
                    }
                }
            }
        }
    }

    private fun anchorLongPressCoachToCurrentPage(lines: List<Line>) {
        if (!isAdded || uiState.activeTutorialStep != QuranTutorialStep.LONG_PRESS) return
        if (lines.isEmpty()) return

        // Prefer the 2nd ayah on the page so there is comfortable room above it for the callout.
        val ayahGroups = lines.groupBy { it.ayahId }.values.toList()
        val targetLines = ayahGroups.getOrNull(1) ?: ayahGroups.firstOrNull() ?: return
        val coords = targetLines.map {
            HighlightBox(it.minX, it.minY, it.maxX, it.maxY)
        }
        uiState = uiState.copy(
            coachHighlightPage = currentPageNumber(),
            coachHighlights = coords
        )
    }

    private fun getSelectedLine(
        lines: List<Line>,
        x: Float,
        y: Float
    ): Line? {
        val tolerance = 15f
        return lines.minByOrNull { line ->
            val distance = distanceToLine(line, x, y)
            if (distance <= tolerance) distance else Float.MAX_VALUE
        }?.takeIf { line ->
            distanceToLine(line, x, y) <= tolerance
        }
    }

    private fun distanceToLine(line: Line, x: Float, y: Float): Float {
        val distanceX = when {
            x < line.minX -> line.minX - x
            x > line.maxX -> x - line.maxX
            else -> 0f
        }
        val distanceY = when {
            y < line.minY -> line.minY - y
            y > line.maxY -> y - line.maxY
            else -> 0f
        }
        return sqrt(distanceX * distanceX + distanceY * distanceY)
    }

    private fun observeQuranDataPrepopulation() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewmodel.isQuranDataPrepopulatedFlow().collect { isReady ->
                    if (!isReady) {
                        uiState = uiState.copy(isQuranDataReady = false)
                        return@collect
                    }
                    val profile = withContext(Dispatchers.IO) {
                        viewmodel.getActiveQuranPageProfile()
                    }
                    if (!isAdded) return@collect
                    val wasReady = uiState.isQuranDataReady
                    if (activePageProfile != profile) {
                        if (wasReady) {
                            applyNewPageProfile(profile)
                        } else {
                            activePageProfile = profile
                            pageImageCache.evictAll()
                            loadedPages.clear()
                        }
                    }
                    val currentPage = mainActivityViewModel.getCurrentQuranPage().coerceIn(1, TOTAL_QURAN_PAGES)
                    uiState = uiState.copy(
                        isQuranDataReady = true,
                        initialPage = if (!wasReady) currentPage else uiState.initialPage
                    )
                    if (wasReady && currentPage != uiState.currentPage) {
                        requestPageJump(currentPage, animate = false)
                    }
                    if (!wasReady) {
                        mainActivityViewModel.selectedAyahId.value?.let { pendingAyahId ->
                            highlightSelectedAyah(pendingAyahId)
                        }
                        maybeShowTallUpgradePrompt()
                    }
                }
            }
        }
    }

    private fun observeActiveQuranPageProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewmodel.getActiveQuranPageProfileFlow().collect { profile ->
                    if (uiState.isQuranDataReady && activePageProfile != profile) {
                        applyNewPageProfile(profile)
                    }
                }
            }
        }
    }

    private fun applyNewPageProfile(profile: QuranPageProfile) {
        activePageProfile = profile
        loadedPages.clear()
        pageImageCache.evictAll()
        viewmodel.getLinesByPageNumber(uiState.currentPage)
        uiState = uiState.copy(
            profileRevision = uiState.profileRevision + 1,
            pageReloadRevisions = emptyMap()
        )
    }

    private fun maybeShowTallUpgradePrompt() {
        if (mainActivityViewModel.isDeviceOffline ||
            mainActivityViewModel.hasShownTallQuranUpgradePromptThisSession
        ) {
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val shouldPrompt = withContext(Dispatchers.IO) {
                viewmodel.isTallUpgradeAvailable() && !viewmodel.isHideTallUpgradePrompt()
            }
            if (!isAdded || !shouldPrompt) return@launch
            if (downloadFileViewModel.openSheet(DownloadSheet.OFFER_TALL_UPGRADE)) {
                mainActivityViewModel.hasShownTallQuranUpgradePromptThisSession = true
            }
        }
    }

    companion object {
        private const val PAGE_CACHE_MAX_ENTRIES = 5
    }
}
