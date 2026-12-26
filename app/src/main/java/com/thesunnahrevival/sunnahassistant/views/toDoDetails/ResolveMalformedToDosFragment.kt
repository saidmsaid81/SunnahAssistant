package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

class ResolveMalformedToDosFragment : SunnahAssistantFragment() {

    override fun createScreenBars(default: ScreenBars) =
        default.copy(showUpArrow = false, backExitsApp = true)

    private var composeRootView: View? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        mainActivityViewModel.getSettings().observe(viewLifecycleOwner) {
            mainActivityViewModel.settingsValue = it
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            composeRootView = this
            setContent {
                SunnahAssistantTheme {
                    val malformedToDos by mainActivityViewModel.getMalformedToDos()
                        .collectAsState(initial = null)

                    LaunchedEffect(malformedToDos) {
                        if (malformedToDos != null && malformedToDos!!.isEmpty()) {
                            findNavController().navigateUp()
                        }
                    }

                    ResolveMalformedToDosScreen(
                        malformedToDos = malformedToDos ?: emptyList(),
                        onFixClick = { toDo -> onFixClickListener(toDo) },
                        onDeleteClick = { toDo -> onDeleteClickListener(toDo) },
                        onDeleteAllClick = {
                            malformedToDos?.let { showDeleteAllDialog(it) }
                        }
                    )
                }
            }
        }
    }

    private fun showDeleteAllDialog(toDos: List<ToDo>) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.delete_all_malformed_todos))
            .setMessage(getString(R.string.confirm_deleting_malformed_to_dos))
            .setPositiveButton(R.string.yes) { _, _ ->
                mainActivityViewModel.deleteListOfToDos(toDos)
                Toast.makeText(requireContext(), R.string.delete_to_do, Toast.LENGTH_LONG).show()
                findNavController().navigateUp()
            }
            .setNegativeButton(R.string.no) { _, _ -> }
            .show()
    }

    private fun onFixClickListener(toDo: ToDo) {
        mainActivityViewModel.isToDoTemplate = true
        mainActivityViewModel.selectedToDo = toDo
        findNavController().navigate(R.id.toDoDetailsFragment)
    }

    private fun onDeleteClickListener(toDo: ToDo) {
        val root = composeRootView ?: return
        mainActivityViewModel.deleteToDo(toDo)
        Snackbar.make(
            root, getString(R.string.delete_to_do),
            Snackbar.LENGTH_LONG
        ).apply {
            view.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.fabColor))
            setAction(getString(R.string.undo_delete)) { mainActivityViewModel.insertToDo(toDo) }
            setActionTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
            show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        composeRootView = null
    }
}