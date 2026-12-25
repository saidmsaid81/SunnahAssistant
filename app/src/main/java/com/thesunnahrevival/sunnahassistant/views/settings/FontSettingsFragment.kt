package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class FontSettingsFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by mainActivityViewModel.getSettings().observeAsState()
                LaunchedEffect(settings) {
                    if (settings != null) {
                        mainActivityViewModel.settingsValue = settings
                    }
                }

                SunnahAssistantTheme {
                    FontSettingsScreen(
                        uiState = FontSettingsUiState(
                            arabicTextFontSize = settings?.arabicTextFontSize ?: ARABIC_FONT_SIZE_DEFAULT,
                            translationTextFontSize = settings?.translationTextFontSize ?: TRANSLATION_FONT_SIZE_DEFAULT,
                            footnoteTextFontSize = settings?.footnoteTextFontSize ?: FOOTNOTE_FONT_SIZE_DEFAULT
                        ),
                        onArabicFontSizeChange = { newSize ->
                            val latest = settings ?: mainActivityViewModel.settingsValue
                                ?: return@FontSettingsScreen
                            val updated = latest.copy(arabicTextFontSize = newSize)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        },
                        onTranslationFontSizeChange = { newSize ->
                            val latest = settings ?: mainActivityViewModel.settingsValue
                                ?: return@FontSettingsScreen
                            val updated = latest.copy(translationTextFontSize = newSize)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        },
                        onFootnoteFontSizeChange = { newSize ->
                            val latest = settings ?: mainActivityViewModel.settingsValue
                                ?: return@FontSettingsScreen
                            val updated = latest.copy(footnoteTextFontSize = newSize)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        },
                        onResetToDefaults = {
                            val latest = settings ?: mainActivityViewModel.settingsValue
                                ?: return@FontSettingsScreen
                            val updated = latest.copy(
                                arabicTextFontSize = ARABIC_FONT_SIZE_DEFAULT,
                                translationTextFontSize = TRANSLATION_FONT_SIZE_DEFAULT,
                                footnoteTextFontSize = FOOTNOTE_FONT_SIZE_DEFAULT
                            )
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        }
                    )
                }
            }
        }
    }
}