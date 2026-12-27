package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

data class NotificationSettingsUiState(
    val notificationToneLabel: String,
    val isVibrate: Boolean,
    val vibrationOptions: List<String>,
    val showImportance: Boolean,
    val selectedPriorityIndex: Int,
    val priorityOptions: List<String>,
    val useReliableAlarms: Boolean
)

@Composable
fun NotificationSettingsScreen(
    uiState: NotificationSettingsUiState,
    onNotificationToneClick: () -> Unit,
    onVibrationOptionSelected: (Int) -> Unit,
    onPriorityOptionSelected: (Int) -> Unit,
    onUseReliableAlarmsChange: (Boolean) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val selectedVibrationIndex = if (uiState.isVibrate) 0 else 1
    val selectedVibrationLabel = uiState.vibrationOptions.getOrElse(selectedVibrationIndex) {
        if (uiState.isVibrate) stringResource(R.string.on) else stringResource(R.string.off)
    }
    val selectedPriorityLabel = uiState.priorityOptions.getOrElse(uiState.selectedPriorityIndex) { "" }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            SettingsSectionHeader(title = stringResource(R.string.notification_settings))

            SettingsClickableRow(
                title = stringResource(R.string.notification_tone),
                value = uiState.notificationToneLabel,
                onClick = onNotificationToneClick
            )

            SettingsDropdownRow(
                title = stringResource(R.string.vibrate),
                selectedValue = selectedVibrationLabel,
                options = uiState.vibrationOptions,
                selectedIndex = selectedVibrationIndex,
                onOptionSelected = onVibrationOptionSelected
            )

            if (uiState.showImportance) {
                SettingsDropdownRow(
                    title = stringResource(R.string.importance),
                    selectedValue = selectedPriorityLabel,
                    options = uiState.priorityOptions,
                    selectedIndex = uiState.selectedPriorityIndex,
                    onOptionSelected = onPriorityOptionSelected
                )
            }

            SettingsSwitchRow(
                title = stringResource(R.string.use_reliable_alarms_for_notifications),
                checked = uiState.useReliableAlarms,
                onCheckedChange = onUseReliableAlarmsChange
            )

            Spacer(modifier = Modifier.height(4.dp))

            SettingsInfoNote(
                text = stringResource(
                    R.string.enabling_reliable_alarms_will_add_a_clock_icon_on_the_status_bar_when_to_dos_are_scheduled
                ),
                icon = Icons.Outlined.Schedule
            )
        }
    }
}
