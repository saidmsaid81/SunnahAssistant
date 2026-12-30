package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantExtendedColors
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber

/** For the examples while nothing is shared: they look turned off, but can still be read. */
internal val SunnahAssistantExtendedColors.usageDataOff: Color get() = textPrimary.copy(alpha = 0.6f)

/**
 * An example of what is counted: how many [phones] do what the [label] says. The [screenTitle] is
 * the value that the label takes, if it takes one.
 */
internal class UsageCount(
    @StringRes val label: Int,
    val phones: Int,
    @StringRes val screenTitle: Int? = null
)

private fun openedScreen(@StringRes title: Int, phones: Int) =
    UsageCount(R.string.usage_data_count_opened_screen, phones, title)

private class UsageSection(
    @StringRes val title: Int,
    val counts: List<UsageCount>,
    @StringRes val note: Int? = null,
    val showsAverageTime: Boolean = false
)

/**
 * Everything that is counted, one line for each. Nothing may be left out or summed up. Keep it in
 * line with UsageEvent, Screen, UsageAnalytics and the privacy policy (policy.html).
 */
private val usageSections = listOf(
    UsageSection(
        title = R.string.quran,
        note = R.string.usage_data_quran_note,
        counts = listOf(
            UsageCount(R.string.usage_data_count_read_quran, 200),
            UsageCount(R.string.usage_data_count_ayah, 85),
            UsageCount(R.string.usage_data_count_listen_opened, 130),
            UsageCount(R.string.usage_data_count_audio, 120),
            UsageCount(R.string.usage_data_count_spoken_translation, 25),
            UsageCount(R.string.usage_data_count_audio_download, 20),
            UsageCount(R.string.usage_data_count_recite_opened, 60),
            UsageCount(R.string.usage_data_count_recite, 40),
            UsageCount(R.string.usage_data_count_read_with_me, 30),
            UsageCount(R.string.usage_data_count_hifdh, 15),
            UsageCount(R.string.usage_data_count_find_ayah_opened, 35),
            UsageCount(R.string.usage_data_count_find_ayah, 28),
            UsageCount(R.string.usage_data_count_quran_bookmark, 22)
        )
    ),
    UsageSection(
        title = R.string.adhkaar,
        counts = listOf(
            UsageCount(R.string.usage_data_count_adhkaar_bookmark, 12)
        )
    ),
    UsageSection(
        title = R.string.usage_data_to_dos_and_habits,
        counts = listOf(
            UsageCount(R.string.usage_data_count_add_to_do, 45),
            UsageCount(R.string.usage_data_count_add_habit, 28),
            UsageCount(R.string.usage_data_count_complete, 95)
        )
    ),
    UsageSection(
        title = R.string.usage_data_reminders,
        counts = listOf(
            UsageCount(R.string.usage_data_count_prayer_opened, 75),
            UsageCount(R.string.usage_data_count_prayer_snoozed, 18),
            UsageCount(R.string.usage_data_count_habit_opened, 50),
            UsageCount(R.string.usage_data_count_habit_snoozed, 30),
            UsageCount(R.string.usage_data_count_habit_completed, 35),
            UsageCount(R.string.usage_data_count_to_do_opened, 40),
            UsageCount(R.string.usage_data_count_to_do_snoozed, 14),
            UsageCount(R.string.usage_data_count_to_do_completed, 26)
        )
    ),
    UsageSection(
        title = R.string.usage_data_suggestions_today,
        counts = listOf(
            UsageCount(R.string.usage_data_count_bar_prayer_tapped, 8),
            UsageCount(R.string.usage_data_count_bar_prayer_closed, 5),
            UsageCount(R.string.usage_data_count_bar_habit_tapped, 15),
            UsageCount(R.string.usage_data_count_bar_habit_closed, 12)
        )
    ),
    UsageSection(
        title = R.string.usage_data_suggestions_reading,
        note = R.string.usage_data_suggestions_reading_note,
        counts = listOf(
            UsageCount(R.string.usage_data_count_next_reminder_shown, 24),
            UsageCount(R.string.usage_data_count_next_reminder_tapped, 6),
            UsageCount(R.string.usage_data_count_next_share_shown, 32),
            UsageCount(R.string.usage_data_count_next_share_tapped, 4),
            UsageCount(R.string.usage_data_count_next_read_shown, 42),
            UsageCount(R.string.usage_data_count_next_read_tapped, 16),
            UsageCount(R.string.usage_data_count_next_complete_shown, 38),
            UsageCount(R.string.usage_data_count_next_complete_tapped, 21)
        )
    ),
    UsageSection(
        title = R.string.usage_data_backups,
        counts = listOf(
            UsageCount(R.string.usage_data_count_back_up, 10),
            UsageCount(R.string.usage_data_count_restore, 3)
        )
    ),
    UsageSection(
        title = R.string.usage_data_screens,
        note = R.string.usage_data_screens_note,
        counts = listOf(
            openedScreen(R.string.today, 210),
            openedScreen(R.string.calendar, 90),
            openedScreen(R.string.tips, 48),
            openedScreen(R.string.resources, 150),
            UsageCount(R.string.usage_data_count_screen_to_do, 88),
            openedScreen(R.string.resolve_malformed_to_dos, 3),
            UsageCount(R.string.usage_data_count_screen_prayer_setup, 22),
            openedScreen(R.string.sunnah_habits, 36),
            UsageCount(R.string.usage_data_count_screen_quran, 205),
            UsageCount(R.string.usage_data_count_screen_surahs, 110),
            UsageCount(R.string.usage_data_count_screen_quran_bookmarks, 33),
            UsageCount(R.string.usage_data_count_screen_page_translation, 47),
            UsageCount(R.string.usage_data_count_screen_adhkaar, 92),
            UsageCount(R.string.usage_data_count_screen_adhkaar_reader, 80),
            UsageCount(R.string.usage_data_count_screen_adhkaar_bookmarks, 17),
            openedScreen(R.string.daily_hadith, 64),
            openedScreen(R.string.settings, 58),
            openedScreen(R.string.prayer_time_settings, 27),
            openedScreen(R.string.hijri_date_settings, 9),
            openedScreen(R.string.customize_categories, 7),
            openedScreen(R.string.notification_settings, 19),
            openedScreen(R.string.layout_and_theme_settings, 23),
            openedScreen(R.string.font_settings, 11),
            openedScreen(R.string.privacy_settings, 13),
            openedScreen(R.string.usage_data_what_we_count, 6),
            UsageCount(R.string.usage_data_count_screen_backup, 12),
            openedScreen(R.string.what_s_new, 31),
            UsageCount(R.string.usage_data_count_screen_new_features, 29),
            openedScreen(R.string.about_app, 18),
            openedScreen(R.string.read_privacy_policy, 5),
            openedScreen(R.string.terms_of_use, 3),
            openedScreen(R.string.send_feedback, 8),
            UsageCount(R.string.usage_data_count_screen_ideas, 4),
            UsageCount(R.string.usage_data_count_screen_web, 26)
        )
    ),
    UsageSection(
        title = R.string.usage_data_settings,
        counts = listOf(
            UsageCount(R.string.usage_data_count_app_english, 140),
            UsageCount(R.string.usage_data_count_arabic, 80),
            UsageCount(R.string.usage_data_count_light_theme, 50),
            UsageCount(R.string.usage_data_count_dark_theme, 70),
            UsageCount(R.string.usage_data_count_system_theme, 100),
            UsageCount(R.string.usage_data_count_prayer_alerts, 65),
            UsageCount(R.string.usage_data_count_prayer_alerts_off, 155),
            UsageCount(R.string.usage_data_count_widget, 45),
            UsageCount(R.string.usage_data_count_no_widget, 175)
        )
    ),
    UsageSection(
        title = R.string.usage_data_added_by_google,
        note = R.string.usage_data_added_by_google_note,
        showsAverageTime = true,
        counts = listOf(
            UsageCount(R.string.usage_data_count_app_opened, 220),
            UsageCount(R.string.usage_data_count_installed, 10),
            UsageCount(R.string.usage_data_count_updated, 14),
            UsageCount(R.string.usage_data_count_removed, 4),
            UsageCount(R.string.usage_data_count_cleared, 3),
            UsageCount(R.string.usage_data_count_system_updated, 3),
            UsageCount(R.string.usage_data_count_message_received, 190),
            UsageCount(R.string.usage_data_count_message_opened, 37),
            UsageCount(R.string.usage_data_count_message_dismissed, 68),
            UsageCount(R.string.usage_data_count_new_phone, 10),
            UsageCount(R.string.usage_data_count_returning_phone, 210),
            UsageCount(R.string.usage_data_count_source, 150),
            UsageCount(R.string.usage_data_count_campaign, 7),
            UsageCount(R.string.usage_data_count_latest_version, 60),
            UsageCount(R.string.usage_data_count_android, 50),
            UsageCount(R.string.usage_data_count_english, 100),
            UsageCount(R.string.usage_data_count_brand, 90),
            UsageCount(R.string.usage_data_count_model, 25),
            UsageCount(R.string.usage_data_count_tablet, 8),
            UsageCount(R.string.usage_data_count_location, 40),
            UsageCount(R.string.usage_data_count_country, 55)
        )
    )
)

/** Everything that is counted when the user shares usage data. */
@Composable
fun UsageCountsScreen(isShared: Boolean, onSharedChange: (Boolean) -> Unit) {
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
            SharingSwitch(isShared, onSharedChange)
            Note(R.string.usage_data_example_phones)
            usageSections.forEach { CountCard(it, isShared) }
            Note(R.string.usage_data_random_number)
            SharingSwitch(isShared, onSharedChange)
        }
    }
}

@Composable
private fun SharingSwitch(isShared: Boolean, onSharedChange: (Boolean) -> Unit) {
    PrivacyCard {
        SettingsSwitchRow(
            title = stringResource(R.string.usage_data_share),
            subtitle = if (isShared) null else stringResource(R.string.usage_data_is_off),
            checked = isShared,
            onCheckedChange = onSharedChange,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun CountCard(section: UsageSection, isShared: Boolean) {
    Column {
        SettingsSectionHeader(title = stringResource(section.title))
        if (section.note != null) {
            Note(section.note, modifier = Modifier.padding(bottom = 8.dp))
        }
        PrivacyCard {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                section.counts.forEach { PhonesRow(it, isShared) }
                if (section.showsAverageTime) {
                    CountRow(
                        value = stringResource(R.string.usage_data_average_time_example),
                        text = stringResource(R.string.usage_data_average_time),
                        isShared = isShared
                    )
                }
            }
        }
    }
}

/** Reads as one sentence: "200", and below it "phones read the Quran". */
@Composable
private fun PhonesRow(count: UsageCount, isShared: Boolean) {
    val label = if (count.screenTitle == null) stringResource(count.label)
    else stringResource(count.label, stringResource(count.screenTitle))
    CountRow(
        value = formatNumber(count.phones),
        text = pluralStringResource(R.plurals.usage_data_phones, count.phones, label),
        isShared = isShared
    )
}

@Composable
private fun CountRow(value: String, text: String, isShared: Boolean) {
    val colors = MaterialTheme.extendedColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = value,
            color = if (isShared) MaterialTheme.colors.primary else colors.usageDataOff,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = text,
            color = if (isShared) colors.textPrimary else colors.usageDataOff,
            fontSize = 14.5.sp
        )
    }
}

@Composable
private fun Note(@StringRes text: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        color = MaterialTheme.extendedColors.textSecondary,
        fontSize = 13.5.sp,
        modifier = modifier
    )
}
