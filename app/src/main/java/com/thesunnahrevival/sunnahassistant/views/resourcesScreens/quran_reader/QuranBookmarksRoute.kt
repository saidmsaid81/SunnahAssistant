package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.viewmodels.BookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import kotlinx.coroutines.launch

@Composable
fun QuranBookmarksRoute(
    session: QuranSession,
    viewModel: BookmarksViewModel,
    onOpenQuranReader: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val selectedTab by session.selectedBookmarksTab.collectAsState()

    // The tab is kept when a bookmark is opened, but not when the screen is left.
    BackHandler {
        session.selectBookmarksTab(0)
        onClose()
    }

    QuranBookmarksScreen(
        bookmarkedAyahs = viewModel.bookmarkedAyahsFlow.collectAsLazyPagingItems(),
        bookmarkedPagesWithSurah = viewModel.bookmarkedPagesFlow.collectAsLazyPagingItems(),
        firstVisiblePosition = viewModel.firstVisiblePosition,
        selectedTabIndex = selectedTab,
        onAyahClick = { ayahWithSurah ->
            scope.launch {
                val ayahId = ayahWithSurah.ayah.id
                viewModel.getPageNumberByAyahId(ayahId)?.let { session.updateCurrentPage(it) }
                session.selectAyah(ayahId)
                onOpenQuranReader()
            }
        },
        onPageClick = { pageBookmarkWithSurah ->
            session.updateCurrentPage(pageBookmarkWithSurah.pageBookmark.pageNumber)
            onOpenQuranReader()
        },
        onScroll = { index -> viewModel.firstVisiblePosition = index },
        onTabClick = session::selectBookmarksTab
    )
}
