package com.thesunnahrevival.sunnahassistant.views.settings

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.resolvePrayerNotificationToneUri
import com.thesunnahrevival.sunnahassistant.utilities.updateNudgeNotificationChannel
import com.thesunnahrevival.sunnahassistant.utilities.updatePrayerNotificationChannel
import com.thesunnahrevival.sunnahassistant.utilities.updateToDoNotificationChannel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class NotificationSettingsFragment : SunnahAssistantFragment() {

    private var isSettingsUpdated = false

    private val ringtonePickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val pickedUri = extractPickedRingtoneUri(result.data)
                val currentSettings = mainActivityViewModel.settingsValue ?: return@registerForActivityResult
                val updated = currentSettings.copy(notificationToneUri = pickedUri)
                mainActivityViewModel.settingsValue = updated
                mainActivityViewModel.updateSettings(updated)
                isSettingsUpdated = true
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        val vibrationOptions = resources.getStringArray(R.array.vibration_options).toList()
        val priorityOptions = resources.getStringArray(R.array.priority_options).toList()
        val showImportance = Build.VERSION.SDK_INT > Build.VERSION_CODES.N

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by mainActivityViewModel.getSettings().observeAsState()
                LaunchedEffect(settings) {
                    if (settings != null) {
                        mainActivityViewModel.settingsValue = settings
                    }
                }

                val currentSettings = settings
                val toneLabel = resolveToneTitle(currentSettings?.notificationToneUri)

                SunnahAssistantTheme {
                    NotificationSettingsScreen(
                        uiState = NotificationSettingsUiState(
                            notificationToneLabel = toneLabel,
                            isVibrate = currentSettings?.isVibrate ?: false,
                            vibrationOptions = vibrationOptions,
                            showImportance = showImportance,
                            selectedPriorityIndex = mapPriorityToIndex(
                                currentSettings?.priority ?: NotificationManager.IMPORTANCE_DEFAULT
                            ),
                            priorityOptions = priorityOptions,
                            useReliableAlarms = currentSettings?.useReliableAlarms ?: true
                        ),
                        onNotificationToneClick = { launchRingtonePicker() },
                        onVibrationOptionSelected = { index ->
                            val latest = settings ?: mainActivityViewModel.settingsValue
                                ?: return@NotificationSettingsScreen
                            val updated = latest.copy(isVibrate = index == 0)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                            isSettingsUpdated = true
                        },
                        onPriorityOptionSelected = { index ->
                            val latest = settings ?: mainActivityViewModel.settingsValue
                                ?: return@NotificationSettingsScreen
                            val updated = latest.copy(priority = index + 1)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                            isSettingsUpdated = true
                        },
                        onUseReliableAlarmsChange = { isChecked ->
                            val latest = settings ?: mainActivityViewModel.settingsValue
                                ?: return@NotificationSettingsScreen
                            val updated = latest.copy(useReliableAlarms = isChecked)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        }
                    )
                }
            }
        }
    }

    private fun resolveToneTitle(uri: Uri?): String {
        if (uri == null || uri.toString().isBlank()) {
            return getString(R.string.unavialable)
        }
        return runCatching {
            RingtoneManager.getRingtone(requireContext(), uri)?.getTitle(requireContext())
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: getString(R.string.unavialable)
    }

    private fun mapPriorityToIndex(priority: Int): Int {
        return when (priority) {
            NotificationManager.IMPORTANCE_MIN -> 0
            NotificationManager.IMPORTANCE_LOW -> 1
            NotificationManager.IMPORTANCE_DEFAULT -> 2
            NotificationManager.IMPORTANCE_HIGH -> 3
            else -> 2
        }
    }

    private fun launchRingtonePicker() {
        val currentRingtone: Uri? = mainActivityViewModel.settingsValue?.notificationToneUri
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentRingtone)
        }
        ringtonePickerLauncher.launch(intent)
    }

    @Suppress("DEPRECATION")
    private fun extractPickedRingtoneUri(data: Intent?): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
    }

    override fun onPause() {
        super.onPause()
        if (isSettingsUpdated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mainActivityViewModel.settingsValue?.let { settings: AppSettings ->
                updateToDoNotificationChannel(
                    requireContext(),
                    settings.notificationToneUri,
                    settings.isVibrate,
                    settings.priority
                )
                updateNudgeNotificationChannel(
                    requireContext(),
                    settings.notificationToneUri,
                    settings.isVibrate,
                    settings.priority
                )
                updatePrayerNotificationChannel(
                    requireContext(),
                    resolvePrayerNotificationToneUri(requireContext(), settings),
                    settings.isVibrate,
                    settings.priority
                )
            }
        }
    }
}
