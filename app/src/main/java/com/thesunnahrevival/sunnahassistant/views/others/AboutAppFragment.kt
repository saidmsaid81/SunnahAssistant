package com.thesunnahrevival.sunnahassistant.views.others

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
        CreditEntry(R.string.about_credit_adhkaar, "muslim-data-android", "https://github.com/my-prayers/muslim-data-android")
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                AboutHeroCard()
            }

            item {
                HadithQuoteCard(onClick = { onUrlClick(HADITH_SUNNAH_URL) })
            }

            item {
                QuickActionsRow(
                    onShareClick = onShareClick,
                    onRateClick = onRateClick,
                    onContactClick = onContactClick
                )
            }

            item {
                DeveloperSection(onHandleClick = { onUrlClick(DEVELOPER_X_URL) })
            }

            item {
                CommunitySection(
                    channels = socialChannels,
                    onWebsiteClick = { onUrlClick(websiteUrl) },
                    onChannelClick = { onUrlClick(it.url) }
                )
            }

            item {
                TranslatorsSection(onHelpTranslateClick = onHelpTranslateClick)
            }

            item {
                CreditsSection(
                    contentCredits = contentCredits,
                    iconCredits = iconCredits,
                    onUrlClick = onUrlClick
                )
            }

            item {
                AboutFooter(
                    onPrivacyPolicyClick = onPrivacyPolicyClick,
                    onOssLicensesClick = onOssLicensesClick
                )
            }
        }
    }
}

@Composable
private fun AboutHeroCard() {
    val isDark = isSystemInDarkTheme()
    val heroStart = colorResource(R.color.about_hero_start)
    val heroMid = colorResource(R.color.about_hero_mid)
    val heroEnd = colorResource(R.color.about_hero_end)
    val heroBorder = colorResource(R.color.about_hero_border)
    val pillBg = colorResource(R.color.about_hero_pill_bg)
    val pillText = colorResource(R.color.about_hero_pill_text)
    val patternColor = if (isDark) MaterialTheme.colors.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.14f)
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = if (isDark) 8.dp else 10.dp, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(heroStart, heroMid, heroEnd)
                )
            )
            .border(BorderStroke(1.dp, heroBorder), shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawGeometricWatermark(patternColor)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(76.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                elevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.logo),
                        contentDescription = stringResource(R.string.icon),
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.app_name),
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroPill(
                    text = stringResource(R.string.about_version_badge, BuildConfig.VERSION_NAME),
                    backgroundColor = pillBg,
                    textColor = pillText
                )
                HeroPill(
                    text = stringResource(R.string.about_brand_org),
                    backgroundColor = pillBg,
                    textColor = pillText
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.tagline),
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = Color.White.copy(alpha = if (isDark) 0.84f else 0.92f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun HeroPill(
    text: String,
    backgroundColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(horizontal = 11.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

private fun DrawScope.drawGeometricWatermark(color: Color) {
    val tile = 64.dp.toPx()
    val stroke = Stroke(width = 1.dp.toPx())
    val cols = (size.width / tile).toInt() + 2
    val rows = (size.height / tile).toInt() + 2
    val squareSize = tile * 0.5f
    val inset = (tile - squareSize) / 2f

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val ox = c * tile
            val oy = r * tile
            val center = Offset(ox + tile / 2f, oy + tile / 2f)
            val topLeft = Offset(ox + inset, oy + inset)
            val rectSize = Size(squareSize, squareSize)

            drawRect(color = color, topLeft = topLeft, size = rectSize, style = stroke)
            rotate(degrees = 45f, pivot = center) {
                drawRect(color = color, topLeft = topLeft, size = rectSize, style = stroke)
            }
            drawCircle(color = color, radius = tile * 0.11f, center = center, style = stroke)
        }
    }
}

@Composable
private fun HadithQuoteCard(onClick: () -> Unit) {
    val quoteBg = colorResource(R.color.about_quote_bg)
    val brandBorder = colorResource(R.color.about_brand_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val primary = MaterialTheme.colors.primary
    val uthmaniFont = FontLoader.loadUthmaniFont()
    val arabicLocale = isArabic()
    val shape = RoundedCornerShape(14.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = quoteBg,
        border = BorderStroke(1.dp, brandBorder)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(primary)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.about_hadith_arabic),
                    fontFamily = uthmaniFont,
                    fontSize = 18.sp,
                    lineHeight = 28.sp,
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
                        color = textPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.about_hadith_source),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                    Text(
                        text = "sunnah.com ↗",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = textTertiary
                    )
                }
            }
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
        QuickActionTile(
            icon = Icons.Outlined.Share,
            title = stringResource(R.string.share_app),
            subtitle = stringResource(R.string.about_share_subtitle),
            onClick = onShareClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Outlined.StarBorder,
            title = stringResource(R.string.about_rate_title),
            subtitle = stringResource(R.string.about_rate_subtitle),
            onClick = onRateClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Outlined.Email,
            title = stringResource(R.string.about_contact_title),
            subtitle = stringResource(R.string.about_contact_subtitle),
            onClick = onContactClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBg = colorResource(R.color.about_card_bg)
    val cardBorder = colorResource(R.color.about_card_border)
    val brandTint = colorResource(R.color.about_brand_tint)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val shape = RoundedCornerShape(16.dp)

    Card(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        backgroundColor = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brandTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colors.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    val cardBg = colorResource(R.color.about_card_bg)
    val cardBorder = colorResource(R.color.about_card_border)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        backgroundColor = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        elevation = 2.dp,
        content = content
    )
}

@Composable
private fun DeveloperSection(onHandleClick: () -> Unit) {
    val brandTint = colorResource(R.color.about_brand_tint)
    val brandBorder = colorResource(R.color.about_brand_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)

    Column {
        SectionLabel(stringResource(R.string.about_section_developer))
        AboutCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHandleClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.developer_avatar),
                    contentDescription = stringResource(R.string.about_developer_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, brandBorder, RoundedCornerShape(14.dp))
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Text(
                        text = stringResource(R.string.about_developer_role),
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(brandTint)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "@saidmsaid81 ↗",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colors.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunitySection(
    channels: List<SocialChannel>,
    onWebsiteClick: () -> Unit,
    onChannelClick: (SocialChannel) -> Unit
) {
    val brandTint = colorResource(R.color.about_brand_tint)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val cardBorder = colorResource(R.color.about_card_border)
    val socialBg = colorResource(R.color.about_social_bg)
    val socialIconColor = colorResource(R.color.about_social_icon)

    Column {
        SectionLabel(stringResource(R.string.about_section_community))
        AboutCard {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onWebsiteClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brandTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = "thesunnahrevival.com",
                            tint = MaterialTheme.colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "thesunnahrevival.com",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                        Text(
                            text = stringResource(R.string.about_website_subtitle),
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                    Text(
                        text = "↗",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = textTertiary
                    )
                }

                Divider(
                    color = cardBorder,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    channels.forEach { channel ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onChannelClick(channel) }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(socialBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(channel.iconRes),
                                    contentDescription = channel.name,
                                    tint = socialIconColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = channel.name,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslatorsSection(onHelpTranslateClick: () -> Unit) {
    val brandTint = colorResource(R.color.about_brand_tint)
    val brandBorder = colorResource(R.color.about_brand_border)
    val ctaBg = colorResource(R.color.about_cta_banner_bg)
    val cardBorder = colorResource(R.color.about_card_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textSecondary = colorResource(R.color.about_text_secondary)

    Column {
        SectionLabel(stringResource(R.string.translators))
        AboutCard {
            Column {
                TranslatorRow(
                    code = "AR",
                    language = stringResource(R.string.about_lang_arabic),
                    contributors = stringResource(R.string.about_translators_arabic),
                    badgeBg = brandTint,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )

                Divider(
                    color = cardBorder,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                TranslatorRow(
                    code = "ID",
                    language = stringResource(R.string.about_lang_indonesian),
                    contributors = stringResource(R.string.about_translators_indonesian),
                    badgeBg = brandTint,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )

                Divider(color = brandBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ctaBg)
                        .clickable(onClick = onHelpTranslateClick)
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.help_translate_app_button),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colors.primary
                        )
                        Text(
                            text = stringResource(R.string.about_translate_subtitle),
                            fontSize = 11.5.sp,
                            color = textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colors.primary)
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.about_contribute),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslatorRow(
    code: String,
    language: String,
    contributors: String,
    badgeBg: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = code,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.primary
            )
        }
        Column {
            Text(
                text = language,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary
            )
            Text(
                text = contributors,
                fontSize = 12.5.sp,
                color = textSecondary
            )
        }
    }
}

@Composable
private fun CreditsSection(
    contentCredits: List<CreditEntry>,
    iconCredits: List<CreditEntry>,
    onUrlClick: (String) -> Unit
) {
    val cardBorder = colorResource(R.color.about_card_border)
    val textPrimary = colorResource(R.color.about_text_primary)
    val textTertiary = colorResource(R.color.about_text_tertiary)

    Column {
        SectionLabel(stringResource(R.string.about_section_credits))
        AboutCard {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Text(
                    text = stringResource(R.string.about_credits_content_header).uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = textTertiary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
                )

                contentCredits.forEach { entry ->
                    CreditRow(
                        label = stringResource(entry.labelRes),
                        sourceName = entry.sourceName,
                        textPrimary = textPrimary,
                        onClick = { onUrlClick(entry.url) }
                    )
                }

                Divider(
                    color = cardBorder,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )

                Text(
                    text = stringResource(R.string.about_credits_icons_header).uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = textTertiary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
                )

                iconCredits.forEach { entry ->
                    CreditRow(
                        label = stringResource(entry.labelRes),
                        sourceName = entry.sourceName,
                        textPrimary = textPrimary,
                        onClick = { onUrlClick(entry.url) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditRow(
    label: String,
    sourceName: String,
    textPrimary: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$sourceName ↗",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colors.primary
        )
    }
}

@Composable
private fun AboutFooter(
    onPrivacyPolicyClick: () -> Unit,
    onOssLicensesClick: () -> Unit
) {
    val textSecondary = colorResource(R.color.about_text_secondary)
    val textTertiary = colorResource(R.color.about_text_tertiary)
    val uthmaniFont = FontLoader.loadUthmaniFont()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
