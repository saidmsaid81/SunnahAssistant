package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.LifecycleEventEffect
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.viewmodels.PageTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Opens on the page that the reader is on, and takes the reader along when the page changes. */
@Composable
fun PageTranslationRoute(
    mainViewModel: SunnahAssistantViewModel,
    viewModel: PageTranslationViewModel,
    onTitleChange: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val settings = rememberSettingsState(mainViewModel)
    val translationUiState by viewModel.translationUiState.collectAsState()
    val pagerState = rememberPagerState(
        initialPage = TOTAL_QURAN_PAGES - mainViewModel.getCurrentQuranPage()
    ) { TOTAL_QURAN_PAGES }
    var bookmarksRevision by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshInstalledTranslationUpdates() }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { pageIndex ->
            mainViewModel.updateCurrentPage(pageNumberAt(pageIndex))
        }
    }
    SurahTitleEffect(mainViewModel, onTitleChange)

    PageTranslationScreen(
        pagerState = pagerState,
        translationUiState = translationUiState,
        visibleFootnotes = viewModel.visibleFootnotes,
        settings = settings.value,
        bookmarksRevision = bookmarksRevision,
        loadAyahs = { pageNumber ->
            withContext(Dispatchers.IO) { viewModel.getFullAyahDetailsByPageNumber(pageNumber) }
        },
        onUpdateAllTranslations = { viewModel.updateInstalledTranslations() },
        onUpdateTranslation = { translation ->
            viewModel.updateSingleInstalledTranslation(translation)
        },
        onTranslationToggle = { translation ->
            viewModel.toggleTranslationSelection(
                translation,
                translationUiState.selectedTranslations.size
            ) {}
        },
        onFootnoteClick = viewModel::toggleFootnote,
        onBookmarkClick = { ayah ->
            scope.launch {
                withContext(Dispatchers.IO) { mainViewModel.toggleAyahBookmark(ayah) }
                bookmarksRevision++
            }
        }
    )
}

/** The surah is read after the page changes, so the title only changes when both are known. */
@Composable
private fun SurahTitleEffect(
    mainViewModel: SunnahAssistantViewModel,
    onTitleChange: (String) -> Unit
) {
    val context = LocalContext.current
    val currentOnTitleChange by rememberUpdatedState(onTitleChange)

    LaunchedEffect(mainViewModel, context) {
        mainViewModel.selectedSurah.asFlow().collect { surah ->
            val page = context.getString(R.string.page, mainViewModel.getCurrentQuranPage())
            currentOnTitleChange("${surah.getLocalizedName(context.getLocale())}:$page")
        }
    }
}
