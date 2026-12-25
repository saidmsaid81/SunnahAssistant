package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

class EnterDecryptionPasswordFragment : BottomSheetDialogFragment() {

    private var mListener: EnterDecryptionPasswordFragmentListener? = null
    private var mUri: Uri? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        isCancelable = false
        if (mListener == null || mUri == null) {
            dismiss()
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    var password by rememberSaveable { mutableStateOf("") }
                    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

                    Surface(color = MaterialTheme.extendedColors.cardBackground) {
                        EnterDecryptionPasswordSheet(
                            password = password,
                            errorMessage = errorMessage,
                            onPasswordChange = {
                                password = it
                                if (errorMessage != null) errorMessage = null
                            },
                            onRestoreClick = {
                                if (password.isBlank()) {
                                    errorMessage = getString(R.string.password_cannot_be_blank)
                                } else {
                                    mListener?.onRestoreEncryptedDataClick(mUri, password)
                                    dismiss()
                                }
                            },
                            onCancelClick = {
                                mListener?.onRestoreEncryptedDataClick(null, "")
                                dismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    fun setListener(listener: EnterDecryptionPasswordFragmentListener) {
        mListener = listener
    }

    fun setDataUri(uri: Uri?) {
        mUri = uri
    }

    interface EnterDecryptionPasswordFragmentListener {
        fun onRestoreEncryptedDataClick(uri: Uri?, password: String)
    }
}