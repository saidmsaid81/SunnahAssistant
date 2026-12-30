package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.feedback.FeedbackFormRoute
import com.thesunnahrevival.sunnahassistant.views.feedback.FeedbackIdeasRoute
import com.thesunnahrevival.sunnahassistant.views.others.AboutAppRoute
import com.thesunnahrevival.sunnahassistant.views.others.ChangelogRoute
import com.thesunnahrevival.sunnahassistant.views.others.NewFeaturesRoute
import com.thesunnahrevival.sunnahassistant.views.others.PrivacyPolicyRoute
import com.thesunnahrevival.sunnahassistant.views.others.TermsRoute
import com.thesunnahrevival.sunnahassistant.views.others.WebViewRoute
import com.thesunnahrevival.sunnahassistant.views.others.WelcomeRoute
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab

/** Welcome, feedback, and the screens that show a text or a web page. */
internal fun NavGraphBuilder.infoScreens(app: AppState) {
    screen(app, Screen.WELCOME) {
        Frame(defaultBars().copy(showUpArrow = false, backExitsApp = true)) {
            WelcomeRoute(
                viewModel = injectedViewModel(),
                onSetupFinished = { navigator.openTab(AppTab.TODAY) },
                onOpenBackupRestore = { navigator.open(Screen.BACKUP_RESTORE) },
                onOpenPrivacyPolicy = { navigator.open(Screen.PRIVACY_POLICY) }
            )
        }
    }
    screen(app, Screen.CHANGELOG) {
        Frame {
            ChangelogRoute(
                settingsViewModel = injectedViewModel(),
                onOpenPrivacyPolicy = { navigator.open(Screen.PRIVACY_POLICY) },
                onOpenFeedback = { navigator.openFeedback() }
            )
        }
    }
    screen(app, Screen.NEW_FEATURES) {
        val settingsViewModel = injectedViewModel<SettingsViewModel>()
        Frame(defaultBars().copy(showUpArrow = false, isFullScreen = true)) {
            NewFeaturesRoute(
                viewModel = injectedViewModel(),
                settingsViewModel = settingsViewModel,
                onTry = { feature ->
                    navigator.tryQuranFeature(feature, settingsViewModel.settings.value?.lastReadPage)
                },
                onOpenChangelog = navigator::openChangelogAboveToday,
                onClose = navigator::close
            )
        }
    }
    screen(app, Screen.ABOUT) {
        Frame {
            AboutAppRoute(
                onOpenPrivacyPolicy = { navigator.open(Screen.PRIVACY_POLICY) },
                onOpenTerms = { navigator.open(Screen.TERMS) },
                onOpenFeedback = { navigator.openFeedback() }
            )
        }
    }
    screen(app, Screen.FEEDBACK) {
        Frame {
            FeedbackFormRoute(
                viewModel = injectedViewModel(),
                onOpenIdeas = { navigator.open(Screen.FEEDBACK_IDEAS) },
                onClose = navigator::close
            )
        }
    }
    screen(app, Screen.FEEDBACK_IDEAS) {
        Frame {
            FeedbackIdeasRoute(
                viewModel = injectedViewModel(),
                onOpenForm = navigator::replaceIdeasWithFeedback,
                onClose = navigator::close
            )
        }
    }
    screen(app, Screen.PRIVACY_POLICY) {
        Frame {
            PrivacyPolicyRoute(
                settingsViewModel = injectedViewModel(),
                onOpenWebView = { link -> navigator.openWebView(link) }
            )
        }
    }
    screen(app, Screen.TERMS) {
        Frame { TermsRoute(onOpenWebView = { link -> navigator.openWebView(link) }) }
    }
    screen(app, Screen.WEB_VIEW) {
        val defaultBars = defaultBars()
        var bars by remember { mutableStateOf(defaultBars) }
        Frame(bars) {
            WebViewRoute(
                toDoSession = app.toDoSession,
                link = entry.arguments?.getString(ARG_LINK).orEmpty(),
                predefinedToDoId = getNumber(ARG_PREDEFINED_TO_DO_ID),
                onTopBarChange = { actions, overflowItems ->
                    bars = bars.copy(actions = actions, overflowItems = overflowItems)
                },
                onOpenWebView = { link -> navigator.openWebView(link) },
                onOpenToDoDetails = { navigator.open(Screen.TO_DO_DETAILS) }
            )
        }
    }
}
