package com.thesunnahrevival.sunnahassistant.views.home

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_KAHF_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_MULK_ID
import com.thesunnahrevival.sunnahassistant.utilities.formatTime
import com.thesunnahrevival.sunnahassistant.utilities.timeNow
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.viewmodels.HabitsViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.TimePickerDialog
import kotlinx.datetime.DayOfWeek

/** [onRequestNotificationPermission] must outlive this screen, which closes at the same moment. */
@Composable
fun HabitsRoute(
    viewModel: HabitsViewModel,
    onRequestNotificationPermission: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val choices by viewModel.choices.collectAsStateWithLifecycle()
    var editedHabitId by rememberSaveable { mutableStateOf<Int?>(null) }

    HabitsScreen(
        uiState = remember(choices, context) {
            val areTimesSuggested = choices?.areTimesSuggested == true
            HabitsUiState(
                habits = choices?.habits?.map { habit ->
                    HabitUiModel(
                        id = habit.template.id,
                        name = habit.template.name.orEmpty(),
                        schedule = context.getString(
                            getSchedule(habit.template.id, areTimesSuggested)
                        ),
                        timeText = habit.time?.let { formatTime(context, it) },
                        isSelected = habit.isSelected
                    )
                },
                areTimesSuggested = areTimesSuggested
            )
        },
        onSelectedChange = viewModel::setSelected,
        onTimeClick = { id -> editedHabitId = id },
        onAddClick = {
            val toDos = viewModel.addSelected()
            // It has already been asked when prayer alerts were turned on.
            val isPermissionAsked = choices?.areTimesSuggested == true
            if (!isPermissionAsked && toDos.any { it.isReminderEnabled }) {
                onRequestNotificationPermission()
            }
            if (toDos.any(::isHiddenUntilFriday)) {
                Toast.makeText(context, R.string.kahf_shows_on_fridays, Toast.LENGTH_LONG).show()
            }
            onClose()
        },
        onNotNowClick = onClose
    )
    val editedHabit = choices?.habits?.find { it.template.id == editedHabitId }
    if (editedHabit != null) {
        TimePickerDialog(
            initialTime = editedHabit.time ?: timeNow(),
            onConfirm = { time ->
                editedHabitId = null
                viewModel.setTime(editedHabit.template.id, time)
            },
            onDismiss = { editedHabitId = null }
        )
    }
}

private fun isHiddenUntilFriday(toDo: ToDo): Boolean =
    toDo.id == READING_SURATUL_KAHF_ID && today().dayOfWeek != DayOfWeek.FRIDAY

@StringRes
private fun getSchedule(habitId: Int, followsPrayer: Boolean): Int = when (habitId) {
    READING_SURATUL_KAHF_ID ->
        if (followsPrayer) R.string.every_friday_after_fajr else R.string.every_friday
    READING_MORNING_ADHKAAR_ID, READING_QURAN_ID ->
        if (followsPrayer) R.string.every_day_after_fajr else R.string.every_day
    READING_EVENING_ADHKAAR_ID ->
        if (followsPrayer) R.string.every_day_after_asr else R.string.every_day
    READING_SURATUL_MULK_ID ->
        if (followsPrayer) R.string.every_day_after_isha else R.string.every_day
    else -> R.string.every_day
}
