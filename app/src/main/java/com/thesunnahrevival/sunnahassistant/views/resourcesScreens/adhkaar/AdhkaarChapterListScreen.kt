package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import com.thesunnahrevival.sunnahassistant.data.model.embedded.AdhkaarChapterWithPinEmbedded
import com.thesunnahrevival.sunnahassistant.data.model.entity.AdhkaarChapter
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.AdhkaarChapterItem
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AdhkaarChapterListScreen(
    adhkaarChaptersWithPin: LazyPagingItems<AdhkaarChapterWithPinEmbedded>,
    firstVisiblePosition: Int,
    onScroll: (Int) -> Unit,
    onAdhkaarChapterClick: (AdhkaarChapter) -> Unit,
    onAdhkaarChapterPin: ((Int) -> Unit)? = null
) {
    Surface {
        Column(modifier = Modifier.padding(top = 16.dp)) {
            val lazyListState =
                rememberLazyListState(initialFirstVisibleItemIndex = firstVisiblePosition)

            LaunchedEffect(lazyListState) {
                snapshotFlow {
                    lazyListState.firstVisibleItemIndex
                }.collectLatest { index ->
                    onScroll(index)
                }
            }

            LazyColumn(state = lazyListState) {
                items(
                    count = adhkaarChaptersWithPin.itemCount,
                    key = { index ->
                        val chapter = adhkaarChaptersWithPin[index]?.toAdhkaarChapter()
                        "adhkaar_chapter_${chapter?.chapterId ?: "null"}_$index"
                    }
                ) { index ->
                    val chapter = adhkaarChaptersWithPin[index]?.toAdhkaarChapter()
                    chapter?.let {
                        AdhkaarChapterItem(chapter, isArabic(), onAdhkaarChapterPin) {
                            onAdhkaarChapterClick(chapter)
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Mode")
@Composable
private fun AdhkaarChapterListPreview() {
    PreviewAdhkaarChapterListScreen()
}

@Preview(
    name = "Dark Mode",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    locale = "en"
)
@Composable
private fun AdhkaarChapterListPreviewDark() {
    PreviewAdhkaarChapterListScreen()
}

@Preview(
    name = "Arabic Dark Mode",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    locale = "ar"
)
@Composable
private fun AdhkaarChapterListPreviewDarkArabic() {
    PreviewAdhkaarChapterListScreen()
}

@Composable
private fun PreviewAdhkaarChapterListScreen() {
    SunnahAssistantTheme {
        Surface {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                LazyColumn {
                    items(previewAdhkaarChapters().size) { index ->
                        val chapter = previewAdhkaarChapters()[index]
                        AdhkaarChapterItem(chapter, false, null) { }
                    }
                }
            }
        }
    }
}

private fun previewAdhkaarChapters() = listOf(
    AdhkaarChapter(134, 1, "en", "When waking up", "Morning & Evening", 1),
    AdhkaarChapter(135, 2, "en", "When wearing a garment", "Home & Family"),
    AdhkaarChapter(136, 3, "en", "When wearing a new garment", "Home & Family"),
    AdhkaarChapter(137, 4, "en", "When undressing", "Home & Family"),
    AdhkaarChapter(138, 5, "en", "When going to the toilet", "Home & Family"),
    AdhkaarChapter(139, 6, "en", "When leaving the toilet", "Home & Family"),
)
