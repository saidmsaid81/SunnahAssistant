package com.thesunnahrevival.sunnahassistant.views.customviews

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/** A field for a city. [onSearch] is for the search key of the keyboard, which is only there with it. */
@Composable
fun LocationTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val extendedColors = MaterialTheme.extendedColors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(stringResource(R.string.city_name_example)) },
        trailingIcon = trailingIcon,
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            imeAction = if (onSearch != null) ImeAction.Search else ImeAction.Default
        ),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        colors = TextFieldDefaults.outlinedTextFieldColors(
            textColor = extendedColors.textPrimary,
            cursorColor = MaterialTheme.colors.primary,
            focusedBorderColor = MaterialTheme.colors.primary,
            unfocusedBorderColor = extendedColors.cardBorder,
            errorBorderColor = extendedColors.danger,
            placeholderColor = extendedColors.textTertiary
        ),
        modifier = modifier.fillMaxWidth()
    )
}
