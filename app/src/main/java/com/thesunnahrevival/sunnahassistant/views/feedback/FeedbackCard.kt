package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackKind
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackQuestion
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackTopic
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackCardUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackCardViewModel
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton

/** The card to show in a list, or null when there is nothing to ask there. */
@Composable
fun rememberFeedbackCard(
    viewModel: FeedbackCardViewModel,
    onOpenForm: (FeedbackKind, FeedbackTopic?) -> Unit,
    isOnlyAboutQuran: Boolean = false
): (@Composable (Modifier) -> Unit)? {
    val card by viewModel.card.collectAsStateWithLifecycle()
    val shownCard = card?.takeIf { !isOnlyAboutQuran || it.question.isAboutQuran } ?: return null
    val question = shownCard.question
    val topic = FeedbackTopic.QURAN.takeIf { question.isAboutQuran }

    return { modifier ->
        FeedbackCard(
            uiState = shownCard,
            onAnswerClick = { isGood ->
                viewModel.answer(question, isGood)
                if (!isGood) onOpenForm(FeedbackKind.PROBLEM, topic)
            },
            onTellMoreClick = {
                viewModel.close(shownCard)
                onOpenForm(FeedbackKind.PRAISE, topic)
            },
            onCloseClick = { viewModel.close(shownCard) },
            modifier = modifier
        )
    }
}

@Composable
private fun FeedbackCard(
    uiState: FeedbackCardUiState,
    onAnswerClick: (isGood: Boolean) -> Unit,
    onTellMoreClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = MaterialTheme.extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        // A link already has room below its text.
        Column(
            modifier = Modifier.padding(
                start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (uiState.isAnswered) 2.dp else 14.dp
            )
        ) {
            CardTitle(
                text = stringResource(
                    if (uiState.isAnswered) R.string.feedback_card_thanks else uiState.question.text
                ),
                onCloseClick = onCloseClick
            )
            if (uiState.isAnswered) {
                CardLink(stringResource(R.string.feedback_tell_more), onTellMoreClick)
            } else {
                Answers(uiState.question, onAnswerClick)
            }
        }
    }
}

@Composable
private fun CardTitle(text: String, onCloseClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.subtitle1,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.extendedColors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
        IconButton(onClick = onCloseClick, modifier = Modifier.offset(x = 14.dp)) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.close),
                tint = MaterialTheme.extendedColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun Answers(question: FeedbackQuestion, onAnswerClick: (isGood: Boolean) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        // Both get the height of the longer answer.
        modifier = Modifier
            .padding(top = 4.dp)
            .height(IntrinsicSize.Min)
    ) {
        SecondaryButton(
            text = stringResource(
                if (question.isAboutQuran) R.string.feedback_good else R.string.feedback_works_well
            ),
            onClick = { onAnswerClick(true) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        SecondaryButton(
            text = stringResource(R.string.feedback_could_be_better),
            onClick = { onAnswerClick(false) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

/** The text of a button starts 8 dp from its edge. */
@Composable
private fun CardLink(text: String, onClick: () -> Unit) =
    LinkButton(text, onClick, Modifier.offset(x = (-8).dp))

private val FeedbackQuestion.text: Int
    get() = when (this) {
        FeedbackQuestion.RECITING -> R.string.feedback_question_reciting
        FeedbackQuestion.LISTENING -> R.string.feedback_question_listening
        FeedbackQuestion.READING -> R.string.feedback_question_reading
        FeedbackQuestion.GENERAL -> R.string.feedback_question_general
    }
