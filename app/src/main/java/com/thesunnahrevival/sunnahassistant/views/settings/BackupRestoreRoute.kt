package com.thesunnahrevival.sunnahassistant.views.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.RestoreResult
import com.thesunnahrevival.sunnahassistant.viewmodels.BackupRestoreProgress
import com.thesunnahrevival.sunnahassistant.viewmodels.BackupRestoreViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.EncryptBackupSheet
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterDecryptionPasswordSheet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val BACK_UP_OPTION = 0

@Composable
fun BackupRestoreRoute(viewModel: BackupRestoreViewModel) {
    val context = LocalContext.current
    val progress by viewModel.progress.collectAsState()
    val isEncryptSheetOpen by viewModel.isEncryptSheetOpen.collectAsState()
    val encryptedBackupUri by viewModel.encryptedBackupUri.collectAsState()

    val createFile = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.pickedUri
        if (uri == null) {
            viewModel.cancelOperation()
        } else {
            viewModel.backUp(uri)
        }
    }
    val openFile = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.pickedUri
        if (uri == null) {
            viewModel.cancelOperation()
        } else {
            viewModel.restore(uri)
        }
    }

    BackupRestoreScreen(
        uiState = BackupRestoreUiState(
            options = stringArrayResource(R.array.backup_restore_options).toList(),
            statusMessage = getStatusMessage(progress),
            status = getStatus(progress)
        ),
        onOptionClick = { position ->
            when {
                !viewModel.startOperation() ->
                    Toast.makeText(context, R.string.operation_ongoing, Toast.LENGTH_SHORT).show()
                position == BACK_UP_OPTION -> viewModel.openEncryptSheet()
                else -> openFile.launch(createOpenBackupIntent())
            }
        }
    )
    if (isEncryptSheetOpen) {
        EncryptBackupSheet(
            onBackup = { password ->
                viewModel.onEncryptionChosen(password)
                createFile.launch(createSaveBackupIntent())
            },
            onCancel = viewModel::cancelOperation
        )
    }
    encryptedBackupUri?.let { uri ->
        EnterDecryptionPasswordSheet(
            onRestore = { password -> viewModel.restore(uri, password) },
            onCancel = viewModel::cancelOperation
        )
    }
}

private val ActivityResult.pickedUri: Uri?
    get() = data?.data.takeIf { resultCode == Activity.RESULT_OK }

private fun createSaveBackupIntent(): Intent {
    val timestamp = SimpleDateFormat("ddMMyyyy_HHmmss", Locale.ENGLISH).format(Date())
    return Intent(Intent.ACTION_CREATE_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE)
        .setType("application/x-sqlite3")
        .putExtra(Intent.EXTRA_TITLE, "SunnahAssistant_$timestamp.db")
}

private fun createOpenBackupIntent(): Intent =
    Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/octet-stream")

@Composable
private fun getStatusMessage(progress: BackupRestoreProgress): String? = when (progress) {
    BackupRestoreProgress.Idle -> null
    BackupRestoreProgress.BackingUp -> stringResource(R.string.backing_up_data_please_wait)
    BackupRestoreProgress.Restoring -> stringResource(R.string.restoring_data_please_wait)
    BackupRestoreProgress.Restored -> stringResource(R.string.restore_successful)
    BackupRestoreProgress.BackedUp -> stringResource(R.string.backup_successful)
    BackupRestoreProgress.BackupFailed -> stringResource(R.string.backup_failed)
    is BackupRestoreProgress.RestoreFailed -> stringResource(progress.reason.messageId)
}

@get:StringRes
private val RestoreResult.Failure.messageId: Int
    get() = when (this) {
        RestoreResult.Failure.INCORRECT_PASSWORD -> R.string.restore_failed_incorrect_password
        RestoreResult.Failure.INVALID_FILE -> R.string.restore_failed_invalid_file
        RestoreResult.Failure.OTHER -> R.string.restore_failed
    }

private fun getStatus(progress: BackupRestoreProgress): BackupRestoreStatus? = when (progress) {
    BackupRestoreProgress.Idle -> null
    BackupRestoreProgress.BackingUp,
    BackupRestoreProgress.Restoring -> BackupRestoreStatus.IN_PROGRESS
    BackupRestoreProgress.BackedUp,
    BackupRestoreProgress.Restored -> BackupRestoreStatus.SUCCESS
    BackupRestoreProgress.BackupFailed,
    is BackupRestoreProgress.RestoreFailed -> BackupRestoreStatus.ERROR
}
