package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState

private enum class ThemeOption(
    val themeMode: Int,
    val nightMode: Int,
    @StringRes val label: Int
) {
    LIGHT(AppSettings.THEME_MODE_LIGHT, AppCompatDelegate.MODE_NIGHT_NO, R.string.light_theme),
    DARK(AppSettings.THEME_MODE_DARK, AppCompatDelegate.MODE_NIGHT_YES, R.string.dark_theme),
    FOLLOW_SYSTEM(
        AppSettings.THEME_MODE_FOLLOW_SYSTEM,
        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        R.string.theme_in_android_10_follows_system_settings
    )
}

@Composable
fun LayoutSettingsRoute(mainViewModel: SunnahAssistantViewModel) {
    val settings = rememberSettingsState(mainViewModel)
    val supportsSystemTheme = Build.VERSION.SDK_INT > Build.VERSION_CODES.P
    val fallback = if (supportsSystemTheme) ThemeOption.FOLLOW_SYSTEM else ThemeOption.LIGHT
    val selected = ThemeOption.entries
        .find { it.themeMode == settings.value?.themeMode }
        ?.takeIf { supportsSystemTheme || it != ThemeOption.FOLLOW_SYSTEM }
        ?: fallback

    LayoutSettingsScreen(
        uiState = LayoutSettingsUiState(
            selectedThemeLabel = stringResource(selected.label),
            selectedOptionIndex = selected.ordinal,
            themeOptions = stringArrayResource(
                if (supportsSystemTheme) R.array.theme_options_android_10_plus else R.array.theme_options
            ).toList()
        ),
        onThemeOptionSelected = { index ->
            val option = ThemeOption.entries[index]
            // Saved first: the new night mode restarts the activity, which reads the settings again.
            if (settings.update { it.copy(themeMode = option.themeMode) } != null) {
                AppCompatDelegate.setDefaultNightMode(option.nightMode)
            }
        }
    )
}
