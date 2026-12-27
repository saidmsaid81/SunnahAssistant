package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/** Asks for a new category. [onSave] gets the trimmed name. */
@Composable
fun AddCategoryDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var categoryName by rememberSaveable { mutableStateOf("") }
    var isBlankError by rememberSaveable { mutableStateOf(false) }

    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        AddCategoryDialogContent(
            categoryName = categoryName,
            errorMessage = if (isBlankError) stringResource(R.string.category_cannot_be_blank) else null,
            onCategoryNameChange = {
                categoryName = it
                isBlankError = false
            },
            onSave = {
                if (categoryName.isBlank()) isBlankError = true else onSave(categoryName.trim())
            },
            onCancel = onDismiss
        )
    }
}

@Composable
private fun AddCategoryDialogContent(
    categoryName: String,
    errorMessage: String?,
    onCategoryNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    SunnahAssistantDialogContent(
        title = stringResource(R.string.add_new_category),
        positiveButtonText = stringResource(R.string.save),
        onPositiveClick = onSave,
        negativeButtonText = stringResource(R.string.cancel),
        onNegativeClick = onCancel
    ) {
        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = extendedColors.danger,
                style = MaterialTheme.typography.caption,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }

        OutlinedTextField(
            value = categoryName,
            onValueChange = onCategoryNameChange,
            placeholder = { Text(stringResource(R.string.name_of_the_new_category)) },
            isError = !errorMessage.isNullOrBlank(),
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
    }
}
