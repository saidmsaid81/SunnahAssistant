package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackIdea
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackIdeasUiState
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton

/** What could be built next. The texts are in [language]. */
@Composable
fun FeedbackIdeasScreen(
    uiState: FeedbackIdeasUiState,
    language: String,
    onIdeaClick: (FeedbackIdea) -> Unit,
    onSomethingElseClick: () -> Unit,
    onSendClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    if (uiState.isSent) {
        FeedbackSent(
            text = stringResource(R.string.feedback_ideas_sent),
            onCloseClick = onCloseClick,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.feedback_pick_ideas),
                style = MaterialTheme.typography.body1,
                color = MaterialTheme.extendedColors.textSecondary
            )
            uiState.ideas.forEach { idea ->
                val isChosen = idea in uiState.chosenIdeas
                IdeaRow(
                    text = idea.getText(language),
                    isChosen = isChosen,
                    isEnabled = isChosen || uiState.canChooseMore,
                    onClick = { onIdeaClick(idea) }
                )
            }
            LinkButton(
                text = stringResource(R.string.feedback_something_else),
                onClick = onSomethingElseClick,
                modifier = Modifier.offset(x = (-8).dp)
            )
        }
        PrimaryButton(
            text = stringResource(R.string.send),
            onClick = onSendClick,
            enabled = uiState.chosenIdeas.isNotEmpty(),
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun IdeaRow(text: String, isChosen: Boolean, isEnabled: Boolean, onClick: () -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .toggleable(
                    value = isChosen,
                    enabled = isEnabled,
                    role = Role.Checkbox,
                    onValueChange = { onClick() }
                )
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Checkbox(
                checked = isChosen,
                onCheckedChange = null,
                enabled = isEnabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = extendedColors.brand,
                    uncheckedColor = extendedColors.textSecondary,
                    checkmarkColor = MaterialTheme.colors.onPrimary
                )
            )
            Text(
                text = text,
                style = MaterialTheme.typography.body1,
                color = if (isEnabled) extendedColors.textPrimary else extendedColors.textTertiary
            )
        }
    }
}
