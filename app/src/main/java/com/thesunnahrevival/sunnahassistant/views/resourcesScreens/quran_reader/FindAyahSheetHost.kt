package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahPlace
import com.thesunnahrevival.sunnahassistant.viewmodels.FindAyahViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession

/** Shows the sheet that [viewModel] has open, if any. [onOpenReader] is called after [session] has the ayah. */
@Composable
internal fun FindAyahSheetHost(
    viewModel: FindAyahViewModel,
    session: QuranSession,
    /** Android is asked to allow notifications. */
    onNotificationRequest: () -> Unit,
    onOpenWebView: (link: String) -> Unit,
    onOpenReader: (AyahPlace) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> Toast.makeText(context, message.text, Toast.LENGTH_LONG).show() }
    }

    fun open(place: AyahPlace, withTranslation: Boolean) {
        viewModel.closeSheet()
        session.showFoundAyah(place.ayahId)
        if (withTranslation) session.selectAyah(place.ayahId)
        onOpenReader(place)
    }

    FindAyahSheet(
        uiState = uiState,
        actions = FindAyahActions(
            setup = rememberRecitationSetupActions(viewModel, onNotificationRequest, onOpenWebView),
            onPlaceClick = viewModel::choosePlace,
            onPlayOrStop = viewModel::playOrStop,
            onOpenPage = { open(it, withTranslation = false) },
            onOpenTranslation = { open(it, withTranslation = true) },
            onSearchAgain = viewModel::searchAgain
        )
    )
}
