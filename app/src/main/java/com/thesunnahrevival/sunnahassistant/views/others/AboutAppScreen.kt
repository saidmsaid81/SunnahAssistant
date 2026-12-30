package com.thesunnahrevival.sunnahassistant.views.others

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.AudioProvider
import com.thesunnahrevival.sunnahassistant.recitation.EngineInfo
import com.thesunnahrevival.sunnahassistant.recitation.WordRecordings
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic

private const val HADITH_SUNNAH_URL = "https://sunnah.com/mishkat:1242"
private const val DEVELOPER_X_URL = "https://twitter.com/saidmsaid81/"

private enum class AboutTab {
    Overview,
    Credits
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

/** Sizes of the header and the Overview tab, so that Overview fits without scrolling. */
@Immutable
private data class AboutSizes(
    val verticalPadding: Dp,
    val blockSpacing: Dp,
    val logoBesideName: Boolean,
    val logo: Dp,
    val appName: TextUnit,
    val headerSpacing: Dp,
    val tabPadding: Dp,
    val hadithArabic: TextUnit,
    val hadithTranslation: TextUnit,
    val hadithPadding: Dp,
    val hadithSpacing: Dp,
    val actionPadding: Dp,
    val rowPadding: Dp,
    val rowTitle: TextUnit,
    val rowSubtitle: TextUnit,
    val avatar: Dp,
    val socialButton: Dp,
    val legalSpacing: Dp,
    val footerArabic: TextUnit
)

private val LargeSizes = AboutSizes(
    verticalPadding = 16.dp,
    blockSpacing = 16.dp,
    logoBesideName = false,
    logo = 60.dp,
    appName = 20.sp,
    headerSpacing = 14.dp,
    tabPadding = 8.dp,
    hadithArabic = 24.sp,
    hadithTranslation = 15.sp,
    hadithPadding = 20.dp,
    hadithSpacing = 10.dp,
    actionPadding = 13.dp,
    rowPadding = 18.dp,
    rowTitle = 15.5.sp,
    rowSubtitle = 13.sp,
    avatar = 40.dp,
    socialButton = 32.dp,
    legalSpacing = 7.dp,
    footerArabic = 19.sp
)

private val MediumSizes = AboutSizes(
    verticalPadding = 10.dp,
    blockSpacing = 10.dp,
    logoBesideName = false,
    logo = 48.dp,
    appName = 19.sp,
    headerSpacing = 10.dp,
    tabPadding = 8.dp,
    hadithArabic = 19.sp,
    hadithTranslation = 13.sp,
    hadithPadding = 10.dp,
    hadithSpacing = 4.dp,
    actionPadding = 10.dp,
    rowPadding = 9.dp,
    rowTitle = 14.sp,
    rowSubtitle = 12.sp,
    avatar = 36.dp,
    socialButton = 28.dp,
    legalSpacing = 4.dp,
    footerArabic = 18.sp
)

private val SmallSizes = MediumSizes.copy(
    verticalPadding = 8.dp,
    blockSpacing = 8.dp,
    logoBesideName = true,
    logo = 44.dp,
    appName = 18.sp,
    headerSpacing = 6.dp,
    tabPadding = 6.dp,
    hadithArabic = 18.sp,
    hadithTranslation = 12.5.sp,
    hadithPadding = 6.dp,
    hadithSpacing = 2.dp,
    actionPadding = 9.dp,
    rowPadding = 5.dp,
    footerArabic = 16.sp
)

private val SmallHeight = 512.dp
private val MediumHeight = 650.dp
private val LargeHeight = 840.dp

private fun lerp(start: AboutSizes, stop: AboutSizes, fraction: Float) = AboutSizes(
    verticalPadding = lerp(start.verticalPadding, stop.verticalPadding, fraction),
    blockSpacing = lerp(start.blockSpacing, stop.blockSpacing, fraction),
    logoBesideName = start.logoBesideName,
    logo = lerp(start.logo, stop.logo, fraction),
    appName = lerp(start.appName, stop.appName, fraction),
    headerSpacing = lerp(start.headerSpacing, stop.headerSpacing, fraction),
    tabPadding = lerp(start.tabPadding, stop.tabPadding, fraction),
    hadithArabic = lerp(start.hadithArabic, stop.hadithArabic, fraction),
    hadithTranslation = lerp(start.hadithTranslation, stop.hadithTranslation, fraction),
    hadithPadding = lerp(start.hadithPadding, stop.hadithPadding, fraction),
    hadithSpacing = lerp(start.hadithSpacing, stop.hadithSpacing, fraction),
    actionPadding = lerp(start.actionPadding, stop.actionPadding, fraction),
    rowPadding = lerp(start.rowPadding, stop.rowPadding, fraction),
    rowTitle = lerp(start.rowTitle, stop.rowTitle, fraction),
    rowSubtitle = lerp(start.rowSubtitle, stop.rowSubtitle, fraction),
    avatar = lerp(start.avatar, stop.avatar, fraction),
    socialButton = lerp(start.socialButton, stop.socialButton, fraction),
    legalSpacing = lerp(start.legalSpacing, stop.legalSpacing, fraction),
    footerArabic = lerp(start.footerArabic, stop.footerArabic, fraction)
)

/**
 * The heights are what each size needs in Arabic, which needs the most. In between, the sizes grow
 * with the screen, so no large gaps open up. Larger system text counts as a shorter screen.
 */
private fun aboutSizesFor(availableHeight: Dp, fontScale: Float): AboutSizes {
    val height = availableHeight / fontScale
    return if (height < MediumHeight) {
        lerp(SmallSizes, MediumSizes, heightFraction(height, SmallHeight, MediumHeight))
    } else {
        lerp(MediumSizes, LargeSizes, heightFraction(height, MediumHeight, LargeHeight))
    }
}

private fun heightFraction(height: Dp, from: Dp, to: Dp) =
    ((height - from) / (to - from)).coerceIn(0f, 1f)

@Composable
fun AboutAppScreen(
    versionName: String,
    onUrlClick: (String) -> Unit,
    onWebsiteClick: () -> Unit,
    onShareClick: () -> Unit,
    onRateClick: () -> Unit,
    onFeedbackClick: () -> Unit,
    onHelpTranslateClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onTermsClick: () -> Unit,
    onOssLicensesClick: () -> Unit
) {
    val bgColor = colorResource(R.color.about_bg)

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
        CreditEntry(
            R.string.about_credit_quran_audio, AudioProvider.QURAN_FOUNDATION.title, AudioProvider.QURAN_FOUNDATION.link
        ),
        CreditEntry(R.string.about_credit_quran_audio, AudioProvider.EVERY_AYAH.title, AudioProvider.EVERY_AYAH.link),
        CreditEntry(
            R.string.about_credit_word_recordings, WordRecordings.provider.title, WordRecordings.provider.link
        ),
        CreditEntry(R.string.about_credit_recited_text, "Tanzil Project", "https://tanzil.net"),
        CreditEntry(R.string.about_credit_adhkaar, "muslim-data-android", "https://github.com/my-prayers/muslim-data-android"),
        CreditEntry(R.string.about_credit_adhan_audio, "Internet Archive (Public Domain)", "https://archive.org/details/azaan-of-world-mosques-english")
    )

    val libraryCredits = listOf(
        CreditEntry(R.string.about_credit_recite, EngineInfo.NAME, EngineInfo.LINK),
        CreditEntry(R.string.about_credit_hijri_calendar, "ummalqura-calendar", "https://github.com/msarhan/ummalqura-calendar"),
        CreditEntry(R.string.about_credit_prayer_times, "adhan-kotlin", "https://github.com/batoulapps/adhan-kotlin")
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
            val sizes = aboutSizesFor(maxHeight, LocalDensity.current.fontScale)

            if (selectedTab == AboutTab.Overview) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = 16.dp, vertical = sizes.verticalPadding),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    AboutHeader(
                        versionName = versionName,
                        sizes = sizes,
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )

                    HadithCard(
                        sizes = sizes,
                        onClick = { onUrlClick(HADITH_SUNNAH_URL) },
                        modifier = Modifier.padding(top = sizes.blockSpacing)
                    )

                    Column(
                        modifier = Modifier.padding(vertical = sizes.blockSpacing),
                        verticalArrangement = Arrangement.spacedBy(sizes.blockSpacing)
                    ) {
                        QuickActionsRow(
                            sizes = sizes,
                            onShareClick = onShareClick,
                            onRateClick = onRateClick,
                            onFeedbackClick = onFeedbackClick
                        )

                        OverviewInfoCard(
                            channels = socialChannels,
                            sizes = sizes,
                            onDeveloperClick = { onUrlClick(DEVELOPER_X_URL) },
                            onWebsiteClick = onWebsiteClick,
                            onChannelClick = { onUrlClick(it.url) },
                            onHelpTranslateClick = onHelpTranslateClick,
                            onPrivacyPolicyClick = onPrivacyPolicyClick,
                            onTermsClick = onTermsClick,
                            onCreditsClick = { selectedTab = AboutTab.Credits },
                            onOssLicensesClick = onOssLicensesClick
                        )
                    }

                    AboutFooter(sizes)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = sizes.verticalPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AboutHeader(
                        versionName = versionName,
                        sizes = sizes,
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
private fun AboutHeader(
    versionName: String,
    sizes: AboutSizes,
    selectedTab: AboutTab,
    onTabSelected: (AboutTab) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(sizes.headerSpacing)) {
        if (sizes.logoBesideName) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLogo(sizes.logo)
                AppNameAndVersion(versionName, sizes)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizes.blockSpacing / 2)
            ) {
                AppLogo(sizes.logo)
                AppNameAndVersion(versionName, sizes)
            }
        }
        AboutTabSwitcher(
            selectedTab = selectedTab,
            verticalPadding = sizes.tabPadding,
            onTabSelected = onTabSelected
        )
    }
}

@Composable
private fun AppLogo(size: Dp) {
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(16.dp),
        color = colorResource(R.color.about_card_bg),
        border = BorderStroke(1.dp, colorResource(R.color.about_card_border)),
        elevation = if (isSystemInDarkTheme()) 0.dp else 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = stringResource(R.string.icon),
                modifier = Modifier.size(size * 0.7f)
            )
        }
    }
}

@Composable
private fun AppNameAndVersion(versionName: String, sizes: AboutSizes) {
    val textAlign = if (sizes.logoBesideName) TextAlign.Start else TextAlign.Center
    val versionText = stringResource(R.string.about_version_badge, versionName)
    val orgText = stringResource(R.string.about_brand_org)

    Column(
        horizontalAlignment = if (sizes.logoBesideName) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            fontSize = sizes.appName,
            fontWeight = FontWeight.Bold,
            color = colorResource(R.color.about_text_primary),
            textAlign = textAlign
        )
        Text(
            text = "$versionText · $orgText",
            fontSize = 13.sp,
            color = colorResource(R.color.about_text_secondary),
            textAlign = textAlign
        )
    }
}

@Composable
private fun AboutTabSwitcher(
    selectedTab: AboutTab,
    verticalPadding: Dp,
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
            verticalPadding = verticalPadding,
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
            verticalPadding = verticalPadding,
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
    verticalPadding: Dp,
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
            modifier = Modifier.padding(vertical = verticalPadding, horizontal = 12.dp),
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
private fun HadithCard(
    sizes: AboutSizes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val primary = MaterialTheme.colors.primary
    val uthmaniFont = FontLoader.loadUthmaniFont()
    val arabicLocale = isArabic()

    AboutCard(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = sizes.hadithPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sizes.hadithSpacing)
        ) {
            Text(
                text = stringResource(R.string.about_hadith_arabic),
                fontFamily = uthmaniFont,
                fontSize = sizes.hadithArabic,
                lineHeight = sizes.hadithArabic * 1.6f,
                color = textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (!arabicLocale) {
                Text(
                    text = stringResource(R.string.about_hadith_translation),
                    fontSize = sizes.hadithTranslation,
                    lineHeight = sizes.hadithTranslation * 1.45f,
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
}

@Composable
private fun QuickActionsRow(
    sizes: AboutSizes,
    onShareClick: () -> Unit,
    onRateClick: () -> Unit,
    onFeedbackClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionPill(
            icon = Icons.Outlined.Share,
            label = stringResource(R.string.about_action_share),
            verticalPadding = sizes.actionPadding,
            onClick = onShareClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            icon = Icons.Outlined.StarBorder,
            label = stringResource(R.string.about_action_rate),
            verticalPadding = sizes.actionPadding,
            onClick = onRateClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            icon = Icons.Outlined.Email,
            label = stringResource(R.string.about_action_feedback),
            verticalPadding = sizes.actionPadding,
            onClick = onFeedbackClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    verticalPadding: Dp,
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = verticalPadding),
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
private fun AboutCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val cardBg = colorResource(R.color.about_card_bg)
    val cardBorder = colorResource(R.color.about_card_border)

    Card(
        modifier = modifier.fillMaxWidth(),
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
    sizes: AboutSizes,
    onDeveloperClick: () -> Unit,
    onWebsiteClick: () -> Unit,
    onChannelClick: (SocialChannel) -> Unit,
    onHelpTranslateClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onTermsClick: () -> Unit,
    onCreditsClick: () -> Unit,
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
                    .padding(horizontal = 16.dp, vertical = sizes.rowPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.developer_avatar),
                    contentDescription = stringResource(R.string.about_developer_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(sizes.avatar)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, cardBorder, CircleShape)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        fontSize = sizes.rowTitle,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Text(
                        text = "${stringResource(R.string.about_developer_role)} · @saidmsaid81",
                        fontSize = sizes.rowSubtitle,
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

            // Community / website + monochrome social icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = sizes.rowPadding),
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
                        fontSize = sizes.rowTitle,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "thesunnahrevival.com",
                        fontSize = sizes.rowSubtitle,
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
                                .size(sizes.socialButton)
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

            Divider(
                color = cardBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Help Translate row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHelpTranslateClick)
                    .padding(horizontal = 16.dp, vertical = sizes.rowPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.help_translate_app_button),
                        fontSize = sizes.rowTitle,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Text(
                        text = stringResource(R.string.about_translate_subtitle),
                        fontSize = sizes.rowSubtitle,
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
                    .padding(horizontal = 12.dp, vertical = sizes.rowPadding),
                horizontalArrangement = Arrangement.spacedBy(sizes.legalSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegalLink(stringResource(R.string.read_privacy_policy), onPrivacyPolicyClick)
                LegalLinkSeparator()
                LegalLink(stringResource(R.string.terms), onTermsClick)
                LegalLinkSeparator()
                LegalLink(stringResource(R.string.about_tab_credits), onCreditsClick)
                LegalLinkSeparator()
                LegalLink(stringResource(R.string.licenses), onOssLicensesClick)
            }
        }
    }
}

@Composable
private fun LegalLink(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        color = colorResource(R.color.about_text_secondary),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun LegalLinkSeparator() {
    Box(
        modifier = Modifier
            .size(3.dp)
            .clip(CircleShape)
            .background(colorResource(R.color.about_text_tertiary))
    )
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
private fun AboutFooter(sizes: AboutSizes) {
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val uthmaniFont = FontLoader.loadUthmaniFont()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = sizes.verticalPadding / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = stringResource(R.string.about_footer_dua_arabic),
            fontFamily = uthmaniFont,
            fontSize = sizes.footerArabic,
            color = MaterialTheme.colors.primary
        )
        Text(
            text = stringResource(R.string.about_footer_note),
            fontSize = 12.sp,
            color = textTertiary
        )
    }
}
