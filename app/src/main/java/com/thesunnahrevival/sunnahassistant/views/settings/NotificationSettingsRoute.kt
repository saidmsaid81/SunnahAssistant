package com.thesunnahrevival.sunnahassistant.views.settings

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.updateNudgeNotificationChannel
import com.thesunnahrevival.sunnahassistant.utilities.updatePrayerNotificationChannel
import com.thesunnahrevival.sunnahassistant.utilities.updateToDoNotificationChannel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState

@Composable
fun NotificationSettingsRoute(mainViewModel: SunnahAssistantViewModel) {
    val context = LocalContext.current
    val settings = rememberSettingsState(mainViewModel)
    var areChannelsOutdated by remember { mutableStateOf(false) }

    fun updateChannelSettings(change: (AppSettings) -> AppSettings) {
        settings.update(change)
        areChannelsOutdated = true
    }

    val ringtonePicker = rememberLauncherForActivityResult(PickRingtone()) { picked ->
        if (picked != null) updateChannelSettings { it.copy(notificationToneUri = picked.uri) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        val currentSettings = mainViewModel.settingsValue
        if (areChannelsOutdated && currentSettings != null) {
            areChannelsOutdated = false
            updateNotificationChannels(context, currentSettings)
        }
    }

    NotificationSettingsScreen(
        uiState = NotificationSettingsUiState(
            notificationToneLabel = rememberRingtoneTitle(settings.value?.notificationToneUri),
            isVibrate = settings.value?.isVibrate ?: false,
            vibrationOptions = stringArrayResource(R.array.vibration_options).toList(),
            showImportance = Build.VERSION.SDK_INT > Build.VERSION_CODES.N,
            selectedPriorityIndex = getPriorityOptionIndex(settings.value?.priority),
            priorityOptions = stringArrayResource(R.array.priority_options).toList(),
            useReliableAlarms = settings.value?.useReliableAlarms ?: true
        ),
        onNotificationToneClick = {
            ringtonePicker.launch(mainViewModel.settingsValue?.notificationToneUri)
        },
        onVibrationOptionSelected = { index ->
            updateChannelSettings { it.copy(isVibrate = index == 0) }
        },
        onPriorityOptionSelected = { index ->
            updateChannelSettings { it.copy(priority = index + 1) }
        },
        onUseReliableAlarmsChange = { isChecked ->
            settings.update { it.copy(useReliableAlarms = isChecked) }
        }
    )
}

private fun getPriorityOptionIndex(priority: Int?): Int = when (priority) {
    NotificationManager.IMPORTANCE_MIN -> 0
    NotificationManager.IMPORTANCE_LOW -> 1
    NotificationManager.IMPORTANCE_HIGH -> 3
    else -> 2
}

private fun updateNotificationChannels(context: Context, settings: AppSettings) {
    updateToDoNotificationChannel(
        context,
        settings.notificationToneUri,
        settings.isVibrate,
        settings.priority
    )
    updateNudgeNotificationChannel(
        context,
        settings.notificationToneUri,
        settings.isVibrate,
        settings.priority
    )
    updatePrayerNotificationChannel(context, settings)
}
