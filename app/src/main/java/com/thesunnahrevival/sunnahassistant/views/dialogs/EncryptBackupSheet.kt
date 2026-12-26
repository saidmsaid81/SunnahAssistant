package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsInfoNote
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSwitchRow
import com.thesunnahrevival.sunnahassistant.views.utilities.GrayLine

/** [onBackup] gets the password, or null for a backup without one. Only its buttons close the sheet. */
@Composable
fun EncryptBackupSheet(onBackup: (String?) -> Unit, onCancel: () -> Unit) {
    var isEncryptionEnabled by rememberSaveable { mutableStateOf(true) }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmPasswordError by rememberSaveable { mutableStateOf<String?>(null) }
    val blankError = stringResource(R.string.password_cannot_be_blank)
    val mismatchError = stringResource(R.string.password_doesnt_match)

    SunnahAssistantBottomSheet(
        onDismissRequest = {},
        isCancelable = false,
        backgroundColor = MaterialTheme.extendedColors.cardBackground
    ) {
        EncryptBackupContent(
            isEncryptionEnabled = isEncryptionEnabled,
            password = password,
            confirmPassword = confirmPassword,
            passwordError = passwordError,
            confirmPasswordError = confirmPasswordError,
            onEncryptionToggle = { isEncryptionEnabled = it },
            onPasswordChange = {
                password = it
                passwordError = null
            },
            onConfirmPasswordChange = {
                confirmPassword = it
                confirmPasswordError = null
            },
            onBackupClick = {
                if (isEncryptionEnabled) {
                    passwordError = blankError.takeIf { password.isBlank() }
                    confirmPasswordError = when {
                        confirmPassword.isBlank() -> blankError
                        passwordError == null && password != confirmPassword -> mismatchError
                        else -> null
                    }
                    if (passwordError == null && confirmPasswordError == null) onBackup(password)
                } else {
                    onBackup(null)
                }
            },
            onCancelClick = onCancel
        )
    }
}

@Composable
private fun EncryptBackupContent(
    isEncryptionEnabled: Boolean,
    password: String,
    confirmPassword: String,
    passwordError: String?,
    confirmPasswordError: String?,
    onEncryptionToggle: (Boolean) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onBackupClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        GrayLine(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 16.dp, top = 4.dp)
        )

        Text(
            text = stringResource(R.string.backup_data),
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = extendedColors.textPrimary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(16.dp))

        SettingsSwitchRow(
            title = stringResource(R.string.protect_backup_with_password),
            checked = isEncryptionEnabled,
            onCheckedChange = onEncryptionToggle
        )

        if (isEncryptionEnabled) {
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                placeholder = { Text(stringResource(R.string.protect_with_password)) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = extendedColors.textSecondary
                        )
                    }
                },
                isError = !passwordError.isNullOrBlank(),
                singleLine = true,
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = extendedColors.textPrimary,
                    cursorColor = MaterialTheme.colors.primary,
                    focusedBorderColor = MaterialTheme.colors.primary,
                    unfocusedBorderColor = extendedColors.cardBorder,
                    errorBorderColor = extendedColors.danger,
                    placeholderColor = extendedColors.textTertiary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!passwordError.isNullOrBlank()) {
                Text(
                    text = passwordError,
                    color = extendedColors.danger,
                    style = MaterialTheme.typography.caption,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = onConfirmPasswordChange,
                placeholder = { Text(stringResource(R.string.confirm_password)) },
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = extendedColors.textSecondary
                        )
                    }
                },
                isError = !confirmPasswordError.isNullOrBlank(),
                singleLine = true,
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = extendedColors.textPrimary,
                    cursorColor = MaterialTheme.colors.primary,
                    focusedBorderColor = MaterialTheme.colors.primary,
                    unfocusedBorderColor = extendedColors.cardBorder,
                    errorBorderColor = extendedColors.danger,
                    placeholderColor = extendedColors.textTertiary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!confirmPasswordError.isNullOrBlank()) {
                Text(
                    text = confirmPasswordError,
                    color = extendedColors.danger,
                    style = MaterialTheme.typography.caption,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            SettingsInfoNote(
                text = stringResource(R.string.important_if_you_forget_the_password_there_is_no_way_the_app_can_help_you_retrieve_it)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onCancelClick) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = MaterialTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onBackupClick) {
                Text(
                    text = stringResource(R.string.backup_data),
                    color = MaterialTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
