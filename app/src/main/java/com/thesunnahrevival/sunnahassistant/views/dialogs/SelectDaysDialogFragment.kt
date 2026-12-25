package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import java.text.DateFormatSymbols
import java.util.TreeSet

class SelectDaysDialogFragment : DialogFragment(), View.OnClickListener {

    private var listener: SelectDaysDialogListener? = null
    private var checkedDaysSet = TreeSet<Int>()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (listener == null) {
            dismiss()
        }

        initializeCheckedDays()

        val booleanArrayOfCheckedDays = BooleanArray(7) { false }

        checkedDaysSet.forEach { dayIndex ->
            if (dayIndex in 1..7) {
                booleanArrayOfCheckedDays[dayIndex - 1] = true
            }
        }

        val weekdays = DateFormatSymbols.getInstance(getLocale()).weekdays
            .filter { it.isNotBlank() }
            .toTypedArray()

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.select_atleast_one_day)
            .setMultiChoiceItems(weekdays, booleanArrayOfCheckedDays) { _, which, isChecked ->
                val day = which + 1
                if (isChecked) {
                    checkedDaysSet.add(day)
                } else {
                    checkedDaysSet.remove(day)
                }
            }
            .setPositiveButton(R.string.ok, null)
            .setNegativeButton(R.string.cancel) { _, _ ->
                dismiss()
            }
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton?.setOnClickListener(this)
        }

        return dialog
    }

    private fun initializeCheckedDays() {
        val daysArgument = arguments?.getSerializable(DAYS)

        val checkedDaysList = if (daysArgument is TreeSet<*>) {
            daysArgument.filterIsInstance<Int>()
        } else {
            emptyList()
        }

        checkedDaysSet = TreeSet<Int>().apply {
            addAll(checkedDaysList)
        }
    }

    override fun onClick(v: View?) {
        if (checkedDaysSet.isEmpty()) {
            Toast.makeText(requireContext(), R.string.select_atleast_one_day, Toast.LENGTH_SHORT)
                .show()
            return
        }
        listener?.onSelectDaysDialogPositiveClick(checkedDaysSet)
        dismiss()
    }

    fun setListener(listener: SelectDaysDialogListener) {
        this.listener = listener
    }

    interface SelectDaysDialogListener {
        fun onSelectDaysDialogPositiveClick(checkedDays: TreeSet<Int>)
    }

    companion object {
        const val DAYS = "days"

        fun newInstance(days: TreeSet<Int>): SelectDaysDialogFragment {
            return SelectDaysDialogFragment().apply {
                arguments = Bundle().apply {
                    putSerializable(DAYS, days)
                }
            }
        }
    }
}