package com.thesunnahrevival.sunnahassistant.views.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.CalculationMethod
import com.thesunnahrevival.sunnahassistant.data.model.entity.Madhab
import com.thesunnahrevival.sunnahassistant.utilities.formatTime
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.timeNow
import com.thesunnahrevival.sunnahassistant.viewmodels.LocationUpdate
import com.thesunnahrevival.sunnahassistant.viewmodels.PrayerTimeSettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterLocationDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.TimePickerDialog
import com.thesunnahrevival.sunnahassistant.views.settings.getMessage
import com.thesunnahrevival.sunnahassistant.views.settings.PRAYER_COUNT
import com.thesunnahrevival.sunnahassistant.views.settings.getPrayerCustomTime
import com.thesunnahrevival.sunnahassistant.views.settings.withPrayerCustomTime
import kotlinx.datetime.LocalTime

private const val MAGHRIB_POSITION = 3

/**
 * The short way to turn on prayer alerts. Prayer Time Settings has the other options.
 * [onRequestNotificationPermission] must outlive this screen, which closes at the same moment.
 */
@Composable
fun PrayerSetupRoute(
    viewModel: PrayerTimeSettingsViewModel,
    onRequestNotificationPermission: () -> Unit,
    onOpenHabits: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val locationUpdate by viewModel.locationUpdate.collectAsState()
    val hasHabitsToAdd by viewModel.hasHabitsToAdd.collectAsStateWithLifecycle()
    var isCityDialogOpen by rememberSaveable { mutableStateOf(false) }
    var editedPrayerIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    fun closeCityDialog() {
        isCityDialogOpen = false
        viewModel.resetLocationUpdate()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.updatePrayerTimes() }

    LaunchedEffect(locationUpdate) {
        if (locationUpdate is LocationUpdate.Saved) closeCityDialog()
    }

    val uiState = remember(settings, context) {
        val savedSettings = settings ?: return@remember PrayerSetupUiState()
        val city = savedSettings.formattedAddress?.takeIf { it.isNotBlank() }
        PrayerSetupUiState(
            city = city,
            prayers = if (city == null) {
                emptyList()
            } else {
                getPrayers(context, savedSettings, viewModel.getTodaysAdhanTimes(savedSettings))
            },
            calculationMethodIndex = savedSettings.calculationMethod.ordinal,
            asrMethodIndex = savedSettings.asrCalculationMethod.ordinal
        )
    }
    PrayerSetupScreen(
        uiState = uiState,
        onCityClick = { isCityDialogOpen = true },
        onCalculationMethodSelected = { index ->
            viewModel.updateSettings { it.copy(calculationMethod = CalculationMethod.entries[index]) }
        },
        onAsrMethodSelected = { index ->
            viewModel.updateSettings { it.copy(asrCalculationMethod = Madhab.entries[index]) }
        },
        onPrayerClick = { index -> editedPrayerIndex = index },
        onTurnOnClick = {
            if (viewModel.turnOnPrayerAlerts()) {
                onRequestNotificationPermission()
                if (hasHabitsToAdd) onOpenHabits() else onClose()
            }
        },
        onNotNowClick = onClose
    )
    if (isCityDialogOpen) {
        EnterLocationDialog(
            initialLocation = settings?.formattedAddress.orEmpty(),
            isUpdating = locationUpdate is LocationUpdate.InProgress,
            errorMessage = (locationUpdate as? LocationUpdate.Failed)?.reason?.getMessage(context),
            onLocationInputChange = {
                if (locationUpdate is LocationUpdate.Failed) viewModel.resetLocationUpdate()
            },
            onSave = viewModel::updateLocation,
            onDismiss = ::closeCityDialog
        )
    }
    val index = editedPrayerIndex
    val editedPrayer = index?.let(uiState.prayers::getOrNull)
    if (editedPrayer != null) {
        PrayerTimeDialogs(
            prayerIndex = index,
            prayer = editedPrayer,
            initialTime = settings?.let { savedSettings ->
                savedSettings.getPrayerCustomTime(index)
                    ?: viewModel.getTodaysAdhanTimes(savedSettings)?.getPrayerTimes()?.getOrNull(index)
            },
            onTimeSelected = { time ->
                editedPrayerIndex = null
                viewModel.updateSettings { it.withPrayerCustomTime(index, time) }
            },
            onDismiss = { editedPrayerIndex = null }
        )
    }
}

/** First the choice, and then the clock if the time is to be fixed. Null is the calculated time. */
@Composable
private fun PrayerTimeDialogs(
    prayerIndex: Int,
    prayer: PrayerSetupTime,
    initialTime: LocalTime?,
    onTimeSelected: (LocalTime?) -> Unit,
    onDismiss: () -> Unit
) {
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    if (isPickingTime) {
        TimePickerDialog(
            initialTime = initialTime ?: timeNow(),
            onConfirm = onTimeSelected,
            onDismiss = onDismiss
        )
    } else {
        PrayerTimeDialog(
            prayerName = stringArrayResource(R.array.prayer_short_names)[prayerIndex],
            prayer = prayer,
            showSunsetWarning = prayerIndex == MAGHRIB_POSITION,
            onCalculatedClick = { onTimeSelected(null) },
            onFixedClick = { isPickingTime = true },
            onDismiss = onDismiss
        )
    }
}

private fun getPrayers(
    context: Context,
    settings: AppSettings,
    adhanTimes: AdhanTimes?
): List<PrayerSetupTime> = List(PRAYER_COUNT) { index ->
    PrayerSetupTime(
        calculatedTime = adhanTimes?.adhanAtMillis?.getOrNull(index)
            ?.let { formatTimeInMilliseconds(context, it) },
        fixedTime = settings.getPrayerCustomTime(index)?.let { formatTime(context, it) }
    )
}
