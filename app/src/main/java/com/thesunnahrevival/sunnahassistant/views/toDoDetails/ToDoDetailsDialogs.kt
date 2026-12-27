package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.RepeatingToDoDeletion
import com.thesunnahrevival.sunnahassistant.views.dialogs.AddCategoryDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.DatePickerSheet
import com.thesunnahrevival.sunnahassistant.views.dialogs.DeleteToDoDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterOffsetDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.SelectDaysDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.TimePickerDialog
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class ToDoDetailsDialog {
    ADD_CATEGORY, DATE, DAYS, TIME, CUSTOM_OFFSET, DELETE_ONE_TIME, DELETE_REPEATING
}

/** The current values, which the pickers start from. */
@Immutable
data class ToDoDetailsDialogsUiState(
    val openDialog: ToDoDetailsDialog?,
    val date: LocalDate,
    val isMonthly: Boolean,
    val showHijriDate: Boolean,
    val time: LocalTime,
    val customScheduleDays: Set<Int>,
    val offsetInMinutes: Int,
    val deletionDateLabel: String,
    val canDeleteFutureRepetitions: Boolean
)

@Composable
fun ToDoDetailsDialogs(
    uiState: ToDoDetailsDialogsUiState,
    onCategoryAdded: (String) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onDaysSelected: (Set<Int>) -> Unit,
    onTimeSelected: (LocalTime) -> Unit,
    onOffsetSelected: (Int) -> Unit,
    onDeleteOneTime: () -> Unit,
    onDeleteRepeating: (RepeatingToDoDeletion) -> Unit,
    onDismiss: () -> Unit
) {
    when (uiState.openDialog) {
        ToDoDetailsDialog.ADD_CATEGORY -> AddCategoryDialog(
            onSave = onCategoryAdded,
            onDismiss = onDismiss
        )
        ToDoDetailsDialog.DATE -> DatePickerSheet(
            initialDate = uiState.date,
            showAllMonths = !uiState.isMonthly,
            showHijriDate = uiState.showHijriDate,
            onConfirm = onDateSelected,
            onDismiss = onDismiss
        )
        ToDoDetailsDialog.DAYS -> SelectDaysDialog(
            initialDays = uiState.customScheduleDays,
            onConfirm = onDaysSelected,
            onDismiss = onDismiss
        )
        ToDoDetailsDialog.TIME -> TimePickerDialog(
            initialTime = uiState.time,
            onConfirm = onTimeSelected,
            onDismiss = onDismiss
        )
        ToDoDetailsDialog.CUSTOM_OFFSET -> EnterOffsetDialog(
            initialOffset = uiState.offsetInMinutes,
            onSave = onOffsetSelected,
            onDismiss = onDismiss
        )
        ToDoDetailsDialog.DELETE_ONE_TIME -> SunnahAssistantAlertDialog(
            title = stringResource(R.string.delete_to_do_title),
            message = stringResource(R.string.delete_to_do_confirmation),
            confirmText = stringResource(R.string.yes),
            onConfirm = onDeleteOneTime,
            onDismiss = onDismiss,
            dismissText = stringResource(R.string.no)
        )
        ToDoDetailsDialog.DELETE_REPEATING -> DeleteToDoDialog(
            dateFormatted = uiState.deletionDateLabel,
            showFutureRepetitions = uiState.canDeleteFutureRepetitions,
            onDelete = onDeleteRepeating,
            onDismiss = onDismiss
        )
        null -> Unit
    }
}
