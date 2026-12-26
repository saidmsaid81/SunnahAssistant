package com.thesunnahrevival.sunnahassistant.viewmodels

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds a backup or restore while it runs, so that it survives rotation. What the user is being
 * asked is also kept if Android closes the app while the file picker is open.
 */
class BackupRestoreViewModel(private val savedState: SavedStateHandle) : ViewModel() {

    private val _progress = MutableStateFlow(
        if (savedState.get<Boolean>(ARG_IS_DATA_RESTORED) == true) {
            BackupRestoreProgress.Restored(isAppRestarted = true)
        } else {
            BackupRestoreProgress.Idle
        }
    )
    val progress: StateFlow<BackupRestoreProgress> = _progress.asStateFlow()

    val isEncryptSheetOpen: StateFlow<Boolean> =
        savedState.getStateFlow(STATE_ENCRYPT_SHEET_OPEN, false)

    /** The picked backup that needs a password. */
    val encryptedBackupUri: StateFlow<Uri?> =
        savedState.getStateFlow(STATE_ENCRYPTED_BACKUP_URI, null)

    private var isOperationInProgress = isEncryptSheetOpen.value || encryptedBackupUri.value != null

    /** Returns false if another backup or restore is not finished yet. */
    fun startOperation(): Boolean {
        if (isOperationInProgress) return false
        isOperationInProgress = true
        savedState[ARG_IS_DATA_RESTORED] = false
        _progress.value = BackupRestoreProgress.Idle
        return true
    }

    fun openEncryptSheet() {
        savedState[STATE_ENCRYPT_SHEET_OPEN] = true
    }

    /** A null [password] makes a backup that is not encrypted. */
    fun onEncryptionChosen(password: String?) {
        savedState[STATE_PASSWORD] = password
        savedState[STATE_ENCRYPT_SHEET_OPEN] = false
    }

    fun cancelOperation() {
        savedState.remove<String>(STATE_PASSWORD)
        savedState[STATE_ENCRYPT_SHEET_OPEN] = false
        savedState[STATE_ENCRYPTED_BACKUP_URI] = null
        endOperation(BackupRestoreProgress.Idle)
    }

    /** [writeBackup] gets the password and returns whether it worked, with a message. */
    fun backUp(writeBackup: suspend (password: String?) -> Pair<Boolean, String>) {
        val password = savedState.get<String>(STATE_PASSWORD)
        savedState.remove<String>(STATE_PASSWORD)
        _progress.value = BackupRestoreProgress.BackingUp
        viewModelScope.launch {
            val (isSuccessful, message) = runToTheEnd { writeBackup(password) }
            endOperation(BackupRestoreProgress.Finished(isSuccessful, message))
        }
    }

    /** [restore] returns whether it worked, or null if [uri] needs a password. */
    fun restore(uri: Uri, restore: suspend (Uri) -> Pair<Boolean?, String>) {
        savedState[STATE_ENCRYPTED_BACKUP_URI] = null
        _progress.value = BackupRestoreProgress.Restoring
        viewModelScope.launch {
            val (isSuccessful, message) = runToTheEnd { restore(uri) }
            when (isSuccessful) {
                null -> savedState[STATE_ENCRYPTED_BACKUP_URI] = uri
                true -> endOperation(BackupRestoreProgress.Restored(isAppRestarted = false))
                false -> endOperation(BackupRestoreProgress.Finished(isSuccessful = false, message))
            }
        }
    }

    /** Leaving the screen must not stop halfway through replacing the database. */
    private suspend fun <T> runToTheEnd(operation: suspend () -> T): T =
        withContext(Dispatchers.IO + NonCancellable) { operation() }

    private fun endOperation(result: BackupRestoreProgress) {
        _progress.value = result
        isOperationInProgress = false
    }

    companion object {
        const val ARG_IS_DATA_RESTORED = "is_data_restored"
        private const val STATE_PASSWORD = "backup_password"
        private const val STATE_ENCRYPT_SHEET_OPEN = "encrypt_sheet_open"
        private const val STATE_ENCRYPTED_BACKUP_URI = "encrypted_backup_uri"
    }
}

sealed interface BackupRestoreProgress {
    data object Idle : BackupRestoreProgress
    data object BackingUp : BackupRestoreProgress
    data object Restoring : BackupRestoreProgress
    data class Finished(val isSuccessful: Boolean, val message: String) : BackupRestoreProgress

    /** The app has to restart, because open screens keep reading the old database. */
    data class Restored(val isAppRestarted: Boolean) : BackupRestoreProgress
}
