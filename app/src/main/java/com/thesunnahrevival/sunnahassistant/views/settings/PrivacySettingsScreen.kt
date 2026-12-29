package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

data class PrivacySettingsUiState(
    val shareAnonymousUsageData: Boolean = true,
    val toggleTitle: String,
    val toggleSubtitle: String? = null
)

@Composable
fun PrivacySettingsScreen(
    uiState: PrivacySettingsUiState,
    onShareUsageDataChange: (Boolean) -> Unit,
    onReadPrivacyPolicyClick: () -> Unit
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
            SettingsSectionHeader(title = stringResource(R.string.privacy_settings))

            SettingsSwitchRow(
                title = uiState.toggleTitle,
                subtitle = uiState.toggleSubtitle,
                checked = uiState.shareAnonymousUsageData,
                onCheckedChange = onShareUsageDataChange
            )

            UsageDataList(
                title = stringResource(R.string.usage_data_collected),
                lines = stringArrayResource(R.array.usage_data_collected_details)
            )
            UsageDataList(
                title = stringResource(R.string.usage_data_never_collected),
                lines = stringArrayResource(R.array.usage_data_never_collected_details)
            )

            Spacer(modifier = Modifier.height(8.dp))

            SettingsInfoNote(
                text = stringResource(R.string.by_continuing_to_use_this_app_you_agree_to_this_site_privacy_policy)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onReadPrivacyPolicyClick,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = MaterialTheme.colors.primary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.read_privacy_policy),
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun UsageDataList(title: String, lines: Array<String>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Text(
            text = title,
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        lines.forEach { line ->
            Text(
                text = "• $line",
                color = MaterialTheme.extendedColors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        }
    }
}
