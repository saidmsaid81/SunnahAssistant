package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationSetupHandler
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener

/** Asks Android for what [handler] needs, and tells it when the app is visible. */
@Composable
internal fun rememberRecitationSetupActions(
    handler: RecitationSetupHandler,
    /** Android is asked to allow notifications. */
    onNotificationRequest: () -> Unit,
    onOpenWebView: (link: String) -> Unit
): RecitationSetupActions {
    val activity = LocalContext.current as Activity
    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        handler.onMicrophoneAnswer(
            isBlocked = !isGranted &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
        )
    }
    val (_, requestNotificationPermission) = rememberNotificationPermission(onNotificationRequest)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { handler.checkMicrophone() }
    LifecycleStartEffect(handler) {
        handler.setVisible(true)
        // Another screen of the app can also cover this one, which then leaves without being stopped first.
        onStopOrDispose { if (!activity.isChangingConfigurations) handler.setVisible(false) }
    }

    return RecitationSetupActions(
        onClose = handler::closeSheet,
        onDownload = {
            requestNotificationPermission()
            handler.prepare()
        },
        onRetryDownload = handler::prepare,
        onCancelDownload = handler::cancelDownload,
        onAllowMicrophone = { microphonePermission.launch(Manifest.permission.RECORD_AUDIO) },
        onOpenSettings = {
            activity.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", activity.packageName, null)
                )
            )
        },
        onLinkClick = rememberLinkOpener(onOpenWebView)
    )
}
