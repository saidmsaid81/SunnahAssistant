package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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

data class HijriDateSettingsUiState(
    val isDisplayHijriDate: Boolean = true,
    val includeHijriDateInCalendar: Boolean = true
)

@Composable
fun HijriDateSettingsScreen(
    uiState: HijriDateSettingsUiState,
    onDisplayHijriDateChange: (Boolean) -> Unit,
    onIncludeHijriDateInCalendarChange: (Boolean) -> Unit,
    onHijriInfoClick: () -> Unit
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
            SettingsSectionHeader(title = stringResource(R.string.hijri_date_settings))

            SettingsSwitchRow(
                title = stringResource(R.string.display_hijri_date_on_the_home_page),
                checked = uiState.isDisplayHijriDate,
                onCheckedChange = onDisplayHijriDateChange
            )

            SettingsSwitchRow(
                title = stringResource(R.string.include_hijri_date_in_calendar),
                checked = uiState.includeHijriDateInCalendar,
                onCheckedChange = onIncludeHijriDateInCalendarChange
            )

            Spacer(modifier = Modifier.height(8.dp))

            SettingsInfoNote(
                text = stringResource(
                    R.string.hijri_date_is_based_on_umm_al_qura_calendar_read_more_on_umm_al_qura_calendar_here_http_www_ummulqura_org_sa_default_aspx
                ),
                onClick = onHijriInfoClick
            )
        }
    }
}
