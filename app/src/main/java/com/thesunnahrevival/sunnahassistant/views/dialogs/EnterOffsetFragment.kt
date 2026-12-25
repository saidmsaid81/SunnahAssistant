package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import kotlin.math.abs

class EnterOffsetFragment : DialogFragment() {
    private var index: Int? = null
    private var listener: EnterOffsetFragmentListener? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        if (listener == null) {
            dismiss()
        }

        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            requestFeature(Window.FEATURE_NO_TITLE)
        }

        val currentValue = arguments?.getInt(CURRENT_VALUE) ?: 0
        val initialHours = (abs(currentValue) / 60).toString()
        val initialMinutes = (abs(currentValue) % 60).toString()
        val initialIsBefore = currentValue < 1

        val offsetOptions = resources.getStringArray(R.array.offset_options).toList()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    var hours by rememberSaveable { mutableStateOf(initialHours) }
                    var minutes by rememberSaveable { mutableStateOf(initialMinutes) }
                    var isBefore by rememberSaveable { mutableStateOf(initialIsBefore) }

                    EnterOffsetDialog(
                        hours = hours,
                        minutes = minutes,
                        isBefore = isBefore,
                        options = offsetOptions,
                        onHoursChange = { hours = it },
                        onMinutesChange = { minutes = it },
                        onOffsetTypeChange = { isBefore = it },
                        onSave = {
                            val h = hours.toIntOrNull() ?: 0
                            val m = minutes.toIntOrNull() ?: 0
                            val offset = (h * 60) + m
                            val finalOffset = if (isBefore) -offset else offset
                            listener?.onOffsetSave(finalOffset, index ?: -1)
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

    fun setListener(listener: EnterOffsetFragmentListener, index: Int) {
        this.listener = listener
        this.index = index
    }

    interface EnterOffsetFragmentListener {
        fun onOffsetSave(offsetInMinutes: Int, index: Int)
    }

    companion object {
        const val CURRENT_VALUE = "currentValue"
    }
}
