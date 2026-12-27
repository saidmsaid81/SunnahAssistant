package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.HabitReading
import com.thesunnahrevival.sunnahassistant.data.model.dto.HadithReminder
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.views.toDoDetails.SunnahSummary
import kotlinx.coroutines.flow.Flow

/** What the buttons of a reminder in a post do. */
@Immutable
class HadithReminderActions(
    val isSet: (HadithReminder) -> Flow<Boolean>,
    val onRead: (HabitReading) -> Unit,
    val onSet: (HadithReminder) -> Unit,
    val onOpenArticle: (link: String, habitId: Int?) -> Unit
)

@Composable
fun HadithReminderCard(html: String, reminder: HadithReminder, actions: HadithReminderActions) {
    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = MaterialTheme.extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.extendedColors.brand,
                    modifier = Modifier.size(24.dp)
                )
                HtmlText(html)
            }
            ReminderButtons(reminder, actions)
        }
    }
}

/** Only the buttons that the app has something for. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderButtons(reminder: HadithReminder, actions: HadithReminderActions) {
    val reading = reminder.habitId?.let(HabitReading::of)
    val article = reminder.link
        ?: reminder.habitId?.let(SunnahSummary::of)?.let { stringResource(it.link) }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (reading != null) {
            ReminderButton(reading.label) { actions.onRead(reading) }
        }
        if (reminder.canBeSet(today())) {
            val isSet by remember(reminder, actions) { actions.isSet(reminder) }
                .collectAsStateWithLifecycle(initialValue = false)
            ReminderButton(if (isSet) R.string.view_reminder else R.string.set_reminder) {
                actions.onSet(reminder)
            }
        }
        if (article != null) {
            ReminderButton(R.string.why_it_matters) { actions.onOpenArticle(article, reminder.habitId) }
        }
    }
}

@Composable
private fun ReminderButton(@StringRes label: Int, onClick: () -> Unit) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.button,
        color = MaterialTheme.extendedColors.brand,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight()
    )
}

@get:StringRes
private val HabitReading.label: Int
    get() = when (this) {
        is HabitReading.QuranPage -> R.string.read_surah
        HabitReading.LastReadQuranPage -> R.string.read_quran
        is HabitReading.AdhkaarChapter -> R.string.read_adhkaar
        HabitReading.DailyHadith -> R.string.read_daily_hadith
    }
