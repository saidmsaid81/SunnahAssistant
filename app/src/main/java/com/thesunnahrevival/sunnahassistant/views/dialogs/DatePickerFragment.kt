package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.customviews.clampCalendarDate
import java.time.LocalDate

class DatePickerFragment : BottomSheetDialogFragment() {

    private var mListener: OnDateSelectedListener? = null

    override fun onStart() {
        super.onStart()
        // Forces the sheet to appear at max height even on landscape
        (view?.parent as? View)?.let { parent ->
            BottomSheetBehavior.from(parent).state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        if (mListener == null) {
            Log.e("Date Picker Error", "Please implement OnDateSelectedListener ")
            dismiss()
        }

        val now = LocalDate.now()
        val args = arguments
        val dayArgument = args?.getInt(DAY, now.dayOfMonth) ?: now.dayOfMonth
        // Plus one for month argument because previous date pickers were 0-indexed (0..11)
        val monthArgument = (args?.getInt(MONTH, now.monthValue - 1) ?: (now.monthValue - 1)) + 1
        val yearArgument = args?.getInt(YEAR, now.year) ?: now.year
        val showAllMonths = args?.getBoolean(SHOWALLMONTHS, true) ?: true
        val showHijriDate = args?.getBoolean(SHOWHIJRIDATE, true) ?: true

        val month = if (monthArgument in 1..12) {
            monthArgument
        } else {
            Log.e("Date Picker Error", "Please provide a valid month (From 0..11)")
            now.monthValue
        }

        val year = if (yearArgument > 0) {
            yearArgument
        } else {
            Log.e("Date Picker Error", "Please provide a valid year (Should be more than 0)")
            now.year
        }

        val lengthOfMonth = LocalDate.of(year, month, 1).lengthOfMonth()
        val day = if ((showAllMonths && dayArgument in 1..lengthOfMonth) ||
            (!showAllMonths && dayArgument in 1..31)
        ) {
            dayArgument
        } else {
            Log.e("Date Picker Error", "Please provide a valid day of month between 1 and 28/31")
            1
        }

        val initialDate = if (showAllMonths) {
            clampCalendarDate(LocalDate.of(year, month, day), now)
        } else {
            LocalDate.of(2017, 1, day)
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    var selectedDate by remember { mutableStateOf(initialDate) }

                    DatePickerSheet(
                        selectedDate = selectedDate,
                        today = now,
                        showAllMonths = showAllMonths,
                        showHijriDate = showHijriDate,
                        onDateSelected = { selectedDate = it },
                        onConfirm = {
                            mListener?.onDateSelected(
                                selectedDate.dayOfMonth,
                                if (showAllMonths) selectedDate.month.ordinal else 12,
                                if (showAllMonths) selectedDate.year else 0
                            )
                            dismiss()
                        },
                        onCancel = { dismiss() }
                    )
                }
            }
        }
    }

    fun setListener(listener: OnDateSelectedListener) {
        mListener = listener
    }

    interface OnDateSelectedListener {
        fun onDateSelected(day: Int, month: Int, year: Int)
    }

    companion object {
        const val DAY = "DAY"
        const val MONTH = "MONTH"
        const val YEAR = "YEAR"
        const val SHOWALLMONTHS = "SHOWALLMONTHS"
        const val SHOWHIJRIDATE = "SHOWHIJRIDATE"
    }
}