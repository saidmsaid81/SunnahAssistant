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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.canSuggestSharingUsageData
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.viewmodels.WelcomeViewModel

@Composable
fun WelcomeRoute(
    viewModel: WelcomeViewModel,
    onSetupFinished: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var shareUsageData by rememberSaveable { mutableStateOf(canSuggestSharingUsageData(context)) }
    var isPolicyOpen by rememberSaveable { mutableStateOf(false) }
    var isSettingUp by rememberSaveable { mutableStateOf(false) }

    // The policy has switches for the same choice.
    LaunchedEffect(Unit) {
        if (isPolicyOpen) settings?.let { shareUsageData = it.shareAnonymousUsageData }
        isPolicyOpen = false
    }

    val isSetUp = settings?.isFirstLaunch == false
    LaunchedEffect(isSetUp) {
        if (isSetUp) onSetupFinished()
    }

    WelcomeScreen(
        uiState = WelcomeUiState(
            shareAnonymousUsageData = shareUsageData,
            isSettingUp = isSettingUp,
            isReady = settings != null,
            language = AppLanguage.of(context.getLocale().language) ?: AppLanguage.ENGLISH
        ),
        onLanguageSelect = viewModel::chooseLanguage,
        onShareUsageDataChange = { shareUsageData = it },
        onGetStartedClick = {
            isSettingUp = true
            viewModel.finishSetup(getDefaultNotificationTone(context, settings), shareUsageData)
        },
        onRestoreClick = {
            viewModel.saveSharingChoice(shareUsageData)
            onOpenBackupRestore()
        },
        onReadPrivacyPolicyClick = {
            viewModel.saveSharingChoice(shareUsageData)
            isPolicyOpen = true
            onOpenPrivacyPolicy()
        }
    )
}

private fun getDefaultNotificationTone(context: Context, settings: AppSettings?): Uri? = try {
    RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
} catch (exception: SecurityException) {
    Log.i("Info", "Notification tone set to default")
    settings?.notificationToneUri
}
