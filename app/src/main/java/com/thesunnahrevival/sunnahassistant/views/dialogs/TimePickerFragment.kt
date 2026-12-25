package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.app.Dialog
import android.app.TimePickerDialog
import android.app.TimePickerDialog.OnTimeSetListener
import android.os.Bundle
import android.text.format.DateFormat
import android.util.Log
import android.widget.TimePicker
import androidx.fragment.app.DialogFragment
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.getTimestampInSeconds
import java.util.Calendar

class TimePickerFragment : DialogFragment(), OnTimeSetListener {

    private var mListener: OnTimeSetListener? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (mListener == null) {
            Log.e(TAG, "Please implement TimePickerFragment.OnTimeSetListener")
            dismiss()
        }

        val calendar = Calendar.getInstance()
        var hour = calendar[Calendar.HOUR_OF_DAY]
        var minute = calendar[Calendar.MINUTE]

        val timeSet = arguments?.getString(TIMESET)
        if (!timeSet.isNullOrBlank()) {
            try {
                val parts = timeSet.split(":")
                if (parts.size >= 2) {
                    hour = parts[0].trim().toInt()
                    minute = parts[1].trim().take(2).toInt()
                }
            } catch (e: NumberFormatException) {
                Log.e(TAG, "String cannot be converted to valid time: $timeSet", e)
            }
        }

        return TimePickerDialog(
            requireContext(),
            this,
            hour,
            minute,
            DateFormat.is24HourFormat(requireContext())
        )
    }

    override fun onTimeSet(view: TimePicker, hourOfDay: Int, minute: Int) {
        val hour: String
        val amOrPm: String

        if (view.is24HourView) {
            hour = hourOfDay.toString()
            amOrPm = ""
        } else if (hourOfDay < 12) {
            hour = if (hourOfDay == 0) "12" else hourOfDay.toString()
            amOrPm = " am"
        } else {
            hour = if (hourOfDay == 12) "12" else (hourOfDay - 12).toString()
            amOrPm = " pm"
        }

        val formattedHour = if (hour.length == 1) "0$hour" else hour
        val formattedMinute = if (minute < 10) "0$minute" else minute.toString()
        val timeString = "$formattedHour:$formattedMinute$amOrPm"

        val timeInMilliseconds = getTimestampInSeconds(timeString) * 1000
        mListener?.onTimeSet(formatTimeInMilliseconds(requireContext(), timeInMilliseconds))
    }

    fun setListener(listener: OnTimeSetListener) {
        mListener = listener
    }

    interface OnTimeSetListener {
        fun onTimeSet(timeString: String)
    }

    companion object {
        private const val TAG = "TimePickerFragment"
        const val TIMESET = "TIMESET"

        fun newInstance(timeSet: String?): TimePickerFragment {
            return TimePickerFragment().apply {
                arguments = Bundle().apply {
                    putString(TIMESET, timeSet)
                }
            }
        }
    }
}