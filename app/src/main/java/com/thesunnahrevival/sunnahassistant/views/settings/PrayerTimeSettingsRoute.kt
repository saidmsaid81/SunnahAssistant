package com.thesunnahrevival.sunnahassistant.views.settings

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.updatePrayerNotificationChannel
import com.thesunnahrevival.sunnahassistant.viewmodels.LocationUpdate
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.openLinkOutsideApp
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState
import java.time.LocalTime
import java.util.Date

private const val ONE_DAY_MILLIS = 86_400_000L
private const val ADHAN_AUDIO_CREDIT_URL =
    "https://archive.org/details/azaan-of-world-mosques-english"

@Composable
fun PrayerTimeSettingsRoute(
    mainViewModel: SunnahAssistantViewModel,
    onNotificationsAllowed: () -> Unit
) {
    val context = LocalContext.current
    val settings = rememberSettingsState(mainViewModel)
    val locationUpdate by mainViewModel.locationUpdate.collectAsState()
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

    fun updatePrayerSettings(change: (AppSettings) -> AppSettings): AppSettings? {
        mainViewModel.isPrayerSettingsUpdated = true
        return settings.update(change)
    }

    fun setPrayerTone(tone: String) {
        updatePrayerSettings { it.copy(prayerNotificationTone = tone) }
            ?.let { updatePrayerNotificationChannel(context, it) }
    }

    fun openPrayerDialog(dialog: PrayerTimeSettingsDialog, prayerIndex: Int) {
        dialogPrayerIndex = prayerIndex
        openDialog = dialog
    }

    fun activatePrayerAlerts() {
        val updated = updatePrayerSettings {
            it.copy(
                isAutomaticPrayerAlertsEnabled = true,
                generatePrayerToDosAfter = Date(System.currentTimeMillis() - ONE_DAY_MILLIS)
            )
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
        if (mainViewModel.isPrayerSettingsUpdated) {
            mainViewModel.isPrayerSettingsUpdated = false
            mainViewModel.updatePrayerTimesData()
        }
    }

    LaunchedEffect(locationUpdate) {
        if (locationUpdate !is LocationUpdate.Saved) return@LaunchedEffect
        openDialog = null
        mainViewModel.resetLocationUpdate()
        Toast.makeText(context, R.string.location_updated_successfully, Toast.LENGTH_LONG).show()
        if (isActivationPending) {
            isActivationPending = false
            activatePrayerAlerts()
        }
    }

    val mapper = remember(context) { PrayerTimeSettingsMapper(context.resources) }
    val toneLabel = getPrayerToneLabel(settings.value)
    val showToneDialog = openDialog == PrayerTimeSettingsDialog.NOTIFICATION_TONE
    val uiState = remember(mapper, settings.value, toneLabel, isDndPolicyGranted, showToneDialog) {
        mapper.toUiState(settings.value, toneLabel, isDndPolicyGranted, showToneDialog)
    }

    PrayerTimeSettingsScreen(
        uiState = uiState,
        onAutomaticPrayerAlertsToggle = { isChecked ->
            when {
                !isChecked -> updatePrayerSettings { it.copy(isAutomaticPrayerAlertsEnabled = false) }
                uiState.hasValidLocation -> activatePrayerAlerts()
                else -> {
                    isActivationPending = true
                    openDialog = PrayerTimeSettingsDialog.LOCATION
                }
            }
        },
        onLocationClick = { openDialog = PrayerTimeSettingsDialog.LOCATION },
        onCalculationMethodSelected = { index ->
            updatePrayerSettings { it.copy(calculationMethod = CalculationMethod.values()[index]) }
        },
        onAsrMethodSelected = { index ->
            updatePrayerSettings { it.copy(asrCalculationMethod = Madhab.values()[index]) }
        },
        onHighLatitudeMethodSelected = { index ->
            updatePrayerSettings { it.copy(latitudeAdjustmentMethod = index) }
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
            ringtonePicker.launch(settings.value?.prayerRingtoneUri)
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
                updatePrayerSettings { it.withPrayerCustomTime(prayerIndex, null) }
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
                updatePrayerSettings { it.withPrayerNotifyOption(prayerIndex, optionIndex) }
            }
        },
        onDoNotDisturbSelected = { index ->
            updatePrayerSettings { it.copy(doNotDisturbMinutes = mapper.getDoNotDisturbMinutes(index)) }
        },
        onRequestDndPermission = { openDialog = PrayerTimeSettingsDialog.DND_PERMISSION }
    )
    PrayerTimeSettingsDialogs(
        uiState = PrayerTimeSettingsDialogsUiState(
            openDialog = openDialog,
            savedLocation = settings.value?.formattedAddress.orEmpty(),
            locationUpdate = locationUpdate,
            customTime = remember(settings.value, dialogPrayerIndex) {
                settings.value?.getPrayerCustomTime(dialogPrayerIndex) ?: LocalTime.now()
            },
            offsetInMinutes = settings.value?.prayerTimeOffsetsInMinutes
                ?.getOrNull(dialogPrayerIndex) ?: 0
        ),
        onLocationInputChange = {
            if (locationUpdate is LocationUpdate.Failed) mainViewModel.resetLocationUpdate()
        },
        onSaveLocation = mainViewModel::updateLocation,
        onCustomTimeSelected = { time ->
            openDialog = null
            updatePrayerSettings { it.withPrayerCustomTime(dialogPrayerIndex, time) }
        },
        onOffsetSelected = { offsetInMinutes ->
            openDialog = null
            updatePrayerSettings { it.withPrayerOffset(dialogPrayerIndex, offsetInMinutes) }
        },
        onOpenDndSettings = {
            openDialog = null
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        },
        onDismiss = {
            openDialog = null
            isActivationPending = false
            mainViewModel.resetLocationUpdate()
        }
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

private fun areNotificationsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
