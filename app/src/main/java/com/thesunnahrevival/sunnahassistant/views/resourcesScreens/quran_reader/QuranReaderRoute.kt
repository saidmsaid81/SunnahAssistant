package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SystemBarHeights
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.NextActionNavigation
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionHandler
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionSheetHost
import com.thesunnahrevival.sunnahassistant.views.utilities.CancelNotificationEffect
import kotlinx.coroutines.flow.StateFlow

/** [notificationId] is the notification that opened the reader, if any. */
@Composable
fun QuranReaderRoute(
    systemBarHeights: StateFlow<SystemBarHeights>,
    toDoSession: ToDoSession,
    settingsViewModel: SettingsViewModel,
    session: QuranSession,
    viewModel: QuranReaderViewModel,
    ayahTranslationViewModel: AyahTranslationViewModel,
    downloadFileViewModel: DownloadFileViewModel,
    nextActionViewModel: ResourcesNextActionViewModel,
    notificationId: Int?,
    onOpenPageTranslation: () -> Unit,
    onOpenSurahList: () -> Unit,
    onOpenFontSettings: () -> Unit,
    onOpenResources: () -> Unit,
    nextActionNavigation: NextActionNavigation
) {
    val state = rememberQuranReaderState(
        session = session,
        viewModel = viewModel,
        ayahTranslationViewModel = ayahTranslationViewModel,
        downloadFileViewModel = downloadFileViewModel,
        isDeviceOffline = { viewModel.isOffline }
    )
    val uiState = state.uiState
    val insets by rememberReaderInsets(systemBarHeights, uiState.isImmersive)
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val context = LocalContext.current
    val nextActionHandler = remember(context, nextActionViewModel, nextActionNavigation) {
        ResourcesNextActionHandler(
            context = context,
            toDoSession = toDoSession,
            quranSession = session,
            navigation = nextActionNavigation,
            onMarkAsComplete = nextActionViewModel::markToDoAsComplete,
            onLeave = nextActionViewModel::closeSheet
        )
    }

    CancelNotificationEffect(notificationId)
    ReaderWindowEffect(uiState.isImmersive, state.immersiveRequests)
    ReaderStateEffects(state, nextActionViewModel.markedAsCompleteCount)
    BackHandler(enabled = state.isSelectingAyahs, onBack = state::leaveImmersiveMode)

    QuranReaderScreen(
        uiState = uiState,
        insets = insets,
        loadPageImage = state::loadPageImage,
        loadPageMeta = state::loadPageMeta,
        onPageSelected = state::onPageSelected,
        onPageJumpHandled = state::onPageJumpHandled,
        onPageLoaded = state::onPageLoaded,
        onPageNotFound = state::onPageNotFound,
        onPageTap = state::onPageTap,
        onPageLongPress = state::onPageLongPress,
        onDownloadAllPagesClick = { downloadFileViewModel.openSheet(DownloadSheet.START_AT_ONCE) },
        onBackClick = { backDispatcher?.onBackPressed() },
        onTranslationsClick = { if (uiState.isQuranDataReady) onOpenPageTranslation() },
        onBookmarkClick = { if (uiState.isQuranDataReady) state.togglePageBookmark() },
        onSurahsClick = onOpenSurahList,
        onNextActionClick = nextActionHandler::onActionClick,
        onAllActionsClick = { nextActionViewModel.openForQuranPage(uiState.currentPage) }
    )

    AyahTranslationSheetHost(
        settingsViewModel = settingsViewModel,
        session = session,
        viewModel = ayahTranslationViewModel,
        onFontSettingsClick = {
            state.closeAyahTranslation()
            state.leaveImmersiveMode()
            onOpenFontSettings()
        },
        onDismiss = state::closeAyahTranslation
    )
    ResourcesNextActionSheetHost(
        viewModel = nextActionViewModel,
        onActionClick = nextActionHandler::onActionClick,
        onOpenWebView = nextActionNavigation.onOpenWebView
    )
    DownloadFileSheetHost(downloadFileViewModel, onDismissOffline = onOpenResources)
}

@Composable
private fun ReaderStateEffects(state: QuranReaderState, markedAsCompleteCount: Int) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = LocalContext.current as Activity

    LaunchedEffect(state, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { state.observeQuranData() }
    }
    LaunchedEffect(state) { state.observeSelectedAyah() }
    LaunchedEffect(state, markedAsCompleteCount) {
        if (markedAsCompleteCount > 0) state.refreshNextActions()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { state.onResume() }
    DisposableEffect(state) {
        onDispose {
            // The translation stays open when only the configuration changes.
            if (!activity.isChangingConfigurations) state.closeAyahTranslation()
        }
    }
}
