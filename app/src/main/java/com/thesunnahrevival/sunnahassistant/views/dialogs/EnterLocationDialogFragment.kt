package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel

class EnterLocationDialogFragment : DialogFragment() {

    interface EnterLocationDialogListener {
        fun onLocationSaved()
        fun onLocationDialogCancelled()
    }

    private var mViewModel: SunnahAssistantViewModel? = null
    private var listener: EnterLocationDialogListener? = null

    fun setListener(listener: EnterLocationDialogListener) {
        this.listener = listener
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

        mViewModel = ViewModelProvider(requireActivity())[SunnahAssistantViewModel::class.java]

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    val initialLocation = mViewModel?.settingsValue?.formattedAddress ?: ""
                    var locationInput by rememberSaveable { mutableStateOf(initialLocation) }
                    var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }
                    var isError by rememberSaveable { mutableStateOf(false) }
                    var isLoading by rememberSaveable { mutableStateOf(false) }

                    EnterLocationDialog(
                        locationInput = locationInput,
                        statusMessage = statusMessage,
                        isError = isError,
                        isLoading = isLoading,
                        locationTestTag = "${BuildConfig.APPLICATION_ID}:id/location",
                        onLocationInputChange = {
                            locationInput = it
                            if (isError) {
                                isError = false
                                statusMessage = null
                            }
                        },
                        onSave = {
                            if (locationInput.isBlank()) {
                                statusMessage = getString(R.string.location_cannot_be_empty)
                                isError = true
                                return@EnterLocationDialog
                            }
                            val vm = mViewModel
                            if (vm?.isDeviceOffline == false) {
                                isLoading = true
                                isError = false
                                statusMessage = getString(R.string.updating)
                                vm.getGeocodingData(locationInput.trim())
                                vm.messages.observe(viewLifecycleOwner) { message: String ->
                                    if (message.matches("Successful".toRegex())) {
                                        Toast.makeText(
                                            requireContext(),
                                            R.string.location_updated_successfully,
                                            Toast.LENGTH_LONG
                                        ).show()
                                        listener?.onLocationSaved()
                                        dismiss()
                                    } else {
                                        isLoading = false
                                        isError = true
                                        statusMessage = message
                                    }
                                }
                            } else {
                                isError = true
                                statusMessage = getString(R.string.error_updating_location)
                            }
                        },
                        onCancel = {
                            listener?.onLocationDialogCancelled()
                            dismiss()
                        }
                    )
                }
            }
        }
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        listener?.onLocationDialogCancelled()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}
