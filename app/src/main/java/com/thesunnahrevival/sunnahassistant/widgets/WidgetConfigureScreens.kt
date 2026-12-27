package com.thesunnahrevival.sunnahassistant.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsDropdownRow
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSectionHeader
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSwitchRow
import com.thesunnahrevival.sunnahassistant.views.shell.AppTopBar
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

@Immutable
data class WidgetThemeUiState(
    val themeOptions: List<String>,
    val selectedIndex: Int
)

@Immutable
data class HijriDateWidgetUiState(
    val isHijriDateShown: Boolean,
    val isNextToDoShown: Boolean,
    val isErrorShown: Boolean
)

@Composable
fun WidgetThemeScreen(
    uiState: WidgetThemeUiState,
    onThemeSelected: (Int) -> Unit,
    onAddClick: () -> Unit
) {
    WidgetSetupFrame(onAddClick = onAddClick) {
        SettingsDropdownRow(
            title = stringResource(R.string.theme),
            selectedValue = uiState.themeOptions[uiState.selectedIndex],
            options = uiState.themeOptions,
            selectedIndex = uiState.selectedIndex,
            onOptionSelected = onThemeSelected
        )
    }
}

@Composable
fun HijriDateWidgetScreen(
    uiState: HijriDateWidgetUiState,
    onHijriDateChange: (Boolean) -> Unit,
    onNextToDoChange: (Boolean) -> Unit,
    onAddClick: () -> Unit
) {
    WidgetSetupFrame(
        onAddClick = onAddClick,
        error = if (uiState.isErrorShown) {
            stringResource(R.string.enable_at_least_one_option)
        } else {
            null
        }
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.display_hijri_date),
            checked = uiState.isHijriDateShown,
            onCheckedChange = onHijriDateChange
        )
        SettingsSwitchRow(
            title = stringResource(R.string.display_the_next_to_do),
            checked = uiState.isNextToDoShown,
            onCheckedChange = onNextToDoChange
        )
    }
}

/** What both screens share around their [options]. */
@Composable
private fun WidgetSetupFrame(
    onAddClick: () -> Unit,
    error: String? = null,
    options: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.extendedColors
    Surface(modifier = Modifier.fillMaxSize(), color = colors.screenBackground) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            AppTopBar(
                bars = ScreenBars(
                    title = stringResource(R.string.app_name),
                    showUpArrow = false
                ),
                isSearching = false,
                onSearchingChange = {},
                onNavigateUp = {}
            )
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                SettingsSectionHeader(title = stringResource(R.string.setup_widget))
                options()
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = MaterialTheme.colors.primary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 16.dp)
                ) {
                    Text(text = stringResource(R.string.add_widget))
                }
                if (error != null) {
                    Text(
                        text = error,
                        color = colors.danger,
                        style = MaterialTheme.typography.body2,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 8.dp)
                    )
                }
            }
        }
    }
}
