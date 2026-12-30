package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackKind
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackTopic
import com.thesunnahrevival.sunnahassistant.data.model.dto.FirstRunGuideState
import com.thesunnahrevival.sunnahassistant.data.model.dto.HabitReading
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository.Nudge
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository.NudgeActionType
import com.thesunnahrevival.sunnahassistant.utilities.generateDateText
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.viewmodels.AppBannerType
import com.thesunnahrevival.sunnahassistant.viewmodels.AppViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackCardViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.viewmodels.TodayViewModel
import com.thesunnahrevival.sunnahassistant.views.feedback.rememberFeedbackCard

@Composable
fun TodayRoute(
    appViewModel: AppViewModel,
    toDoListViewModel: ToDoListViewModel,
    toDoSession: ToDoSession,
    settingsViewModel: SettingsViewModel,
    viewModel: TodayViewModel,
    feedbackCardViewModel: FeedbackCardViewModel,
    onNavigate: (AppDestination) -> Unit,
    onRead: (HabitReading) -> Unit,
    onOpenFeedback: (FeedbackKind, FeedbackTopic?) -> Unit,
    onOpenFeedbackIdeas: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val nudge by viewModel.nudge.collectAsState()
    val firstRunGuide by viewModel.firstRunGuideState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        toDoListViewModel.showDate(today())
    }

    val isPrayerAlertsEnabled = settings?.isAutomaticPrayerAlertsEnabled
    val hasLocation = !settings?.formattedAddress.isNullOrBlank()
    LaunchedEffect(viewModel, isPrayerAlertsEnabled, hasLocation) {
        if (isPrayerAlertsEnabled != null) viewModel.updateSettings(isPrayerAlertsEnabled, hasLocation)
    }

    val isNewFeaturesIntroDue by viewModel.isNewFeaturesIntroDue.collectAsStateWithLifecycle()
    val startScreen = settings?.getStartScreen(isNewFeaturesIntroDue)
    val currentOnNavigate by rememberUpdatedState(onNavigate)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(startScreen, lifecycle) {
        // A dialog on top, such as snooze, has to close first.
        startScreen?.let { lifecycle.withResumed { currentOnNavigate(it) } }
    }

    val includeHijriDate = settings?.isDisplayHijriDate ?: true
    val today = rememberToday()
    val dateText = remember(includeHijriDate, today) {
        generateDateText(includeHijriDate = includeHijriDate)
    }
    ToDoListHost(
        viewModel = toDoListViewModel,
        toDoSession = toDoSession,
        settings = settings,
        baseUiState = TodayUiState(
            dateHeaderHtml = stringResource(R.string.hijri_date, dateText),
            isHijriDateShown = includeHijriDate,
            nudgeText = nudge?.takeIf { firstRunGuide?.allows(it) == true }?.let { getNudgeText(it) },
            banner = rememberAppBanner(appViewModel, AppBannerType.entries, onNavigate),
            firstRunGuide = firstRunGuide ?: FirstRunGuideState(),
            canSetPrayerAlerts = isPrayerAlertsEnabled == false || !hasLocation
        ),
        onNavigate = onNavigate,
        onRead = onRead,
        feedbackCard = rememberFeedbackCard(feedbackCardViewModel, onOpenFeedback, onOpenFeedbackIdeas)
            // Until it is known whether the guide is there, which has priority.
            .takeIf { firstRunGuide != null },
        onNudgeClick = {
            nudge?.let(viewModel::onNudgeTapped)
            when (nudge?.actionType) {
                NudgeActionType.NavigateToPrayerSetup -> onNavigate(AppDestination.PRAYER_SETUP)
                NudgeActionType.NavigateToToDoDetails ->
                    if (toDoSession.selectTemplate(nudge?.toDoId)) {
                        onNavigate(AppDestination.TO_DO_DETAILS)
                    }
                null -> Unit
            }
        },
        onNudgeDismiss = { nudge?.let(viewModel::closeNudge) },
        onPracticeStepDone = viewModel::onPracticeStepDone,
        onPrayerCardDismiss = viewModel::dismissPrayerCard,
        onResourcesTipDismiss = viewModel::dismissResourcesTip
    )
}

/** What has to be shown before Today, after an install or update. */
private fun AppSettings.getStartScreen(isNewFeaturesIntroDue: Boolean?): AppDestination? = when {
    isFirstLaunch -> AppDestination.WELCOME
    // Not read yet.
    isNewFeaturesIntroDue == null -> null
    isNewFeaturesIntroDue -> AppDestination.NEW_FEATURES
    appVersionCode < BuildConfig.VERSION_CODE -> AppDestination.CHANGELOG
    else -> null
}

/** A new user first practises, and is asked about prayer alerts with a card instead of a nudge. */
private fun FirstRunGuideState.allows(nudge: Nudge): Boolean = practiceStep == null &&
    !(isPrayerCardDue && nudge.actionType == NudgeActionType.NavigateToPrayerSetup)

@Composable
private fun getNudgeText(nudge: Nudge): String =
    nudge.textArg?.let { stringResource(nudge.textResId, it) } ?: stringResource(nudge.textResId)
