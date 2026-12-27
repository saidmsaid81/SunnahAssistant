package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.ScreenHeading

/** [timeText] is null while no time is chosen. */
@Immutable
data class HabitUiModel(
    val id: Int,
    val name: String,
    val schedule: String,
    val timeText: String?,
    val isSelected: Boolean
)

/** [habits] is null while they are being read. */
@Immutable
data class HabitsUiState(
    val habits: List<HabitUiModel>? = null,
    val areTimesSuggested: Boolean = false
)

@Composable
fun HabitsScreen(
    uiState: HabitsUiState,
    onSelectedChange: (id: Int, isSelected: Boolean) -> Unit,
    onTimeClick: (id: Int) -> Unit,
    onAddClick: () -> Unit,
    onNotNowClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.extendedColors.screenBackground
    ) {
        val habits = uiState.habits ?: return@Surface
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 480.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "heading") {
                    ScreenHeading(
                        title = stringResource(R.string.habits_title),
                        text = stringResource(
                            when {
                                habits.isEmpty() -> R.string.habits_all_added
                                uiState.areTimesSuggested -> R.string.habits_times_suggested
                                else -> R.string.habits_choose_times
                            }
                        )
                    )
                }
                items(habits, key = { it.id }) { habit ->
                    HabitCard(
                        habit = habit,
                        onSelectedChange = { onSelectedChange(habit.id, it) },
                        onTimeClick = { onTimeClick(habit.id) }
                    )
                }
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PrimaryButton(
                    text = stringResource(R.string.add_to_my_list),
                    onClick = onAddClick,
                    enabled = habits.any { it.isSelected }
                )
                LinkButton(stringResource(R.string.not_now), onNotNowClick)
            }
        }
    }
}

@Composable
private fun HabitCard(
    habit: HabitUiModel,
    onSelectedChange: (Boolean) -> Unit,
    onTimeClick: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    Card(
        shape = RoundedCornerShape(12.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = habit.isSelected,
                    role = Role.Checkbox,
                    onValueChange = onSelectedChange
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Checkbox(
                checked = habit.isSelected,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = extendedColors.brand,
                    uncheckedColor = extendedColors.textSecondary,
                    checkmarkColor = MaterialTheme.colors.onPrimary
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = FontWeight.Medium,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = habit.schedule,
                    style = MaterialTheme.typography.caption,
                    color = extendedColors.textSecondary
                )
            }
            TimeButton(habit, onTimeClick)
        }
    }
}

@Composable
private fun TimeButton(habit: HabitUiModel, onClick: () -> Unit) {
    val text = habit.timeText ?: stringResource(R.string.set_time)
    val description = stringResource(R.string.time_for_habit, habit.name, text)
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.extendedColors.divider),
        colors = ButtonDefaults.outlinedButtonColors(
            backgroundColor = MaterialTheme.extendedColors.cardBackground,
            contentColor = MaterialTheme.colors.primary
        ),
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description }
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
