package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.formatDate
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.listeners.ToDoItemInteractionListener
import java.util.TreeSet

class DeleteToDoFragment : DialogFragment() {
    private var toDoItemInteractionListener: ToDoItemInteractionListener? = null
    private var onDismissListener: OnDismissListener? = null
    private lateinit var mViewModel: SunnahAssistantViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mViewModel = ViewModelProvider(requireActivity())[SunnahAssistantViewModel::class.java]
        val toDo = arguments?.getSerializable(TODO) as ToDo?

        toDo?.let {
            if (it.isAutomaticPrayerTime()) {
                toDoItemInteractionListener?.showPrayerTimeDeletionError()
                dismiss()
                return
            }

            if (it.frequency == Frequency.OneTime) {
                mViewModel.deleteToDo(it)
                onDismissListener?.onDismiss()
                toDoItemInteractionListener?.showUndoDeleteSnackbar(it)
                dismiss()
                return
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            requestFeature(Window.FEATURE_NO_TITLE)
        }

        val toDo = arguments?.getSerializable(TODO) as ToDo?

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    val dateFormatted = mViewModel.selectedToDoDate.formatDate()
                    val showFutureRepetitions = toDo?.endsOnDate != mViewModel.selectedToDoDate.toString()

                    DeleteToDoDialog(
                        dateFormatted = dateFormatted,
                        showFutureRepetitions = showFutureRepetitions,
                        onDeleteOnlyThisDate = {
                            toDo?.let {
                                val deletedDates = TreeSet(it.deletedDates).apply {
                                    add(mViewModel.selectedToDoDate.toString())
                                }
                                val newToDo = it.copy(deletedDates = deletedDates)
                                mViewModel.insertToDo(newToDo)
                                onDismissListener?.onDismiss()
                                toDoItemInteractionListener?.showUndoDeleteSnackbar(it)
                                dismiss()
                            }
                        },
                        onDeleteFutureRepetitions = {
                            toDo?.let {
                                val newToDo = it.copy(endsOnDate = mViewModel.selectedToDoDate.toString())
                                mViewModel.insertToDo(newToDo)
                                onDismissListener?.onDismiss()
                                toDoItemInteractionListener?.showUndoDeleteSnackbar(it)
                                dismiss()
                            }
                        },
                        onDeleteAll = {
                            toDo?.let {
                                mViewModel.deleteToDo(it)
                                onDismissListener?.onDismiss()
                                toDoItemInteractionListener?.showUndoDeleteSnackbar(it)
                                dismiss()
                            }
                        },
                        onCancel = { dismiss() }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    fun setOnToDoDeleteListener(toDoItemInteractionListener: ToDoItemInteractionListener) {
        this.toDoItemInteractionListener = toDoItemInteractionListener
    }

    fun setOnDismissListener(onDismissListener: OnDismissListener) {
        this.onDismissListener = onDismissListener
    }

    interface OnDismissListener {
        fun onDismiss()
    }

    companion object {
        const val TODO: String = "TODO_ID"
    }
}