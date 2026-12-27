package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel

@Composable
fun FontSettingsRoute(settingsViewModel: SettingsViewModel) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

    FontSettingsScreen(
        uiState = FontSettingsUiState(
            arabicTextFontSize = settings?.arabicTextFontSize ?: ARABIC_FONT_SIZE_DEFAULT,
            translationTextFontSize = settings?.translationTextFontSize
                ?: TRANSLATION_FONT_SIZE_DEFAULT,
            footnoteTextFontSize = settings?.footnoteTextFontSize ?: FOOTNOTE_FONT_SIZE_DEFAULT
        ),
        onArabicFontSizeChange = { size -> settingsViewModel.update { it.copy(arabicTextFontSize = size) } },
        onTranslationFontSizeChange = { size ->
            settingsViewModel.update { it.copy(translationTextFontSize = size) }
        },
        onFootnoteFontSizeChange = { size ->
            settingsViewModel.update { it.copy(footnoteTextFontSize = size) }
        },
        onResetToDefaults = {
            settingsViewModel.update {
                it.copy(
                    arabicTextFontSize = ARABIC_FONT_SIZE_DEFAULT,
                    translationTextFontSize = TRANSLATION_FONT_SIZE_DEFAULT,
                    footnoteTextFontSize = FOOTNOTE_FONT_SIZE_DEFAULT
                )
            }
        }
    )
}
