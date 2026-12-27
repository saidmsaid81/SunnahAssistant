package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterLocationDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterOffsetDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.TimePickerDialog
import kotlinx.datetime.LocalTime

/** [NOTIFICATION_TONE] is shown by [PrayerTimeSettingsScreen], the others by [PrayerTimeSettingsDialogs]. */
enum class PrayerTimeSettingsDialog { LOCATION, CUSTOM_TIME, CUSTOM_OFFSET, DND_PERMISSION, NOTIFICATION_TONE }

/** [customTime] and [offsetInMinutes] belong to the prayer whose dialog is open. */
@Immutable
data class PrayerTimeSettingsDialogsUiState(
    val openDialog: PrayerTimeSettingsDialog?,
    val savedLocation: String,
    val isUpdatingLocation: Boolean,
    val locationError: String?,
    val customTime: LocalTime,
    val offsetInMinutes: Int
)

@Composable
fun PrayerTimeSettingsDialogs(
    uiState: PrayerTimeSettingsDialogsUiState,
    onLocationInputChange: () -> Unit,
    onSaveLocation: (String) -> Unit,
    onCustomTimeSelected: (LocalTime) -> Unit,
    onOffsetSelected: (Int) -> Unit,
    onOpenDndSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    when (uiState.openDialog) {
        PrayerTimeSettingsDialog.LOCATION -> EnterLocationDialog(
            initialLocation = uiState.savedLocation,
            isUpdating = uiState.isUpdatingLocation,
            errorMessage = uiState.locationError,
            onLocationInputChange = onLocationInputChange,
            onSave = onSaveLocation,
            onDismiss = onDismiss
        )
        PrayerTimeSettingsDialog.CUSTOM_TIME -> TimePickerDialog(
            initialTime = uiState.customTime,
            onConfirm = onCustomTimeSelected,
            onDismiss = onDismiss
        )
        PrayerTimeSettingsDialog.CUSTOM_OFFSET -> EnterOffsetDialog(
            initialOffset = uiState.offsetInMinutes,
            onSave = onOffsetSelected,
            onDismiss = onDismiss
        )
        PrayerTimeSettingsDialog.DND_PERMISSION -> SunnahAssistantAlertDialog(
            title = stringResource(R.string.dnd_dialog_title),
            message = stringResource(R.string.dnd_message),
            confirmText = stringResource(R.string.go_to_settings),
            onConfirm = onOpenDndSettings,
            onDismiss = onDismiss
        )
        PrayerTimeSettingsDialog.NOTIFICATION_TONE, null -> Unit
    }
}
