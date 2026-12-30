package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackKind
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackTopic
import com.thesunnahrevival.sunnahassistant.data.model.dto.SenderDetails
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackForm
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsNavigationRow

@Composable
fun FeedbackFormScreen(
    form: FeedbackForm,
    senderDetails: SenderDetails,
    onKindSelect: (FeedbackKind?) -> Unit,
    onTopicSelect: (FeedbackTopic?) -> Unit,
    onMessageChange: (String) -> Unit,
    onContactChange: (String) -> Unit,
    onIdeasClick: () -> Unit,
    onSendClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    val scrollModifier = Modifier
        .fillMaxSize()
        .imePadding()
        .verticalScroll(rememberScrollState())
    if (form.isSent) {
        FeedbackSent(
            text = stringResource(
                if (form.contact.isBlank()) R.string.feedback_sent else R.string.feedback_sent_with_contact
            ),
            onCloseClick = onCloseClick,
            modifier = scrollModifier
        )
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = scrollModifier.padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceChips(
                title = stringResource(R.string.feedback_kind),
                options = FeedbackKind.entries,
                selected = form.kind,
                getLabel = FeedbackKind::label,
                onSelect = onKindSelect,
                isOptional = true
            )
            if (form.kind == FeedbackKind.IDEA) {
                IdeasCard(onClick = onIdeasClick)
            }
        }
        ChoiceChips(
            title = stringResource(R.string.feedback_topic),
            options = FeedbackTopic.entries,
            selected = form.topic,
            getLabel = FeedbackTopic::label,
            onSelect = onTopicSelect,
            isOptional = true
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldTitle(stringResource(R.string.feedback_message))
            FeedbackTextField(
                value = form.message,
                onValueChange = onMessageChange,
                placeholder = stringResource(form.kind.messageHint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 5
            )
        }
        FeedbackTextField(
            value = form.contact,
            onValueChange = onContactChange,
            placeholder = stringResource(R.string.feedback_contact),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        SentDetails(title = stringResource(R.string.feedback_sent_with_message), details = senderDetails)
        PrimaryButton(
            text = stringResource(R.string.send),
            onClick = onSendClick,
            enabled = form.canBeSent
        )
    }
}

@Composable
private fun IdeasCard(onClick: () -> Unit) = Card(
    shape = RoundedCornerShape(8.dp),
    backgroundColor = MaterialTheme.extendedColors.cardBackground,
    elevation = 4.dp,
    modifier = Modifier.fillMaxWidth()
) {
    SettingsNavigationRow(
        title = stringResource(R.string.feedback_choose_ideas),
        subtitle = stringResource(R.string.feedback_pick_ideas),
        onClick = onClick,
        showTrailingArrow = true
    )
}

private val FeedbackKind.label: Int
    get() = when (this) {
        FeedbackKind.PROBLEM -> R.string.feedback_kind_problem
        FeedbackKind.IDEA -> R.string.feedback_kind_idea
        FeedbackKind.QUESTION -> R.string.feedback_kind_question
        FeedbackKind.PRAISE -> R.string.feedback_kind_praise
    }

private val FeedbackKind?.messageHint: Int
    get() = when (this) {
        FeedbackKind.PROBLEM -> R.string.feedback_hint_problem
        FeedbackKind.IDEA -> R.string.feedback_hint_idea
        FeedbackKind.QUESTION -> R.string.feedback_hint_question
        FeedbackKind.PRAISE -> R.string.feedback_hint_praise
        null -> R.string.feedback_hint
    }

private val FeedbackTopic.label: Int
    get() = when (this) {
        FeedbackTopic.PRAYER_TIMES -> R.string.prayer_times
        FeedbackTopic.REMINDERS -> R.string.feedback_topic_reminders
        FeedbackTopic.QURAN -> R.string.quran
        FeedbackTopic.HADITH -> R.string.hadith
        FeedbackTopic.ADHKAAR -> R.string.adhkaar
        FeedbackTopic.OTHER -> R.string.feedback_something_else
    }
