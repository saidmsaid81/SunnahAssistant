package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarBookmarksViewModel

@Composable
fun AdhkaarBookmarksRoute(
    viewModel: AdhkaarBookmarksViewModel,
    onOpenItem: (chapterId: Int, itemId: Int) -> Unit
) {
    val bookmarks by viewModel.bookmarkedItemsFlow.collectAsState(initial = emptyList())

    AdhkaarBookmarksScreen(
        items = bookmarks,
        onClick = { item -> onOpenItem(item.chapterId, item.itemId) }
    )
}
