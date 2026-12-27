package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/** [errorMessage] is the reason the last typed place could not be saved. */
@Composable
fun EnterLocationDialog(
    initialLocation: String,
    isUpdating: Boolean,
    errorMessage: String?,
    onLocationInputChange: () -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var locationInput by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialLocation, TextRange(initialLocation.length)))
    }

    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        EnterLocationDialogContent(
            locationInput = locationInput,
            statusMessage = if (isUpdating) stringResource(R.string.updating) else errorMessage,
            isError = !isUpdating && errorMessage != null,
            isLoading = isUpdating,
            onLocationInputChange = {
                // Moving the cursor also comes here, and must not clear the error message
                val isTextChanged = it.text != locationInput.text
                locationInput = it
                if (isTextChanged) onLocationInputChange()
            },
            onSave = { onSave(locationInput.text.trim()) },
            onCancel = onDismiss
        )
    }
}

@Composable
private fun EnterLocationDialogContent(
    locationInput: TextFieldValue,
    statusMessage: String?,
    isError: Boolean,
    isLoading: Boolean,
    onLocationInputChange: (TextFieldValue) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val focusRequester = remember { FocusRequester() }
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused

    // The keyboard only opens once the dialog's window has the focus
    LaunchedEffect(isWindowFocused) {
        if (isWindowFocused) focusRequester.requestFocus()
    }

    SunnahAssistantDialogContent(
        title = stringResource(R.string.location_hint),
        positiveButtonText = stringResource(R.string.save).uppercase(),
        onPositiveClick = onSave,
        positiveButtonEnabled = !isLoading,
        negativeButtonText = stringResource(R.string.cancel).uppercase(),
        onNegativeClick = onCancel
    ) {
        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage,
                color = if (isError) extendedColors.danger else extendedColors.textSecondary,
                style = MaterialTheme.typography.caption,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }

        OutlinedTextField(
            value = locationInput,
            onValueChange = onLocationInputChange,
            placeholder = { Text(stringResource(R.string.city_name_example)) },
            isError = isError,
            singleLine = true,
            colors = TextFieldDefaults.outlinedTextFieldColors(
                textColor = extendedColors.textPrimary,
                cursorColor = MaterialTheme.colors.primary,
                focusedBorderColor = MaterialTheme.colors.primary,
                unfocusedBorderColor = extendedColors.cardBorder,
                errorBorderColor = extendedColors.danger,
                placeholderColor = extendedColors.textTertiary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        )
    }
}
