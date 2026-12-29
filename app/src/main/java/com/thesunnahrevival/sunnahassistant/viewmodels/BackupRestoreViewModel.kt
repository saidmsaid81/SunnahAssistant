package com.thesunnahrevival.sunnahassistant.viewmodels

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.repositories.BackupRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.RestoreResult
import kotlinx.coroutines.CoroutineDispatcher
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
class BackupRestoreViewModel(
    private val savedState: SavedStateHandle,
    private val backupRepository: BackupRepository,
    private val usageAnalytics: UsageAnalytics,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _progress = MutableStateFlow(
        if (savedState.get<Boolean>(ARG_IS_DATA_RESTORED) == true) {
            BackupRestoreProgress.Restored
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

    /** Uses the password from [onEncryptionChosen]. */
    fun backUp(uri: Uri) {
        val password = savedState.get<String>(STATE_PASSWORD)
        savedState.remove<String>(STATE_PASSWORD)
        _progress.value = BackupRestoreProgress.BackingUp
        viewModelScope.launch {
            val isSuccessful = runToTheEnd { backupRepository.backUp(uri, password) }
            if (isSuccessful) usageAnalytics.countUsed(AppFeature.BACK_UP)
            endOperation(
                if (isSuccessful) BackupRestoreProgress.BackedUp else BackupRestoreProgress.BackupFailed
            )
        }
    }

    /** Asks for a password if the backup at [uri] needs one and there is no [password]. */
    fun restore(uri: Uri, password: String? = null) {
        savedState[STATE_ENCRYPTED_BACKUP_URI] = null
        _progress.value = BackupRestoreProgress.Restoring
        viewModelScope.launch {
            val result = runToTheEnd {
                if (password == null) {
                    backupRepository.restore(uri)
                } else {
                    backupRepository.restoreEncrypted(uri, password)
                }
            }
            when (result) {
                RestoreResult.PasswordNeeded -> savedState[STATE_ENCRYPTED_BACKUP_URI] = uri
                RestoreResult.Restored -> {
                    usageAnalytics.countUsed(AppFeature.RESTORE)
                    endOperation(BackupRestoreProgress.Restored)
                }
                is RestoreResult.Failure -> endOperation(BackupRestoreProgress.RestoreFailed(result))
            }
        }
    }

    /** Leaving the screen must not stop halfway through replacing the database. */
    private suspend fun <T> runToTheEnd(operation: suspend () -> T): T =
        withContext(ioDispatcher + NonCancellable) { operation() }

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
    data object BackedUp : BackupRestoreProgress
    data object BackupFailed : BackupRestoreProgress
    data class RestoreFailed(val reason: RestoreResult.Failure) : BackupRestoreProgress

    /** Also shown again once the app has restarted, see [BackupRestoreViewModel.ARG_IS_DATA_RESTORED]. */
    data object Restored : BackupRestoreProgress
}
