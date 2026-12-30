package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber

/** An example of what is counted: how many [phones] do what the [label] says. */
internal class UsageCount(@StringRes val label: Int, val phones: Int)

/** Everything that is counted when the user shares usage data. Keep it in line with UsageEvent. */
@Composable
fun UsageCountsScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.extendedColors.screenBackground
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Note(R.string.usage_data_example_phones)
            CountCard(
                title = R.string.usage_data_used_today,
                counts = listOf(
                    UsageCount(R.string.usage_data_count_audio, 120),
                    UsageCount(R.string.usage_data_count_calendar, 90),
                    UsageCount(R.string.usage_data_count_habit_snoozed, 30),
                    UsageCount(R.string.usage_data_count_suggestion, 15)
                )
            )
            AlsoCounted()
            CountCard(
                title = R.string.usage_data_settings,
                counts = listOf(
                    UsageCount(R.string.usage_data_count_arabic, 80),
                    UsageCount(R.string.usage_data_count_dark_theme, 70),
                    UsageCount(R.string.usage_data_count_prayer_alerts, 65),
                    UsageCount(R.string.usage_data_count_widget, 45)
                )
            )
            CountCard(
                title = R.string.usage_data_added_by_google,
                counts = listOf(
                    UsageCount(R.string.usage_data_count_latest_version, 60),
                    UsageCount(R.string.usage_data_count_android, 50),
                    UsageCount(R.string.usage_data_count_english, 100),
                    UsageCount(R.string.usage_data_count_model, 25),
                    UsageCount(R.string.usage_data_count_installed, 10),
                    UsageCount(R.string.usage_data_count_location, 40)
                )
            ) {
                CountRow(R.string.usage_data_average_time, stringResource(R.string.usage_data_average_time_example))
            }
            Note(R.string.usage_data_random_number)
        }
    }
}

/** The rest of what UsageEvent counts, without example numbers. */
@Composable
private fun AlsoCounted() {
    Column {
        SettingsSectionHeader(title = stringResource(R.string.usage_data_also_counted))
        PrivacyCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                AlsoCountedRow(R.string.quran, R.string.usage_data_also_quran)
                AlsoCountedRow(R.string.adhkaar, R.string.usage_data_also_adhkaar)
                AlsoCountedRow(R.string.usage_data_to_dos_and_habits, R.string.usage_data_also_to_dos)
                AlsoCountedRow(R.string.usage_data_reminders, R.string.usage_data_also_reminders)
                AlsoCountedRow(R.string.nudges, R.string.usage_data_also_suggestions)
                AlsoCountedRow(R.string.usage_data_backups, R.string.usage_data_also_backups)
                AlsoCountedRow(R.string.usage_data_screens, R.string.usage_data_also_screens)
            }
        }
    }
}

@Composable
private fun AlsoCountedRow(@StringRes title: Int, @StringRes details: Int) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = stringResource(title),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 14.5.sp
        )
        Note(details)
    }
}

@Composable
private fun CountCard(
    @StringRes title: Int,
    counts: List<UsageCount>,
    lastRow: @Composable () -> Unit = {}
) {
    Column {
        SettingsSectionHeader(title = stringResource(title))
        PrivacyCard {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                counts.forEach { CountRow(it.label, formatNumber(it.phones)) }
                lastRow()
            }
        }
    }
}

@Composable
private fun CountRow(@StringRes label: Int, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = stringResource(label),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 14.5.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun Note(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        color = MaterialTheme.extendedColors.textSecondary,
        fontSize = 13.5.sp
    )
}
