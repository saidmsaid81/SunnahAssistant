package com.thesunnahrevival.sunnahassistant.views.others

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.fragment.findNavController
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.generateEmailIntent
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shareAppIntent
import com.thesunnahrevival.sunnahassistant.views.translateLink
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic

private const val HADITH_SUNNAH_URL = "https://sunnah.com/mishkat:1242"
private const val DEVELOPER_X_URL = "https://twitter.com/saidmsaid81/"
private const val STORE_PACKAGE_NAME = "com.thesunnahrevival.sunnahassistant"

private enum class AboutTab {
    Overview,
    Credits
}

class AboutAppFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        return ComposeView(requireContext()).apply {
            setContent {
                SunnahAssistantTheme {
                    AboutAppScreen(
                        onUrlClick = { url -> openUrl(url) },
                        onShareClick = { shareApp() },
                        onRateClick = { openPlayStore(requireContext(), STORE_PACKAGE_NAME) },
                        onContactClick = { openContactEmail() },
                        onHelpTranslateClick = { translateLink(this@AboutAppFragment) },
                        onPrivacyPolicyClick = {
                            findNavController().navigate(R.id.privacyPolicyFragment)
                        },
                        onOssLicensesClick = {
                            startActivity(
                                Intent(requireContext(), OssLicensesMenuActivity::class.java)
                            )
                        }
                    )
                }
            }
        }
    }

    private fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        startActivity(intent)
    }

    private fun shareApp() {
        val intent = shareAppIntent(requireContext())
        startActivity(Intent.createChooser(intent, getString(R.string.share_app)))
    }

    private fun openContactEmail() {
        val intent = generateEmailIntent()
        if (intent.resolveActivity(requireActivity().packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(
                requireContext(),
                getString(R.string.no_email_app_installed),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

private data class CreditEntry(
    val labelRes: Int,
    val sourceName: String,
    val url: String
)

private data class SocialChannel(
    val name: String,
    val iconRes: Int,
    val url: String
)

@Composable
fun AboutAppScreen(
    onUrlClick: (String) -> Unit,
    onShareClick: () -> Unit,
    onRateClick: () -> Unit,
    onContactClick: () -> Unit,
    onHelpTranslateClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onOssLicensesClick: () -> Unit
) {
    val bgColor = colorResource(R.color.about_bg)
    val appName = stringResource(R.string.app_name)
    val websiteUrl = "https://www.thesunnahrevival.com?" +
        "utm_source=${Uri.encode("$appName-Android-App")}" +
        "&utm_medium=social_icon" +
        "&utm_campaign=about_app"

    var selectedTab by rememberSaveable { mutableStateOf(AboutTab.Overview) }

    val socialChannels = listOf(
        SocialChannel("WhatsApp", R.drawable.ic_social_whatsapp, "https://whatsapp.com/channel/0029Va5ijm7DOQIV2hEgwu39"),
        SocialChannel("Instagram", R.drawable.ic_social_instagram, "https://www.instagram.com/thesunnahrevival"),
        SocialChannel("Telegram", R.drawable.ic_social_telegram, "https://t.me/thesunnahrevival"),
        SocialChannel("X", R.drawable.ic_social_x, "https://www.twitter.com/thesunahrevival"),
        SocialChannel("Facebook", R.drawable.ic_social_facebook, "https://www.facebook.com/thesunnahrevival")
    )

    val contentCredits = listOf(
        CreditEntry(R.string.about_credit_quran_pages, "quran.com-images", "https://github.com/quran/quran.com-images"),
        CreditEntry(R.string.about_credit_quran_translations, "Quranenc.com", "https://quranenc.com"),
        CreditEntry(R.string.about_credit_adhkaar, "muslim-data-android", "https://github.com/my-prayers/muslim-data-android"),
        CreditEntry(R.string.about_credit_adhan_audio, "Internet Archive (Public Domain)", "https://archive.org/details/azaan-of-world-mosques-english")
    )

    val libraryCredits = listOf(
        CreditEntry(R.string.about_credit_hijri_calendar, "ummalqura-calendar", "https://github.com/msarhan/ummalqura-calendar"),
        CreditEntry(R.string.about_credit_prayer_times, "adhan-java", "https://github.com/batoulapps/adhan-java")
    )

    val iconCredits = listOf(
        CreditEntry(R.string.about_credit_app_logo, "sbts2018", "https://www.flaticon.com/authors/sbts2018/"),
        CreditEntry(R.string.about_credit_fasting_icon, "bzzrincantation", "https://www.flaticon.com/authors/bzzrincantation/"),
        CreditEntry(R.string.about_credit_dua_icon, "shmai", "https://www.flaticon.com/authors/shmai/"),
        CreditEntry(R.string.about_credit_other_icons, "Freepik", "https://www.flaticon.com/authors/freepik/")
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            val isCompactWidth = maxWidth < 380.dp
            val scrollState = rememberScrollState()
            val verticalPadding = 16.dp
            val minContentHeight = (viewportHeight - verticalPadding * 2).coerceAtLeast(0.dp)

            if (selectedTab == AboutTab.Overview) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = verticalPadding)
                        .heightIn(min = minContentHeight),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AboutCompactHeader()
                        AboutTabSwitcher(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }

                    Column(
                        modifier = Modifier.padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HadithQuote(onClick = { onUrlClick(HADITH_SUNNAH_URL) })

                        QuickActionsRow(
                            onShareClick = onShareClick,
                            onRateClick = onRateClick,
                            onContactClick = onContactClick
                        )

                        OverviewInfoCard(
                            channels = socialChannels,
                            isCompactWidth = isCompactWidth,
                            onDeveloperClick = { onUrlClick(DEVELOPER_X_URL) },
                            onWebsiteClick = { onUrlClick(websiteUrl) },
                            onChannelClick = { onUrlClick(it.url) },
                            onHelpTranslateClick = onHelpTranslateClick,
                            onPrivacyPolicyClick = onPrivacyPolicyClick,
                            onOssLicensesClick = onOssLicensesClick
                        )
                    }

                    AboutFooter()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = verticalPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AboutCompactHeader()

                    AboutTabSwitcher(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )

                    TranslatorsCreditCard(onHelpTranslateClick = onHelpTranslateClick)

                    CreditsGroupCard(
                        header = stringResource(R.string.about_credits_content_audio_header),
                        entries = contentCredits,
                        onUrlClick = onUrlClick
                    )

                    CreditsGroupCard(
                        header = stringResource(R.string.about_credits_libraries_header),
                        entries = libraryCredits,
                        onUrlClick = onUrlClick
                    )

                    CreditsGroupCard(
                        header = stringResource(R.string.about_credits_icons_flaticon_header),
                        entries = iconCredits,
                        onUrlClick = onUrlClick
                    )

                    OpenSourceLicensesCard(onClick = onOssLicensesClick)
                }
            }
        }
    }
}

@Composable
private fun AboutCompactHeader() {
    val isDark = isSystemInDarkTheme()
    val cardBg = colorResource(R.color.about_card_bg)
    val cardBorder = colorResource(R.color.about_card_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)
    val versionText = stringResource(R.string.about_version_badge, BuildConfig.VERSION_NAME)
    val orgText = stringResource(R.string.about_brand_org)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(60.dp),
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            elevation = if (isDark) 0.dp else 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = stringResource(R.string.icon),
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.app_name),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "$versionText · $orgText",
            fontSize = 13.sp,
            color = textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AboutTabSwitcher(
    selectedTab: AboutTab,
    onTabSelected: (AboutTab) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val trackColor = colorResource(R.color.about_tab_track)
    val selectedBg = colorResource(R.color.about_tab_selected)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AboutTabPill(
            label = stringResource(R.string.about_tab_overview),
            selected = selectedTab == AboutTab.Overview,
            selectedBg = selectedBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            isDark = isDark,
            onClick = { onTabSelected(AboutTab.Overview) },
            modifier = Modifier.weight(1f)
        )
        AboutTabPill(
            label = stringResource(R.string.about_tab_credits),
            selected = selectedTab == AboutTab.Credits,
            selectedBg = selectedBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            isDark = isDark,
            onClick = { onTabSelected(AboutTab.Credits) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AboutTabPill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) selectedBg else Color.Transparent,
        elevation = if (selected && !isDark) 1.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) textPrimary else textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HadithQuote(onClick: () -> Unit) {
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val primary = MaterialTheme.colors.primary
    val uthmaniFont = FontLoader.loadUthmaniFont()
    val arabicLocale = isArabic()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.about_hadith_arabic),
            fontFamily = uthmaniFont,
            fontSize = 19.sp,
            lineHeight = 30.sp,
            color = textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        if (!arabicLocale) {
            Text(
                text = stringResource(R.string.about_hadith_translation),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                fontStyle = FontStyle.Italic,
                color = textSecondary,
                textAlign = TextAlign.Center
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.about_hadith_source),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = primary
            )
            Text(
                text = "·",
                fontSize = 12.sp,
                color = textTertiary
            )
            Text(
                text = "sunnah.com ↗",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = textTertiary
            )
        }
    }
}

@Composable
private fun QuickActionsRow(
    onShareClick: () -> Unit,
    onRateClick: () -> Unit,
    onContactClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionPill(
            icon = Icons.Outlined.Share,
            label = stringResource(R.string.about_action_share),
            onClick = onShareClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            icon = Icons.Outlined.StarBorder,
            label = stringResource(R.string.about_action_rate),
            onClick = onRateClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            icon = Icons.Outlined.Email,
            label = stringResource(R.string.about_action_contact),
            onClick = onContactClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brandTint = colorResource(R.color.about_brand_tint)
    val brandBorder = colorResource(R.color.about_brand_border)
    val primary = MaterialTheme.colors.primary
    val shape = RoundedCornerShape(50)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = brandTint,
        border = BorderStroke(1.dp, brandBorder),
        elevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val cardBg = colorResource(R.color.about_card_bg)
    val cardBorder = colorResource(R.color.about_card_border)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        backgroundColor = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        elevation = if (isDark) 0.dp else 1.dp,
        content = content
    )
}

@Composable
private fun OverviewInfoCard(
    channels: List<SocialChannel>,
    isCompactWidth: Boolean,
    onDeveloperClick: () -> Unit,
    onWebsiteClick: () -> Unit,
    onChannelClick: (SocialChannel) -> Unit,
    onHelpTranslateClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onOssLicensesClick: () -> Unit
) {
    val cardBorder = colorResource(R.color.about_card_border)
    val brandTint = colorResource(R.color.about_brand_tint)
    val brandBorder = colorResource(R.color.about_brand_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val socialIconColor = colorResource(R.color.about_social_icon)
    val primary = MaterialTheme.colors.primary

    AboutCard {
        Column {
            // Developer row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDeveloperClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.developer_avatar),
                    contentDescription = stringResource(R.string.about_developer_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, cardBorder, CircleShape)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Text(
                        text = "${stringResource(R.string.about_developer_role)} · @saidmsaid81",
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Divider(
                color = cardBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Community / website + monochrome social icons (inline on regular phones, stacked on narrow screens)
            if (isCompactWidth) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onWebsiteClick)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.about_brand_org),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                            Text(
                                text = "thesunnahrevival.com",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        channels.forEach { channel ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onChannelClick(channel) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(channel.iconRes),
                                    contentDescription = channel.name,
                                    tint = socialIconColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onWebsiteClick)
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.about_brand_org),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "thesunnahrevival.com",
                            fontSize = 12.sp,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        channels.forEach { channel ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { onChannelClick(channel) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(channel.iconRes),
                                    contentDescription = channel.name,
                                    tint = socialIconColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Divider(
                color = cardBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Help Translate row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHelpTranslateClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.help_translate_app_button),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Text(
                        text = stringResource(R.string.about_translate_subtitle),
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = brandTint,
                    border = BorderStroke(1.dp, brandBorder),
                    elevation = 0.dp
                ) {
                    Text(
                        text = "Crowdin",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            Divider(
                color = cardBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Legal links
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.read_privacy_policy),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onPrivacyPolicyClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(textTertiary)
                )
                Text(
                    text = stringResource(R.string.open_source_licenses),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOssLicensesClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CreditCardHeader(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colors.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun TranslatorsCreditCard(onHelpTranslateClick: () -> Unit) {
    val cardBorder = colorResource(R.color.about_card_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)
    val primary = MaterialTheme.colors.primary

    AboutCard {
        Column {
            CreditCardHeader(stringResource(R.string.translators))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.about_lang_arabic),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textPrimary
                )
                Text(
                    text = stringResource(R.string.about_translators_arabic),
                    fontSize = 13.sp,
                    color = textSecondary
                )
            }

            Divider(
                color = cardBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.about_lang_indonesian),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textPrimary
                )
                Text(
                    text = stringResource(R.string.about_translators_indonesian),
                    fontSize = 13.sp,
                    color = textSecondary
                )
            }

            Divider(
                color = cardBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHelpTranslateClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.about_translate_crowdin_link),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CreditsGroupCard(
    header: String,
    entries: List<CreditEntry>,
    onUrlClick: (String) -> Unit
) {
    val cardBorder = colorResource(R.color.about_card_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)
    val textTertiary = colorResource(R.color.about_text_tertiary)

    AboutCard {
        Column(modifier = Modifier.padding(bottom = 4.dp)) {
            CreditCardHeader(header)

            entries.forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUrlClick(entry.url) }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(entry.labelRes),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.sourceName,
                            fontSize = 12.5.sp,
                            color = textSecondary,
                            textAlign = TextAlign.End
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = textTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (index < entries.lastIndex) {
                    Divider(
                        color = cardBorder,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OpenSourceLicensesCard(onClick: () -> Unit) {
    val textPrimary = colorResource(R.color.about_text_primary)
    val textTertiary = colorResource(R.color.about_text_tertiary)

    AboutCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.open_source_licenses),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textPrimary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AboutFooter() {
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val uthmaniFont = FontLoader.loadUthmaniFont()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.about_footer_dua_arabic),
            fontFamily = uthmaniFont,
            fontSize = 19.sp,
            color = MaterialTheme.colors.primary
        )
        Text(
            text = stringResource(R.string.about_footer_note),
            fontSize = 12.sp,
            color = textTertiary
        )
    }
}
