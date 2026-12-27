package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantDialogContent
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsRadioOptionRow

/** Asks whether a prayer follows the sun or stays at one time. [onFixedClick] then asks for it. */
@Composable
internal fun PrayerTimeDialog(
    prayerName: String,
    prayer: PrayerSetupTime,
    showSunsetWarning: Boolean,
    onCalculatedClick: () -> Unit,
    onFixedClick: () -> Unit,
    onDismiss: () -> Unit
) {
    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        SunnahAssistantDialogContent(title = prayerName, onNegativeClick = onDismiss) {
            SettingsRadioOptionRow(
                label = withTime(stringResource(R.string.calculated_time), prayer.calculatedTime),
                description = stringResource(R.string.calculated_time_description),
                selected = prayer.fixedTime == null,
                onClick = onCalculatedClick
            )
            SettingsRadioOptionRow(
                label = withTime(stringResource(R.string.fixed_time), prayer.fixedTime),
                description = stringResource(R.string.fixed_time_description),
                selected = prayer.fixedTime != null,
                onClick = onFixedClick
            )
            if (showSunsetWarning) {
                Text(
                    text = stringResource(R.string.fixed_maghrib_warning),
                    style = MaterialTheme.typography.body2,
                    color = MaterialTheme.extendedColors.textSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun withTime(option: String, time: String?): String =
    if (time == null) option else stringResource(R.string.time_option_with_time, option, time)
