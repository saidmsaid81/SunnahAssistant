package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.runtime.Composable
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackFormViewModel

@Composable
fun FeedbackFormRoute(
    viewModel: FeedbackFormViewModel,
    onClose: () -> Unit
) = FeedbackFormScreen(
    form = viewModel.form,
    senderDetails = viewModel.senderDetails,
    onKindSelect = { kind -> viewModel.updateForm { copy(kind = kind) } },
    onTopicSelect = { topic -> viewModel.updateForm { copy(topic = topic) } },
    onMessageChange = { message -> viewModel.updateForm { copy(message = message) } },
    onContactChange = { contact -> viewModel.updateForm { copy(contact = contact) } },
    onSendClick = viewModel::send,
    onCloseClick = onClose
)
