package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.recitation.RecitationCheck
import com.thesunnahrevival.sunnahassistant.recitation.RecitationOptions
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.CheckSummary
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSwitchRow

/** Which check marked a word, when the user can turn it off. */
@Composable
internal fun CheckOfWord(check: RecitationCheck, options: RecitationOptions, onOptionsChange: (RecitationOptions) -> Unit) {
    if (check == RecitationCheck.WORDS) return
    CheckCard {
        SettingsSwitchRow(
            title = stringResource(R.string.recite_checked_by, stringResource(check.title)),
            subtitle = stringResource(R.string.recite_checked_by_details),
            checked = options.isOn(check),
            onCheckedChange = { onOptionsChange(options.with(check, it)) }
        )
    }
}

/** What each check found, so that the user sees which one does not help them. */
@Composable
internal fun ChecksCard(summaries: List<CheckSummary>, options: RecitationOptions, onOptionsChange: (RecitationOptions) -> Unit) {
    if (summaries.isEmpty()) return
    CheckCard {
        Text(
            text = stringResource(R.string.recite_your_checks),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp)
        )
        summaries.forEach { summary ->
            if (summary.check == RecitationCheck.WORDS) {
                WordsCheckRow(summary)
            } else {
                SettingsSwitchRow(
                    title = stringResource(summary.check.title),
                    subtitle = getSummaryText(summary),
                    checked = summary.isOn,
                    onCheckedChange = { onOptionsChange(options.with(summary.check, it)) }
                )
            }
        }
    }
}

/** Looks like the others, without a switch. */
@Composable
private fun WordsCheckRow(summary: CheckSummary) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 10.dp)
) {
    val extendedColors = MaterialTheme.extendedColors
    Column(Modifier.weight(1f).padding(end = 16.dp)) {
        Text(
            text = stringResource(summary.check.title),
            color = extendedColors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(text = getSummaryText(summary), color = extendedColors.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
    }
    Text(text = stringResource(R.string.recite_always_on), color = extendedColors.textSecondary, fontSize = 13.sp)
}

@Composable
private fun getSummaryText(summary: CheckSummary): String = when {
    !summary.isOn && summary.toCheckCount == 0 -> stringResource(R.string.recite_check_off)
    !summary.isOn -> pluralStringResource(R.plurals.recite_check_off_hidden, summary.toCheckCount, summary.toCheckCount)
    summary.acceptedCount > 0 ->
        stringResource(R.string.recite_count_and_accepted, summary.toCheckCount, summary.acceptedCount)
    else -> stringResource(R.string.recite_count_to_check, summary.toCheckCount)
}

@Composable
private fun CheckCard(content: @Composable () -> Unit) = Card(
    shape = RoundedCornerShape(12.dp),
    backgroundColor = MaterialTheme.extendedColors.cardBackground,
    elevation = 4.dp,
    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 8.dp)
) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) { content() }
}

@Composable
internal fun CheckTag(check: RecitationCheck) = Text(
    text = stringResource(check.title),
    color = MaterialTheme.extendedColors.textSecondary,
    fontSize = 12.sp,
    modifier = Modifier
        .padding(top = 4.dp)
        .background(MaterialTheme.extendedColors.divider, CircleShape)
        .padding(horizontal = 8.dp, vertical = 1.dp)
)

private val RecitationCheck.title: Int
    get() = when (this) {
        RecitationCheck.WORDS -> R.string.recite_words_check
        RecitationCheck.SIMILAR_LETTERS -> R.string.recite_similar_letters
        RecitationCheck.HARAKAT -> R.string.recite_harakat
    }
