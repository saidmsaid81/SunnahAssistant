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
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.TO_DO_ID
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel

class SnoozeOptionsFragment : DialogFragment() {

    private lateinit var mViewModel: SunnahAssistantViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            requestFeature(Window.FEATURE_NO_TITLE)
        }

        mViewModel = ViewModelProvider(requireActivity())[SunnahAssistantViewModel::class.java]
        val optionsList = resources.getStringArray(R.array.snooze_options).toList()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    SnoozeOptionsDialog(
                        options = optionsList,
                        onOptionClick = { position ->
                            val toDoId = arguments?.getInt(TO_DO_ID) ?: 0
                            val minutes = when (position) {
                                0 -> 5
                                1 -> 15
                                2 -> 30
                                3 -> 45
                                4 -> 60
                                else -> 0
                            }
                            mViewModel.snoozeNotification(toDoId, minutes)
                            dismiss()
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
}