package com.thesunnahrevival.sunnahassistant.views.others

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.analytics.FirebaseAnalytics
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState

@Composable
fun WelcomeRoute(
    mainViewModel: SunnahAssistantViewModel,
    onSetupFinished: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    val context = LocalContext.current
    val settings = rememberSettingsState(mainViewModel)
    var shareUsageData by rememberSaveable { mutableStateOf(true) }
    var isSettingUp by rememberSaveable { mutableStateOf(false) }

    val isSetUp = settings.value?.isFirstLaunch == false
    LaunchedEffect(isSetUp) {
        if (isSetUp) onSetupFinished()
    }

    WelcomeScreen(
        uiState = WelcomeUiState(
            shareAnonymousUsageData = shareUsageData,
            isSettingUp = isSettingUp,
            isReady = settings.value != null
        ),
        onShareUsageDataChange = { shareUsageData = it },
        onGetStartedClick = {
            isSettingUp = true
            FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(shareUsageData)
            settings.update {
                it.copy(
                    notificationToneUri = getDefaultNotificationTone(context, it),
                    isFirstLaunch = false,
                    shareAnonymousUsageData = shareUsageData
                )
            }
        },
        onRestoreClick = onOpenBackupRestore,
        onReadPrivacyPolicyClick = onOpenPrivacyPolicy
    )
}

private fun getDefaultNotificationTone(context: Context, settings: AppSettings): Uri? = try {
    RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
} catch (exception: SecurityException) {
    Log.i("Info", "Notification tone set to default")
    settings.notificationToneUri
}
