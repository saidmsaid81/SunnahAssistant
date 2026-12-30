package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel

@Composable
fun UsageCountsRoute(settingsViewModel: SettingsViewModel) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val isShared = settings?.shareAnonymousUsageData ?: return

    UsageCountsScreen(isShared, onSharedChange = settingsViewModel::setUsageDataShared)
}
