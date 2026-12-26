package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

class ResolveMalformedToDosFragment : SunnahAssistantFragment() {

    override fun createScreenBars(default: ScreenBars) =
        default.copy(showUpArrow = false, backExitsApp = true)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        mainActivityViewModel.getSettings().observe(viewLifecycleOwner) {
            mainActivityViewModel.settingsValue = it
        }

        val malformedToDosFlow = mainActivityViewModel.getMalformedToDos()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    val malformedToDos by malformedToDosFlow.collectAsState(initial = null)

                    var isConfirmingDeleteAll by rememberSaveable { mutableStateOf(false) }

                    LaunchedEffect(malformedToDos) {
                        if (malformedToDos != null && malformedToDos!!.isEmpty()) {
                            findNavController().navigateUp()
                        }
                    }

                    ResolveMalformedToDosScreen(
                        malformedToDos = malformedToDos ?: emptyList(),
                        onFixClick = { toDo -> onFixClickListener(toDo) },
                        onDeleteClick = { toDo -> onDeleteClickListener(toDo) },
                        onDeleteAllClick = { isConfirmingDeleteAll = true }
                    )
                    if (isConfirmingDeleteAll) {
                        SunnahAssistantAlertDialog(
                            title = stringResource(R.string.delete_all_malformed_todos),
                            message = stringResource(R.string.confirm_deleting_malformed_to_dos),
                            confirmText = stringResource(R.string.yes),
                            onConfirm = {
                                isConfirmingDeleteAll = false
                                deleteAll(malformedToDos.orEmpty())
                            },
                            onDismiss = { isConfirmingDeleteAll = false },
                            dismissText = stringResource(R.string.no)
                        )
                    }
                }
            }
        }
    }

    private fun deleteAll(toDos: List<ToDo>) {
        mainActivityViewModel.deleteListOfToDos(toDos)
        Toast.makeText(requireContext(), R.string.delete_to_do, Toast.LENGTH_LONG).show()
        findNavController().navigateUp()
    }

    private fun onFixClickListener(toDo: ToDo) {
        mainActivityViewModel.isToDoTemplate = true
        mainActivityViewModel.selectedToDo = toDo
        findNavController().navigate(R.id.toDoDetailsFragment)
    }

    private fun onDeleteClickListener(toDo: ToDo) {
        mainActivityViewModel.deleteToDo(toDo)
        // Shown by the activity: deleting the last to-do closes this screen, and Undo must stay.
        (activity as? MainActivity)?.showSnackbar(
            message = getString(R.string.delete_to_do),
            actionLabel = getString(R.string.undo_delete)
        ) { mainActivityViewModel.insertToDo(toDo) }
    }
}
