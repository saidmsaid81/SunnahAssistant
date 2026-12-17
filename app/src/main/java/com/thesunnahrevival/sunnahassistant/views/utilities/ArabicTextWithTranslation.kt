package com.thesunnahrevival.sunnahassistant.views.utilities

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORT_EMAIL
import com.thesunnahrevival.sunnahassistant.utilities.copyToClipboard
import com.thesunnahrevival.sunnahassistant.utilities.shareText
import com.valentinilk.shimmer.shimmer

@Composable
fun ArabicTextWithTranslation(
    context: Context,
    index: Int,
    sectionMarker: String,
    arabicText: String,
    translationTexts: List<TranslationText>,
    textToShare: String,
    bookmarked: Boolean = false,
    onBookmarkClick: () -> Unit = {},
    arabicTextFontSize: Int = 18,
    translationTextFontSize: Int = 16,
    footnoteTextFontSize: Int = 12,
    showTopDivider: Boolean = index > 0,
    showSectionMarker: Boolean = true,
    showActions: Boolean = true
) {

    val uthmaniFont = FontLoader.loadUthmaniFont()
    val arabicTextScale = 1.4f

    if (showTopDivider) {
        Divider(
            color = Color.LightGray,
            thickness = 1.dp,
            modifier = Modifier.padding(vertical = 16.dp)
        )
    }

    if (showSectionMarker) {
        Text(
            text = sectionMarker,
            style = MaterialTheme.typography.subtitle1,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colors.primary
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = ArabicTextUtils.formatArabicText(arabicText),
            fontSize = (arabicTextFontSize * arabicTextScale).sp,
            fontFamily = uthmaniFont,
            textAlign = TextAlign.Right,
            letterSpacing = 0.sp,
            lineHeight = (arabicTextFontSize * arabicTextScale * 1.6f).sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp, start = 8.dp, end = 8.dp),
            style = MaterialTheme.typography.body1.copy(
                fontFeatureSettings = "liga",
                textDirection = TextDirection.ContentOrRtl
            )
        )

        for (translationText in translationTexts) {
            Text(
                text = translationText.title,
                fontSize = 14.sp,
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.7f)
            )

            Text(
                text = translationText.text,
                style = MaterialTheme.typography.body1.copy(
                    fontSize = translationTextFontSize.sp,
                    color = MaterialTheme.colors.onSurface
                ),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (translationText.footnotes.isNotEmpty()) {
                if (translationText.footnoteLabel.isNotEmpty()) {
                    Text(
                        text = translationText.footnoteLabel,
                        fontSize = 14.sp,
                        color = MaterialTheme.colors.onSurface.copy(alpha = 0.7f)
                    )
                }

                for (footnote in translationText.footnotes) {
                    Text(
                        text = footnote,
                        fontSize = footnoteTextFontSize.sp,
                        color = MaterialTheme.colors.onSurface,
                    )
                    Spacer(modifier = Modifier.padding(vertical = 8.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showActions) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {

                ShareIcon(
                    context = context,
                    textToShare = textToShare,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(24.dp))

                CopyIcon(
                    context,
                    textToShare,
                    stringResource(R.string.copy_label),
                    stringResource(R.string.copy_message),
                    Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(24.dp))

                BookmarkIcon(icon = if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkAdd, modifier = Modifier.size(24.dp)) {
                    onBookmarkClick()
                }

                Spacer(modifier = Modifier.width(24.dp))

                ReportIssueIcon(
                    context = context,
                    textToReport = textToShare,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun BookmarkIcon(
    icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Icon(
        imageVector = icon,
        contentDescription = stringResource(R.string.bookmark),
        modifier = modifier
            .clickable { onClick() }
    )
}

@Composable
private fun CopyIcon(
    context: Context,
    textToCopy: String,
    label: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = Icons.Filled.ContentCopy,
        contentDescription = stringResource(R.string.copy),
        modifier = modifier
            .clickable {
                copyToClipboard(
                    context,
                    textToCopy,
                    label,
                    message
                )
            }
    )
}

@Composable
private fun ShareIcon(
    context: Context,
    textToShare: String,
    modifier: Modifier = Modifier
) {
    val title = stringResource(R.string.share_via)
    Icon(
        imageVector = Icons.Filled.Share,
        contentDescription = stringResource(R.string.share),
        modifier = modifier
            .clickable {
                shareText(context, textToShare, title)
            }
    )
}

@Composable
private fun ReportIssueIcon(
    context: Context,
    textToReport: String,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = Icons.Filled.ReportProblem,
        contentDescription = "Report Issue",
        modifier = modifier
            .clickable {
                val emailSubject = "Issue Report - Text Error"
                val emailBody = "Please describe the issue you found with the following text:\n\n" +
                        "Text Content:\n$textToReport\n\n" +
                        "Issue Description:\n[Please describe the issue here]\n\n" +
                        "Thank you for helping us improve the app!"
                
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = android.net.Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, emailSubject)
                    putExtra(Intent.EXTRA_TEXT, emailBody)
                }
                
                val chooser = Intent.createChooser(intent, "Send Email")
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(chooser)
                }
            }
    )
}


@Composable
fun TranslationDropdown(
    translations: List<Translation>,
    selectedTranslations: List<Translation>,
    translationsDownloadInProgress: List<Translation>,
    translationsWithUpdatesAvailable: List<Translation>,
    updatesAvailableCount: Int,
    isUpdatingInstalledTranslations: Boolean,
    expanded: MutableState<Boolean>,
    onUpdateInstalledTranslations: () -> Unit,
    onUpdateSingleTranslation: (Translation) -> Unit,
    updateProgress: QuranTranslationRepository.TranslationUpdateProgress? = null,
    onSelection: (Translation) -> Unit
) {
    val translationsDownloadInProgressIds = translationsDownloadInProgress.map { it.id }.toSet()
    val translationsWithUpdatesAvailableIds = translationsWithUpdatesAvailable.map { it.id }.toSet()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded.value = !expanded.value }
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    selectedTranslations.isEmpty() -> stringResource(R.string.select_translation)
                    selectedTranslations.size == 1 -> selectedTranslations.firstOrNull()?.name ?: ""
                    else -> stringResource(
                        R.string.translations_selected,
                        selectedTranslations.size
                    )
                },
                modifier = Modifier.weight(1f),
                maxLines = 2,
                color = if (selectedTranslations.isEmpty()) MaterialTheme.colors.primary else Color.Unspecified
            )
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = stringResource(R.string.dropdown_arrow)
            )
        }

        if (isUpdatingInstalledTranslations || updatesAvailableCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colors.onError)
                    .clickable {
                        if (!isUpdatingInstalledTranslations && updatesAvailableCount > 0) {
                            onUpdateInstalledTranslations()
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Sync,
                    contentDescription = stringResource(R.string.update_installed_translations),
                    tint = MaterialTheme.colors.primary
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = if (isUpdatingInstalledTranslations) {
                        if (updateProgress != null) {
                            stringResource(
                                R.string.updating_translation_progress,
                                updateProgress.currentIndex,
                                updateProgress.totalCount,
                                updateProgress.translationName
                            )
                        } else {
                            stringResource(R.string.updating_translations)
                        }
                    } else {
                        stringResource(R.string.translations_updates_available, updatesAvailableCount)
                    },
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isUpdatingInstalledTranslations) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
        }

        if (expanded.value) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colors.onError)
                    .heightIn(max = 280.dp)
                    .verticalScroll(scrollState)
            ) {
                translations.forEach { translation ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelection(translation)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!translationsDownloadInProgressIds.contains(translation.id)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SunnahAssistantCheckbox(
                                    text = translation.name,
                                    modifier = Modifier.weight(1f),
                                    checked = translation.selected,
                                    maxLines = Int.MAX_VALUE,
                                    onSelection = { onSelection(translation) }
                                )

                                if (translationsWithUpdatesAvailableIds.contains(translation.id)) {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = stringResource(R.string.update_translation),
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier
                                            .padding(start = 8.dp)
                                            .clickable {
                                                onUpdateSingleTranslation(translation)
                                            }
                                    )
                                }
                            }
                        } else {
                            Box {
                                SunnahAssistantCheckbox(
                                    text = translation.name,
                                    modifier = Modifier.fillMaxWidth(),
                                    checked = translation.selected,
                                    maxLines = Int.MAX_VALUE,
                                    onSelection = {  }
                                )
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.CenterStart)
                                        .offset(x = 15.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (translations.size > 5) {
                Text(
                    text = stringResource(R.string.scroll_for_more_translations),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

data class TranslationText(val title: String, val text: AnnotatedString, val footnoteLabel: String = "", val footnotes: List<AnnotatedString>)

private const val QURANENC_BASE_URL = "https://quranenc.com"
private const val QURANENC_DISPLAY_NAME = "QuranEnc.com"

@Composable
fun QuranEncAttributionFooter(
    selectedTranslations: List<Translation>,
    modifier: Modifier = Modifier
) {
    if (selectedTranslations.isEmpty()) return

    val context = LocalContext.current
    val ordered = selectedTranslations.sortedBy { it.order ?: Int.MAX_VALUE }
    val mutedColor = MaterialTheme.colors.onSurface.copy(alpha = 0.62f)
    val linkColor = MaterialTheme.colors.primary
    val sourcePrefix = stringResource(R.string.translation_source_prefix)

    Column(modifier = modifier.fillMaxWidth()) {
        Divider(
            color = MaterialTheme.colors.onSurface.copy(alpha = 0.12f),
            thickness = 1.dp,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
        )

        if (ordered.size == 1) {
            val translation = ordered.first()
            val url = "$QURANENC_BASE_URL/en/browse/${translation.key}"
            val versionSuffix = translation.sourceVersion
                ?.takeIf { it.isNotBlank() }
                ?.let { " (v$it)" }
                .orEmpty()

            val text = buildAnnotatedString {
                append("$sourcePrefix ")
                withLink(
                    LinkAnnotation.Clickable(
                        tag = "quranenc",
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    ) {
                        openExternalUrl(context, url)
                    }
                ) {
                    append(QURANENC_DISPLAY_NAME)
                }
                append(" · ${translation.name.trim()}$versionSuffix")
            }

            Text(
                text = text,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = mutedColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        } else {
            val headerText = buildAnnotatedString {
                append("$sourcePrefix ")
                withLink(
                    LinkAnnotation.Clickable(
                        tag = "quranenc",
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    ) {
                        openExternalUrl(context, QURANENC_BASE_URL)
                    }
                ) {
                    append(QURANENC_DISPLAY_NAME)
                }
            }

            Text(
                text = headerText,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = mutedColor,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            ordered.forEach { translation ->
                val url = "$QURANENC_BASE_URL/en/browse/${translation.key}"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openExternalUrl(context, url) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = translation.name.trim(),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = mutedColor,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    translation.sourceVersion?.takeIf { it.isNotBlank() }?.let { version ->
                        Text(
                            text = "v$version",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = mutedColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}

@Composable
fun ArabicTextWithTranslationShimmer(index: Int) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).shimmer()) {
        if (index > 0) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.LightGray.copy(alpha = 0.5f))
                    .padding(vertical = 16.dp)
            )
        }

        Spacer(
            modifier = Modifier
                .width(80.dp)
                .height(20.dp)
                .padding(top = 8.dp)
                .background(Color.LightGray.copy(alpha = 0.5f))
        )

        Spacer(modifier = Modifier.height(12.dp))

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(Color.LightGray.copy(alpha = 0.5f))
        )

        Spacer(modifier = Modifier.height(16.dp))

        Spacer(
            modifier = Modifier
                .width(120.dp)
                .height(16.dp)
                .background(Color.LightGray.copy(alpha = 0.5f))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(Color.LightGray.copy(alpha = 0.5f))
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Spacer(
                modifier = Modifier
                    .size(24.dp)
                    .background(Color.LightGray.copy(alpha = 0.5f))
            )
            Spacer(modifier = Modifier.width(24.dp))
            Spacer(
                modifier = Modifier
                    .size(24.dp)
                    .background(Color.LightGray.copy(alpha = 0.5f))
            )
            Spacer(modifier = Modifier.width(24.dp))
            Spacer(
                modifier = Modifier
                    .size(24.dp)
                    .background(Color.LightGray.copy(alpha = 0.5f))
            )
            Spacer(modifier = Modifier.width(24.dp))
            Spacer(
                modifier = Modifier
                    .size(24.dp)
                    .background(Color.LightGray.copy(alpha = 0.5f))
            )
        }
    }
}
