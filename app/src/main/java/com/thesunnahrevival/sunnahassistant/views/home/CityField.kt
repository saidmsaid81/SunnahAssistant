package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.Icons
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.LocationTextField

/** The field for a city that is not known yet, or is being changed. [errorMessage] is the reason the last typed city was not saved. */
@Composable
internal fun CityField(
    initialCity: String,
    isSearching: Boolean,
    errorMessage: String?,
    onInputChange: () -> Unit,
    onSearch: (String) -> Unit
) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialCity, TextRange(initialCity.length)))
    }
    val focusRequester = remember { FocusRequester() }
    // Without a city, the keyboard would hide the rest of the screen before it has been seen.
    LaunchedEffect(Unit) { if (initialCity.isNotEmpty()) focusRequester.requestFocus() }

    fun search() {
        if (!isSearching) onSearch(input.text.trim())
    }

    Column(
        modifier = Modifier.padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.city),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        LocationTextField(
            value = input,
            onValueChange = {
                // Moving the cursor also comes here, and must not clear the error message
                val isTextChanged = it.text != input.text
                input = it
                if (isTextChanged) onInputChange()
            },
            isError = errorMessage != null,
            modifier = Modifier.focusRequester(focusRequester),
            onSearch = ::search,
            trailingIcon = { SearchButton(isSearching, ::search) }
        )
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.extendedColors.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

@Composable
private fun SearchButton(isSearching: Boolean, onClick: () -> Unit) {
    if (isSearching) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
    } else {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.search),
                tint = MaterialTheme.extendedColors.brand
            )
        }
    }
}
