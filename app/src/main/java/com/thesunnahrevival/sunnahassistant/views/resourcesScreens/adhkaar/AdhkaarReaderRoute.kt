package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.NextActionNavigation
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionHandler
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.utilities.CancelNotificationEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CHAPTER_COUNT = 133

/** Opens [initialChapterId], at [scrollToItemId] if given. */
@Composable
fun AdhkaarReaderRoute(
    toDoSession: ToDoSession,
    settingsViewModel: SettingsViewModel,
    quranSession: QuranSession,
    viewModel: AdhkaarViewModel,
    initialChapterId: Int,
    scrollToItemId: Int?,
    notificationId: Int?,
    onTopBarChange: (title: String, actions: List<TopBarAction>, overflowItems: List<OverflowItem>) -> Unit,
    onOpenFontSettings: () -> Unit,
    nextActionNavigation: NextActionNavigation
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = initialChapterId - 1) { CHAPTER_COUNT }

    CancelNotificationEffect(notificationId)
    AdhkaarReaderTopBar(viewModel, pagerState, onTopBarChange, onOpenFontSettings)
    LaunchedEffect(viewModel, pagerState) {
        // The pages beside this one are only loaded in advance.
        snapshotFlow { pagerState.settledPage }.collect { viewModel.onChapterOpened(it + 1) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshNextActions() }

    val context = LocalContext.current
    val nextActionHandler = remember(context, viewModel, nextActionNavigation) {
        ResourcesNextActionHandler(
            context = context,
            toDoSession = toDoSession,
            quranSession = quranSession,
            navigation = nextActionNavigation,
            onMarkAsComplete = { toDoId, date -> viewModel.setToDoComplete(toDoId, date, isComplete = true) },
            onActionTapped = viewModel::onNextActionTapped
        )
    }
    AdhkaarReaderScreen(
        pagerState = pagerState,
        snackbarHostState = rememberSwipeTutorial(viewModel, pagerState, initialChapterId)
    ) { chapterId ->
        AdhkaarChapterPage(
            viewModel = viewModel,
            chapterId = chapterId,
            isOpen = pagerState.settledPage == chapterId - 1,
            scrollToItemId = scrollToItemId.takeIf { chapterId == initialChapterId },
            settings = settings,
            onNextActionClick = nextActionHandler::onActionClick
        )
    }
}

@Composable
private fun AdhkaarChapterPage(
    viewModel: AdhkaarViewModel,
    chapterId: Int,
    /** False for a page that is only loaded in advance. */
    isOpen: Boolean,
    scrollToItemId: Int?,
    settings: AppSettings?,
    onNextActionClick: (NextAction) -> Unit
) {
    val uiState by remember(viewModel, chapterId) { viewModel.getAdhkaarItemsByChapterId(chapterId) }
        .collectAsState()
    var chapterName by remember(chapterId) { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(viewModel, chapterId) { chapterName = viewModel.readChapterName(chapterId) }
    ScrollToItemEffect(scrollToItemId, uiState, listState)
    val nextActions = uiState.nextActions.actions
    LaunchedEffect(viewModel, isOpen, nextActions) {
        if (!isOpen || nextActions.isEmpty()) return@LaunchedEffect
        // They are below the adhkaar.
        snapshotFlow { listState.isLastItemVisible() }.first { it }
        viewModel.onNextActionsShown(nextActions)
    }

    AdhkaarReaderPage(
        chapterName = chapterName,
        uiState = uiState,
        settings = settings,
        listState = listState,
        onBookmarkClick = { group ->
            viewModel.setBookmarks(items = group.items, shouldBookmark = !group.bookmarked)
        },
        onNextActionClick = onNextActionClick,
        onUndoClick = { viewModel.setToDoComplete(it.toDoId, it.date, isComplete = false) }
    )
}

private fun LazyListState.isLastItemVisible(): Boolean =
    layoutInfo.totalItemsCount > 0 &&
        layoutInfo.visibleItemsInfo.lastOrNull()?.index == layoutInfo.totalItemsCount - 1

/** Scrolls once, and not again after a rotation or a visit to another screen. */
@Composable
private fun ScrollToItemEffect(
    itemId: Int?,
    uiState: AdhkaarViewModel.AdhkaarUiState,
    listState: LazyListState
) {
    var hasScrolled by rememberSaveable { mutableStateOf(false) }
    val currentUiState by rememberUpdatedState(uiState)

    LaunchedEffect(itemId) {
        if (itemId == null || hasScrolled) return@LaunchedEffect
        val groups = snapshotFlow { currentUiState }
            .first { !it.isLoading && it.adhkaarGroups.isNotEmpty() }
            .adhkaarGroups
        // Set first, because touching the list stops the scroll.
        hasScrolled = true
        val index = groups.indexOfFirst { group -> itemId in group.itemIds }
        if (index >= 0) listState.animateScrollToItem(index)
    }
}

/** Shows how to go to another chapter until the user has done it. */
@Composable
private fun rememberSwipeTutorial(
    viewModel: AdhkaarViewModel,
    pagerState: PagerState,
    initialChapterId: Int
): SnackbarHostState {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val hasSeenTutorial by viewModel.hasSeenSwipeTutorial.collectAsState(initial = true)

    LaunchedEffect(hasSeenTutorial) {
        if (hasSeenTutorial) return@LaunchedEffect
        snackbarHostState.showSnackbar(
            context.getString(R.string.swipe_to_navigate_between_adhkaar_chapters),
            context.getString(R.string.got_it),
            SnackbarDuration.Indefinite
        )
    }
    LaunchedEffect(hasSeenTutorial, pagerState) {
        if (hasSeenTutorial) return@LaunchedEffect
        snapshotFlow { pagerState.currentPage }.first { it != initialChapterId - 1 }
        viewModel.setHasSeenSwipeAdhkaarTutorial()
    }
    return snackbarHostState
}

/** Shows the name of the chapter, with actions for all of it. */
@Composable
private fun AdhkaarReaderTopBar(
    viewModel: AdhkaarViewModel,
    pagerState: PagerState,
    onTopBarChange: (title: String, actions: List<TopBarAction>, overflowItems: List<OverflowItem>) -> Unit,
    onOpenFontSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnTopBarChange by rememberUpdatedState(onTopBarChange)
    val currentOnOpenFontSettings by rememberUpdatedState(onOpenFontSettings)
    var chapterName by remember { mutableStateOf<String?>(null) }

    fun shareAll() {
        scope.launch {
            val groups = viewModel.getAdhkaarItemsByChapterId(pagerState.currentPage + 1)
                .first { !it.isLoading && it.adhkaarGroups.isNotEmpty() }
                .adhkaarGroups
            shareChapter(context, chapterName.orEmpty(), groups)
        }
    }

    LaunchedEffect(viewModel, pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { pageIndex ->
            chapterName = viewModel.readChapterName(pageIndex + 1)
        }
    }
    LaunchedEffect(chapterName, context) {
        currentOnTopBarChange(
            chapterName ?: context.getString(R.string.adhkaar),
            listOf(
                TopBarAction(R.string.share_all, R.drawable.ic_share, onClick = ::shareAll),
                TopBarAction(R.string.font_settings, R.drawable.ic_settings) {
                    currentOnOpenFontSettings()
                }
            ),
            emptyList()
        )
    }
}

private suspend fun AdhkaarViewModel.readChapterName(chapterId: Int): String =
    withContext(Dispatchers.IO) { getChapterNameByChapterId(chapterId).orEmpty() }
