package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranAudioUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranAudioViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener

@Composable
fun QuranAudioSheetHost(
    viewModel: QuranAudioViewModel,
    uiState: QuranAudioUiState,
    currentPage: Int,
    onListeningStart: () -> Unit,
    onOpenWebView: (link: String) -> Unit
) {
    val openLink by rememberUpdatedState(rememberLinkOpener(onOpenWebView))
    val currentOnListeningStart by rememberUpdatedState(onListeningStart)
    val isListening by rememberUpdatedState(uiState.playback != null)
    val actions = remember(viewModel) {
        QuranAudioSheetActions(
            onSheetChange = viewModel::showSheet,
            onPlayOrPause = {
                if (!isListening) currentOnListeningStart()
                viewModel.playOrPause()
            },
            onPrevious = viewModel::previous,
            onNext = viewModel::next,
            onReciterSelected = viewModel::setReciter,
            onMeaningSelected = viewModel::setMeaning,
            onRepeatsChange = viewModel::setRepeats,
            onSelectionChange = viewModel::setSelection,
            onDownloadSelection = viewModel::downloadSelection,
            onCancelSelectionDownload = viewModel::cancelSelectionDownload,
            onOpenSourceDownloads = viewModel::openSourceDownloads,
            onDeleteSource = viewModel::deleteSource,
            onDownloadSurah = viewModel::downloadSurah,
            onCancelSurahDownload = viewModel::cancelSurahDownload,
            onDeleteSurah = viewModel::deleteSurah,
            onLinkClick = { link -> openLink(link) }
        )
    }
    QuranAudioSheet(uiState, currentPage, actions)
}
