package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.RepeatingToDoDeletion
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsRadioOptionRow

@Composable
fun DeleteToDoDialog(
    dateFormatted: String,
    showFutureRepetitions: Boolean,
    onDelete: (RepeatingToDoDeletion) -> Unit,
    onDismiss: () -> Unit
) {
    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        SunnahAssistantDialogContent(
            title = stringResource(R.string.delete_repetitive_to_do),
            positiveButtonText = null,
            negativeButtonText = stringResource(R.string.cancel),
            onNegativeClick = onDismiss
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsRadioOptionRow(
                    label = stringResource(R.string.delete_only_this_date, dateFormatted),
                    selected = false,
                    onClick = { onDelete(RepeatingToDoDeletion.ONLY_THIS_DATE) }
                )
                if (showFutureRepetitions) {
                    Spacer(modifier = Modifier.height(4.dp))
                    SettingsRadioOptionRow(
                        label = stringResource(R.string.delete_future_repetitions, dateFormatted),
                        selected = false,
                        onClick = { onDelete(RepeatingToDoDeletion.FUTURE_REPETITIONS) }
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                SettingsRadioOptionRow(
                    label = stringResource(R.string.delete_all),
                    selected = false,
                    onClick = { onDelete(RepeatingToDoDeletion.ALL) }
                )
            }
        }
    }
}
