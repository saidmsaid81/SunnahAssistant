package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.SurahListViewModel

@Composable
fun SurahListRoute(
    session: QuranSession,
    viewModel: SurahListViewModel,
    downloadFileViewModel: DownloadFileViewModel,
    onOpenQuranReader: () -> Unit
) {
    val context = LocalContext.current
    val showTallUpgradeCard by viewModel.showTallQuranUpgradeCard.collectAsState()

    SurahListScreen(
        surahsWithPins = viewModel.surahsFlow.collectAsLazyPagingItems(),
        firstVisiblePosition = viewModel.firstVisiblePosition,
        showTallQuranUpgradeCard = showTallUpgradeCard,
        onTallQuranUpgradeClick = {
            downloadFileViewModel.openSheet(DownloadSheet.OFFER_TALL_UPGRADE)
        },
        onScroll = { index -> viewModel.firstVisiblePosition = index },
        onSurahClick = { surah ->
            session.updateCurrentPage(surah.startPage)
            onOpenQuranReader()
        },
        onSurahPinClick = { surahId ->
            viewModel.toggleSurahPin(surahId) { result ->
                if (result == SurahRepository.PinResult.LimitReached) {
                    Toast.makeText(context, R.string.pinned_surahs_limit_reached, Toast.LENGTH_LONG)
                        .show()
                }
            }
        }
    )
    DownloadFileSheetHost(downloadFileViewModel)
}
