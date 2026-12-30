package com.thesunnahrevival.sunnahassistant.views.others

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Restore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton

@Immutable
data class WelcomeUiState(
    val shareAnonymousUsageData: Boolean = true,
    val isSettingUp: Boolean = false,
    val isReady: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH
)

@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
    onLanguageSelect: (AppLanguage) -> Unit,
    onShareUsageDataChange: (Boolean) -> Unit,
    onGetStartedClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onReadPrivacyPolicyClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.extendedColors.screenBackground
    ) {
        BoxWithConstraints(contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                LanguageOptions(uiState.language, isEnabled = !uiState.isSettingUp, onLanguageSelect)
                Greeting(modifier = Modifier.padding(bottom = 24.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (uiState.isSettingUp) {
                        CircularProgressIndicator(color = MaterialTheme.colors.primary)
                    } else {
                        SetupActions(uiState.isReady, onGetStartedClick, onRestoreClick)
                        Spacer(modifier = Modifier.height(12.dp))
                        UsageDataOption(uiState.shareAnonymousUsageData, onShareUsageDataChange)
                        Spacer(modifier = Modifier.height(12.dp))
                        PrivacyPolicyNote(onReadPrivacyPolicyClick)
                    }
                }
            }
        }
    }
}

/** Here too, because someone who does not read this language would not find the settings. */
@Composable
private fun LanguageOptions(selected: AppLanguage, isEnabled: Boolean, onSelect: (AppLanguage) -> Unit) {
    Row(
        modifier = Modifier.padding(bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Language,
            contentDescription = stringResource(R.string.app_language),
            tint = MaterialTheme.extendedColors.brand
        )
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colors.primary, CircleShape)
                .selectableGroup()
        ) {
            AppLanguage.entries.forEach { language ->
                LanguageOption(language, language == selected, isEnabled) { onSelect(language) }
            }
        }
    }
}

@Composable
private fun LanguageOption(language: AppLanguage, isSelected: Boolean, isEnabled: Boolean, onClick: () -> Unit) {
    Text(
        text = language.displayName,
        style = MaterialTheme.typography.body1,
        fontWeight = FontWeight.Bold,
        color = if (isSelected) Color.White else MaterialTheme.extendedColors.brand,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .selectable(isSelected, isEnabled, Role.RadioButton, onClick)
            .background(if (isSelected) MaterialTheme.colors.primary else Color.Transparent)
            .heightIn(min = 48.dp)
            .widthIn(min = 112.dp)
            .padding(horizontal = 16.dp)
            .wrapContentHeight()
    )
}

@Composable
private fun Greeting(modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(12.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.welcome),
            style = MaterialTheme.typography.h5,
            color = MaterialTheme.extendedColors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FeatureRow(
                R.drawable.ic_today,
                stringResource(R.string.welcome_plan_title),
                stringResource(R.string.welcome_plan_text)
            )
            FeatureRow(
                R.drawable.ic_prayer,
                stringResource(R.string.welcome_pray_title),
                stringResource(R.string.welcome_pray_text)
            )
            FeatureRow(
                R.drawable.ic_resources,
                stringResource(R.string.welcome_read_title),
                stringResource(R.string.welcome_read_text)
            )
        }
    }
}

@Composable
private fun FeatureRow(@DrawableRes icon: Int, title: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.extendedColors.brand,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.extendedColors.brandTint)
                .padding(10.dp)
                .size(24.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.extendedColors.textPrimary
            )
            Text(
                text = text,
                style = MaterialTheme.typography.body2,
                color = MaterialTheme.extendedColors.textSecondary
            )
        }
    }
}

@Composable
private fun SetupActions(
    isReady: Boolean,
    onGetStartedClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    PrimaryButton(stringResource(R.string.quick_setup), onGetStartedClick, enabled = isReady)
    Spacer(modifier = Modifier.height(12.dp))
    SecondaryButton(
        text = stringResource(R.string.restore_from_a_backup),
        onClick = onRestoreClick,
        enabled = isReady,
        icon = Icons.Filled.Restore
    )
}

@Composable
private fun UsageDataOption(isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!isChecked) }
    ) {
        Checkbox(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colors.primary,
                checkmarkColor = Color.White
            )
        )
        Text(
            text = stringResource(R.string.share_anonymous_usage_data_string),
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.extendedColors.textPrimary
        )
    }
}

@Composable
private fun PrivacyPolicyNote(onReadPrivacyPolicyClick: () -> Unit) {
    Text(
        text = stringResource(R.string.by_continuing_to_use_this_app_you_agree_to_this_site_privacy_policy),
        style = MaterialTheme.typography.caption,
        color = MaterialTheme.extendedColors.textSecondary,
        textAlign = TextAlign.Center
    )
    TextButton(onClick = onReadPrivacyPolicyClick) {
        Text(
            text = stringResource(R.string.read_privacy_policy),
            color = MaterialTheme.colors.primary,
            fontWeight = FontWeight.Bold
        )
    }
}
