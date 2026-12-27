package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AyahTranslationSheetHost(
    mainViewModel: SunnahAssistantViewModel,
    session: QuranSession,
    viewModel: AyahTranslationViewModel,
    onFontSettingsClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val settings = rememberSettingsState(mainViewModel)
    val selectedAyah by viewModel.selectedAyah.collectAsState()
    val translationUiState by viewModel.translationUiState.collectAsState()
    val ayah = selectedAyah ?: return

    suspend fun reloadAyah() =
        withContext(Dispatchers.Main) { viewModel.reloadAyah() }

    AyahTranslationSheet(
        ayah = ayah,
        translationUiState = translationUiState,
        visibleFootnotes = viewModel.visibleFootnotes,
        settings = settings.value,
        onUpdateAllTranslations = { viewModel.updateInstalledTranslations { reloadAyah() } },
        onUpdateTranslation = { translation ->
            viewModel.updateSingleInstalledTranslation(translation) { reloadAyah() }
        },
        onTranslationToggle = { translation ->
            viewModel.toggleTranslationSelection(
                translation,
                translationUiState.selectedTranslations.size
            ) { reloadAyah() }
        },
        onFootnoteClick = viewModel::toggleFootnote,
        onBookmarkClick = {
            scope.launch {
                viewModel.toggleAyahBookmark(ayah.ayah.id)
                viewModel.reloadAyah()
            }
        },
        onNextClick = session::selectNextAyah,
        onFontSettingsClick = onFontSettingsClick,
        onPreviousClick = session::selectPreviousAyah,
        onDismiss = onDismiss
    )
}
