package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.res.Configuration
import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.FullAyahDetails
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Footnote
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import com.thesunnahrevival.sunnahassistant.viewmodels.TranslationViewModel
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.utilities.ArabicTextWithTranslationShimmer
import com.thesunnahrevival.sunnahassistant.views.utilities.GrayLine
import com.thesunnahrevival.sunnahassistant.views.utilities.QuranEncAttributionFooter

/** The translations of [ayah], over the page it is on. */
@Composable
fun AyahTranslationSheet(
    ayah: FullAyahDetails,
    translationUiState: TranslationViewModel.TranslationUiState,
    visibleFootnotes: Map<String, Footnote>,
    settings: AppSettings?,
    onUpdateAllTranslations: () -> Unit,
    onUpdateTranslation: (Translation) -> Unit,
    onTranslationToggle: (Translation) -> Unit,
    onFootnoteClick: (ayahTranslationId: Int, footnoteNumber: Int) -> Unit,
    onBookmarkClick: () -> Unit,
    onNextClick: () -> Unit,
    onFontSettingsClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayFromHereClick: () -> Unit,
    onRepeatAyahClick: () -> Unit,
    onReportClick: (ReportedPassage) -> Unit,
    onDismiss: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val expanded = remember { mutableStateOf(false) }

    SunnahAssistantBottomSheet(
        onDismissRequest = onDismiss,
        isDimmed = false,
        analyticsSheet = com.thesunnahrevival.sunnahassistant.views.utilities.AnalyticsSheet.AYAH_TRANSLATION
    ) {
        if (settings == null) {
            ArabicTextWithTranslationShimmer(0)
            return@SunnahAssistantBottomSheet
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(if (isLandscape) 1f else PORTRAIT_HEIGHT_FRACTION)
                .padding(16.dp)
                .clickable(
                    onClick = { expanded.value = false },
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                )
        ) {
            GrayLine(modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(16.dp))
            AyahTitle(
                surahName = ayah.surah.transliteratedName,
                ayahNumber = ayah.ayah.number,
                isLandscape = isLandscape
            )
            AyahTranslationDropdown(
                translationUiState = translationUiState,
                isExpanded = expanded,
                onUpdateAllTranslations = onUpdateAllTranslations,
                onUpdateTranslation = onUpdateTranslation,
                onTranslationToggle = onTranslationToggle
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                item {
                    AyahTranslation(
                        ayahFullDetail = ayah,
                        index = 0,
                        selectedTranslations = translationUiState.selectedTranslations,
                        translationsDownloadInProgress = translationUiState.translationsDownloadInProgress,
                        visibleFootnotes = visibleFootnotes,
                        onFootnoteClick = onFootnoteClick,
                        arabicTextFontSize = settings.arabicTextFontSize,
                        translationTextFontSize = settings.translationTextFontSize,
                        footnoteTextFontSize = settings.footnoteTextFontSize,
                        onBookmark = onBookmarkClick,
                        onReportClick = onReportClick
                    )
                }
                if (translationUiState.selectedTranslations.isNotEmpty()) {
                    item {
                        QuranEncAttributionFooter(
                            selectedTranslations = translationUiState.selectedTranslations,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton(
                    text = stringResource(R.string.audio_play_from_here),
                    onClick = onPlayFromHereClick,
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = stringResource(R.string.audio_repeat_ayah),
                    onClick = onRepeatAyahClick,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SheetButton(Icons.Filled.KeyboardArrowDown, R.string.next, onNextClick)
                SheetButton(Icons.Filled.Settings, R.string.font_settings, onFontSettingsClick)
                SheetButton(Icons.Filled.KeyboardArrowUp, R.string.previous, onPreviousClick)
            }
        }
    }
}

@Composable
private fun SheetButton(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    Icon(
        imageVector = icon,
        contentDescription = stringResource(label),
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun AyahTitle(surahName: String, ayahNumber: Int, isLandscape: Boolean) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    val numberLabel = stringResource(R.string.ayah_number, ayahNumber)

    if (isLandscape) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = surahName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = numberLabel, fontSize = 16.sp)
        }
    } else {
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = surahName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(text = numberLabel, fontSize = 12.sp)
        }
    }
}

private const val PORTRAIT_HEIGHT_FRACTION = 0.6f
