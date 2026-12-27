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
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.openDeveloperPage
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.home.CalendarRoute
import com.thesunnahrevival.sunnahassistant.views.home.TipsRoute
import com.thesunnahrevival.sunnahassistant.views.home.TodayRoute
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.ResourcesRoute
import com.thesunnahrevival.sunnahassistant.views.sendFeedbackEmail
import com.thesunnahrevival.sunnahassistant.views.shareApp
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.translateLink

/** The four tabs. */
internal fun NavGraphBuilder.homeScreens(app: AppState) {
    screen(app, Screen.TODAY) {
        Frame(tabBars(AppTab.TODAY, app.mainViewModel)) {
            TodayRoute(
                mainViewModel = app.mainViewModel,
                viewModel = injectedViewModel(),
                onNavigate = navigator::open,
                onOpenWebView = { link -> navigator.openWebView(link) }
            )
        }
    }
    screen(app, Screen.CALENDAR) {
        Frame(tabBars(AppTab.CALENDAR, app.mainViewModel)) {
            CalendarRoute(
                mainViewModel = app.mainViewModel,
                onNavigate = navigator::open,
                onOpenWebView = { link -> navigator.openWebView(link) }
            )
        }
    }
    screen(app, Screen.TIPS) {
        Frame(tabBars(AppTab.TIPS, app.mainViewModel)) {
            TipsRoute(
                mainViewModel = app.mainViewModel,
                onNavigate = navigator::open,
                onOpenWebView = navigator::openWebView
            )
        }
    }
    screen(app, Screen.RESOURCES) {
        Frame(tabBars(AppTab.RESOURCES, app.mainViewModel)) {
            ResourcesRoute(
                mainViewModel = app.mainViewModel,
                quranSession = app.quranSession,
                viewModel = injectedViewModel(),
                downloadFileViewModel = injectedViewModel(),
                onNavigate = navigator::open,
                onOpenAdhkaarChapter = { chapterId -> navigator.openAdhkaarReader(chapterId) }
            )
        }
    }
}

/** A tab has the app's main menu in the top bar. */
@Composable
private fun ScreenScope.tabBars(tab: AppTab, mainViewModel: SunnahAssistantViewModel): ScreenBars {
    val context = LocalContext.current
    return defaultBars().copy(
        showUpArrow = false,
        selectedTab = tab,
        backExitsApp = true,
        actions = listOf(
            TopBarAction(R.string.settings, R.drawable.ic_settings) { navigator.open(Screen.SETTINGS) }
        ),
        overflowItems = getMainMenu(context, navigator, mainViewModel)
    )
}

private fun getMainMenu(
    context: Context,
    navigator: ScreenNavigator,
    mainViewModel: SunnahAssistantViewModel
) = buildList {
    // Newer versions have a system-wide setting for this.
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
        add(OverflowItem(R.string.switch_to_dark_mode) { toggleDarkMode(mainViewModel) })
    }
    add(OverflowItem(R.string.backup_restore_data_menu) { navigator.open(Screen.BACKUP_RESTORE) })
    add(OverflowItem(R.string.share_app) { shareApp(context) })
    add(OverflowItem(R.string.send_feedback) { sendFeedbackEmail(context) })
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

private fun toggleDarkMode(mainViewModel: SunnahAssistantViewModel) {
    val switchToDark =
        AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_NO
    val (nightMode, themeMode) = if (switchToDark) {
        AppCompatDelegate.MODE_NIGHT_YES to AppSettings.THEME_MODE_DARK
    } else {
        AppCompatDelegate.MODE_NIGHT_NO to AppSettings.THEME_MODE_LIGHT
    }
    AppCompatDelegate.setDefaultNightMode(nightMode)
    mainViewModel.settingsValue?.let { settings ->
        val updated = settings.copy(themeMode = themeMode)
        mainViewModel.settingsValue = updated
        mainViewModel.updateSettings(updated)
    }
}
