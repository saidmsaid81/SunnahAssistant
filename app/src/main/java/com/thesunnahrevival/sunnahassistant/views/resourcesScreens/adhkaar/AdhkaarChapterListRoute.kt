package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarChapterRepository
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarChapterListViewModel

@Composable
fun AdhkaarChapterListRoute(
    viewModel: AdhkaarChapterListViewModel,
    onOpenChapter: (chapterId: Int) -> Unit
) {
    val context = LocalContext.current

    AdhkaarChapterListScreen(
        adhkaarChaptersWithPin = viewModel.chaptersFlow.collectAsLazyPagingItems(),
        firstVisiblePosition = viewModel.firstVisiblePosition,
        onScroll = { index -> viewModel.firstVisiblePosition = index },
        onAdhkaarChapterClick = { chapter -> onOpenChapter(chapter.chapterId) },
        onAdhkaarChapterPin = { chapterId ->
            viewModel.toggleChapterPin(chapterId) { result ->
                if (result == AdhkaarChapterRepository.PinResult.LimitReached) {
                    Toast.makeText(
                        context, R.string.you_can_only_pin_up_to_5_chapters, Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    )
}
