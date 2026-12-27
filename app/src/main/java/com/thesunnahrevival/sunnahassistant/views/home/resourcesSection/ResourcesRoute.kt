package com.thesunnahrevival.sunnahassistant.views.home.resourcesSection

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.TrainingSection
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarChapterRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.DownloadFileSheetHost
import kotlinx.coroutines.launch

@Composable
fun ResourcesRoute(
    mainViewModel: SunnahAssistantViewModel,
    quranSession: QuranSession,
    viewModel: ResourcesViewModel,
    downloadFileViewModel: DownloadFileViewModel,
    onNavigate: (AppDestination) -> Unit,
    onOpenAdhkaarChapter: (chapterId: Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch {
            mainViewModel.getAppSettingsValue()?.lastReadPage?.let(viewModel::setLastReadPage)
        }
    }

    ResourcesScreen(
        resourcesUIState = uiState,
        surahItemOnClick = { surah ->
            quranSession.updateCurrentPage(surah.startPage)
            viewModel.onTrainingActionCompleted(TrainingSection.QURAN_RESOURCE_SECTION)
            onNavigate(AppDestination.QURAN_READER)
        },
        onSurahPin = { surahId ->
            viewModel.toggleSurahPin(surahId) { result ->
                if (result == SurahRepository.PinResult.LimitReached) {
                    Toast.makeText(context, R.string.pinned_surahs_limit_reached, Toast.LENGTH_LONG)
                        .show()
                }
            }
            viewModel.onTrainingActionCompleted(TrainingSection.QURAN_RESOURCE_SECTION)
        },
        onAllSurahsClick = { onNavigate(AppDestination.SURAH_LIST) },
        onQuranBookmarksClick = { onNavigate(AppDestination.QURAN_BOOKMARKS) },
        onResourceClick = { resource -> onNavigate(resource.destination) },
        onAdhkaarBookmarksClick = { onNavigate(AppDestination.ADHKAAR_BOOKMARKS) },
        onAllAdhkaarChaptersClick = { onNavigate(AppDestination.ADHKAAR_CHAPTERS) },
        adhkaarChapterOnClick = { chapter ->
            viewModel.onTrainingActionCompleted(TrainingSection.ADHKAAR_RESOURCE_SECTION)
            onOpenAdhkaarChapter(chapter.chapterId)
        },
        onAdhkaarChapterPin = { chapterId ->
            viewModel.toggleChapterPin(chapterId) { result ->
                if (result == AdhkaarChapterRepository.PinResult.LimitReached) {
                    Toast.makeText(
                        context, R.string.you_can_only_pin_up_to_5_chapters, Toast.LENGTH_LONG
                    ).show()
                }
            }
            viewModel.onTrainingActionCompleted(TrainingSection.ADHKAAR_RESOURCE_SECTION)
        },
        onTallQuranUpgradeClick = { downloadFileViewModel.openSheet(DownloadSheet.OFFER_TALL_UPGRADE) }
    )
    DownloadFileSheetHost(downloadFileViewModel)
}
