package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState

/** [onShowSnackbar] must outlive this screen: deleting the last to-do closes it, and Undo must stay. */
@Composable
fun ResolveMalformedToDosRoute(
    mainViewModel: SunnahAssistantViewModel,
    onOpenToDoDetails: () -> Unit,
    onShowSnackbar: (message: String, actionLabel: String, onAction: () -> Unit) -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    // To-Do Details reads the settings that this keeps up to date.
    rememberSettingsState(mainViewModel)
    val malformedToDos by produceState<List<ToDo>?>(initialValue = null, mainViewModel) {
        mainViewModel.getMalformedToDos().collect { value = it }
    }
    var isConfirmingDeleteAll by rememberSaveable { mutableStateOf(false) }

    val isEverythingResolved = malformedToDos?.isEmpty() == true
    LaunchedEffect(isEverythingResolved) {
        if (isEverythingResolved) onFinished()
    }

    ResolveMalformedToDosScreen(
        malformedToDos = malformedToDos.orEmpty(),
        onFixClick = { toDo ->
            mainViewModel.isToDoTemplate = true
            mainViewModel.selectedToDo = toDo
            onOpenToDoDetails()
        },
        onDeleteClick = { toDo ->
            mainViewModel.deleteToDo(toDo)
            onShowSnackbar(
                context.getString(R.string.delete_to_do),
                context.getString(R.string.undo_delete)
            ) { mainViewModel.insertToDo(toDo) }
        },
        onDeleteAllClick = { isConfirmingDeleteAll = true }
    )
    if (isConfirmingDeleteAll) {
        SunnahAssistantAlertDialog(
            title = stringResource(R.string.delete_all_malformed_todos),
            message = stringResource(R.string.confirm_deleting_malformed_to_dos),
            confirmText = stringResource(R.string.yes),
            onConfirm = {
                isConfirmingDeleteAll = false
                mainViewModel.deleteListOfToDos(malformedToDos.orEmpty())
                Toast.makeText(context, R.string.delete_to_do, Toast.LENGTH_LONG).show()
            },
            onDismiss = { isConfirmingDeleteAll = false },
            dismissText = stringResource(R.string.no)
        )
    }
}
