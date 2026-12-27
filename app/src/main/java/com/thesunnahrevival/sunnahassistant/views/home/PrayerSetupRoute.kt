package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.data.model.entity.CalculationMethod
import com.thesunnahrevival.sunnahassistant.data.model.entity.Madhab
import com.thesunnahrevival.sunnahassistant.utilities.formatTime
import com.thesunnahrevival.sunnahassistant.viewmodels.LocationUpdate
import com.thesunnahrevival.sunnahassistant.viewmodels.PrayerTimeSettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterLocationDialog
import com.thesunnahrevival.sunnahassistant.views.settings.getMessage

/**
 * The short way to turn on prayer alerts. Prayer Time Settings has the other options.
 * [onRequestNotificationPermission] must outlive this screen, which closes at the same moment.
 */
@Composable
fun PrayerSetupRoute(
    viewModel: PrayerTimeSettingsViewModel,
    onRequestNotificationPermission: () -> Unit,
    onPrayerAlertsTurnedOn: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val locationUpdate by viewModel.locationUpdate.collectAsState()
    var isCityDialogOpen by rememberSaveable { mutableStateOf(false) }

    fun closeCityDialog() {
        isCityDialogOpen = false
        viewModel.resetLocationUpdate()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.updatePrayerTimes() }

    LaunchedEffect(locationUpdate) {
        if (locationUpdate is LocationUpdate.Saved) closeCityDialog()
    }

    PrayerSetupScreen(
        uiState = remember(settings, context) {
            val city = settings?.formattedAddress?.takeIf { it.isNotBlank() }
            PrayerSetupUiState(
                city = city,
                prayerTimes = settings?.takeIf { city != null }
                    ?.let(viewModel::getTodaysPrayerTimes)
                    .orEmpty()
                    .map { formatTime(context, it) },
                calculationMethodIndex = settings?.calculationMethod?.ordinal ?: 0,
                asrMethodIndex = settings?.asrCalculationMethod?.ordinal ?: 0
            )
        },
        onCityClick = { isCityDialogOpen = true },
        onCalculationMethodSelected = { index ->
            viewModel.updateSettings { it.copy(calculationMethod = CalculationMethod.entries[index]) }
        },
        onAsrMethodSelected = { index ->
            viewModel.updateSettings { it.copy(asrCalculationMethod = Madhab.entries[index]) }
        },
        onTurnOnClick = {
            if (viewModel.turnOnPrayerAlerts()) {
                onRequestNotificationPermission()
                onPrayerAlertsTurnedOn()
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
}
