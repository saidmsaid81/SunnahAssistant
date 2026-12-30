package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.runtime.Composable
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackFormViewModel

@Composable
fun FeedbackFormRoute(
    viewModel: FeedbackFormViewModel,
    onOpenIdeas: () -> Unit,
    onClose: () -> Unit
) = FeedbackFormScreen(
    form = viewModel.form,
    senderDetails = viewModel.senderDetails,
    onKindSelect = { kind -> viewModel.updateForm { copy(kind = kind) } },
    onTopicSelect = { topic -> viewModel.updateForm { copy(topic = topic) } },
    onMessageChange = { message -> viewModel.updateForm { copy(message = message) } },
    onContactChange = { contact -> viewModel.updateForm { copy(contact = contact) } },
    onIdeasClick = onOpenIdeas,
    onSendClick = viewModel::send,
    onCloseClick = onClose
)
