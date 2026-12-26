package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import com.thesunnahrevival.sunnahassistant.views.settings.BackupRestoreRoute
import com.thesunnahrevival.sunnahassistant.views.settings.CustomizeCategoriesRoute
import com.thesunnahrevival.sunnahassistant.views.settings.FontSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.HijriDateSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.LayoutSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.NotificationSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.PrayerTimeSettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.PrivacySettingsRoute
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsListRoute

internal fun NavGraphBuilder.settingsScreens(app: AppState) {
    screen(app, Screen.SETTINGS) {
        Frame {
            SettingsListRoute(onOpenSettings = { destination -> navigator.open(destination.screen) })
        }
    }
    screen(app, Screen.HIJRI_DATE_SETTINGS) {
        Frame {
            HijriDateSettingsRoute(
                mainViewModel = app.mainViewModel,
                onOpenWebView = { link -> navigator.openWebView(link) }
            )
        }
    }
    screen(app, Screen.PRAYER_TIME_SETTINGS) {
        Frame {
            PrayerTimeSettingsRoute(
                mainViewModel = app.mainViewModel,
                onNotificationsAllowed = app.actions::showAlarmPermissionDialogIfNeeded
            )
        }
    }
    screen(app, Screen.CATEGORIES) {
        Frame { CustomizeCategoriesRoute(app.mainViewModel) }
    }
    screen(app, Screen.NOTIFICATION_SETTINGS) {
        Frame { NotificationSettingsRoute(app.mainViewModel) }
    }
    screen(app, Screen.LAYOUT_SETTINGS) {
        Frame { LayoutSettingsRoute(app.mainViewModel) }
    }
    screen(app, Screen.FONT_SETTINGS) {
        Frame { FontSettingsRoute(app.mainViewModel) }
    }
    screen(app, Screen.BACKUP_RESTORE) {
        Frame { BackupRestoreRoute(mainViewModel = app.mainViewModel, viewModel = viewModel()) }
    }
    screen(app, Screen.PRIVACY_SETTINGS) {
        Frame {
            PrivacySettingsRoute(
                mainViewModel = app.mainViewModel,
                onOpenPrivacyPolicy = { navigator.open(Screen.PRIVACY_POLICY) }
            )
        }
    }
}
