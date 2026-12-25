package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EnterLocationDialog(
    locationInput: String,
    statusMessage: String?,
    isError: Boolean,
    isLoading: Boolean,
    onLocationInputChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    locationTestTag: String? = null
) {
    val extendedColors = MaterialTheme.extendedColors

    SunnahAssistantDialogContent(
        title = stringResource(R.string.location_hint),
        positiveButtonText = stringResource(R.string.save).uppercase(),
        onPositiveClick = onSave,
        positiveButtonEnabled = !isLoading,
        negativeButtonText = stringResource(R.string.cancel).uppercase(),
        onNegativeClick = onCancel,
        modifier = modifier.semantics { testTagsAsResourceId = true }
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
                .then(
                    if (locationTestTag != null) Modifier.testTag(locationTestTag) else Modifier
                )
        )
    }
}
