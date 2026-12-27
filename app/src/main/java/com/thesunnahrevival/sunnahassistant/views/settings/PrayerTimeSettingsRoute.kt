package com.thesunnahrevival.sunnahassistant.views.settings

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationSearchResult
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationSearchResult.Failure
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORT_EMAIL
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.updatePrayerNotificationChannel
import com.thesunnahrevival.sunnahassistant.utilities.areNotificationsAllowed
import com.thesunnahrevival.sunnahassistant.viewmodels.LocationUpdate
import com.thesunnahrevival.sunnahassistant.viewmodels.PrayerTimeSettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.openLinkOutsideApp
import com.thesunnahrevival.sunnahassistant.views.utilities.CUSTOM_OFFSET_OPTION
import java.time.LocalTime
import java.util.Date

private const val ONE_DAY_MILLIS = 86_400_000L
private const val ADHAN_AUDIO_CREDIT_URL =
    "https://archive.org/details/azaan-of-world-mosques-english"

@Composable
fun PrayerTimeSettingsRoute(
    mainViewModel: SunnahAssistantViewModel,
    viewModel: PrayerTimeSettingsViewModel,
    onNotificationsAllowed: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val locationUpdate by viewModel.locationUpdate.collectAsState()
    val adhanPreview = rememberAdhanPreviewPlayer()
    val isDndPolicyGranted = rememberIsDndPolicyGranted()
    var openDialog by rememberSaveable { mutableStateOf<PrayerTimeSettingsDialog?>(null) }
    var dialogPrayerIndex by rememberSaveable { mutableIntStateOf(0) }
    // Prayer alerts were turned on without a location, so they wait until one is saved.
    var isActivationPending by rememberSaveable { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) onNotificationsAllowed()
    }

    fun setPrayerTone(tone: String) {
        viewModel.updateSettings { it.copy(prayerNotificationTone = tone) }
            ?.let { updatePrayerNotificationChannel(context, it) }
    }

    fun openPrayerDialog(dialog: PrayerTimeSettingsDialog, prayerIndex: Int) {
        dialogPrayerIndex = prayerIndex
        openDialog = dialog
    }

    fun activatePrayerAlerts() {
        val yesterday = Date(System.currentTimeMillis() - ONE_DAY_MILLIS)
        val updated = viewModel.updateSettings {
            it.copy(isAutomaticPrayerAlertsEnabled = true, generatePrayerToDosAfter = yesterday)
        } ?: return
        mainViewModel.createAutomaticSunnahToDos(updated)
        if (!areNotificationsAllowed(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mainViewModel.incrementNotificationPermissionRequestsCount()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val ringtonePicker = rememberLauncherForActivityResult(PickRingtone()) { picked ->
        if (picked != null) setPrayerTone(picked.uri?.toString().orEmpty())
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.updatePrayerTimes()
    }

    LaunchedEffect(locationUpdate) {
        if (locationUpdate !is LocationUpdate.Saved) return@LaunchedEffect
        openDialog = null
        viewModel.resetLocationUpdate()
        Toast.makeText(context, R.string.location_updated_successfully, Toast.LENGTH_LONG).show()
        if (isActivationPending) {
            isActivationPending = false
            activatePrayerAlerts()
        }
    }

    val mapper = remember(context) { PrayerTimeSettingsMapper(context.resources) }
    val toneLabel = getPrayerToneLabel(settings)
    val showToneDialog = openDialog == PrayerTimeSettingsDialog.NOTIFICATION_TONE
    val uiState = remember(mapper, settings, toneLabel, isDndPolicyGranted, showToneDialog) {
        mapper.toUiState(settings, toneLabel, isDndPolicyGranted, showToneDialog)
    }

    PrayerTimeSettingsScreen(
        uiState = uiState,
        onAutomaticPrayerAlertsToggle = { isChecked ->
            when {
                !isChecked -> viewModel.updateSettings { it.copy(isAutomaticPrayerAlertsEnabled = false) }
                uiState.hasValidLocation -> activatePrayerAlerts()
                else -> {
                    isActivationPending = true
                    openDialog = PrayerTimeSettingsDialog.LOCATION
                }
            }
        },
        onLocationClick = { openDialog = PrayerTimeSettingsDialog.LOCATION },
        onCalculationMethodSelected = { index ->
            viewModel.updateSettings { it.copy(calculationMethod = CalculationMethod.values()[index]) }
        },
        onAsrMethodSelected = { index ->
            viewModel.updateSettings { it.copy(asrCalculationMethod = Madhab.values()[index]) }
        },
        onHighLatitudeMethodSelected = { index ->
            viewModel.updateSettings { it.copy(latitudeAdjustmentMethod = index) }
        },
        onNotificationToneClick = { openDialog = PrayerTimeSettingsDialog.NOTIFICATION_TONE },
        onPreviewBuiltInTone = { index -> adhanPreview.play(AdhanTone.entries[index].rawRes) },
        onConfirmBuiltInTone = { index ->
            adhanPreview.stop()
            openDialog = null
            setPrayerTone(AdhanTone.entries[index].key)
        },
        onPickPhoneRingtone = {
            adhanPreview.stop()
            openDialog = null
            ringtonePicker.launch(settings?.prayerRingtoneUri)
        },
        onOpenAdhanAudioCredit = {
            adhanPreview.stop()
            runCatching { openLinkOutsideApp(context, ADHAN_AUDIO_CREDIT_URL) }
        },
        onDismissToneDialog = {
            adhanPreview.stop()
            openDialog = null
        },
        onPrayerTimeModeSelected = { prayerIndex, optionIndex ->
            if (optionIndex == AUTOMATIC_TIME_OPTION) {
                viewModel.updateSettings { it.withPrayerCustomTime(prayerIndex, null) }
            } else {
                openPrayerDialog(PrayerTimeSettingsDialog.CUSTOM_TIME, prayerIndex)
            }
        },
        onPrayerCustomTimeClick = { prayerIndex ->
            openPrayerDialog(PrayerTimeSettingsDialog.CUSTOM_TIME, prayerIndex)
        },
        onPrayerNotifyOptionSelected = { prayerIndex, optionIndex ->
            if (optionIndex == CUSTOM_OFFSET_OPTION) {
                openPrayerDialog(PrayerTimeSettingsDialog.CUSTOM_OFFSET, prayerIndex)
            } else {
                viewModel.updateSettings { it.withPrayerNotifyOption(prayerIndex, optionIndex) }
            }
        },
        onDoNotDisturbSelected = { index ->
            viewModel.updateSettings { it.copy(doNotDisturbMinutes = mapper.getDoNotDisturbMinutes(index)) }
        },
        onRequestDndPermission = { openDialog = PrayerTimeSettingsDialog.DND_PERMISSION }
    )
    PrayerTimeSettingsDialogs(
        uiState = PrayerTimeSettingsDialogsUiState(
            openDialog = openDialog,
            savedLocation = settings?.formattedAddress.orEmpty(),
            isUpdatingLocation = locationUpdate is LocationUpdate.InProgress,
            locationError = (locationUpdate as? LocationUpdate.Failed)?.reason?.getMessage(context),
            customTime = remember(settings, dialogPrayerIndex) {
                settings?.getPrayerCustomTime(dialogPrayerIndex) ?: LocalTime.now()
            },
            offsetInMinutes = settings?.prayerTimeOffsetsInMinutes
                ?.getOrNull(dialogPrayerIndex) ?: 0
        ),
        onLocationInputChange = {
            if (locationUpdate is LocationUpdate.Failed) viewModel.resetLocationUpdate()
        },
        onSaveLocation = viewModel::updateLocation,
        onCustomTimeSelected = { time ->
            openDialog = null
            val prayerIndex = dialogPrayerIndex
            viewModel.updateSettings { it.withPrayerCustomTime(prayerIndex, time) }
        },
        onOffsetSelected = { offsetInMinutes ->
            openDialog = null
            val prayerIndex = dialogPrayerIndex
            viewModel.updateSettings { it.withPrayerOffset(prayerIndex, offsetInMinutes) }
        },
        onOpenDndSettings = {
            openDialog = null
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        },
        onDismiss = {
            openDialog = null
            isActivationPending = false
            viewModel.resetLocationUpdate()
        }
    )
}

private fun LocationSearchResult.Failure.getMessage(context: Context): String = when (this) {
    Failure.EmptyAddress -> context.getString(R.string.location_cannot_be_empty)
    Failure.NoConnection -> context.getString(R.string.error_updating_location)
    Failure.NotFound -> context.getString(R.string.unavailable_location)
    Failure.SearchFailed -> context.getString(R.string.server_error_occured)
    Failure.RequestRefused -> context.getString(R.string.an_error_occurred, SUPPORT_EMAIL)
    Failure.AppOutdated -> context.getString(R.string.update_app)
    is Failure.TooManyRequests -> context.getString(
        R.string.too_many_requests,
        formatTimeInMilliseconds(context, retryTimeMillis),
        SUPPORT_EMAIL
    )
}

@Composable
private fun getPrayerToneLabel(settings: AppSettings?): String {
    val adhanTone = settings?.adhanTone
    return when {
        settings == null -> ""
        adhanTone != null -> stringResource(adhanTone.label)
        settings.prayerNotificationTone == "" -> stringResource(R.string.silent)
        else -> rememberRingtoneTitle(settings.prayerRingtoneUri)
    }
}

/** Checked again on every return to the app, because it is allowed in the phone's settings. */
@Composable
private fun rememberIsDndPolicyGranted(): Boolean {
    val context = LocalContext.current
    var isGranted by remember { mutableStateOf(isDndPolicyGranted(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isGranted = isDndPolicyGranted(context) }
    return isGranted
}

private fun isDndPolicyGranted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return manager.isNotificationPolicyAccessGranted
}
