package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

data class LayoutSettingsUiState(
    val selectedThemeLabel: String,
    val selectedOptionIndex: Int,
    val themeOptions: List<String>
)

@Composable
fun LayoutSettingsScreen(
    uiState: LayoutSettingsUiState,
    onThemeOptionSelected: (Int) -> Unit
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
                .padding(16.dp)
        ) {
            SettingsSectionHeader(title = stringResource(R.string.layout_and_theme_settings))

            SettingsDropdownRow(
                title = stringResource(R.string.theme),
                selectedValue = uiState.selectedThemeLabel,
                options = uiState.themeOptions,
                selectedIndex = uiState.selectedOptionIndex,
                onOptionSelected = onThemeOptionSelected
            )
        }
    }
}
