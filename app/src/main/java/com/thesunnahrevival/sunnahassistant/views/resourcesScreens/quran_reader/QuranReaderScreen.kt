package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranReaderTip
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitedPages
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

private const val NIGHT_MODE_TEXT_BRIGHTNESS = 300f

private val DarkModeMushafColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, NIGHT_MODE_TEXT_BRIGHTNESS,
            0f, -1f, 0f, 0f, NIGHT_MODE_TEXT_BRIGHTNESS,
            0f, 0f, -1f, 0f, NIGHT_MODE_TEXT_BRIGHTNESS,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

@Composable
fun QuranReaderScreen(
    uiState: QuranReaderUiState,
    /** The button of the dock that the tour points at. */
    tip: QuranReaderTip?,
    insets: ReaderInsets,
    loadPageImage: suspend (Int) -> QuranPageLoadResult,
    loadPageMeta: suspend (Int) -> QuranPageMeta,
    onPageSelected: (Int) -> Unit,
    onPageJumpHandled: (Long) -> Unit,
    onPageLoaded: (Int) -> Unit,
    onPageNotFound: (Int) -> Unit,
    onPageTap: (imageX: Float, imageY: Float) -> Unit,
    onPageLongPress: (imageX: Float, imageY: Float) -> Unit,
    onDownloadAllPagesClick: () -> Unit,
    onBackClick: () -> Unit,
    onTranslationsClick: () -> Unit,
    onFeatureClick: (QuranFeature) -> Unit,
    onTipDone: (QuranReaderTip) -> Unit,
    onTourClose: () -> Unit,
    onBookmarkClick: () -> Unit,
    onSurahsClick: () -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Null when the user is not reciting. */
    recitedPages: RecitedPages? = null,
    /** Takes the place of the dock and the footer while the user listens or recites. */
    voiceDock: (@Composable (Modifier) -> Unit)? = null
) {
    val extendedColors = MaterialTheme.extendedColors
    val density = LocalDensity.current
    val appLayoutDirection = LocalLayoutDirection.current
    val topInsetDp = with(density) { insets.topPx.toDp() }
    val bottomInsetDp = with(density) { insets.bottomPx.toDp() }
    val isDarkMode = !MaterialTheme.colors.isLight

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var rootPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var tipButtonCenterInRoot by remember { mutableStateOf<Float?>(null) }
    var coachAnchorRectInRoot by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(uiState.activeTutorialStep, uiState.currentPage, uiState.coachHighlights) {
        if (uiState.activeTutorialStep != QuranTutorialStep.LONG_PRESS || uiState.coachHighlights.isEmpty()) {
            coachAnchorRectInRoot = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(extendedColors.screenBackground)
            .padding(bottom = bottomInsetDp)
            .onSizeChanged { rootSize = it }
            .onGloballyPositioned { rootPositionInRoot = it.positionInRoot() }
    ) {
        val isLandscape = maxWidth > maxHeight

        if (!uiState.isQuranDataReady) {
            QuranDataPreparingView(modifier = Modifier.fillMaxSize())
        } else {
            val pagerState = rememberPagerState(
                initialPage = (uiState.initialPage - 1).coerceIn(0, TOTAL_QURAN_PAGES - 1)
            ) {
                TOTAL_QURAN_PAGES
            }
            val currentOnPageSelected by rememberUpdatedState(onPageSelected)
            val currentOnPageJumpHandled by rememberUpdatedState(onPageJumpHandled)

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.currentPage }
                    .distinctUntilChanged()
                    .collect { index ->
                        currentOnPageSelected(index + 1)
                    }
            }

            LaunchedEffect(uiState.pageJumpRequest?.requestId) {
                val request = uiState.pageJumpRequest ?: return@LaunchedEffect
                val targetIndex = (request.pageNumber - 1).coerceIn(0, TOTAL_QURAN_PAGES - 1)
                if (pagerState.currentPage != targetIndex) {
                    if (request.animate) {
                        pagerState.animateScrollToPage(targetIndex)
                    } else {
                        pagerState.scrollToPage(targetIndex)
                    }
                }
                currentOnPageJumpHandled(request.requestId)
            }

            val flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
                snapPositionalThreshold = 0.35f
            )

            // Mushaf pages always flow right-to-left regardless of app locale.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    flingBehavior = flingBehavior,
                    key = { index -> index + 1 },
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    val pageNumber = pageIndex + 1
                    val pageReloadRevision = uiState.pageReloadRevisions[pageNumber] ?: 0
                    val isSelectedPage = pageNumber == uiState.currentPage
                    val selectedHighlights = if (uiState.selectedAyahPage == pageNumber) {
                        uiState.selectedAyahHighlights
                    } else {
                        emptyList()
                    }
                    val playingHighlights = if (uiState.playingAyahPage == pageNumber) {
                        uiState.playingAyahHighlights
                    } else {
                        emptyList()
                    }
                    val coachHighlights = if (uiState.coachHighlightPage == pageNumber) {
                        uiState.coachHighlights
                    } else {
                        emptyList()
                    }

                    QuranPageItem(
                        pageNumber = pageNumber,
                        isLandscape = isLandscape,
                        isFooterVisible = uiState.isImmersive && voiceDock == null,
                        isDarkMode = isDarkMode,
                        topInsetDp = topInsetDp,
                        appLayoutDirection = appLayoutDirection,
                        profileRevision = uiState.profileRevision,
                        nextActionRevision = uiState.nextActionRevision,
                        pageReloadRevision = pageReloadRevision,
                        selectedHighlights = selectedHighlights,
                        playingHighlights = playingHighlights,
                        recitedPages = recitedPages,
                        coachHighlights = coachHighlights,
                        isCurrentPage = isSelectedPage,
                        rootPositionInRoot = rootPositionInRoot,
                        loadPageImage = loadPageImage,
                        loadPageMeta = loadPageMeta,
                        onPageLoaded = onPageLoaded,
                        onPageNotFound = onPageNotFound,
                        onPageTap = onPageTap,
                        onPageLongPress = onPageLongPress,
                        onDownloadAllPagesClick = onDownloadAllPagesClick,
                        onNextActionClick = onNextActionClick,
                        onAllActionsClick = onAllActionsClick,
                        onCoachAnchorUpdated = { rect ->
                            if (isSelectedPage) {
                                coachAnchorRectInRoot = rect
                            }
                        }
                    )
                }
            }
        }

        // Touch-through spatial tutorial overlays
        Box(modifier = Modifier.fillMaxSize()) {
            QuranTapTutorialCoach(
                visible = uiState.activeTutorialStep == QuranTutorialStep.TAP,
                modifier = Modifier.align(Alignment.Center)
            )
            QuranLongPressTutorialCoach(
                visible = uiState.activeTutorialStep == QuranTutorialStep.LONG_PRESS,
                containerSize = rootSize,
                anchorRectInContainer = coachAnchorRectInRoot,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // Floating dock sits directly over the fixed-height footer so toggling immersive mode never shifts the page.
        if (voiceDock != null) {
            voiceDock(Modifier.align(Alignment.BottomCenter))
        } else {
            QuranReaderDock(
                visible = !uiState.isImmersive,
                currentPage = uiState.currentPage,
                isBookmarked = uiState.isCurrentPageBookmarked,
                nextAction = uiState.currentPageNextAction,
                onBackClick = onBackClick,
                onTranslationsClick = onTranslationsClick,
                onFeatureClick = onFeatureClick,
                tip = tip,
                onTipButtonMove = { tipButtonCenterInRoot = it },
                onBookmarkClick = onBookmarkClick,
                onSurahsClick = onSurahsClick,
                onNextActionClick = onNextActionClick,
                onAllActionsClick = onAllActionsClick,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            QuranReaderTipBubble(
                tip = tip.takeUnless { uiState.isImmersive },
                buttonCenterX = tipButtonCenterInRoot?.minus(rootPositionInRoot.x),
                onDone = onTipDone,
                onClose = onTourClose,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = QuranDockHeight + 4.dp)
            )
        }
    }
}

@Composable
private fun QuranDataPreparingView(modifier: Modifier = Modifier) {
    val extendedColors = MaterialTheme.extendedColors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(24.dp)
    ) {
        CircularProgressIndicator(color = extendedColors.brand)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.preparing_quran_data_please_wait),
            color = extendedColors.textPrimary,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuranPageItem(
    pageNumber: Int,
    isLandscape: Boolean,
    isFooterVisible: Boolean,
    isDarkMode: Boolean,
    topInsetDp: Dp,
    appLayoutDirection: LayoutDirection,
    profileRevision: Int,
    nextActionRevision: Int,
    pageReloadRevision: Int,
    selectedHighlights: List<HighlightBox>,
    playingHighlights: List<HighlightBox>,
    recitedPages: RecitedPages?,
    coachHighlights: List<HighlightBox>,
    isCurrentPage: Boolean,
    rootPositionInRoot: Offset,
    loadPageImage: suspend (Int) -> QuranPageLoadResult,
    loadPageMeta: suspend (Int) -> QuranPageMeta,
    onPageLoaded: (Int) -> Unit,
    onPageNotFound: (Int) -> Unit,
    onPageTap: (Float, Float) -> Unit,
    onPageLongPress: (Float, Float) -> Unit,
    onDownloadAllPagesClick: () -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit,
    onCoachAnchorUpdated: (Rect?) -> Unit
) {
    var pageImage by remember(pageNumber, profileRevision) { mutableStateOf<QuranPageImage?>(null) }
    var isLoading by remember(pageNumber, profileRevision) { mutableStateOf(false) }
    var hasTimedOut by remember(pageNumber, profileRevision) { mutableStateOf(false) }
    var pageMeta by remember(pageNumber) { mutableStateOf(QuranPageMeta()) }

    val currentLoadPageImage by rememberUpdatedState(loadPageImage)
    val currentLoadPageMeta by rememberUpdatedState(loadPageMeta)
    val currentOnPageLoaded by rememberUpdatedState(onPageLoaded)
    val currentOnPageNotFound by rememberUpdatedState(onPageNotFound)

    LaunchedEffect(pageNumber, nextActionRevision) {
        pageMeta = currentLoadPageMeta(pageNumber)
    }

    LaunchedEffect(pageNumber, profileRevision, pageReloadRevision) {
        when (val result = currentLoadPageImage(pageNumber)) {
            is QuranPageLoadResult.Loaded -> {
                pageImage = result.image
                isLoading = false
                hasTimedOut = false
                currentOnPageLoaded(pageNumber)
            }
            QuranPageLoadResult.NotFound -> {
                pageImage = null
                isLoading = true
                currentOnPageNotFound(pageNumber)
            }
        }
    }

    LaunchedEffect(pageNumber, profileRevision, isLoading) {
        if (isLoading && !hasTimedOut) {
            delay(QURAN_PAGE_LOAD_TIMEOUT_MS)
            if (isLoading) {
                hasTimedOut = true
            }
        }
    }

    val juzText = "${stringResource(R.string.juz)} ${getJuzForPage(pageNumber)}"

    if (isLandscape) {
        LandscapeQuranPageLayout(
            pageNumber = pageNumber,
            pageImage = pageImage,
            pageMeta = pageMeta,
            isLoading = isLoading,
            hasTimedOut = hasTimedOut,
            isDarkMode = isDarkMode,
            appLayoutDirection = appLayoutDirection,
            selectedHighlights = selectedHighlights,
            playingHighlights = playingHighlights,
            recitedPages = recitedPages,
            coachHighlights = coachHighlights,
            isCurrentPage = isCurrentPage,
            rootPositionInRoot = rootPositionInRoot,
            onPageTap = onPageTap,
            onPageLongPress = onPageLongPress,
            onDownloadAllPagesClick = onDownloadAllPagesClick,
            onNextActionClick = onNextActionClick,
            onAllActionsClick = onAllActionsClick,
            onCoachAnchorUpdated = onCoachAnchorUpdated
        )
    } else {
        PortraitQuranPageLayout(
            pageNumber = pageNumber,
            juzText = juzText,
            pageImage = pageImage,
            pageMeta = pageMeta,
            isLoading = isLoading,
            hasTimedOut = hasTimedOut,
            isFooterVisible = isFooterVisible,
            isDarkMode = isDarkMode,
            topInsetDp = topInsetDp,
            appLayoutDirection = appLayoutDirection,
            selectedHighlights = selectedHighlights,
            playingHighlights = playingHighlights,
            recitedPages = recitedPages,
            coachHighlights = coachHighlights,
            isCurrentPage = isCurrentPage,
            rootPositionInRoot = rootPositionInRoot,
            onPageTap = onPageTap,
            onPageLongPress = onPageLongPress,
            onDownloadAllPagesClick = onDownloadAllPagesClick,
            onNextActionClick = onNextActionClick,
            onAllActionsClick = onAllActionsClick,
            onCoachAnchorUpdated = onCoachAnchorUpdated
        )
    }
}

@Composable
private fun PortraitQuranPageLayout(
    pageNumber: Int,
    juzText: String,
    pageImage: QuranPageImage?,
    pageMeta: QuranPageMeta,
    isLoading: Boolean,
    hasTimedOut: Boolean,
    isFooterVisible: Boolean,
    isDarkMode: Boolean,
    topInsetDp: Dp,
    appLayoutDirection: LayoutDirection,
    selectedHighlights: List<HighlightBox>,
    playingHighlights: List<HighlightBox>,
    recitedPages: RecitedPages?,
    coachHighlights: List<HighlightBox>,
    isCurrentPage: Boolean,
    rootPositionInRoot: Offset,
    onPageTap: (Float, Float) -> Unit,
    onPageLongPress: (Float, Float) -> Unit,
    onDownloadAllPagesClick: () -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit,
    onCoachAnchorUpdated: (Rect?) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val headerTopPadding = maxOf(topInsetDp, 8.dp)

    Column(modifier = Modifier.fillMaxSize()) {
        // Inside RTL pager: start = right (Juz), end = left (Surah name), matching traditional Mushaf layout.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = headerTopPadding,
                    bottom = 4.dp
                )
        ) {
            Text(
                text = juzText,
                color = extendedColors.textSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = pageMeta.surahName.orEmpty(),
                color = extendedColors.textSecondary,
                fontSize = 13.sp
            )
        }

        MushafImageSurface(
            pageNumber = pageNumber,
            pageImage = pageImage,
            isLoading = isLoading,
            hasTimedOut = hasTimedOut,
            isDarkMode = isDarkMode,
            appLayoutDirection = appLayoutDirection,
            selectedHighlights = selectedHighlights,
            playingHighlights = playingHighlights,
            recitedPages = recitedPages,
            coachHighlights = coachHighlights,
            isCurrentPage = isCurrentPage,
            rootPositionInRoot = rootPositionInRoot,
            onPageTap = onPageTap,
            onPageLongPress = onPageLongPress,
            onDownloadAllPagesClick = onDownloadAllPagesClick,
            onCoachAnchorUpdated = onCoachAnchorUpdated,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Fixed-height footer matching the dock so showing/hiding the dock never shifts the Mushaf page.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(QuranDockHeight)
                .padding(horizontal = 16.dp)
        ) {
            if (isFooterVisible) {
                val nextAction = pageMeta.nextAction
                if (nextAction != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // The page is always right to left, but not the words around it.
                        CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                            QuranNextActionPill(
                                nextAction = nextAction,
                                onClick = onNextActionClick,
                                onAllActionsClick = onAllActionsClick,
                                elevationDp = 2f,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (pageImage != null) {
                            Text(
                                text = pageNumber.toString(),
                                color = extendedColors.textSecondary,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                } else if (pageImage != null) {
                    Text(
                        text = pageNumber.toString(),
                        color = extendedColors.textSecondary,
                        fontSize = 16.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeQuranPageLayout(
    pageNumber: Int,
    pageImage: QuranPageImage?,
    pageMeta: QuranPageMeta,
    isLoading: Boolean,
    hasTimedOut: Boolean,
    isDarkMode: Boolean,
    appLayoutDirection: LayoutDirection,
    selectedHighlights: List<HighlightBox>,
    playingHighlights: List<HighlightBox>,
    recitedPages: RecitedPages?,
    coachHighlights: List<HighlightBox>,
    isCurrentPage: Boolean,
    rootPositionInRoot: Offset,
    onPageTap: (Float, Float) -> Unit,
    onPageLongPress: (Float, Float) -> Unit,
    onDownloadAllPagesClick: () -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit,
    onCoachAnchorUpdated: (Rect?) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val scrollState = rememberScrollState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = QuranDockHeight + 8.dp)
        ) {
            val imageModifier = if (pageImage != null && pageImage.originalWidth > 0 && pageImage.originalHeight > 0) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(pageImage.originalWidth.toFloat() / pageImage.originalHeight.toFloat())
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(viewportHeight)
            }

            MushafImageSurface(
                pageNumber = pageNumber,
                pageImage = pageImage,
                isLoading = isLoading,
                hasTimedOut = hasTimedOut,
                isDarkMode = isDarkMode,
                appLayoutDirection = appLayoutDirection,
                selectedHighlights = selectedHighlights,
                playingHighlights = playingHighlights,
                recitedPages = recitedPages,
                coachHighlights = coachHighlights,
                isCurrentPage = isCurrentPage,
                rootPositionInRoot = rootPositionInRoot,
                onPageTap = onPageTap,
                onPageLongPress = onPageLongPress,
                onDownloadAllPagesClick = onDownloadAllPagesClick,
                onCoachAnchorUpdated = onCoachAnchorUpdated,
                modifier = imageModifier
            )

            if (pageImage != null) {
                Text(
                    text = pageNumber.toString(),
                    color = extendedColors.textSecondary,
                    fontSize = 16.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 4.dp)
                )
            }

            pageMeta.nextAction?.let { nextAction ->
                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                    QuranNextActionPill(
                        nextAction = nextAction,
                        onClick = onNextActionClick,
                        onAllActionsClick = onAllActionsClick,
                        elevationDp = 4f,
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafImageSurface(
    pageNumber: Int,
    pageImage: QuranPageImage?,
    isLoading: Boolean,
    hasTimedOut: Boolean,
    isDarkMode: Boolean,
    appLayoutDirection: LayoutDirection,
    selectedHighlights: List<HighlightBox>,
    playingHighlights: List<HighlightBox>,
    recitedPages: RecitedPages?,
    coachHighlights: List<HighlightBox>,
    isCurrentPage: Boolean,
    rootPositionInRoot: Offset,
    onPageTap: (Float, Float) -> Unit,
    onPageLongPress: (Float, Float) -> Unit,
    onDownloadAllPagesClick: () -> Unit,
    onCoachAnchorUpdated: (Rect?) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    val density = LocalDensity.current
    val coachHorizontalPadPx = with(density) { 6.dp.toPx() }
    val coachVerticalPadPx = with(density) { 2.dp.toPx() }

    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }
    var surfacePositionInRoot by remember { mutableStateOf(Offset.Zero) }

    val transform = remember(pageImage, surfaceSize) {
        pageImage?.let { img ->
            computeQuranImageTransform(
                imageWidth = img.originalWidth,
                imageHeight = img.originalHeight,
                viewWidth = surfaceSize.width,
                viewHeight = surfaceSize.height
            )
        }
    }

    val currentOnPageTap by rememberUpdatedState(onPageTap)
    val currentOnPageLongPress by rememberUpdatedState(onPageLongPress)
    val currentOnCoachAnchorUpdated by rememberUpdatedState(onCoachAnchorUpdated)

    LaunchedEffect(
        isCurrentPage,
        coachHighlights,
        transform,
        surfacePositionInRoot,
        rootPositionInRoot
    ) {
        if (!isCurrentPage || coachHighlights.isEmpty() || transform == null) {
            return@LaunchedEffect
        }
        val rects = computeCoachHighlightRects(
            coachHighlights = coachHighlights,
            transform = transform,
            horizontalPadPx = coachHorizontalPadPx,
            verticalPadPx = coachVerticalPadPx
        )
        val union = computeCoachUnionRect(rects)
        val translated = union?.translate(surfacePositionInRoot - rootPositionInRoot)
        currentOnCoachAnchorUpdated(translated)
    }

    val gestureModifier = when {
        transform != null -> Modifier.pointerInput(pageNumber, transform) {
            detectTapGestures(
                onTap = { tapOffset ->
                    val imagePoint = transform.viewToImage(tapOffset)
                    currentOnPageTap(imagePoint.x, imagePoint.y)
                },
                onLongPress = { longPressOffset ->
                    val imagePoint = transform.viewToImage(longPressOffset)
                    currentOnPageLongPress(imagePoint.x, imagePoint.y)
                }
            )
        }
        !hasTimedOut -> Modifier.pointerInput(pageNumber) {
            detectTapGestures(
                onTap = { currentOnPageTap(-1f, -1f) }
            )
        }
        else -> Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .onSizeChanged { surfaceSize = it }
            .onGloballyPositioned { surfacePositionInRoot = it.positionInRoot() }
            .then(gestureModifier)
    ) {
        if (pageImage != null) {
            Image(
                bitmap = pageImage.bitmap,
                contentDescription = stringResource(R.string.quran),
                contentScale = ContentScale.Fit,
                colorFilter = if (isDarkMode) DarkModeMushafColorFilter else null,
                modifier = Modifier.fillMaxSize()
            )
            if (recitedPages != null && transform != null) {
                RecitedWordsCanvas(pageNumber, recitedPages, pageImage, transform, Modifier.fillMaxSize())
            }
        }

        if (isLoading && !hasTimedOut) {
            CircularProgressIndicator(color = extendedColors.brand)
        }

        if (hasTimedOut) {
            CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.page_loading_timeout_message),
                        color = extendedColors.textPrimary,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Button(
                        onClick = onDownloadAllPagesClick,
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = extendedColors.brand,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(text = stringResource(R.string.download_all_pages))
                    }
                }
            }
        }

        QuranHighlightCanvas(
            transform = transform,
            selectedHighlights = selectedHighlights.ifEmpty { playingHighlights },
            selectedHighlightColor = if (selectedHighlights.isEmpty()) {
                extendedColors.quranPlayingAyahHighlight
            } else {
                extendedColors.quranAyahHighlight
            },
            coachHighlights = coachHighlights,
            modifier = Modifier.fillMaxSize()
        )
    }
}
