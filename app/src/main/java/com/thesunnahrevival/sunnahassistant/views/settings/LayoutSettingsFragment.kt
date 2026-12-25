package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class LayoutSettingsFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        val supportsSystemTheme = Build.VERSION.SDK_INT > Build.VERSION_CODES.P
        val themeOptions = resources.getStringArray(
            if (supportsSystemTheme) {
                R.array.theme_options_android_10_plus
            } else {
                R.array.theme_options
            }
        ).toList()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by mainActivityViewModel.getSettings().observeAsState()
                LaunchedEffect(settings) {
                    if (settings != null) {
                        mainActivityViewModel.settingsValue = settings
                    }
                }

                val currentThemeMode = settings?.themeMode ?: AppSettings.THEME_MODE_FOLLOW_SYSTEM

                SunnahAssistantTheme {
                    LayoutSettingsScreen(
                        uiState = LayoutSettingsUiState(
                            selectedThemeLabel = getThemeLabel(currentThemeMode, supportsSystemTheme),
                            selectedOptionIndex = getSelectedOptionIndex(currentThemeMode, supportsSystemTheme),
                            themeOptions = themeOptions
                        ),
                        onThemeOptionSelected = { index ->
                            val currentSettings = settings ?: mainActivityViewModel.settingsValue ?: return@LayoutSettingsScreen
                            val (newMode, nightMode) = if (supportsSystemTheme) {
                                when (index) {
                                    0 -> AppSettings.THEME_MODE_LIGHT to AppCompatDelegate.MODE_NIGHT_NO
                                    1 -> AppSettings.THEME_MODE_DARK to AppCompatDelegate.MODE_NIGHT_YES
                                    else -> AppSettings.THEME_MODE_FOLLOW_SYSTEM to AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                                }
                            } else {
                                if (index == 0) {
                                    AppSettings.THEME_MODE_LIGHT to AppCompatDelegate.MODE_NIGHT_NO
                                } else {
                                    AppSettings.THEME_MODE_DARK to AppCompatDelegate.MODE_NIGHT_YES
                                }
                            }
                            AppCompatDelegate.setDefaultNightMode(nightMode)
                            val updated = currentSettings.copy(themeMode = newMode)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        }
                    )
                }
            }
        }
    }

    private fun getSelectedOptionIndex(themeMode: Int, supportsSystemTheme: Boolean): Int {
        return if (supportsSystemTheme) {
            when (themeMode) {
                AppSettings.THEME_MODE_LIGHT -> 0
                AppSettings.THEME_MODE_DARK -> 1
                else -> 2
            }
        } else {
            if (themeMode == AppSettings.THEME_MODE_DARK) 1 else 0
        }
    }

    private fun getThemeLabel(themeMode: Int, supportsSystemTheme: Boolean): String {
        return if (supportsSystemTheme) {
            when (themeMode) {
                AppSettings.THEME_MODE_LIGHT -> getString(R.string.light_theme)
                AppSettings.THEME_MODE_DARK -> getString(R.string.dark_theme)
                else -> getString(R.string.theme_in_android_10_follows_system_settings)
            }
        } else {
            when (themeMode) {
                AppSettings.THEME_MODE_DARK -> getString(R.string.dark_theme)
                else -> getString(R.string.light_theme)
            }
        }
    }
}
