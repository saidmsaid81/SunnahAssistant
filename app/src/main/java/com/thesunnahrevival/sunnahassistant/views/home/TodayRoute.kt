package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.HabitReading
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository.Nudge
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository.NudgeActionType
import com.thesunnahrevival.sunnahassistant.utilities.generateDateText
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.viewmodels.AppBannerType
import com.thesunnahrevival.sunnahassistant.viewmodels.AppViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.viewmodels.TodayViewModel

@Composable
fun TodayRoute(
    appViewModel: AppViewModel,
    toDoListViewModel: ToDoListViewModel,
    toDoSession: ToDoSession,
    settingsViewModel: SettingsViewModel,
    viewModel: TodayViewModel,
    onNavigate: (AppDestination) -> Unit,
    onRead: (HabitReading) -> Unit,
    onOpenWebView: (link: String) -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val nudge by viewModel.nudge.collectAsState()
    val currentTimeMillis = rememberCurrentTimeMillis()
    var showOnboardingCoach by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        toDoListViewModel.showDate(today())
    }

    val isPrayerAlertsEnabled = settings?.isAutomaticPrayerAlertsEnabled
    val hasLocation = !settings?.formattedAddress.isNullOrBlank()
    LaunchedEffect(viewModel, isPrayerAlertsEnabled, hasLocation) {
        if (isPrayerAlertsEnabled != null) viewModel.updateSettings(isPrayerAlertsEnabled, hasLocation)
    }

    val startScreen = settings?.startScreen
    val currentOnNavigate by rememberUpdatedState(onNavigate)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(startScreen, lifecycle) {
        // A dialog on top, such as snooze, has to close first.
        startScreen?.let { lifecycle.withResumed { currentOnNavigate(it) } }
    }

    val isTutorialDue = startScreen == null && settings?.showOnBoardingTutorial == true
    LaunchedEffect(isTutorialDue) {
        if (!isTutorialDue) return@LaunchedEffect
        showOnboardingCoach = true
        settingsViewModel.update { it.copy(showOnBoardingTutorial = false) }
    }

    val includeHijriDate = settings?.isDisplayHijriDate ?: true
    val today = remember(currentTimeMillis) { today() }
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
            nudgeText = nudge?.let { getNudgeText(it) },
            banner = rememberAppBanner(appViewModel, AppBannerType.entries, onOpenWebView),
            showOnboardingCoach = showOnboardingCoach
        ),
        onNavigate = onNavigate,
        onRead = onRead,
        onNudgeClick = {
            when (nudge?.actionType) {
                NudgeActionType.NavigateToPrayerSettings ->
                    onNavigate(AppDestination.PRAYER_TIME_SETTINGS)
                NudgeActionType.NavigateToToDoDetails ->
                    if (toDoSession.selectTemplate(nudge?.toDoId)) {
                        onNavigate(AppDestination.TO_DO_DETAILS)
                    }
                null -> Unit
            }
        },
        onNudgeDismiss = viewModel::dismissNudgesForToday,
        onOnboardingFinish = { showOnboardingCoach = false }
    )
}

/** What has to be shown before Today, after an install or update. */
private val AppSettings.startScreen: AppDestination?
    get() = when {
        isFirstLaunch -> AppDestination.WELCOME
        appVersionCode < BuildConfig.VERSION_CODE -> AppDestination.CHANGELOG
        else -> null
    }

@Composable
private fun getNudgeText(nudge: Nudge): String =
    nudge.textArg?.let { stringResource(nudge.textResId, it) } ?: stringResource(nudge.textResId)
