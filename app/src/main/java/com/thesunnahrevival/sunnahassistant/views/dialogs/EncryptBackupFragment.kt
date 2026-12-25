package com.thesunnahrevival.sunnahassistant.views.dialogs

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

class EncryptBackupFragment : BottomSheetDialogFragment() {
    private var mListener: EncryptBackupFragmentListener? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        isCancelable = false
        if (mListener == null) {
            dismiss()
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    var isEncryptionEnabled by rememberSaveable { mutableStateOf(true) }
                    var password by rememberSaveable { mutableStateOf("") }
                    var confirmPassword by rememberSaveable { mutableStateOf("") }
                    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
                    var confirmPasswordError by rememberSaveable { mutableStateOf<String?>(null) }

                    Surface(color = MaterialTheme.extendedColors.cardBackground) {
                        EncryptBackupSheet(
                            isEncryptionEnabled = isEncryptionEnabled,
                            password = password,
                            confirmPassword = confirmPassword,
                            passwordError = passwordError,
                            confirmPasswordError = confirmPasswordError,
                            onEncryptionToggle = { isEncryptionEnabled = it },
                            onPasswordChange = {
                                password = it
                                if (passwordError != null) passwordError = null
                            },
                            onConfirmPasswordChange = {
                                confirmPassword = it
                                if (confirmPasswordError != null) confirmPasswordError = null
                            },
                            onBackupClick = {
                                if (isEncryptionEnabled) {
                                    var hasError = false
                                    if (password.isBlank()) {
                                        passwordError = getString(R.string.password_cannot_be_blank)
                                        hasError = true
                                    }
                                    if (confirmPassword.isBlank()) {
                                        confirmPasswordError = getString(R.string.password_cannot_be_blank)
                                        hasError = true
                                    }
                                    if (!hasError && password != confirmPassword) {
                                        confirmPasswordError = getString(R.string.password_doesnt_match)
                                        hasError = true
                                    }
                                    if (!hasError) {
                                        mListener?.onBackupDataClick(password)
                                        dismiss()
                                    }
                                } else {
                                    mListener?.onBackupDataClick(null)
                                    dismiss()
                                }
                            },
                            onCancelClick = {
                                mListener?.onBackupDataClick("")
                                dismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    fun setListener(listener: EncryptBackupFragmentListener) {
        mListener = listener
    }

    interface EncryptBackupFragmentListener {
        fun onBackupDataClick(password: String?)
    }
}