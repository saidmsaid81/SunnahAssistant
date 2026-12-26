package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.viewmodels.BookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import kotlinx.coroutines.launch

@Composable
fun QuranBookmarksRoute(
    mainViewModel: SunnahAssistantViewModel,
    viewModel: BookmarksViewModel,
    onOpenQuranReader: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()

    // The tab is kept when a bookmark is opened, but not when the screen is left.
    BackHandler {
        mainViewModel.quranBookmarksSelectedTabIndex = 0
        onClose()
    }

    QuranBookmarksScreen(
        bookmarkedAyahs = viewModel.bookmarkedAyahsFlow.collectAsLazyPagingItems(),
        bookmarkedPagesWithSurah = viewModel.bookmarkedPagesFlow.collectAsLazyPagingItems(),
        firstVisiblePosition = viewModel.firstVisiblePosition,
        selectedTabIndex = mainViewModel.quranBookmarksSelectedTabIndex,
        onAyahClick = { ayahWithSurah ->
            scope.launch {
                val ayahId = ayahWithSurah.ayah.id
                viewModel.getPageNumberByAyahId(ayahId)?.let { mainViewModel.updateCurrentPage(it) }
                mainViewModel.setSelectedAyahId(ayahId)
                onOpenQuranReader()
            }
        },
        onPageClick = { pageBookmarkWithSurah ->
            mainViewModel.updateCurrentPage(pageBookmarkWithSurah.pageBookmark.pageNumber)
            onOpenQuranReader()
        },
        onScroll = { index -> viewModel.firstVisiblePosition = index },
        onTabClick = { index -> mainViewModel.quranBookmarksSelectedTabIndex = index }
    )
}
