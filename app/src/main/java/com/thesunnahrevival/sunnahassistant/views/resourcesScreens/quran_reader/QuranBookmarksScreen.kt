package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.PageBookmarkWithSurah
import com.thesunnahrevival.sunnahassistant.data.model.embedded.AyahWithSurahEmbedded
import com.thesunnahrevival.sunnahassistant.data.model.entity.Ayah
import com.thesunnahrevival.sunnahassistant.data.model.entity.PageBookmark
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.toArabicNumbers
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.ResourceCard
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flowOf

@Composable
fun QuranBookmarksScreen(
    bookmarkedAyahs: LazyPagingItems<AyahWithSurahEmbedded>,
    bookmarkedPagesWithSurah: LazyPagingItems<PageBookmarkWithSurah>,
    firstVisiblePosition: Int = 0,
    onAyahClick: (ayah: AyahWithSurahEmbedded) -> Unit = {},
    onPageClick: (pageBookmarkWithSurah: PageBookmarkWithSurah) -> Unit = {},
    selectedTabIndex: Int = 0,
    onScroll: (Int) -> Unit = {},
    onTabClick: (Int) -> Unit = {}
) {
    val tabs = listOf(
        stringResource(R.string.ayahs),
        stringResource(R.string.pages)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(start = 16.dp, end = 16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = MaterialTheme.colors.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { onTabClick(index) },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTabIndex) {
                0 -> AyahBookmarksTab(
                    bookmarkedAyahs = bookmarkedAyahs,
                    firstVisiblePosition = firstVisiblePosition,
                    onAyahClick = onAyahClick,
                    onScroll = onScroll
                )

                1 -> PageBookmarksTab(
                    bookmarkedPagesWithSurah = bookmarkedPagesWithSurah,
                    onPageClick = onPageClick
                )
            }
        }
    }
}

@Composable
private fun AyahBookmarksTab(
    bookmarkedAyahs: LazyPagingItems<AyahWithSurahEmbedded>,
    firstVisiblePosition: Int = 0,
    onAyahClick: (ayahWithSurahEmbedded: AyahWithSurahEmbedded) -> Unit,
    onScroll: (Int) -> Unit
) {
    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = firstVisiblePosition)

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            lazyListState.firstVisibleItemIndex
        }.collectLatest { index ->
            onScroll(index)
        }
    }

    if (bookmarkedAyahs.itemCount == 0) {
        Text(
            text = stringResource(R.string.no_bookmarked_ayahs),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.body2
        )
    } else {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            items(
                count = bookmarkedAyahs.itemCount,
                key = { index ->
                    val ayahWithSurah = bookmarkedAyahs[index]
                    "surah_${ayahWithSurah?.ayah?.id ?: "null"}_$index"
                }
            ) { index ->
                val ayahWithSurah = bookmarkedAyahs[index]
                if (ayahWithSurah != null) {
                    AyahBookmarkItem(
                        ayah = ayahWithSurah.ayah,
                        surah = ayahWithSurah.surah,
                        isArabic = isArabic(),
                        onClick = { onAyahClick(ayahWithSurah) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PageBookmarksTab(
    bookmarkedPagesWithSurah: LazyPagingItems<PageBookmarkWithSurah>,
    onPageClick: (pageBookmarkWithSurah: PageBookmarkWithSurah) -> Unit
) {
    if (bookmarkedPagesWithSurah.itemCount == 0) {
        Text(
            text = stringResource(R.string.no_bookmarked_pages),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.body2
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            items(
                count = bookmarkedPagesWithSurah.itemCount,
                key = { index ->
                    val pageBookmarkWithSurah = bookmarkedPagesWithSurah[index]
                    "page_${pageBookmarkWithSurah?.pageBookmark?.pageNumber ?: "null"}_$index"
                }
            ) { index ->
                val pageBookmarkWithSurah = bookmarkedPagesWithSurah[index]
                if (pageBookmarkWithSurah != null) {
                    PageBookmarkItem(
                        pageBookmarkWithSurah = pageBookmarkWithSurah,
                        isArabic = isArabic(),
                        onClick = { onPageClick(pageBookmarkWithSurah) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PageBookmarkItem(
    pageBookmarkWithSurah: PageBookmarkWithSurah,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val pageBookmark = pageBookmarkWithSurah.pageBookmark
    val surah = pageBookmarkWithSurah.surah

    ResourceCard(
        title = stringResource(R.string.page_number, pageBookmark.pageNumber),
        subtitle = if (isArabic) surah.arabicName else surah.transliteratedName,
        resourceNumber = if (isArabic) pageBookmark.pageNumber.toArabicNumbers() else pageBookmark.pageNumber.toString()
    ) {
        onClick()
    }
}

@Composable
private fun AyahBookmarkItem(
    ayah: Ayah,
    surah: Surah,
    isArabic: Boolean,
    onClick: () -> Unit
) {

    ResourceCard(
        title = if (isArabic) surah.arabicName else surah.transliteratedName,
        subtitle = stringResource(R.string.ayah_number, ayah.number),
        resourceNumber = if (isArabic) surah.id.toArabicNumbers() else surah.id.toString()
    ) {
        onClick()
    }
}

@Composable
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    locale = "en"
)
private fun QuranBookmarksScreenPreviewDark() {
    QuranBookmarksScreenPreview(previewAyahBookmarksData())
}

@Composable
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    locale = "en"
)
private fun QuranBookmarksScreenPreviewLight() {
    QuranBookmarksScreenPreview(previewAyahBookmarksData())
}

@Composable
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    locale = "ar"
)
private fun QuranBookmarksScreenPreviewArabic() {
    QuranBookmarksScreenPreview(previewAyahBookmarksData())
}

@Composable
private fun QuranBookmarksScreenPreview(previewData: Flow<PagingData<AyahWithSurahEmbedded>>) {
    SunnahAssistantTheme {
        QuranBookmarksScreen(
            bookmarkedAyahs = previewData.collectAsLazyPagingItems(),
            bookmarkedPagesWithSurah = previewPageBookmarksWithSurahData().collectAsLazyPagingItems()
        )
    }
}

private fun previewAyahBookmarksData(): Flow<PagingData<AyahWithSurahEmbedded>> {
    val previewAyahs = listOf(
        AyahWithSurahEmbedded(
            ayah = Ayah(1, 1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", true),
            surah = Surah(1, "سورة الفاتحة", "Suratul Fatiha", true, 7, 1)
        ),
        AyahWithSurahEmbedded(
            ayah = Ayah(255, 255, 2, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ", true),
            surah = Surah(2, "سورة البقرة", "Suratul Baqarah", false, 286, 2)
        )
    )

    return flowOf(PagingData.from(previewAyahs))
}

private fun previewPageBookmarksWithSurahData(): Flow<PagingData<PageBookmarkWithSurah>> {
    val previewPagesWithSurah = listOf(
        PageBookmarkWithSurah(
            PageBookmark(1, 1),
            Surah(1, "سورة الفاتحة", "Suratul Fatiha", true, 7, 1)
        ),
        PageBookmarkWithSurah(
            PageBookmark(2, 255),
            Surah(2, "سورة البقرة", "Suratul Baqarah", false, 286, 2)
        ),
        PageBookmarkWithSurah(
            PageBookmark(3, 604),
            Surah(114, "سورة الناس", "Suratul Nas", true, 6, 604)
        )
    )

    return flowOf(PagingData.from(previewPagesWithSurah))
}
