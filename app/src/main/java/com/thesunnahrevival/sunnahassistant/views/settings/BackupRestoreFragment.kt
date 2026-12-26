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
import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.EncryptBackupSheet
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterDecryptionPasswordSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val WRITE_FILE = 0
private const val READ_FILE = 1

class BackupRestoreFragment : SunnahAssistantFragment() {

    private var password: String? = null
    private var isOperationInProgress = false
    private var statusMessage by mutableStateOf<String?>(null)
    private var status by mutableStateOf<BackupRestoreStatus?>(null)
    private var isEncryptSheetOpen by mutableStateOf(false)
    private var encryptedBackupUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (arguments?.getBoolean(ARG_IS_DATA_RESTORED) == true) {
            updateStatusMessage(getString(R.string.restore_successful), true)
        }
        if (savedInstanceState != null) {
            // Without the password, a backup that should be encrypted would be saved as plain data.
            password = savedInstanceState.getString(STATE_PASSWORD)
            isEncryptSheetOpen = savedInstanceState.getBoolean(STATE_ENCRYPT_SHEET_OPEN)
            encryptedBackupUri = savedInstanceState.getString(STATE_ENCRYPTED_BACKUP_URI)?.toUri()
            isOperationInProgress = isEncryptSheetOpen || encryptedBackupUri != null
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PASSWORD, password)
        outState.putBoolean(STATE_ENCRYPT_SHEET_OPEN, isEncryptSheetOpen)
        outState.putString(STATE_ENCRYPTED_BACKUP_URI, encryptedBackupUri?.toString())
    }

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
                        encryptedBackupUri = result.data?.data
                    } else {
                        onRestoreFinished(restoreMessage.first == true, restoreMessage.second)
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
                    if (isEncryptSheetOpen) {
                        EncryptBackupSheet(
                            onBackup = ::chooseBackupFile,
                            onCancel = {
                                isEncryptSheetOpen = false
                                endOperation()
                            }
                        )
                    }
                    encryptedBackupUri?.let { uri ->
                        EnterDecryptionPasswordSheet(
                            onRestore = { password -> restoreEncryptedData(uri, password) },
                            onCancel = {
                                encryptedBackupUri = null
                                endOperation()
                            }
                        )
                    }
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
        arguments?.remove(ARG_IS_DATA_RESTORED)
        updateStatusMessage("", null)
        when (position) {
            WRITE_FILE -> isEncryptSheetOpen = true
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

    private fun endOperation() {
        updateStatusMessage("", null)
        isOperationInProgress = false
    }

    private fun restoreEncryptedData(uri: Uri, password: String) {
        encryptedBackupUri = null
        mainActivityViewModel.viewModelScope.launch(Dispatchers.Main) {
            val encryptedRestoreMessage = mainActivityViewModel.restoreEncryptedData(uri, password)
            onRestoreFinished(encryptedRestoreMessage.first == true, encryptedRestoreMessage.second)
        }
    }

    private fun onRestoreFinished(isSuccessful: Boolean, message: String) {
        updateStatusMessage(message, isSuccessful)
        isOperationInProgress = false
        if (isSuccessful) (activity as? MainActivity)?.restartAfterRestore()
    }

    /** A null [password] makes a backup that is not encrypted. */
    private fun chooseBackupFile(password: String?) {
        isEncryptSheetOpen = false
        val timestamp = SimpleDateFormat("ddMMyyyy_HHmmss", Locale.ENGLISH).format(Date())
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/x-sqlite3"
            putExtra(Intent.EXTRA_TITLE, "SunnahAssistant_$timestamp.db")
        }
        this.password = password
        writeFileActivityResult.launch(intent)
    }

    companion object {
        const val ARG_IS_DATA_RESTORED = "is_data_restored"
        private const val STATE_PASSWORD = "backup_password"
        private const val STATE_ENCRYPT_SHEET_OPEN = "encrypt_sheet_open"
        private const val STATE_ENCRYPTED_BACKUP_URI = "encrypted_backup_uri"
    }
}
