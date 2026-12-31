package com.thesunnahrevival.sunnahassistant.views.feedback

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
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
import com.thesunnahrevival.sunnahassistant.data.model.dto.SenderDetails
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.MistakeReport
import com.thesunnahrevival.sunnahassistant.viewmodels.ReportMistakeViewModel
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.utilities.ArabicTextUtils
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader

@Composable
fun ReportMistakeSheetHost(viewModel: ReportMistakeViewModel) {
    val report = viewModel.report ?: return
    SunnahAssistantBottomSheet(
        onDismissRequest = viewModel::close,
        analyticsSheet = com.thesunnahrevival.sunnahassistant.views.utilities.AnalyticsSheet.REPORT_MISTAKE
    ) {
        if (report.isSent) {
            FeedbackSent(
                text = stringResource(R.string.feedback_report_sent),
                onCloseClick = viewModel::close
            )
        } else {
            ReportMistakeContent(
                report = report,
                senderDetails = viewModel.senderDetails,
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
    senderDetails: SenderDetails,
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
            options = if (report.passage.translations.isNotEmpty()) {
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
        SentDetails(title = stringResource(R.string.feedback_sent_with_report), details = senderDetails)
        PrimaryButton(
            text = stringResource(R.string.send),
            onClick = onSendClick,
            enabled = report.reason != null
        )
    }
}

/** All of the text that is sent, after a tap if it is long. */
@Composable
private fun Passage(passage: ReportedPassage) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var isCut by remember { mutableStateOf(passage.translations.size > 1) }
    val onTextLayout = { result: TextLayoutResult -> if (result.hasVisualOverflow) isCut = true }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.extendedColors.divider, RoundedCornerShape(8.dp))
            // The button has enough space of its own.
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = if (isCut) 0.dp else 12.dp)
    ) {
        Text(
            text = ArabicTextUtils.formatArabicText(passage.arabicText),
            style = MaterialTheme.typography.body1.copy(textDirection = TextDirection.ContentOrRtl),
            fontFamily = FontLoader.loadUthmaniFont(),
            fontSize = 20.sp,
            lineHeight = 34.sp,
            color = MaterialTheme.extendedColors.textPrimary,
            textAlign = TextAlign.Right,
            maxLines = if (isOpen) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = onTextLayout,
            modifier = Modifier.fillMaxWidth()
        )
        passage.translations.take(if (isOpen) passage.translations.size else 1).forEach { translation ->
            Column {
                SmallText(translation.name)
                Text(
                    text = translation.text,
                    // It is often in another language than the app.
                    style = MaterialTheme.typography.body2.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.extendedColors.textPrimary,
                    maxLines = if (isOpen) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = onTextLayout
                )
            }
        }
        SmallText(passage.title)
        if (isCut) {
            LinkButton(
                text = stringResource(if (isOpen) R.string.show_less else R.string.show_all),
                onClick = { isOpen = !isOpen },
                modifier = Modifier.offset(x = (-8).dp)
            )
        }
    }
}

@Composable
private fun SmallText(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.caption,
    color = MaterialTheme.extendedColors.textSecondary
)

private val ReportReason.label: Int
    get() = when (this) {
        ReportReason.ARABIC_TEXT -> R.string.report_arabic_text
        ReportReason.TRANSLATION -> R.string.report_translation
        ReportReason.FOOTNOTE -> R.string.report_footnote
        ReportReason.OTHER -> R.string.feedback_something_else
    }
