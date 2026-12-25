package com.thesunnahrevival.sunnahassistant.views.others

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

data class WelcomeUiState(
    val shareAnonymousUsageData: Boolean = true,
    val isSettingUp: Boolean = false,
    val isReady: Boolean = false
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
    onShareUsageDataChange: (Boolean) -> Unit,
    onGetStartedClick: () -> Unit,
    onReadPrivacyPolicyClick: () -> Unit,
    checkboxResourceId: String = "checkbox"
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
        color = extendedColors.screenBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.welcome),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = extendedColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.tagline),
                    fontSize = 16.sp,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onGetStartedClick,
                    enabled = uiState.isReady && !uiState.isSettingUp,
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = MaterialTheme.colors.primary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_setup),
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.isSettingUp) {
                    CircularProgressIndicator(color = MaterialTheme.colors.primary)
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            onShareUsageDataChange(!uiState.shareAnonymousUsageData)
                        }
                    ) {
                        Checkbox(
                            checked = uiState.shareAnonymousUsageData,
                            onCheckedChange = onShareUsageDataChange,
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colors.primary,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier.testTag(checkboxResourceId)
                        )
                        Text(
                            text = stringResource(R.string.share_anonymous_usage_data_string),
                            color = extendedColors.textPrimary,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            if (!uiState.isSettingUp) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.by_continuing_to_use_this_app_you_agree_to_this_site_privacy_policy),
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        color = extendedColors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onReadPrivacyPolicyClick,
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
    }
}
