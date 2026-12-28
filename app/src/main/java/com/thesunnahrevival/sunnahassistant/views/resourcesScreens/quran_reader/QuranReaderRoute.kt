package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.thesunnahrevival.sunnahassistant.audio.PlaybackStatus
import com.thesunnahrevival.sunnahassistant.audio.QuranPlayback
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranAudioViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.ReportMistakeViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SystemBarHeights
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.feedback.ReportMistakeSheetHost
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.NextActionNavigation
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionHandler
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionSheetHost
import com.thesunnahrevival.sunnahassistant.views.utilities.CancelNotificationEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration.Companion.seconds

private val PAGE_READING_TIME = 30.seconds

/** [notificationId] is the notification that opened the reader, if any. */
@Composable
fun QuranReaderRoute(
    systemBarHeights: StateFlow<SystemBarHeights>,
    toDoSession: ToDoSession,
    settingsViewModel: SettingsViewModel,
    session: QuranSession,
    viewModel: QuranReaderViewModel,
    ayahTranslationViewModel: AyahTranslationViewModel,
    audioViewModel: QuranAudioViewModel,
    downloadFileViewModel: DownloadFileViewModel,
    nextActionViewModel: ResourcesNextActionViewModel,
    reportMistakeViewModel: ReportMistakeViewModel,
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

    val audioUiState by audioViewModel.uiState.collectAsStateWithLifecycle()
    val playback = audioUiState.playback

    CancelNotificationEffect(notificationId)
    PlayingAyahEffect(state, playback)
    PageReadEffect(
        page = uiState.currentPage,
        isReading = uiState.isQuranDataReady && playback?.isPlaying != true,
        onPageRead = viewModel::onPageReadInFull
    )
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
        onListenClick = { if (uiState.isQuranDataReady) audioViewModel.openSheet(uiState.currentPage) },
        onTranslationsClick = { if (uiState.isQuranDataReady) onOpenPageTranslation() },
        onBookmarkClick = { if (uiState.isQuranDataReady) state.togglePageBookmark() },
        onSurahsClick = onOpenSurahList,
        onNextActionClick = nextActionHandler::onActionClick,
        onAllActionsClick = { nextActionViewModel.openForQuranPage(uiState.currentPage) },
        audioDock = if (playback == null) {
            null
        } else {
            { modifier ->
                QuranAudioDock(
                    playback = playback,
                    isMini = uiState.isImmersive,
                    isAwayFromAyah = uiState.isAwayFromPlayingAyah,
                    whatFollows = audioUiState.whatFollows,
                    nextAction = uiState.currentPageNextAction,
                    onPlayOrPauseClick = audioViewModel::playOrPause,
                    onPreviousClick = audioViewModel::previous,
                    onNextClick = audioViewModel::next,
                    onBackToAyahClick = state::returnToPlayingAyah,
                    onOptionsClick = { audioViewModel.showSheet(AudioSheet.OPTIONS) },
                    onStopClick = audioViewModel::stop,
                    onPlayWhatFollowsClick = {
                        state.followAudio()
                        audioViewModel.playWhatFollows()
                    },
                    onNextActionClick = nextActionHandler::onActionClick,
                    onAllActionsClick = { nextActionViewModel.openForQuranPage(uiState.currentPage) },
                    modifier = modifier
                )
            }
        }
    )

    fun closeTranslationToListen() {
        state.closeAyahTranslation()
        state.leaveImmersiveMode()
        state.followAudio()
    }

    AyahTranslationSheetHost(
        settingsViewModel = settingsViewModel,
        session = session,
        viewModel = ayahTranslationViewModel,
        onFontSettingsClick = {
            state.closeAyahTranslation()
            state.leaveImmersiveMode()
            onOpenFontSettings()
        },
        onPlayFromHereClick = { ayahId ->
            closeTranslationToListen()
            audioViewModel.playFrom(ayahId)
        },
        onRepeatAyahClick = { ayahId ->
            closeTranslationToListen()
            audioViewModel.repeatAyah(ayahId)
        },
        onReportClick = reportMistakeViewModel::open,
        onDismiss = state::closeAyahTranslation
    )
    ReportMistakeSheetHost(reportMistakeViewModel)
    QuranAudioSheetHost(
        viewModel = audioViewModel,
        uiState = audioUiState,
        currentPage = uiState.currentPage,
        onListeningStart = state::followAudio,
        onOpenWebView = { link -> nextActionNavigation.onOpenWebView(link, null) }
    )
    ResourcesNextActionSheetHost(
        viewModel = nextActionViewModel,
        onActionClick = nextActionHandler::onActionClick,
        onOpenWebView = nextActionNavigation.onOpenWebView
    )
    DownloadFileSheetHost(downloadFileViewModel, onDismissOffline = onOpenResources)
}

/** Keeps the page and the highlight with the audio. */
@Composable
private fun PlayingAyahEffect(state: QuranReaderState, playback: QuranPlayback?) {
    val ayahId = playback?.track?.ayahId
    val isHighlighted = playback != null && !playback.track.isBasmalah &&
        playback.status != PlaybackStatus.FINISHED
    val isReady = state.uiState.isQuranDataReady
    LaunchedEffect(state, isReady, ayahId, isHighlighted) {
        when {
            ayahId == null -> state.clearPlayingAyah()
            isReady -> state.showPlayingAyah(ayahId, isHighlighted)
        }
    }
}

/** Calls [onPageRead] once the user has been on [page] long enough to read it. */
@Composable
private fun PageReadEffect(page: Int, isReading: Boolean, onPageRead: (page: Int) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnPageRead by rememberUpdatedState(onPageRead)
    LaunchedEffect(page, isReading, lifecycle) {
        if (!isReading) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(PAGE_READING_TIME)
            currentOnPageRead(page)
        }
    }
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
