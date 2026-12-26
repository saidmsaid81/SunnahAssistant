package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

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
import com.thesunnahrevival.sunnahassistant.data.model.embedded.SurahWithPinEmbedded
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.SurahItem
import com.thesunnahrevival.sunnahassistant.views.utilities.TallQuranUpgradeCard
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SurahListScreen(
    surahsWithPins: LazyPagingItems<SurahWithPinEmbedded>,
    firstVisiblePosition: Int,
    showTallQuranUpgradeCard: Boolean = false,
    onTallQuranUpgradeClick: () -> Unit = {},
    onScroll: (Int) -> Unit,
    onSurahClick: (Surah) -> Unit,
    onSurahPinClick: ((Int) -> Unit)? = null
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
                if (showTallQuranUpgradeCard) {
                    item(key = "tall_quran_upgrade_card") {
                        TallQuranUpgradeCard(onUpdateClick = onTallQuranUpgradeClick)
                    }
                }
                items(
                    count = surahsWithPins.itemCount,
                    key = { index ->
                        val surah = surahsWithPins[index]?.toSurah()
                        "surah_${surah?.id ?: "null"}_$index"
                    }
                ) { index ->
                    val surah = surahsWithPins[index]?.toSurah()
                    surah?.let {
                        SurahItem(surah, isArabic(), onSurahPinClick) { onSurahClick(surah) }
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Mode")
@Composable
private fun SurahListPreview() {
    PreviewSurahListScreen()
}

@Preview(
    name = "Dark Mode",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    locale = "en"
)
@Composable
private fun SurahListPreviewDark() {
    PreviewSurahListScreen()
}

@Preview(
    name = "Arabic Dark Mode",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    locale = "ar"
)
@Composable
private fun SurahListPreviewDarkArabic() {
    PreviewSurahListScreen()
}

@Composable
private fun PreviewSurahListScreen() {
    SunnahAssistantTheme {
        Surface {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                LazyColumn {
                    items(previewSurahs().size) { index ->
                        val surah = previewSurahs()[index]
                        SurahItem(surah, false, { }) { }
                    }
                }
            }
        }
    }
}

private fun previewSurahs() = listOf(
    Surah(1, "سورة الفاتحة", "Suratul Fatiha", true, 7, 1, 1),
    Surah(2, "سورة البقرة", "Suratul Baqarah", false, 286, 2, null),
    Surah(3, "سورة آل عمران", "Suratul Aal-Imran", false, 200, 50, 2),
    Surah(4, "سورة النساء", "Suratul Nisa", false, 176, 77, null),
    Surah(5, "سورة المائدة", "Suratul Maidah", false, 120, 106, null),
    Surah(6, "سورة الأنعام", "Suratul An'am", true, 165, 128, null)
)
