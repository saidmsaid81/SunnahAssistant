package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Composable
fun SnoozeOptionsDialog(
    options: List<String>,
    onOptionClick: (Int) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    SunnahAssistantDialogContent(
        title = stringResource(R.string.snooze_for),
        positiveButtonText = null,
        negativeButtonText = stringResource(R.string.cancel),
        onNegativeClick = onCancel,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOptionClick(index) }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.body1,
                        color = extendedColors.textPrimary,
                        fontSize = 15.sp
                    )
                }
                if (index < options.lastIndex) {
                    Divider(color = extendedColors.divider, thickness = 0.5.dp)
                }
            }
        }
    }
}
