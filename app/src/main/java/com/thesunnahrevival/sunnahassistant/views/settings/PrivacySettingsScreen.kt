package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber

data class PrivacySettingsUiState(
    val shareAnonymousUsageData: Boolean = true,
    val toggleTitle: String,
    val toggleSubtitle: String? = null
)

@Composable
fun PrivacySettingsScreen(
    uiState: PrivacySettingsUiState,
    onShareUsageDataChange: (Boolean) -> Unit,
    onSeeEverythingClick: () -> Unit,
    onSendFeedbackClick: () -> Unit,
    onReadPrivacyPolicyClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.extendedColors.screenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            PrivacyCard {
                SettingsSwitchRow(
                    title = uiState.toggleTitle,
                    subtitle = uiState.toggleSubtitle,
                    checked = uiState.shareAnonymousUsageData,
                    onCheckedChange = onShareUsageDataChange,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            NeverIncluded()
            PhonesNotPeople()
            ExampleTiles(uiState.shareAnonymousUsageData)
            Spacer(modifier = Modifier.height(12.dp))
            PrivacyCard {
                SettingsNavigationRow(
                    title = stringResource(R.string.usage_data_see_everything),
                    onClick = onSeeEverythingClick,
                    showTrailingArrow = true
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            PrivacyCard {
                SettingsNavigationRow(
                    title = stringResource(R.string.usage_data_feels_invasive),
                    subtitle = stringResource(R.string.usage_data_feels_invasive_details),
                    onClick = onSendFeedbackClick,
                    showTrailingArrow = true
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            PrivacyCard {
                SettingsNavigationRow(
                    title = stringResource(R.string.read_privacy_policy),
                    subtitle = stringResource(R.string.by_continuing_to_use_this_app_you_agree_to_this_site_privacy_policy),
                    onClick = onReadPrivacyPolicyClick,
                    showTrailingArrow = true
                )
            }
        }
    }
}

@Composable
internal fun PrivacyCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        elevation = 4.dp,
        shape = RoundedCornerShape(12.dp),
        backgroundColor = MaterialTheme.extendedColors.cardBackground,
        modifier = modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
private fun PhonesNotPeople() {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 20.dp, bottom = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.usage_data_phones_not_people),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(R.string.usage_data_phones_not_people_details),
            color = MaterialTheme.extendedColors.textSecondary,
            fontSize = 13.5.sp
        )
    }
}

@Composable
private fun ExampleTiles(isShared: Boolean) {
    SettingsSectionHeader(title = stringResource(R.string.usage_data_what_we_see))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TileRow(
            isShared,
            UsageCount(R.string.usage_data_tile_quran, 205),
            UsageCount(R.string.usage_data_tile_dark_theme, 70)
        )
        TileRow(
            isShared,
            UsageCount(R.string.usage_data_tile_widget, 45),
            UsageCount(R.string.usage_data_tile_android, 50)
        )
    }
}

@Composable
private fun TileRow(isShared: Boolean, vararg counts: UsageCount) {
    val colors = MaterialTheme.extendedColors
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.height(IntrinsicSize.Min)
    ) {
        counts.forEach { count ->
            PrivacyCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics(mergeDescendants = true) {}
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = formatNumber(count.phones),
                        color = if (isShared) MaterialTheme.colors.primary else colors.usageDataOff,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(count.label),
                        color = if (isShared) colors.textSecondary else colors.usageDataOff,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

/** Comes first and with crosses, so that nobody takes it for a list of what is collected. */
@Composable
private fun NeverIncluded() {
    PrivacyCard {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = stringResource(R.string.usage_data_never_included),
                color = MaterialTheme.extendedColors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            NeverIncludedRow(R.string.usage_data_never_voice, R.string.usage_data_never_voice_details)
            NeverIncludedRow(R.string.usage_data_never_reading, R.string.usage_data_never_reading_details)
            NeverIncludedRow(R.string.usage_data_never_prayers)
            NeverIncludedRow(R.string.usage_data_never_to_dos)
            NeverIncludedRow(R.string.usage_data_never_city)
        }
    }
}

@Composable
private fun NeverIncludedRow(@StringRes title: Int, @StringRes details: Int? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = MaterialTheme.colors.primary,
            modifier = Modifier.size(22.dp)
        )
        Column {
            Text(
                text = stringResource(title),
                color = MaterialTheme.extendedColors.textPrimary,
                fontSize = 15.sp
            )
            if (details != null) {
                Text(
                    text = stringResource(details),
                    color = MaterialTheme.extendedColors.textSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}
