package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.thesunnahrevival.sunnahassistant.audio.AudioSource
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.audio.RepeatOptions
import com.thesunnahrevival.sunnahassistant.audio.SpokenTranslation
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_FOUNDATION_LINK
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.ListeningSetup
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
    SunnahAssistantBottomSheet(onDismissRequest = { actions.onSheetChange(null) }) {
        val showOptions = { actions.onSheetChange(AudioSheet.OPTIONS) }
        BackHandler(enabled = sheet != AudioSheet.OPTIONS, onBack = showOptions)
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
                AudioSheet.DOWNLOADS -> DownloadsSheet(uiState, setup, showOptions, actions, listModifier)
                AudioSheet.SELECTION -> QuranAudioSelectionSheet(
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
private fun OptionsSheet(uiState: QuranAudioUiState, setup: ListeningSetup, actions: QuranAudioSheetActions) {
    val playback = uiState.playback
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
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
        NavigationRow(
            title = stringResource(R.string.audio_what_to_play),
            value = getSelectionName(setup.selection, uiState.surahs),
            onClick = { actions.onSheetChange(AudioSheet.SELECTION) }
        )
        NavigationRow(
            title = stringResource(R.string.audio_reciter),
            value = setup.reciter.getName(isArabic()),
            onClick = { actions.onSheetChange(AudioSheet.RECITERS) }
        )
        NavigationRow(
            title = stringResource(R.string.audio_meaning_after_ayah),
            value = setup.meaning?.languageName ?: stringResource(R.string.audio_no_meaning),
            onClick = { actions.onSheetChange(AudioSheet.MEANINGS) }
        )
        RepeatRow(
            title = stringResource(R.string.audio_repeat_each_ayah),
            times = setup.repeats.ayahTimes,
            onTimesChange = { actions.onRepeatsChange(setup.repeats.copy(ayahTimes = it)) }
        )
        RepeatRow(
            title = stringResource(R.string.audio_repeat_selection),
            times = setup.repeats.selectionTimes,
            onTimesChange = { actions.onRepeatsChange(setup.repeats.copy(selectionTimes = it)) }
        )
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
        SourceCredits(setup, actions.onLinkClick)
    }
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
        Reciter.entries.forEach { reciter ->
            SettingsRadioOptionRow(
                label = reciter.getName(isArabic()),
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
        subtitle = stringResource(R.string.audio_source_quranenc),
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
private fun DownloadsSheet(
    uiState: QuranAudioUiState,
    setup: ListeningSetup,
    onBackClick: () -> Unit,
    actions: QuranAudioSheetActions,
    modifier: Modifier
) = Column(modifier = modifier) {
    AudioSheetHeader(
        title = stringResource(R.string.audio_downloads),
        subtitle = stringResource(
            R.string.audio_total_downloaded, getSourceNames(setup), uiState.savedMegabytes
        ),
        onBackClick = onBackClick
    )
    LazyColumn(modifier = Modifier.weight(1f)) {
        items(uiState.surahs.zip(uiState.surahDownloads), key = { (surah, _) -> surah.id }) { (surah, download) ->
            DownloadRow(
                title = "${formatNumber(surah.id)}. ${getSurahName(surah)}",
                download = download,
                onDownload = { actions.onDownloadSurah(surah.id) },
                onCancel = { actions.onCancelSurahDownload(surah.id) },
                onDelete = { actions.onDeleteSurah(surah.id) }
            )
        }
    }
    Text(
        text = stringResource(R.string.audio_downloads_note),
        color = MaterialTheme.extendedColors.textSecondary,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 10.dp)
    )
    SourceCredits(setup, actions.onLinkClick)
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
private fun getSourceNames(setup: ListeningSetup): String =
    listOfNotNull(setup.reciter.getName(isArabic()), setup.meaning?.languageName).joinToString(" + ")

@Composable
private fun SourceCredits(setup: ListeningSetup, onLinkClick: (String) -> Unit) = Column {
    Credit(
        text = stringResource(R.string.audio_recited_by, setup.reciter.getName(isArabic())),
        source = stringResource(R.string.audio_source),
        onClick = { onLinkClick(QURAN_FOUNDATION_LINK) }
    )
    setup.meaning?.let { meaning ->
        Credit(
            text = stringResource(R.string.audio_meaning_by, meaning.credit),
            source = stringResource(R.string.audio_source_quranenc),
            onClick = { onLinkClick(meaning.link) }
        )
    }
}

@Composable
private fun Credit(text: String, source: String, onClick: () -> Unit) = Column(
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
