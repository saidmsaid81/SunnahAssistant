package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsRadioOptionRow

/** Asks for the language of the app. Null follows the phone. */
@Composable
fun LanguageDialog(chosenLanguage: AppLanguage?, onSelect: (AppLanguage?) -> Unit, onDismiss: () -> Unit) {
    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        SunnahAssistantDialogContent(
            title = stringResource(R.string.app_language),
            onNegativeClick = onDismiss
        ) {
            Column(modifier = Modifier.selectableGroup()) {
                (listOf(null) + AppLanguage.entries).forEach { language ->
                    SettingsRadioOptionRow(
                        label = getLanguageLabel(language),
                        selected = language == chosenLanguage,
                        onClick = { onSelect(language) }
                    )
                }
            }
        }
    }
}

@Composable
fun getLanguageLabel(language: AppLanguage?): String =
    language?.displayName ?: stringResource(R.string.same_as_phone)
