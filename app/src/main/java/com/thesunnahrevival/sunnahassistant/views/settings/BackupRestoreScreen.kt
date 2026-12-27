package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

enum class BackupRestoreStatus {
    IN_PROGRESS,
    SUCCESS,
    ERROR
}

data class BackupRestoreUiState(
    val options: List<String>,
    val statusMessage: String? = null,
    val status: BackupRestoreStatus? = null
)

@Composable
fun BackupRestoreScreen(
    uiState: BackupRestoreUiState,
    onOptionClick: (Int) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            SettingsSectionHeader(
                title = stringResource(R.string.backup_restore_data),
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            uiState.options.forEachIndexed { index, option ->
                SettingsNavigationRow(
                    title = option,
                    onClick = { onOptionClick(index) }
                )
                if (index < uiState.options.lastIndex) {
                    Divider(
                        color = extendedColors.divider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SettingsInfoNote(
                text = stringResource(
                    R.string.restoring_app_data_will_delete_all_existing_data_and_replace_it_with_restored_data
                ),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            val statusMessage = uiState.statusMessage
            if (!statusMessage.isNullOrBlank()) {
                val statusColor = when (uiState.status) {
                    BackupRestoreStatus.IN_PROGRESS -> extendedColors.adhanWarning
                    BackupRestoreStatus.SUCCESS -> extendedColors.adhanUpcoming
                    BackupRestoreStatus.ERROR -> extendedColors.danger
                    null -> extendedColors.textSecondary
                }

                Spacer(modifier = Modifier.height(8.dp))

                SettingsInfoNote(
                    text = statusMessage,
                    iconTint = statusColor,
                    textColor = statusColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
