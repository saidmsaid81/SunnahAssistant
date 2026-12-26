package com.thesunnahrevival.sunnahassistant.views.others

import android.media.RingtoneManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

class WelcomeFragment : SunnahAssistantFragment() {

    override fun createScreenBars(default: ScreenBars) =
        default.copy(showUpArrow = false, backExitsApp = true)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by mainActivityViewModel.getSettings().observeAsState()
                var shareUsageData by rememberSaveable { mutableStateOf(true) }
                var isSettingUp by rememberSaveable { mutableStateOf(false) }
                var hasNavigated by remember { mutableStateOf(false) }

                LaunchedEffect(settings?.isFirstLaunch) {
                    if (settings?.isFirstLaunch == false && !hasNavigated) {
                        hasNavigated = true
                        findNavController().navigate(R.id.todayFragment)
                    }
                }

                SunnahAssistantTheme {
                    WelcomeScreen(
                        uiState = WelcomeUiState(
                            shareAnonymousUsageData = shareUsageData,
                            isSettingUp = isSettingUp,
                            isReady = settings != null
                        ),
                        onShareUsageDataChange = { checked ->
                            shareUsageData = checked
                        },
                        onGetStartedClick = {
                            val currentSettings = settings ?: return@WelcomeScreen
                            isSettingUp = true
                            val toneUri = try {
                                RingtoneManager.getActualDefaultRingtoneUri(
                                    context,
                                    RingtoneManager.TYPE_NOTIFICATION
                                )
                            } catch (exception: SecurityException) {
                                Log.i("Info", "Notification tone set to default")
                                currentSettings.notificationToneUri
                            }
                            val updatedSettings = currentSettings.copy(
                                notificationToneUri = toneUri,
                                isFirstLaunch = false,
                                shareAnonymousUsageData = shareUsageData
                            )
                            (requireActivity() as MainActivity).firebaseAnalytics
                                .setAnalyticsCollectionEnabled(shareUsageData)
                            mainActivityViewModel.settingsValue = updatedSettings
                            mainActivityViewModel.updateSettings(updatedSettings)
                        },
                        onRestoreClick = {
                            findNavController().navigate(R.id.backupRestoreFragment)
                        },
                        onReadPrivacyPolicyClick = {
                            findNavController().navigate(R.id.privacyPolicyFragment)
                        }
                    )
                }
            }
        }
    }
}