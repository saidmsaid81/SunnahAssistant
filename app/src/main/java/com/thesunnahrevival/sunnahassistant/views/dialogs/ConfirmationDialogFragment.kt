package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import com.thesunnahrevival.sunnahassistant.R

class ConfirmationDialogFragment : DialogFragment() {

    var mListener: DialogInterface.OnClickListener? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialogTitle = arguments?.getString(ARG_TITLE) ?: title
        val dialogMessage = arguments?.getString(ARG_MESSAGE) ?: text
        val dialogPositiveLabel = arguments?.getString(ARG_POSITIVE_LABEL) ?: positiveLabel

        val builder = AlertDialog.Builder(requireContext())
            .setTitle(dialogTitle)
            .setMessage(dialogMessage)
            .setNegativeButton(getString(R.string.cancel)) { _, _ -> dismiss() }

        if (mListener != null && dialogPositiveLabel.isNotBlank()) {
            builder.setPositiveButton(dialogPositiveLabel, mListener)
        }

        return builder.create()
    }

    companion object {
        const val ARG_TITLE = "title"
        const val ARG_MESSAGE = "text"
        const val ARG_POSITIVE_LABEL = "positiveLabel"

        // Retained for backward-compatibility with legacy caller PrayerTimeSettingsFragment until Slice 7a
        var title = ""
        var text = ""
        var positiveLabel = ""

        fun newInstance(
            title: String,
            message: String,
            positiveLabel: String
        ): ConfirmationDialogFragment {
            return ConfirmationDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_MESSAGE, message)
                    putString(ARG_POSITIVE_LABEL, positiveLabel)
                }
            }
        }
    }
}
