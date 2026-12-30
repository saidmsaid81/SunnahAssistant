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
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranReaderTip
import com.thesunnahrevival.sunnahassistant.recitation.WordRecordings
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.FindAyahViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranAudioViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationStatus
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationViewModel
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
    recitationViewModel: RecitationViewModel,
    findAyahViewModel: FindAyahViewModel,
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
            onActionTapped = nextActionViewModel::onActionTapped,
            onLeave = nextActionViewModel::closeSheet
        )
    }

    val audioUiState by audioViewModel.uiState.collectAsStateWithLifecycle()
    val playback = audioUiState.playback
    val recitationUiState by recitationViewModel.uiState.collectAsStateWithLifecycle()
    val recitation = recitationUiState.ongoing?.takeUnless { recitationUiState.isFinished }

    fun openFeature(feature: QuranFeature) {
        if (!uiState.isQuranDataReady) return
        when (feature) {
            QuranFeature.LISTEN -> {
                viewModel.finishTip(QuranReaderTip.LISTEN)
                audioViewModel.openSheet(uiState.currentPage)
            }
            QuranFeature.RECITE -> {
                viewModel.finishTip(QuranReaderTip.RECITE)
                recitationViewModel.openSheet(uiState.currentPage)
            }
        }
    }

    val tip by viewModel.tip.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, uiState.isQuranDataReady) {
        if (uiState.isQuranDataReady) viewModel.takeRequestedFeature()?.let { openFeature(it) }
    }

    val isTipVisible = tip != null && playback == null && recitation == null && !uiState.isImmersive
    LaunchedEffect(viewModel, isTipVisible) {
        if (isTipVisible) viewModel.onTourVisible()
    }

    val shownNextAction = uiState.currentPageNextAction?.action
    LaunchedEffect(nextActionViewModel, shownNextAction) {
        shownNextAction?.let(nextActionViewModel::onActionShown)
    }

    CancelNotificationEffect(notificationId)
    PlayingAyahEffect(state, playback)
    PageReadEffect(
        page = uiState.currentPage,
        isReading = uiState.isQuranDataReady && playback?.isPlaying != true && recitation == null,
        onPageRead = viewModel::onPageReadInFull
    )
    LaunchedEffect(recitationViewModel, uiState.profileRevision, uiState.isQuranDataReady) {
        if (uiState.isQuranDataReady) recitationViewModel.setPageProfile(state.pageProfile)
    }
    LaunchedEffect(recitationViewModel, uiState.currentPage) {
        recitationViewModel.setVisiblePage(uiState.currentPage)
    }
    LaunchedEffect(state, recitationUiState.pageToShow) {
        recitationUiState.pageToShow?.let(state::showRecitedPage)
    }
    ReaderWindowEffect(uiState.isImmersive, state.immersiveRequests)
    ReaderStateEffects(state, nextActionViewModel.markedAsCompleteCount)
    BackHandler(enabled = state.isSelectingAyahs, onBack = state::leaveImmersiveMode)

    QuranReaderScreen(
        uiState = uiState,
        tip = tip,
        insets = insets,
        loadPageImage = state::loadPageImage,
        loadPageMeta = state::loadPageMeta,
        onPageSelected = state::onPageSelected,
        onPageJumpHandled = state::onPageJumpHandled,
        onPageLoaded = state::onPageLoaded,
        onPageNotFound = state::onPageNotFound,
        onPageTap = { imageX, imageY ->
            val isWordOpened = !state.isSelectingAyahs &&
                recitationViewModel.openWordAt(uiState.currentPage, imageX, imageY)
            if (!isWordOpened) state.onPageTap(imageX, imageY)
        },
        onPageLongPress = state::onPageLongPress,
        onDownloadAllPagesClick = { downloadFileViewModel.openSheet(DownloadSheet.START_AT_ONCE) },
        onBackClick = { backDispatcher?.onBackPressed() },
        // Not ::openFeature. References to a local function are equal even when they hold another uiState,
        // so the dock would keep the first one, from before the Quran data was ready.
        onFeatureClick = { feature -> openFeature(feature) },
        onTipDone = viewModel::finishTip,
        onTourClose = viewModel::closeTour,
        onTranslationsClick = {
            if (uiState.isQuranDataReady) {
                viewModel.finishTip(QuranReaderTip.TRANSLATIONS)
                onOpenPageTranslation()
            }
        },
        onBookmarkClick = {
            if (uiState.isQuranDataReady) {
                viewModel.finishTip(QuranReaderTip.BOOKMARK)
                state.togglePageBookmark()
            }
        },
        onSurahsClick = onOpenSurahList,
        onNextActionClick = nextActionHandler::onActionClick,
        onAllActionsClick = { nextActionViewModel.openForQuranPage(uiState.currentPage) },
        recitedPages = recitationUiState.pages,
        voiceDock = when {
            playback != null -> { modifier ->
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
            recitation != null -> { modifier ->
                RecitationDock(
                    recitation = recitation,
                    isMini = uiState.isImmersive,
                    audioProvider = if (recitation.status == RecitationStatus.PLAYING_AYAH) {
                        recitationUiState.reciter.provider.title
                    } else {
                        WordRecordings.provider.title
                    },
                    onPauseOrResumeClick = recitationViewModel::pauseOrResume,
                    onStopAudioClick = recitationViewModel::stopClip,
                    onHearAgainClick = recitationViewModel::hearAgain,
                    onGoElsewhereClick = recitationViewModel::goElsewhere,
                    onMeantToGoBackClick = recitationViewModel::acceptGoingBack,
                    onHintClick = recitationViewModel::showHint,
                    onOptionsClick = { recitationViewModel.showSheet(RecitationSheet.OPTIONS) },
                    onFinishClick = recitationViewModel::finish,
                    modifier = modifier
                )
            }
            else -> null
        }
    )

    fun closeTranslationToListen() {
        viewModel.finishTip(QuranReaderTip.LISTEN)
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
    RecitationSheetHost(
        viewModel = recitationViewModel,
        uiState = recitationUiState,
        currentPage = uiState.currentPage,
        onNotificationRequest = downloadFileViewModel::incrementNotificationRequestCount,
        onOpenWebView = { link -> nextActionNavigation.onOpenWebView(link, null) },
        onFindAyah = {
            recitationViewModel.closeSheet()
            findAyahViewModel.open()
        }
    )
    FindAyahSheetHost(
        viewModel = findAyahViewModel,
        session = session,
        onNotificationRequest = downloadFileViewModel::incrementNotificationRequestCount,
        onOpenWebView = { link -> nextActionNavigation.onOpenWebView(link, null) },
        onOpenReader = {}
    )
    ResourcesNextActionSheetHost(
        viewModel = nextActionViewModel,
        onActionClick = nextActionHandler::onActionClick,
        onOpenWebView = nextActionNavigation.onOpenWebView
    )
    DownloadFileSheetHost(downloadFileViewModel, onDismissOffline = onOpenResources)
}

/** Keeps the page and the colored ayah with the audio. */
@Composable
private fun PlayingAyahEffect(state: QuranReaderState, playback: QuranPlayback?) {
    val ayahId = playback?.track?.ayahId
    val isHighlighted = playback != null && !playback.track.isBasmalah &&
        playback.status != PlaybackStatus.FINISHED
    val isReady = state.uiState.isQuranDataReady
    // The words are in other places on another set of pages.
    LaunchedEffect(state, isReady, ayahId, isHighlighted, state.uiState.profileRevision) {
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
    LaunchedEffect(state) { state.observeFoundAyah() }
    LaunchedEffect(state, markedAsCompleteCount) {
        if (markedAsCompleteCount > 0) state.refreshNextActions()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { state.onResume() }
    DisposableEffect(state) {
        onDispose {
            // Both stay when only the configuration changes.
            if (!activity.isChangingConfigurations) {
                state.closeAyahTranslation()
                state.forgetFoundAyah()
            }
        }
    }
}
