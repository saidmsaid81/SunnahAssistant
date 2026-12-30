package com.thesunnahrevival.sunnahassistant.views.others

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.viewmodels.NewFeaturesViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel

/** Takes the place of What's New after the update that brings these features. */
@Composable
fun NewFeaturesRoute(
    viewModel: NewFeaturesViewModel,
    settingsViewModel: SettingsViewModel,
    onTry: (QuranFeature) -> Unit,
    onOpenChangelog: () -> Unit,
    onClose: () -> Unit
) {
    LaunchedEffect(viewModel) { viewModel.setSeen() }
    AppUpdateEffect(settingsViewModel)

    NewFeaturesScreen(
        onTryClick = onTry,
        onSeeEverythingNewClick = onOpenChangelog,
        onGoToTodayClick = onClose
    )
}
