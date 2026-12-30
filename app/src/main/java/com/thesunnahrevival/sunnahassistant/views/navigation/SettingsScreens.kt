package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.navigation.NavGraphBuilder
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.views.settings.BackupRestoreRoute
import com.thesunnahrevival.sunnahassistant.views.settings.CustomizeCategoriesRoute
import com.thesunnahrevival.sunnahassistant.views.settings.FontSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.HijriDateSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.LayoutSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.NotificationSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.PrayerTimeSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.PrivacySettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.UsageCountsScreen
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsListRoute
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab

internal fun NavGraphBuilder.settingsScreens(app: AppState) {
    screen(app, Screen.SETTINGS) {
        Frame {
            SettingsListRoute(
                viewModel = injectedViewModel(),
                onOpenSettings = { destination -> navigator.open(destination.screen) },
                onOpenToday = { navigator.openTab(AppTab.TODAY) },
                onOpenFeedback = { navigator.openFeedback() }
            )
        }
    }
    screen(app, Screen.HIJRI_DATE_SETTINGS) {
        Frame {
            HijriDateSettingsRoute(
                settingsViewModel = injectedViewModel(),
                onOpenWebView = { link -> navigator.openWebView(link) }
            )
        }
    }
    screen(app, Screen.PRAYER_TIME_SETTINGS) {
        Frame {
            PrayerTimeSettingsRoute(
                viewModel = injectedViewModel(),
                onNotificationPermissionRequested =
                    app.appViewModel::onNotificationPermissionRequested,
                onNotificationsAllowed = app.actions::showAlarmPermissionDialogIfNeeded
            )
        }
    }
    screen(app, Screen.CATEGORIES) {
        Frame { CustomizeCategoriesRoute(injectedViewModel()) }
    }
    screen(app, Screen.NOTIFICATION_SETTINGS) {
        Frame { NotificationSettingsRoute(injectedViewModel()) }
    }
    screen(app, Screen.LAYOUT_SETTINGS) {
        Frame { LayoutSettingsRoute(injectedViewModel()) }
    }
    screen(app, Screen.FONT_SETTINGS) {
        Frame { FontSettingsRoute(injectedViewModel()) }
    }
    screen(app, Screen.BACKUP_RESTORE) {
        Frame { BackupRestoreRoute(injectedViewModel()) }
    }
    screen(app, Screen.PRIVACY_SETTINGS) {
        Frame {
            PrivacySettingsRoute(
                settingsViewModel = injectedViewModel(),
                onOpenUsageCounts = { navigator.open(Screen.USAGE_COUNTS) },
                onOpenFeedback = { navigator.openFeedback() },
                onOpenPrivacyPolicy = { navigator.open(Screen.PRIVACY_POLICY) }
            )
        }
    }
    screen(app, Screen.USAGE_COUNTS) {
        Frame { UsageCountsScreen() }
    }
}
