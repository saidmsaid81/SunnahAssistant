package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackIdeasViewModel

@Composable
fun FeedbackIdeasRoute(
    viewModel: FeedbackIdeasViewModel,
    onOpenForm: () -> Unit,
    onClose: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FeedbackIdeasScreen(
        uiState = uiState,
        language = LocalContext.current.getLocale().language,
        onIdeaClick = viewModel::toggleIdea,
        onSomethingElseClick = onOpenForm,
        onSendClick = viewModel::send,
        onCloseClick = onClose
    )
}
