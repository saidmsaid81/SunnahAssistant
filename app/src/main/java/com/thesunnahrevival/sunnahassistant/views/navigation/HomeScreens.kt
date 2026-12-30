package com.thesunnahrevival.sunnahassistant.views.navigation

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.utilities.openDeveloperPage
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.home.CalendarRoute
import com.thesunnahrevival.sunnahassistant.views.home.TipsRoute
import com.thesunnahrevival.sunnahassistant.views.home.TodayRoute
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.ResourcesRoute
import com.thesunnahrevival.sunnahassistant.views.shareApp
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.translateLink

/** The four tabs. */
internal fun NavGraphBuilder.homeScreens(app: AppState) {
    screen(app, Screen.TODAY) {
        val settingsViewModel = injectedViewModel<SettingsViewModel>()
        Frame(tabBars(AppTab.TODAY, settingsViewModel)) {
            TodayRoute(
                appViewModel = app.appViewModel,
                toDoListViewModel = app.toDoListViewModel,
                toDoSession = app.toDoSession,
                settingsViewModel = settingsViewModel,
                viewModel = injectedViewModel(),
                feedbackCardViewModel = injectedViewModel(),
                onNavigate = navigator::open,
                onRead = { reading ->
                    navigator.openReading(reading, settingsViewModel.settings.value?.lastReadPage)
                },
                onOpenFeedback = navigator::openFeedback,
                onOpenFeedbackIdeas = { navigator.open(Screen.FEEDBACK_IDEAS) }
            )
        }
    }
    screen(app, Screen.CALENDAR) {
        val settingsViewModel = injectedViewModel<SettingsViewModel>()
        Frame(tabBars(AppTab.CALENDAR, settingsViewModel)) {
            CalendarRoute(
                appViewModel = app.appViewModel,
                toDoListViewModel = app.toDoListViewModel,
                toDoSession = app.toDoSession,
                settingsViewModel = settingsViewModel,
                onNavigate = navigator::open,
                onRead = { reading ->
                    navigator.openReading(reading, settingsViewModel.settings.value?.lastReadPage)
                }
            )
        }
    }
    screen(app, Screen.TIPS) {
        val settingsViewModel = injectedViewModel<SettingsViewModel>()
        Frame(tabBars(AppTab.TIPS, settingsViewModel)) {
            TipsRoute(
                viewModel = injectedViewModel(),
                toDoSession = app.toDoSession,
                settingsViewModel = settingsViewModel,
                onNavigate = navigator::open,
                onOpenWebView = navigator::openWebView
            )
        }
    }
    screen(app, Screen.RESOURCES) {
        val settingsViewModel = injectedViewModel<SettingsViewModel>()
        Frame(tabBars(AppTab.RESOURCES, settingsViewModel)) {
            ResourcesRoute(
                settingsViewModel = settingsViewModel,
                quranSession = app.quranSession,
                viewModel = injectedViewModel(),
                downloadFileViewModel = injectedViewModel(),
                feedbackCardViewModel = injectedViewModel(),
                findAyahViewModel = injectedViewModel(),
                onNavigate = navigator::open,
                onOpenWebView = { link -> navigator.openWebView(link) },
                onOpenAdhkaarChapter = { chapterId -> navigator.openAdhkaarReader(chapterId) },
                onOpenFeedback = navigator::openFeedback,
                onOpenFeedbackIdeas = { navigator.open(Screen.FEEDBACK_IDEAS) }
            )
        }
    }
}

/** A tab has the app's main menu in the top bar. */
@Composable
private fun ScreenScope.tabBars(tab: AppTab, settingsViewModel: SettingsViewModel): ScreenBars {
    val context = LocalContext.current
    return defaultBars().copy(
        showUpArrow = false,
        selectedTab = tab,
        backExitsApp = true,
        actions = listOf(
            TopBarAction(R.string.settings, R.drawable.ic_settings) { navigator.open(Screen.SETTINGS) }
        ),
        overflowItems = getMainMenu(context, navigator, settingsViewModel)
    )
}

private fun getMainMenu(
    context: Context,
    navigator: ScreenNavigator,
    settingsViewModel: SettingsViewModel
) = buildList {
    // Newer versions have a system-wide setting for this.
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
        add(OverflowItem(R.string.switch_to_dark_mode) { toggleDarkMode(settingsViewModel) })
    }
    add(OverflowItem(R.string.backup_restore_data_menu) { navigator.open(Screen.BACKUP_RESTORE) })
    add(OverflowItem(R.string.share_app) { shareApp(context) })
    add(OverflowItem(R.string.send_feedback) { navigator.openFeedback() })
    add(OverflowItem(R.string.about_app) { navigator.open(Screen.ABOUT) })
    add(OverflowItem(R.string.rate_this_app) {
        openPlayStore(context, "com.thesunnahrevival.sunnahassistant")
    })
    add(OverflowItem(R.string.help_translate_app_button) { translateLink(context) })
    add(OverflowItem(R.string.more_apps) { openDeveloperPage(context) })
    add(OverflowItem(R.string.open_source_licenses) {
        context.startActivity(Intent(context, OssLicensesMenuActivity::class.java))
    })
}

private fun toggleDarkMode(settingsViewModel: SettingsViewModel) {
    val switchToDark =
        AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_NO
    val (nightMode, themeMode) = if (switchToDark) {
        AppCompatDelegate.MODE_NIGHT_YES to AppSettings.THEME_MODE_DARK
    } else {
        AppCompatDelegate.MODE_NIGHT_NO to AppSettings.THEME_MODE_LIGHT
    }
    AppCompatDelegate.setDefaultNightMode(nightMode)
    settingsViewModel.update { it.copy(themeMode = themeMode) }
}
