package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.MAX_FEEDBACK_LENGTH
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SelectableChip

/** A question with one answer. Tapping the selected answer clears it if it [isOptional]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceChips(
    title: String,
    options: List<T>,
    selected: T?,
    @StringRes getLabel: (T) -> Int,
    onSelect: (T?) -> Unit,
    isOptional: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldTitle(title, Modifier.alignByBaseline())
            if (isOptional) {
                Text(
                    text = stringResource(R.string.feedback_optional),
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.extendedColors.textSecondary,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup()
        ) {
            options.forEach { option ->
                SelectableChip(
                    text = stringResource(getLabel(option)),
                    isSelected = option == selected,
                    onClick = { onSelect(option.takeUnless { isOptional && it == selected }) },
                    verticalPadding = 10.dp
                )
            }
        }
    }
}

@Composable
internal fun FieldTitle(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    style = MaterialTheme.typography.subtitle2,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.extendedColors.textPrimary,
    modifier = modifier
)

/** With one line, or with room for [minLines]. Takes no more than what can be sent. */
@Composable
internal fun FeedbackTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    minLines: Int = 1
) {
    val extendedColors = MaterialTheme.extendedColors
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(MAX_FEEDBACK_LENGTH)) },
        placeholder = { Text(placeholder) },
        singleLine = minLines == 1,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(8.dp),
        colors = TextFieldDefaults.outlinedTextFieldColors(
            textColor = extendedColors.textPrimary,
            cursorColor = MaterialTheme.colors.primary,
            focusedBorderColor = MaterialTheme.colors.primary,
            unfocusedBorderColor = extendedColors.textTertiary,
            placeholderColor = extendedColors.textSecondary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Says what is sent besides the message, once it is opened. */
@Composable
internal fun WhatIsSent() {
    val color = MaterialTheme.extendedColors.textSecondary
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(role = Role.Button) { isOpen = !isOpen }
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = stringResource(R.string.feedback_what_is_sent),
                style = MaterialTheme.typography.body2,
                color = color
            )
            Icon(
                imageVector = if (isOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = color
            )
        }
        if (isOpen) {
            Text(
                text = stringResource(R.string.feedback_what_is_sent_text),
                style = MaterialTheme.typography.body2,
                color = color
            )
        }
    }
}

/** Takes the place of what the user has sent. */
@Composable
internal fun FeedbackSent(text: String, onCloseClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.extendedColors.brand,
            modifier = Modifier.size(56.dp)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .padding(bottom = 12.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
        ) {
            Text(
                text = stringResource(R.string.feedback_thanks),
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.extendedColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = text,
                style = MaterialTheme.typography.body1,
                color = MaterialTheme.extendedColors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        PrimaryButton(text = stringResource(R.string.close), onClick = onCloseClick)
    }
}
