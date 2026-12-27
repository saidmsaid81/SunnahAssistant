package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.material.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.shell.AppShell
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

/** What the screens need from the activity. */
interface AppActions {
    fun exit()
    fun logScreenView(screenName: String)
    fun requestNotificationPermission()
    fun showAlarmPermissionDialogIfNeeded()

    /** For a message that must stay when the screen that shows it closes. */
    fun showSnackbar(message: String, actionLabel: String, onAction: () -> Unit)
}

/** What all destinations share. */
@Stable
internal class AppState(
    val navController: NavHostController,
    val mainViewModel: SunnahAssistantViewModel,
    val toDoListViewModel: ToDoListViewModel,
    val snackbarHostState: SnackbarHostState,
    val actions: AppActions
) {
    val quranSession: QuranSession
        get() = mainViewModel.quranSession

    val toDoSession: ToDoSession
        get() = mainViewModel.toDoSession
}

/** An open screen. ViewModels created in it live as long as its [entry]. */
@Stable
internal class ScreenScope(
    val screen: Screen,
    val entry: NavBackStackEntry,
    val navigator: ScreenNavigator,
    private val app: AppState
) {
    @Composable
    fun defaultBars() = ScreenBars(title = screen.title?.let { stringResource(it) }.orEmpty())

    /** Puts the app's frame around the [route] of this screen. */
    @Composable
    fun Frame(bars: ScreenBars = defaultBars(), route: @Composable () -> Unit) = AppShell(
        bars = bars,
        snackbarHostState = app.snackbarHostState,
        onNavigateUp = navigator::close,
        onTabClick = navigator::openTab,
        onExit = app.actions::exit
    ) { modifier ->
        Box(modifier = modifier, propagateMinConstraints = true) { route() }
    }

    fun getNumber(argument: String): Int? =
        entry.arguments?.getInt(argument, NO_NUMBER)?.takeIf { it != NO_NUMBER }
}

/** Adds [screen] to the graph. */
internal fun NavGraphBuilder.screen(
    app: AppState,
    screen: Screen,
    content: @Composable ScreenScope.() -> Unit
) = composable(screen.pattern, screen.arguments) { entry ->
    val navigator = rememberScreenNavigator(app, entry)
    remember(app, entry) { ScreenScope(screen, entry, navigator, app) }.content()
}

@Composable
internal fun rememberScreenNavigator(app: AppState, entry: NavBackStackEntry) =
    remember(app, entry) { ScreenNavigator(app.navController, entry) }
