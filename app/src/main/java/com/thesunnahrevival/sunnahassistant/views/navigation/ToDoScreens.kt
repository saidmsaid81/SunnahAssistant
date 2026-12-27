package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoDetailsViewModel
import com.thesunnahrevival.sunnahassistant.views.home.HabitsRoute
import com.thesunnahrevival.sunnahassistant.views.home.PrayerSetupRoute
import com.thesunnahrevival.sunnahassistant.views.toDoDetails.ResolveMalformedToDosRoute
import com.thesunnahrevival.sunnahassistant.views.toDoDetails.ToDoDetailsRoute

internal fun NavGraphBuilder.toDoScreens(app: AppState) {
    screen(app, Screen.TO_DO_DETAILS) {
        // At once, while the selected to-do is still the one for this screen.
        val viewModel = injectedViewModel<ToDoDetailsViewModel>(app.toDoSession)
        val defaultBars = defaultBars()
        var bars by remember { mutableStateOf(defaultBars) }
        Frame(bars) {
            ToDoDetailsRoute(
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
    screen(app, Screen.PRAYER_SETUP) {
        Frame {
            PrayerSetupRoute(
                viewModel = injectedViewModel(),
                onRequestNotificationPermission = app.actions::requestNotificationPermission,
                onPrayerAlertsTurnedOn = navigator::replacePrayerSetupWithHabits,
                onClose = navigator::close
            )
        }
    }
    screen(app, Screen.HABITS) {
        Frame {
            HabitsRoute(
                viewModel = injectedViewModel(),
                onRequestNotificationPermission = app.actions::requestNotificationPermission,
                onClose = navigator::close
            )
        }
    }
    screen(app, Screen.MALFORMED_TO_DOS) {
        Frame(defaultBars().copy(showUpArrow = false, backExitsApp = true)) {
            ResolveMalformedToDosRoute(
                viewModel = injectedViewModel(),
                toDoSession = app.toDoSession,
                onOpenToDoDetails = { navigator.open(Screen.TO_DO_DETAILS) },
                onShowSnackbar = app.actions::showSnackbar,
                onFinished = navigator::close
            )
        }
    }
}
