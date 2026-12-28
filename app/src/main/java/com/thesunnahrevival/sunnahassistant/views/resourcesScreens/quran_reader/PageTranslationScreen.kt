package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.data.model.dto.FullAyahDetails
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Ayah
import com.thesunnahrevival.sunnahassistant.data.model.entity.Footnote
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import com.thesunnahrevival.sunnahassistant.viewmodels.TranslationViewModel.TranslationUiState
import com.thesunnahrevival.sunnahassistant.views.utilities.ArabicTextWithTranslationShimmer
import com.thesunnahrevival.sunnahassistant.views.utilities.QuranEncAttributionFooter

/** The pages run from right to left, so the last page of the Quran comes first. */
internal fun pageNumberAt(pageIndex: Int) = TOTAL_QURAN_PAGES - pageIndex

/** [loadAyahs] runs again for the pages on screen when [bookmarksRevision] changes. */
@Composable
fun PageTranslationScreen(
    pagerState: PagerState,
    translationUiState: TranslationUiState,
    visibleFootnotes: Map<String, Footnote>,
    settings: AppSettings?,
    bookmarksRevision: Int,
    loadAyahs: suspend (pageNumber: Int) -> List<FullAyahDetails>,
    onUpdateAllTranslations: () -> Unit,
    onUpdateTranslation: (Translation) -> Unit,
    onTranslationToggle: (Translation) -> Unit,
    onFootnoteClick: (ayahTranslationId: Int, footnoteNumber: Int) -> Unit,
    onBookmarkClick: (Ayah) -> Unit,
    onReportClick: (ReportedPassage) -> Unit
) {
    val isDropdownExpanded = remember { mutableStateOf(false) }
    val currentLoadAyahs by rememberUpdatedState(loadAyahs)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                onClick = { isDropdownExpanded.value = false },
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            )
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val pageNumber = pageNumberAt(pageIndex)
            var ayahs by remember { mutableStateOf<List<FullAyahDetails>>(emptyList()) }

            LaunchedEffect(
                pageNumber,
                translationUiState.allTranslations,
                translationUiState.selectedTranslations,
                translationUiState.translationsDownloadInProgress,
                bookmarksRevision
            ) {
                ayahs = currentLoadAyahs(pageNumber)
            }

            LazyColumn(modifier = Modifier.padding(16.dp)) {
                item {
                    AyahTranslationDropdown(
                        translationUiState = translationUiState,
                        isExpanded = isDropdownExpanded,
                        onUpdateAllTranslations = onUpdateAllTranslations,
                        onUpdateTranslation = onUpdateTranslation,
                        onTranslationToggle = onTranslationToggle
                    )
                }

                if (ayahs.isEmpty() || settings == null) {
                    items(6) { index -> ArabicTextWithTranslationShimmer(index) }
                    return@LazyColumn
                }

                items(ayahs.size) { index ->
                    val ayah = ayahs[index]
                    AyahTranslation(
                        ayahFullDetail = ayah,
                        index = index,
                        selectedTranslations = translationUiState.selectedTranslations,
                        translationsDownloadInProgress = translationUiState.translationsDownloadInProgress,
                        visibleFootnotes = visibleFootnotes,
                        onFootnoteClick = onFootnoteClick,
                        arabicTextFontSize = settings.arabicTextFontSize,
                        translationTextFontSize = settings.translationTextFontSize,
                        footnoteTextFontSize = settings.footnoteTextFontSize,
                        onBookmark = { onBookmarkClick(ayah.ayah) },
                        onReportClick = onReportClick
                    )
                }

                if (translationUiState.selectedTranslations.isNotEmpty()) {
                    item {
                        QuranEncAttributionFooter(
                            selectedTranslations = translationUiState.selectedTranslations,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
