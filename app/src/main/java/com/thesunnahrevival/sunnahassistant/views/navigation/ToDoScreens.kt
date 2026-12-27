package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoDetailsViewModel
import com.thesunnahrevival.sunnahassistant.views.toDoDetails.ResolveMalformedToDosRoute
import com.thesunnahrevival.sunnahassistant.views.toDoDetails.ToDoDetailsRoute

internal fun NavGraphBuilder.toDoScreens(app: AppState) {
    screen(app, Screen.TO_DO_DETAILS) {
        val viewModel = toDoDetailsViewModel(app.mainViewModel)
        val defaultBars = defaultBars()
        var bars by remember { mutableStateOf(defaultBars) }
        Frame(bars) {
            ToDoDetailsRoute(
                mainViewModel = app.mainViewModel,
                settingsViewModel = injectedViewModel(),
                viewModel = viewModel,
                onTopBarChange = { title, actions, overflowItems ->
                    bars = bars.copy(title = title, actions = actions, overflowItems = overflowItems)
                },
                onOpenPrayerTimeSettings = { navigator.open(Screen.PRAYER_TIME_SETTINGS) },
                onOpenWebView = navigator::openWebView,
                onRequestNotificationPermission = app.actions::requestNotificationPermission,
                onPrayerAlertsDisabled = navigator::returnToToday,
                onClose = navigator::close
            )
        }
    }
    screen(app, Screen.MALFORMED_TO_DOS) {
        Frame(defaultBars().copy(showUpArrow = false, backExitsApp = true)) {
            ResolveMalformedToDosRoute(
                mainViewModel = app.mainViewModel,
                onOpenToDoDetails = { navigator.open(Screen.TO_DO_DETAILS) },
                onShowSnackbar = app.actions::showSnackbar,
                onFinished = navigator::close
            )
        }
    }
}

/** Created as soon as the screen opens, while the selected to-do is still the one for this screen. */
@Composable
private fun toDoDetailsViewModel(mainViewModel: SunnahAssistantViewModel) = viewModel {
    ToDoDetailsViewModel(
        savedState = createSavedStateHandle(),
        selectedToDo = mainViewModel.toDoSession.selectedToDo,
        isTemplate = mainViewModel.toDoSession.isTemplate,
        selectedDate = mainViewModel.toDoSession.listFilter.value.date
    )
}
