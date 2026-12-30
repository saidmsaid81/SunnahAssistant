package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioDownloadUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranAudioUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.SourceDownloadsUiState
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog

/** Everyone whose recordings are on the phone, to delete all of them at once or to see the surahs. */
@Composable
internal fun DownloadsSheet(uiState: QuranAudioUiState, onBackClick: () -> Unit, actions: QuranAudioSheetActions) {
    var toDelete by remember { mutableStateOf<SourceDownloadsUiState?>(null) }

    AudioSheetHeader(
        title = stringResource(R.string.audio_downloads),
        subtitle = stringResource(R.string.audio_total_downloaded, uiState.savedMegabytes),
        onBackClick = onBackClick
    )
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        uiState.sourceDownloads.forEach { downloads ->
            SourceRow(
                downloads = downloads,
                onClick = { actions.onOpenSourceDownloads(downloads.source) },
                onDelete = { toDelete = downloads }
            )
        }
        Text(
            text = stringResource(R.string.audio_downloads_note),
            color = MaterialTheme.extendedColors.textSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(vertical = 12.dp)
        )
    }

    toDelete?.let { downloads ->
        SunnahAssistantAlertDialog(
            title = stringResource(R.string.audio_delete_title),
            message = stringResource(
                R.string.audio_delete_message, getVoiceName(downloads.source), downloads.megabytes
            ),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                actions.onDeleteSource(downloads.source)
                toDelete = null
            },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
private fun SourceRow(downloads: SourceDownloadsUiState, onClick: () -> Unit, onDelete: () -> Unit) =
    SheetRow(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        DownloadTexts(getVoiceName(downloads.source), getDescription(downloads), Modifier.weight(1f))
        if (downloads.surahCount > 0) {
            ActionIcon(Icons.Outlined.Delete, stringResource(R.string.delete), onDelete)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.extendedColors.textTertiary,
            modifier = Modifier.size(20.dp)
        )
    }

@Composable
private fun getDescription(downloads: SourceDownloadsUiState): String {
    if (downloads.surahCount == 0) {
        return stringResource(
            if (downloads.isDownloading) R.string.audio_downloading else R.string.audio_nothing_downloaded
        )
    }
    return listOfNotNull(
        getSurahCount(downloads.surahCount),
        stringResource(R.string.audio_megabytes, downloads.megabytes),
        if (downloads.isDownloading) stringResource(R.string.audio_downloading) else null
    ).joinToString(" · ")
}

/** All surahs of one source. The ones on the phone come first, so that they are easy to find and delete. */
@Composable
internal fun SourceDownloadsSheet(
    uiState: QuranAudioUiState,
    onBackClick: () -> Unit,
    actions: QuranAudioSheetActions,
    modifier: Modifier
) = Column(modifier = modifier) {
    val openSource = uiState.openSource ?: return@Column
    AudioSheetHeader(
        title = getVoiceName(openSource.source),
        subtitle = stringResource(R.string.audio_total_downloaded, openSource.megabytes),
        onBackClick = onBackClick
    )
    val rows = uiState.surahs.zip(uiState.surahDownloads)
    // Only sorted when the sheet opens, so that a surah does not move away when it is tapped.
    val firstSurahIds = remember(openSource.source) {
        rows.filter { (_, download) -> download.status != AudioDownloadUiState.Status.NOT_SAVED }
            .mapTo(mutableSetOf()) { (surah, _) -> surah.id }
    }
    val (onPhone, others) = rows.partition { (surah, _) -> surah.id in firstSurahIds }
    LazyColumn(modifier = Modifier.weight(1f)) {
        if (onPhone.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.audio_on_this_phone)) }
            items(onPhone, key = { (surah, _) -> surah.id }) { (surah, download) ->
                SurahDownloadRow(surah, download, actions)
            }
            item { SectionTitle(stringResource(R.string.audio_other_surahs)) }
        }
        items(others, key = { (surah, _) -> surah.id }) { (surah, download) ->
            SurahDownloadRow(surah, download, actions)
        }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(
    text = text,
    color = MaterialTheme.extendedColors.textSecondary,
    fontSize = 13.sp,
    fontWeight = FontWeight.Bold,
    modifier = Modifier
        .fillMaxWidth()
        .padding(top = 16.dp, bottom = 4.dp)
)

@Composable
private fun SurahDownloadRow(surah: Surah, download: AudioDownloadUiState, actions: QuranAudioSheetActions) =
    DownloadRow(
        title = "${formatNumber(surah.id)}. ${getSurahName(surah)}",
        download = download,
        onDownload = { actions.onDownloadSurah(surah.id) },
        onCancel = { actions.onCancelSurahDownload(surah.id) },
        onDelete = { actions.onDeleteSurah(surah.id) }
    )
