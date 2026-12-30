package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.dialogs.LanguageDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.getLanguageLabel

enum class SettingsSocialChannel(
    val iconRes: Int,
    val contentDescriptionRes: Int?,
    val fallbackContentDescription: String
) {
    Website(R.drawable.ic_web, null, "Website"),
    WhatsApp(R.drawable.ic_whatsapp, null, "WhatsApp Logo"),
    Facebook(R.drawable.ic_facebook, R.string.facebook_logo, "Facebook Logo"),
    Twitter(R.drawable.ic_twitter, R.string.twitter_logo, "Twitter Logo"),
    Instagram(R.drawable.ic_instagram, R.string.instagram_logo, "Instagram Logo"),
    Telegram(R.drawable.ic_telegram, R.string.telegram_logo, "Telegram Logo")
}

@Immutable
data class SettingsListUiState(
    /** Null follows the phone. */
    val chosenLanguage: AppLanguage?,
    val items: List<String>,
    val versionLabel: String
)

@Composable
fun SettingsListScreen(
    uiState: SettingsListUiState,
    onLanguageSelect: (AppLanguage?) -> Unit,
    onItemClick: (Int) -> Unit,
    onSocialClick: (SettingsSocialChannel) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    var isLanguageDialogOpen by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.general_settings),
                    color = extendedColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                )
            }

            item(key = "language") {
                SettingsNavigationRow(
                    title = stringResource(R.string.app_language),
                    subtitle = getLanguageLabel(uiState.chosenLanguage),
                    onClick = { isLanguageDialogOpen = true }
                )
                Divider(
                    color = extendedColors.divider,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            itemsIndexed(
                items = uiState.items,
                key = { index, _ -> "setting_$index" }
            ) { index, title ->
                SettingsNavigationRow(
                    title = title,
                    onClick = { onItemClick(index) }
                )
                if (index < uiState.items.lastIndex) {
                    Divider(
                        color = extendedColors.divider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            item(key = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = extendedColors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = uiState.versionLabel,
                        color = extendedColors.textSecondary,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsSocialChannel.entries.forEach { channel ->
                            val description = channel.contentDescriptionRes?.let {
                                stringResource(it)
                            } ?: channel.fallbackContentDescription

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onSocialClick(channel) },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(channel.iconRes),
                                    contentDescription = description,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (isLanguageDialogOpen) {
        LanguageDialog(
            chosenLanguage = uiState.chosenLanguage,
            onSelect = {
                isLanguageDialogOpen = false
                onLanguageSelect(it)
            },
            onDismiss = { isLanguageDialogOpen = false }
        )
    }
}
