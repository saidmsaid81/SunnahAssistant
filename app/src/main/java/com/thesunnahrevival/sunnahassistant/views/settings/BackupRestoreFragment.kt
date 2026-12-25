package com.thesunnahrevival.sunnahassistant.views.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.EncryptBackupFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterDecryptionPasswordFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val WRITE_FILE = 0
private const val READ_FILE = 1

class BackupRestoreFragment : SunnahAssistantFragment(),
    EnterDecryptionPasswordFragment.EnterDecryptionPasswordFragmentListener,
    EncryptBackupFragment.EncryptBackupFragmentListener {

    private var password: String? = null
    private var isOperationInProgress = false
    private var statusMessage by mutableStateOf<String?>(null)
    private var status by mutableStateOf<BackupRestoreStatus?>(null)

    private val writeFileActivityResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                updateStatusMessage(getString(R.string.backing_up_data_please_wait), null)
                val currentPassword = this.password
                val backupMessage = if (currentPassword != null) {
                    mainActivityViewModel.backupEncryptedData(result.data?.data, currentPassword)
                } else {
                    mainActivityViewModel.backupPlainData(result.data?.data)
                }
                updateStatusMessage(backupMessage.second, backupMessage.first)
            }
            this.password = null
            isOperationInProgress = false
        }

    private val readFileActivityResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                mainActivityViewModel.viewModelScope.launch(Dispatchers.Main) {
                    updateStatusMessage(getString(R.string.restoring_data_please_wait), null)
                    val restoreMessage = mainActivityViewModel.restorePlainData(result.data?.data)
                    if (restoreMessage.first == null) {
                        val enterDecryptionPasswordFragment =
                            EnterDecryptionPasswordFragment().apply {
                                setListener(this@BackupRestoreFragment)
                                setDataUri(result.data?.data)
                            }
                        enterDecryptionPasswordFragment.show(
                            requireActivity().supportFragmentManager,
                            "enterDecryptionPassword"
                        )
                    } else {
                        updateStatusMessage(restoreMessage.second, restoreMessage.first)
                        isOperationInProgress = false
                    }
                }
            } else {
                isOperationInProgress = false
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        val options = resources.getStringArray(R.array.backup_restore_options).toList()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    BackupRestoreScreen(
                        uiState = BackupRestoreUiState(
                            options = options,
                            statusMessage = statusMessage,
                            status = status
                        ),
                        onOptionClick = { position -> handleOptionClick(position) }
                    )
                }
            }
        }
    }

    private fun handleOptionClick(position: Int) {
        if (isOperationInProgress) {
            Toast.makeText(
                requireContext(),
                getString(R.string.operation_ongoing),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        isOperationInProgress = true
        when (position) {
            WRITE_FILE -> {
                val encryptBackupFragment = EncryptBackupFragment().apply {
                    setListener(this@BackupRestoreFragment)
                }
                encryptBackupFragment.show(
                    requireActivity().supportFragmentManager,
                    "backupData"
                )
            }
            READ_FILE -> {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "application/octet-stream"
                }
                readFileActivityResult.launch(intent)
            }
            else -> isOperationInProgress = false
        }
    }

    private fun updateStatusMessage(message: String, resultStatus: Boolean?) {
        if (message.isBlank()) {
            statusMessage = null
            status = null
            return
        }
        statusMessage = message
        status = when (resultStatus) {
            null -> BackupRestoreStatus.IN_PROGRESS
            true -> BackupRestoreStatus.SUCCESS
            false -> BackupRestoreStatus.ERROR
        }
    }

    override fun onRestoreEncryptedDataClick(uri: Uri?, password: String) {
        if (password.isBlank()) {
            updateStatusMessage("", null)
            isOperationInProgress = false
            return
        }
        mainActivityViewModel.viewModelScope.launch(Dispatchers.Main) {
            val encryptedRestoreMessage = mainActivityViewModel.restoreEncryptedData(uri, password)
            updateStatusMessage(
                encryptedRestoreMessage.second,
                encryptedRestoreMessage.first ?: false
            )
            isOperationInProgress = false
        }
    }

    override fun onBackupDataClick(password: String?) {
        if (password?.isBlank() == true) {
            updateStatusMessage("", null)
            isOperationInProgress = false
        } else {
            val timestamp = SimpleDateFormat("ddMMyyyy_HHmmss", Locale.ENGLISH).format(Date())
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/x-sqlite3"
                putExtra(Intent.EXTRA_TITLE, "SunnahAssistant_$timestamp.db")
            }
            this.password = password
            writeFileActivityResult.launch(intent)
        }
    }
}