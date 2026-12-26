package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState

@Composable
fun FontSettingsRoute(mainViewModel: SunnahAssistantViewModel) {
    val settings = rememberSettingsState(mainViewModel)

    FontSettingsScreen(
        uiState = FontSettingsUiState(
            arabicTextFontSize = settings.value?.arabicTextFontSize ?: ARABIC_FONT_SIZE_DEFAULT,
            translationTextFontSize = settings.value?.translationTextFontSize
                ?: TRANSLATION_FONT_SIZE_DEFAULT,
            footnoteTextFontSize = settings.value?.footnoteTextFontSize ?: FOOTNOTE_FONT_SIZE_DEFAULT
        ),
        onArabicFontSizeChange = { size -> settings.update { it.copy(arabicTextFontSize = size) } },
        onTranslationFontSizeChange = { size ->
            settings.update { it.copy(translationTextFontSize = size) }
        },
        onFootnoteFontSizeChange = { size ->
            settings.update { it.copy(footnoteTextFontSize = size) }
        },
        onResetToDefaults = {
            settings.update {
                it.copy(
                    arabicTextFontSize = ARABIC_FONT_SIZE_DEFAULT,
                    translationTextFontSize = TRANSLATION_FONT_SIZE_DEFAULT,
                    footnoteTextFontSize = FOOTNOTE_FONT_SIZE_DEFAULT
                )
            }
        }
    )
}
