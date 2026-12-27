package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Immutable
data class PrayerConfigUiModel(
    val index: Int,
    val prayerName: String,
    val isCustomTimeMode: Boolean,
    val customTime: String?,
    val notificationValueLabel: String,
    val selectedNotifyOptionIndex: Int
)

@Immutable
data class PrayerTimeSettingsUiState(
    val isAutomaticPrayerAlertsEnabled: Boolean,
    val hasValidLocation: Boolean,
    val locationLabel: String,
    val calculationMethodOptions: List<String>,
    val selectedCalculationMethodIndex: Int,
    val asrMethodOptions: List<String>,
    val selectedAsrMethodIndex: Int,
    val highLatitudeOptions: List<String>,
    val selectedHighLatitudeIndex: Int,
    val prayerNotificationToneLabel: String,
    val timeModeOptions: List<String>,
    val notifyOptions: List<String>,
    val prayers: List<PrayerConfigUiModel>,
    val showDoNotDisturb: Boolean,
    val doNotDisturbValueLabel: String,
    val doNotDisturbOptions: List<String>,
    val selectedDoNotDisturbIndex: Int,
    val isDndPolicyGranted: Boolean
)

@Composable
fun PrayerTimeSettingsScreen(
    uiState: PrayerTimeSettingsUiState,
    onAutomaticPrayerAlertsToggle: (Boolean) -> Unit,
    onLocationClick: () -> Unit,
    onCalculationMethodSelected: (Int) -> Unit,
    onAsrMethodSelected: (Int) -> Unit,
    onHighLatitudeMethodSelected: (Int) -> Unit,
    onNotificationToneClick: () -> Unit,
    onPrayerTimeModeSelected: (prayerIndex: Int, optionIndex: Int) -> Unit,
    onPrayerCustomTimeClick: (prayerIndex: Int) -> Unit,
    onPrayerNotifyOptionSelected: (prayerIndex: Int, optionIndex: Int) -> Unit,
    onDoNotDisturbSelected: (Int) -> Unit,
    onRequestDndPermission: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val selectedCalculationLabel =
        uiState.calculationMethodOptions.getOrElse(uiState.selectedCalculationMethodIndex) { "" }
    val selectedAsrLabel =
        uiState.asrMethodOptions.getOrElse(uiState.selectedAsrMethodIndex) { "" }
    val selectedHighLatitudeLabel =
        uiState.highLatitudeOptions.getOrElse(uiState.selectedHighLatitudeIndex) { "" }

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
            SettingsSectionHeader(title = stringResource(R.string.prayer_time_settings))

            SettingsSwitchRow(
                title = stringResource(R.string.add_prayer_time),
                checked = uiState.isAutomaticPrayerAlertsEnabled,
                onCheckedChange = onAutomaticPrayerAlertsToggle
            )

            if (uiState.isAutomaticPrayerAlertsEnabled) {
                SettingsClickableRow(
                    title = stringResource(R.string.enter_city_town_name),
                    value = uiState.locationLabel,
                    onClick = onLocationClick
                )

                SettingsDropdownRow(
                    title = stringResource(R.string.prayer_time_calculation_method),
                    selectedValue = selectedCalculationLabel,
                    options = uiState.calculationMethodOptions,
                    selectedIndex = uiState.selectedCalculationMethodIndex,
                    onOptionSelected = onCalculationMethodSelected
                )

                SettingsDropdownRow(
                    title = stringResource(R.string.asr_juristic_method),
                    selectedValue = selectedAsrLabel,
                    options = uiState.asrMethodOptions,
                    selectedIndex = uiState.selectedAsrMethodIndex,
                    onOptionSelected = onAsrMethodSelected
                )

                SettingsDropdownRow(
                    title = stringResource(R.string.higher_latitude_adjustment_method),
                    selectedValue = selectedHighLatitudeLabel,
                    options = uiState.highLatitudeOptions,
                    selectedIndex = uiState.selectedHighLatitudeIndex,
                    onOptionSelected = onHighLatitudeMethodSelected
                )
            }

            if (uiState.isAutomaticPrayerAlertsEnabled && uiState.hasValidLocation) {
                Spacer(modifier = Modifier.height(16.dp))

                SettingsSectionHeader(
                    title = stringResource(R.string.prayer_times_notification_settings)
                )

                SettingsClickableRow(
                    title = stringResource(R.string.notification_tone),
                    value = uiState.prayerNotificationToneLabel,
                    onClick = onNotificationToneClick
                )

                SettingsInfoNote(
                    text = stringResource(R.string.prayer_time_changes_disclaimer)
                )

                uiState.prayers.forEach { prayer ->
                    PrayerConfigSection(
                        prayer = prayer,
                        timeModeOptions = uiState.timeModeOptions,
                        notifyOptions = uiState.notifyOptions,
                        onTimeModeSelected = { optionIndex ->
                            onPrayerTimeModeSelected(prayer.index, optionIndex)
                        },
                        onCustomTimeClick = { onPrayerCustomTimeClick(prayer.index) },
                        onNotifyOptionSelected = { optionIndex ->
                            onPrayerNotifyOptionSelected(prayer.index, optionIndex)
                        }
                    )
                }
            }

            if (uiState.showDoNotDisturb) {
                Spacer(modifier = Modifier.height(16.dp))

                SettingsSectionHeader(title = stringResource(R.string.do_not_disturb_settings))

                if (uiState.isDndPolicyGranted) {
                    SettingsDropdownRow(
                        title = stringResource(R.string.set_phone_to_do_not_disturb_mode_for),
                        selectedValue = uiState.doNotDisturbValueLabel,
                        options = uiState.doNotDisturbOptions,
                        selectedIndex = uiState.selectedDoNotDisturbIndex,
                        onOptionSelected = onDoNotDisturbSelected
                    )
                } else {
                    SettingsClickableRow(
                        title = stringResource(R.string.set_phone_to_do_not_disturb_mode_for),
                        value = uiState.doNotDisturbValueLabel,
                        onClick = onRequestDndPermission
                    )
                }

                SettingsInfoNote(
                    text = stringResource(
                        R.string.use_this_option_to_set_phone_to_do_not_disturb_mode_silent_mode_after_a_prayer_time_reminder_is_triggered
                    )
                )
            }
        }
    }
}

@Composable
private fun PrayerConfigSection(
    prayer: PrayerConfigUiModel,
    timeModeOptions: List<String>,
    notifyOptions: List<String>,
    onTimeModeSelected: (Int) -> Unit,
    onCustomTimeClick: () -> Unit,
    onNotifyOptionSelected: (Int) -> Unit
) {
    val selectedTimeModeIndex = if (prayer.isCustomTimeMode) 1 else 0
    val selectedTimeModeLabel = timeModeOptions.getOrElse(selectedTimeModeIndex) { "" }

    Spacer(modifier = Modifier.height(12.dp))
    SettingsSectionHeader(title = prayer.prayerName)

    SettingsDropdownRow(
        title = stringResource(R.string.prayer_time_mode),
        selectedValue = selectedTimeModeLabel,
        options = timeModeOptions,
        selectedIndex = selectedTimeModeIndex,
        onOptionSelected = onTimeModeSelected
    )

    if (prayer.customTime != null) {
        SettingsClickableRow(
            title = stringResource(R.string.fixed_time),
            value = prayer.customTime,
            onClick = onCustomTimeClick
        )
    }

    SettingsDropdownRow(
        title = stringResource(R.string.change_prayer_time_offset_by, prayer.prayerName),
        selectedValue = prayer.notificationValueLabel,
        options = notifyOptions,
        selectedIndex = prayer.selectedNotifyOptionIndex,
        onOptionSelected = onNotifyOptionSelected
    )
}
