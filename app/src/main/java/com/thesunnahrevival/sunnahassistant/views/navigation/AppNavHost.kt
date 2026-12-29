package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.FloatingWindow
import androidx.navigation.compose.NavHost
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter

/** Every screen of the app, by area. Screens change without an animation. */
@Composable
internal fun AppNavHost(app: AppState) = NavHost(
    navController = app.navController,
    startDestination = Screen.TODAY.pattern,
    enterTransition = { EnterTransition.None },
    exitTransition = { ExitTransition.None }
) {
    homeScreens(app)
    toDoScreens(app)
    settingsScreens(app)
    infoScreens(app)
    quranScreens(app)
    adhkaarScreens(app)
    dailyHadithScreen(app)
    snoozeOptions(app)
}

/** Logs each screen when it opens, and again when the app comes back to it, but no dialogs. */
@Composable
internal fun LogScreenViews(app: AppState) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(app, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            app.navController.currentBackStackEntryFlow
                .filter { it.destination !is FloatingWindow }
                .distinctUntilChangedBy { it.id }
                .collect { entry ->
                    entry.destination.screen?.let { app.appViewModel.onScreenOpened(it.analyticsName) }
                }
        }
    }
}
