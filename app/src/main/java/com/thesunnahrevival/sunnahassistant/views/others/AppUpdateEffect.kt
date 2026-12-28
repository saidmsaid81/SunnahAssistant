package com.thesunnahrevival.sunnahassistant.views.others

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringArrayResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import java.util.TreeSet

/** Remembers that the user has been told about this version, and adds its new categories. */
@Composable
internal fun AppUpdateEffect(settingsViewModel: SettingsViewModel) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val defaultCategories = stringArrayResource(R.array.categories)

    val isAppUpdated = settings?.isFromOtherAppVersion() == true
    LaunchedEffect(isAppUpdated) {
        if (!isAppUpdated) return@LaunchedEffect
        settingsViewModel.update {
            it.copy(
                appVersion = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                categories = it.categories?.let { saved -> TreeSet(saved + defaultCategories) }
            )
        }
    }
}

private fun AppSettings.isFromOtherAppVersion(): Boolean =
    appVersionCode < BuildConfig.VERSION_CODE || appVersion != BuildConfig.VERSION_NAME
