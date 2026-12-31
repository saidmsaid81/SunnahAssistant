package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.AudioProvider
import com.thesunnahrevival.sunnahassistant.audio.AudioSource
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.ListeningSetup
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.audio.RepeatOptions
import com.thesunnahrevival.sunnahassistant.audio.SpokenTranslation
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranAudioUiState
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsRadioOptionRow
import com.thesunnahrevival.sunnahassistant.views.utilities.GrayLine
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic

private const val LIST_HEIGHT_FRACTION = 0.8f
private val REPEAT_TIMES = listOf(1, 2, 3, 5, 10, RepeatOptions.FOREVER)

/** What the user can do in the sheet. */
internal class QuranAudioSheetActions(
    val onSheetChange: (AudioSheet?) -> Unit,
    val onPlayOrPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onReciterSelected: (Reciter) -> Unit,
    val onMeaningSelected: (SpokenTranslation?) -> Unit,
    val onRepeatsChange: (RepeatOptions) -> Unit,
    val onSelectionChange: (ListeningSelection) -> Unit,
    val onDownloadSelection: () -> Unit,
    val onCancelSelectionDownload: () -> Unit,
    val onOpenSourceDownloads: (AudioSource) -> Unit,
    val onDeleteSource: (AudioSource) -> Unit,
    val onDownloadSurah: (surahId: Int) -> Unit,
    val onCancelSurahDownload: (surahId: Int) -> Unit,
    val onDeleteSurah: (surahId: Int) -> Unit,
    val onLinkClick: (String) -> Unit
)

@Composable
internal fun QuranAudioSheet(uiState: QuranAudioUiState, currentPage: Int, actions: QuranAudioSheetActions) {
    val sheet = uiState.sheet ?: return
    val setup = uiState.setup ?: return
    if (uiState.surahs.isEmpty()) return

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    SunnahAssistantBottomSheet(
        onDismissRequest = { actions.onSheetChange(null) },
        analyticsSheet = com.thesunnahrevival.sunnahassistant.views.utilities.AnalyticsSheet.QURAN_AUDIO
    ) {
        val showOptions = { actions.onSheetChange(AudioSheet.OPTIONS) }
        val showDownloads = { actions.onSheetChange(AudioSheet.DOWNLOADS) }
        BackHandler(
            enabled = sheet != AudioSheet.OPTIONS,
            onBack = if (sheet == AudioSheet.SOURCE_DOWNLOADS) showDownloads else showOptions
        )
        val listModifier = Modifier.fillMaxHeight(if (isLandscape) 1f else LIST_HEIGHT_FRACTION)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
        ) {
            GrayLine(Modifier)
            Spacer(Modifier.height(8.dp))
            when (sheet) {
                AudioSheet.OPTIONS -> OptionsSheet(uiState, setup, actions)
                AudioSheet.RECITERS -> RecitersSheet(setup, uiState.savedSources, showOptions, actions)
                AudioSheet.MEANINGS -> MeaningsSheet(setup, uiState.savedSources, showOptions, actions)
                AudioSheet.DOWNLOADS -> DownloadsSheet(uiState, showOptions, actions)
                AudioSheet.SOURCE_DOWNLOADS ->
                    SourceDownloadsSheet(uiState, showDownloads, actions, listModifier)
                AudioSheet.SURAHS, AudioSheet.PAGES, AudioSheet.AYAHS -> QuranAudioSelectionSheet(
                    sheet = sheet,
                    selection = setup.selection,
                    surahs = uiState.surahs,
                    currentPage = currentPage,
                    onBackClick = showOptions,
                    onDone = actions.onSelectionChange,
                    modifier = listModifier
                )
            }
        }
    }
}

@Composable
private fun OptionsSheet(uiState: QuranAudioUiState, setup: ListeningSetup, actions: QuranAudioSheetActions) =
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        PlayerSection(uiState, setup, actions)
        WhatToPlaySection(setup.selection, actions.onSheetChange)
        VoiceRows(setup, actions.onSheetChange)
        RepeatRows(setup.repeats, actions.onRepeatsChange)
        DownloadRows(uiState, actions)
        SourceCredits(setup, actions.onLinkClick)
    }

@Composable
private fun PlayerSection(uiState: QuranAudioUiState, setup: ListeningSetup, actions: QuranAudioSheetActions) {
    val playback = uiState.playback
    AudioSheetHeader(
        title = getSelectionName(setup.selection, uiState.surahs),
        subtitle = if (playback != null) {
            "${getSurahName(playback.position.surah)} · " + stringResource(
                R.string.audio_ayah_of_count, playback.position.number, playback.position.surah.verseCount
            )
        } else {
            getAyahCount(setup.plan.ayahCount)
        }
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SkipButtons(actions.onPrevious, actions.onNext, buttonWidth = 52.dp, enabled = playback != null) {
            PlayButton(
                playback, actions.onPlayOrPause, size = 68.dp, modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun WhatToPlaySection(selection: ListeningSelection, onSheetChange: (AudioSheet) -> Unit) {
    Text(
        text = stringResource(R.string.audio_what_to_play),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 16.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
        SelectionButton(R.string.audio_mode_surahs, selection is ListeningSelection.Surahs) {
            onSheetChange(AudioSheet.SURAHS)
        }
        SelectionButton(R.string.audio_mode_pages, selection is ListeningSelection.Pages) {
            onSheetChange(AudioSheet.PAGES)
        }
        SelectionButton(R.string.audio_mode_ayahs, selection is ListeningSelection.Ayahs) {
            onSheetChange(AudioSheet.AYAHS)
        }
    }
    Divider(color = MaterialTheme.extendedColors.divider)
}

/** Opens its own sheet. The selected one is what is played now. */
@Composable
internal fun RowScope.SelectionButton(@StringRes label: Int, isSelected: Boolean, onClick: () -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    val primary = MaterialTheme.colors.primary
    val shape = RoundedCornerShape(12.dp)
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (isSelected) primary.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, if (isSelected) primary else extendedColors.divider, shape)
            .selectable(selected = isSelected, role = Role.Button, onClick = onClick)
    ) {
        Text(
            text = stringResource(label),
            color = extendedColors.textPrimary,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = if (isSelected) primary else extendedColors.textTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun VoiceRows(setup: ListeningSetup, onSheetChange: (AudioSheet) -> Unit) {
    NavigationRow(
        title = stringResource(R.string.audio_reciter),
        value = setup.reciter.getName(isArabic()),
        onClick = { onSheetChange(AudioSheet.RECITERS) }
    )
    NavigationRow(
        title = stringResource(R.string.audio_meaning_after_ayah),
        value = setup.meaning?.languageName ?: stringResource(R.string.audio_no_meaning),
        onClick = { onSheetChange(AudioSheet.MEANINGS) }
    )
}

@Composable
private fun RepeatRows(repeats: RepeatOptions, onRepeatsChange: (RepeatOptions) -> Unit) {
    RepeatRow(
        title = stringResource(R.string.audio_repeat_each_ayah),
        times = repeats.ayahTimes,
        onTimesChange = { onRepeatsChange(repeats.copy(ayahTimes = it)) }
    )
    RepeatRow(
        title = stringResource(R.string.audio_repeat_selection),
        times = repeats.selectionTimes,
        onTimesChange = { onRepeatsChange(repeats.copy(selectionTimes = it)) }
    )
}

@Composable
private fun DownloadRows(uiState: QuranAudioUiState, actions: QuranAudioSheetActions) {
    DownloadRow(
        title = stringResource(R.string.audio_download_offline),
        download = uiState.selectionDownload,
        onDownload = actions.onDownloadSelection,
        onCancel = actions.onCancelSelectionDownload,
        onDelete = null
    )
    NavigationRow(
        title = stringResource(R.string.audio_downloads),
        value = stringResource(R.string.audio_megabytes, uiState.savedMegabytes),
        onClick = { actions.onSheetChange(AudioSheet.DOWNLOADS) }
    )
}

@Composable
private fun RecitersSheet(
    setup: ListeningSetup,
    savedSources: Set<AudioSource>,
    onBackClick: () -> Unit,
    actions: QuranAudioSheetActions
) {
    AudioSheetHeader(stringResource(R.string.audio_reciter), onBackClick = onBackClick)
    val downloaded = stringResource(R.string.audio_downloaded)
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        val isArabic = isArabic()
        val reciters = remember(isArabic) { Reciter.entries.sortedBy { it.getName(isArabic) } }
        reciters.forEach { reciter ->
            SettingsRadioOptionRow(
                label = reciter.getName(isArabic),
                description = if (reciter in savedSources) downloaded else null,
                selected = reciter == setup.reciter,
                onClick = { actions.onReciterSelected(reciter) }
            )
        }
    }
}

@Composable
private fun MeaningsSheet(
    setup: ListeningSetup,
    savedSources: Set<AudioSource>,
    onBackClick: () -> Unit,
    actions: QuranAudioSheetActions
) {
    AudioSheetHeader(
        title = stringResource(R.string.audio_meaning_after_ayah),
        subtitle = stringResource(R.string.audio_source, AudioProvider.QURANENC.title),
        onBackClick = onBackClick
    )
    val downloaded = stringResource(R.string.audio_downloaded)
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        SettingsRadioOptionRow(
            label = stringResource(R.string.audio_no_meaning),
            selected = setup.meaning == null,
            onClick = { actions.onMeaningSelected(null) }
        )
        SpokenTranslation.entries.forEach { meaning ->
            SettingsRadioOptionRow(
                label = meaning.languageName,
                description = if (meaning in savedSources) "${meaning.credit} · $downloaded" else meaning.credit,
                selected = meaning == setup.meaning,
                onClick = { actions.onMeaningSelected(meaning) }
            )
        }
    }
}

@Composable
internal fun AudioSheetHeader(title: String, subtitle: String? = null, onBackClick: (() -> Unit)? = null) {
    val extendedColors = MaterialTheme.extendedColors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        if (onBackClick != null) {
            IconButton(onClick = onBackClick, modifier = Modifier.padding(end = 4.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                    tint = extendedColors.textPrimary
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = extendedColors.textPrimary
            )
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.body2, color = extendedColors.textSecondary)
            }
        }
    }
}

@Composable
internal fun SheetRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Column {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        content = content
    )
    Divider(color = MaterialTheme.extendedColors.divider)
}

@Composable
internal fun NavigationRow(title: String, value: String, onClick: () -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    SheetRow(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Text(text = title, color = extendedColors.textPrimary, fontSize = 16.sp)
        Text(
            text = value,
            color = extendedColors.textSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 4.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = extendedColors.textTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RepeatRow(title: String, times: Int, onTimesChange: (Int) -> Unit) {
    val step = REPEAT_TIMES.indexOf(times).coerceAtLeast(0)
    SheetRow {
        Text(
            text = title,
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f)
        )
        StepButton(Icons.Filled.Remove, R.string.audio_decrease, step > 0) { onTimesChange(REPEAT_TIMES[step - 1]) }
        Text(
            text = if (times == RepeatOptions.FOREVER) "∞" else stringResource(R.string.audio_times, times),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 40.dp)
        )
        StepButton(Icons.Filled.Add, R.string.audio_increase, step < REPEAT_TIMES.lastIndex) {
            onTimesChange(REPEAT_TIMES[step + 1])
        }
    }
}

@Composable
internal fun StepButton(icon: ImageVector, label: Int, enabled: Boolean, onClick: () -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(label),
            tint = if (enabled) extendedColors.textPrimary else extendedColors.textTertiary.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SourceCredits(setup: ListeningSetup, onLinkClick: (String) -> Unit) = Column {
    Credit(
        text = stringResource(R.string.audio_recited_by, setup.reciter.getName(isArabic())),
        source = stringResource(R.string.audio_source, setup.reciter.provider.title),
        onClick = { onLinkClick(setup.reciter.link) }
    )
    setup.meaning?.let { meaning ->
        Credit(
            text = stringResource(R.string.audio_meaning_by, meaning.credit),
            source = stringResource(R.string.audio_source, meaning.provider.title),
            onClick = { onLinkClick(meaning.link) }
        )
    }
}

@Composable
internal fun Credit(text: String, source: String, onClick: () -> Unit) = Column(
    modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 6.dp)
) {
    val color = MaterialTheme.extendedColors.textSecondary
    Text(text = text, color = color, fontSize = 12.sp, lineHeight = 17.sp)
    Text(
        text = source,
        color = color,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        textDecoration = TextDecoration.Underline
    )
}
