package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.FullAyahDetails
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedTranslation
import com.thesunnahrevival.sunnahassistant.data.model.entity.Footnote
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber
import com.thesunnahrevival.sunnahassistant.viewmodels.TranslationViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.ArabicTextWithTranslation
import com.thesunnahrevival.sunnahassistant.views.utilities.TranslationDropdown
import com.thesunnahrevival.sunnahassistant.views.utilities.TranslationText

private val FOOTNOTE_PATTERN = "\\[(\\d+)]".toRegex()

/** Chooses which translations are shown, and updates the installed ones. */
@Composable
fun AyahTranslationDropdown(
    translationUiState: TranslationViewModel.TranslationUiState,
    isExpanded: MutableState<Boolean>,
    onUpdateAllTranslations: () -> Unit,
    onUpdateTranslation: (Translation) -> Unit,
    onTranslationToggle: (Translation) -> Unit
) {
    TranslationDropdown(
        translationUiState.allTranslations,
        translationUiState.selectedTranslations,
        translationUiState.translationsDownloadInProgress,
        translationUiState.translationsWithUpdatesAvailable,
        translationUiState.updatesAvailableCount,
        translationUiState.isUpdatingInstalledTranslations,
        isExpanded,
        onUpdateAllTranslations,
        onUpdateTranslation,
        translationUiState.updateProgress,
        onTranslationToggle
    )
}

@Composable
fun AyahTranslation(
    ayahFullDetail: FullAyahDetails,
    index: Int,
    selectedTranslations: List<Translation>,
    translationsDownloadInProgress: List<Translation>,
    visibleFootnotes: Map<String, Footnote>,
    onFootnoteClick: (ayahTranslationId: Int, footnoteNumber: Int) -> Unit,
    arabicTextFontSize: Int = 18,
    translationTextFontSize: Int = 16,
    footnoteTextFontSize: Int = 12,
    onBookmark: () -> Unit,
    onReportClick: (ReportedPassage) -> Unit
) {
    val surah = ayahFullDetail.surah
    val ayahLabel = "${formatNumber(surah.id)}:${formatNumber(ayahFullDetail.ayah.number)}"
    val ayahReference = "${surah.id}:${ayahFullDetail.ayah.number}"
    val textToShare = getAyahText(ayahFullDetail, selectedTranslations, surah.id.toString())
    val surahName = getSurahName(surah)
    val translationTexts = ayahFullDetail.ayahTranslations
        .map { (ayahTranslation, translation) ->
            TranslationText(
                title = translation.name,
                text = getTranslationText(
                    ayahTranslation.id,
                    ayahTranslation.text
                ) { ayahTranslationId, footnoteNumber ->
                    onFootnoteClick(ayahTranslationId, footnoteNumber)
                },
                footnotes = visibleFootnotes
                    .filter { footnote -> footnote.key.startsWith("${ayahTranslation.id}-") }
                    .map { footnote ->
                        buildAnnotatedString {
                            withStyle(
                                style = SpanStyle(
                                    baselineShift = BaselineShift.Superscript,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colors.primary
                                )
                            ) {
                                append(footnote.value.number.toString())
                            }
                            append(" ${footnote.value.text}")
                        }
                    }
            )
        }.toMutableList()

    translationsDownloadInProgress
        .sortedBy { translation -> translation.order }
        .forEach { translation ->
            translationTexts.add(
                TranslationText(
                    title = translation.name,
                    text = getTranslationText(
                        -1,
                        stringResource(R.string.downloading_translation_please_wait, translation.name)
                    ) { _, _ -> },
                    footnotes = emptyList()
                )
            )
        }

    ArabicTextWithTranslation(
        context = LocalContext.current,
        index = index,
        sectionMarker = ayahLabel,
        arabicText = ayahFullDetail.ayah.arabicText,
        translationTexts = translationTexts,
        textToShare = textToShare,
        bookmarked = ayahFullDetail.ayah.bookmarked,
        onBookmarkClick = { onBookmark() },
        onReportClick = {
            onReportClick(
                ReportedPassage(
                    title = "$surahName $ayahLabel",
                    reference = "Quran $ayahReference",
                    arabicText = ayahFullDetail.ayah.arabicText,
                    translations = getReportedTranslations(ayahFullDetail, visibleFootnotes)
                )
            )
        },
        arabicTextFontSize = arabicTextFontSize,
        translationTextFontSize = translationTextFontSize,
        footnoteTextFontSize = footnoteTextFontSize
    )
}

@Composable
private fun getTranslationText(
    ayahTranslationId: Int,
    text: String,
    onFootnoteClick: (ayahTranslationId: Int, footnoteNumber: Int) -> Unit
): AnnotatedString {
    return buildAnnotatedString {
        var lastIndex = 0

        FOOTNOTE_PATTERN.findAll(text).forEach { matchResult ->
            // Add text before the footnote
            append(
                text.substring(
                    lastIndex,
                    matchResult.range.first
                )
            )

            withLink(
                LinkAnnotation.Clickable(
                    tag = "footnote",
                    linkInteractionListener = {
                        onFootnoteClick(
                            ayahTranslationId,
                            matchResult.groupValues[1].toInt()
                        )
                    })
            ) {
                withStyle(
                    style = SpanStyle(
                        baselineShift = BaselineShift.Superscript,
                        fontSize = 12.sp,
                        color = MaterialTheme.colors.primary
                    )
                ) {
                    append(matchResult.groupValues[1])
                }
            }

            lastIndex = matchResult.range.last + 1
        }

        // Append remaining text
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }
}

/** Only with the footnotes that are open, because the others are not on the screen. */
private fun getReportedTranslations(
    ayah: FullAyahDetails,
    visibleFootnotes: Map<String, Footnote>
): List<ReportedTranslation> = ayah.ayahTranslations.map { (ayahTranslation, translation) ->
    val footnotes = visibleFootnotes.values
        .filter { it.ayahTranslationId == ayahTranslation.id }
        .sortedBy { it.number }
        .map { "[${it.number}] ${it.text}" }
    ReportedTranslation(translation.name, (listOf(ayahTranslation.text) + footnotes).joinToString("\n"))
}

private fun getAyahText(
    ayah: FullAyahDetails,
    selectedTranslations: List<Translation>,
    surahNumber: String
): String {
    val selectedTranslationIds = selectedTranslations.map { it.id }.toSet()

    val translations = ayah.ayahTranslations
        .filter { it.translation.id in selectedTranslationIds }
        .joinToString(separator = "") {
            "${it.translation.name} \n" +
                "${it.ayahTranslation.text} \n\n"
        }

    return "${ayah.surah.transliteratedName} ($surahNumber)\n\n" +
        "Ayah ${ayah.ayah.number}\n" +
        "${ayah.ayah.arabicText}\n\n" +
        translations
}
