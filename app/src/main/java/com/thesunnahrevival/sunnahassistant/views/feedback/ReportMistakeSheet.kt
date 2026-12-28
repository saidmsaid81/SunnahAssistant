package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportReason
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.MistakeReport
import com.thesunnahrevival.sunnahassistant.viewmodels.ReportMistakeViewModel
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.utilities.ArabicTextUtils
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader

@Composable
fun ReportMistakeSheetHost(viewModel: ReportMistakeViewModel) {
    val report = viewModel.report ?: return
    SunnahAssistantBottomSheet(onDismissRequest = viewModel::close) {
        if (report.isSent) {
            FeedbackSent(
                text = stringResource(R.string.feedback_report_sent),
                onCloseClick = viewModel::close
            )
        } else {
            ReportMistakeContent(
                report = report,
                onReasonSelect = { reason -> viewModel.updateReport { copy(reason = reason) } },
                onMessageChange = { message -> viewModel.updateReport { copy(message = message) } },
                onSendClick = viewModel::send,
                onCloseClick = viewModel::close
            )
        }
    }
}

@Composable
private fun ReportMistakeContent(
    report: MistakeReport,
    onReasonSelect: (ReportReason?) -> Unit,
    onMessageChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.report_a_mistake),
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.extendedColors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCloseClick, modifier = Modifier.offset(x = 12.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = MaterialTheme.extendedColors.textSecondary
                )
            }
        }
        Passage(report.passage)
        ChoiceChips(
            title = stringResource(R.string.report_what_is_wrong),
            options = if (report.passage.hasTranslation) {
                ReportReason.entries
            } else {
                listOf(ReportReason.ARABIC_TEXT, ReportReason.OTHER)
            },
            selected = report.reason,
            getLabel = ReportReason::label,
            onSelect = onReasonSelect
        )
        FeedbackTextField(
            value = report.message,
            onValueChange = onMessageChange,
            placeholder = stringResource(R.string.report_message_hint),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            minLines = 3
        )
        WhatIsSent()
        PrimaryButton(
            text = stringResource(R.string.send),
            onClick = onSendClick,
            enabled = report.reason != null
        )
    }
}

@Composable
private fun Passage(passage: ReportedPassage) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = ArabicTextUtils.formatArabicText(passage.arabicText),
            style = MaterialTheme.typography.body1.copy(textDirection = TextDirection.ContentOrRtl),
            fontFamily = FontLoader.loadUthmaniFont(),
            fontSize = 20.sp,
            lineHeight = 34.sp,
            color = MaterialTheme.extendedColors.textPrimary,
            textAlign = TextAlign.Right,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = passage.title,
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.extendedColors.textSecondary
        )
    }
}

private val ReportReason.label: Int
    get() = when (this) {
        ReportReason.ARABIC_TEXT -> R.string.report_arabic_text
        ReportReason.TRANSLATION -> R.string.report_translation
        ReportReason.FOOTNOTE -> R.string.report_footnote
        ReportReason.OTHER -> R.string.feedback_something_else
    }
