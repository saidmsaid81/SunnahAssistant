package com.thesunnahrevival.sunnahassistant.views.others

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

data class WelcomeUiState(
    val shareAnonymousUsageData: Boolean = true,
    val isSettingUp: Boolean = false,
    val isReady: Boolean = false
)

private val ButtonShape = RoundedCornerShape(12.dp)

@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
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
                // Empty, so that the greeting sits between the top and the actions
                Spacer(modifier = Modifier)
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
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.body1,
            color = MaterialTheme.extendedColors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SetupActions(
    isReady: Boolean,
    onGetStartedClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    val buttonModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)

    Button(
        onClick = onGetStartedClick,
        enabled = isReady,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            backgroundColor = MaterialTheme.colors.primary,
            contentColor = Color.White
        ),
        modifier = buttonModifier
    ) {
        Text(text = stringResource(R.string.quick_setup), fontWeight = FontWeight.Bold)
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
        onClick = onRestoreClick,
        enabled = isReady,
        shape = ButtonShape,
        border = BorderStroke(1.dp, MaterialTheme.colors.primary),
        colors = ButtonDefaults.outlinedButtonColors(
            backgroundColor = Color.Transparent,
            contentColor = MaterialTheme.colors.primary
        ),
        modifier = buttonModifier
    ) {
        Icon(
            imageVector = Icons.Filled.Restore,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.restore_from_a_backup), fontWeight = FontWeight.Bold)
    }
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
