package com.thesunnahrevival.sunnahassistant.views.others

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

data class ChangelogUiState(
    val versionLabel: String,
    val showImportantCard: Boolean = false,
    val showPrivacyPolicyButton: Boolean = false
)

@Composable
fun ChangelogScreen(
    uiState: ChangelogUiState,
    onHelpTranslateClick: () -> Unit,
    onSendFeedbackClick: () -> Unit,
    onRateAppClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val isDark = isSystemInDarkTheme()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.what_s_new),
                color = extendedColors.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = uiState.versionLabel,
                color = extendedColors.textSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (uiState.showImportantCard) {
                ChangelogCard(isDark = isDark) {
                    Text(
                        text = stringResource(R.string.important),
                        color = extendedColors.danger,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.important_changes),
                        color = extendedColors.textPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    if (uiState.showPrivacyPolicyButton) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onPrivacyPolicyClick,
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = MaterialTheme.colors.primary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(text = stringResource(R.string.read_privacy_policy))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            ChangelogCard(isDark = isDark) {
                ChangelogSection(
                    title = stringResource(R.string.new_features),
                    details = stringResource(R.string.new_features_details),
                    isFirst = true
                )
                ChangelogSection(
                    title = stringResource(R.string.updated),
                    details = stringResource(R.string.updated_details)
                )
                ChangelogSection(
                    title = stringResource(R.string.fixes),
                    details = stringResource(R.string.fixes_details)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            ChangelogCard(isDark = isDark) {
                Text(
                    text = stringResource(R.string.support_developer),
                    color = extendedColors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onHelpTranslateClick,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colors.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        backgroundColor = Color.Transparent,
                        contentColor = MaterialTheme.colors.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(text = stringResource(R.string.help_translate_app_button))
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onSendFeedbackClick,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colors.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        backgroundColor = Color.Transparent,
                        contentColor = MaterialTheme.colors.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(text = stringResource(R.string.send_feedback))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onRateAppClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = MaterialTheme.colors.primary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(text = stringResource(R.string.rate_this_app))
                }
            }
        }
    }
}

@Composable
private fun ChangelogCard(
    isDark: Boolean,
    content: @Composable () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = extendedColors.cardBackground,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        elevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ChangelogSection(
    title: String,
    details: String,
    isFirst: Boolean = false
) {
    val extendedColors = MaterialTheme.extendedColors
    if (!isFirst) {
        Spacer(modifier = Modifier.height(14.dp))
    }
    Text(
        text = title,
        color = extendedColors.textPrimary,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = details,
        color = extendedColors.textPrimary,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
}
