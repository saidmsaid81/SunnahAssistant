package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationMessage
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener

@Composable
internal fun RecitationSheetHost(
    viewModel: RecitationViewModel,
    uiState: RecitationUiState,
    currentPage: Int,
    /** Android is asked to allow notifications. */
    onNotificationRequest: () -> Unit,
    onOpenWebView: (link: String) -> Unit
) {
    val activity = LocalContext.current as Activity
    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onMicrophoneAnswer(
            isBlocked = !isGranted &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
        )
    }

    val (_, requestNotificationPermission) = rememberNotificationPermission(onNotificationRequest)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.checkMicrophone() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.setVisible(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (!activity.isChangingConfigurations) viewModel.setVisible(false)
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            Toast.makeText(activity, message.text, Toast.LENGTH_LONG).show()
        }
    }

    RecitationSheet(
        uiState = uiState,
        currentPage = currentPage,
        actions = RecitationSheetActions(
            onSheetChange = viewModel::showSheet,
            onBack = viewModel::goBack,
            onClose = viewModel::closeSheet,
            onDownload = {
                requestNotificationPermission()
                viewModel.prepare()
            },
            onRetryDownload = viewModel::prepare,
            onCancelDownload = viewModel::cancelDownload,
            onAllowMicrophone = { microphonePermission.launch(Manifest.permission.RECORD_AUDIO) },
            onOpenSettings = {
                activity.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", activity.packageName, null)
                    )
                )
            },
            onRead = viewModel::startReading,
            onSelectionChange = viewModel::setSelection,
            onRepeatingChange = viewModel::setRepeating,
            onStartHifdh = viewModel::startHifdh,
            onOptionsChange = viewModel::setOptions,
            onHear = viewModel::hearWord,
            onStopAudio = viewModel::stopClip,
            onAcceptWord = viewModel::acceptWord,
            onAcceptDeparture = viewModel::acceptDeparture,
            onWordClick = viewModel::openWord,
            onRepeatAyahs = viewModel::repeatAyahs,
            onLinkClick = rememberLinkOpener(onOpenWebView)
        )
    )
}

private val RecitationMessage.text: Int
    get() = when (this) {
        RecitationMessage.AUDIO_FAILED -> R.string.audio_failed
        RecitationMessage.RECITATION_FAILED -> R.string.recite_failed
    }
