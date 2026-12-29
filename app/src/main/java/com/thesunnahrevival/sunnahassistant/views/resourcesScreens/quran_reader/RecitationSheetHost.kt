package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.app.Activity
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationMessage
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationViewModel
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.debug.getRecitationDebugActions

@Composable
internal fun RecitationSheetHost(
    viewModel: RecitationViewModel,
    uiState: RecitationUiState,
    currentPage: Int,
    /** Android is asked to allow notifications. */
    onNotificationRequest: () -> Unit,
    onOpenWebView: (link: String) -> Unit,
    onFindAyah: () -> Unit
) {
    val activity = LocalContext.current as Activity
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
            setup = rememberRecitationSetupActions(viewModel, onNotificationRequest, onOpenWebView),
            onFindAyah = onFindAyah,
            onRead = viewModel::startReading,
            onSelectionChange = viewModel::setSelection,
            onRepeatingChange = viewModel::setRepeating,
            onStartHifdh = viewModel::startHifdh,
            onOptionsChange = viewModel::setOptions,
            onAgree = viewModel::agreeToChecks,
            onHear = viewModel::hearWord,
            onStopAudio = viewModel::stopClip,
            onAcceptWord = viewModel::acceptWord,
            onAcceptDeparture = viewModel::acceptDeparture,
            onWordClick = viewModel::openWord,
            onRepeatAyahs = viewModel::repeatAyahs,
            debug = getRecitationDebugActions(viewModel)
        )
    )
}

internal val RecitationMessage.text: Int
    get() = when (this) {
        RecitationMessage.AUDIO_FAILED -> R.string.audio_failed
        RecitationMessage.RECITATION_FAILED -> R.string.recite_failed
        RecitationMessage.RECITE_IS_OFF -> R.string.recite_is_off
        RecitationMessage.FIND_AYAH_IS_OFF -> R.string.find_ayah_is_off
    }
