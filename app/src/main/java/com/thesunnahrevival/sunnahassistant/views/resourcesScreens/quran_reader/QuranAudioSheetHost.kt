package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.Composable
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
    val actions = QuranAudioSheetActions(
        onSheetChange = viewModel::showSheet,
        onPlayOrPause = {
            if (uiState.playback == null) onListeningStart()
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
        onLinkClick = rememberLinkOpener(onOpenWebView)
    )
    QuranAudioSheet(uiState, currentPage, actions)
}
