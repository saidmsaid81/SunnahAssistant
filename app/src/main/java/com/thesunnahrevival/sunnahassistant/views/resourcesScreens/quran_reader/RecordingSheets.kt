package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.SavedRecording
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.format
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Only in debug builds. */
@Composable
internal fun RecordingsSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_debug_recordings), onBackClick = actions.onBack)
    uiState.soundSaving?.recordings.orEmpty().forEach { recording ->
        SheetRow(Modifier.clickable(role = Role.Button) { actions.onRecordingClick(recording) }) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    text = getTitle(recording, uiState.surahs),
                    color = MaterialTheme.extendedColors.textPrimary,
                    fontSize = 16.sp
                )
                BodyText(getTimeText(recording))
            }
        }
    }
}

/** Only in debug builds. */
@Composable
internal fun RecordingSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    val recording = uiState.openRecording ?: return@ScrollingColumn
    AudioSheetHeader(getTitle(recording, uiState.surahs), subtitle = getTimeText(recording), onBackClick = actions.onBack)
    HearButton(
        label = R.string.recite_debug_listen,
        isPlaying = uiState.isOwnSoundPlaying,
        onHear = actions.onHearRecording,
        onStop = actions.onStopOwnSound
    )
    if (recording.passage == null) return@ScrollingColumn
    BodyText(stringResource(R.string.recite_debug_replay_details), Modifier.fillMaxWidth().padding(vertical = 12.dp))
    ModeButton(Icons.Outlined.Mic, R.string.recite_mode_read, R.string.recite_debug_replay_read) {
        actions.onReplayRecording(RecitationMode.READ)
    }
    ModeButton(Icons.Outlined.VisibilityOff, R.string.recite_mode_hifdh, R.string.recite_debug_replay_hifdh) {
        actions.onReplayRecording(RecitationMode.HIFDH)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun getTitle(recording: SavedRecording, surahs: List<Surah>): String {
    val passage = recording.passage ?: return stringResource(R.string.find_ayah)
    val surah = surahs.find { it.id == passage.surahId } ?: return ""
    val ayahs = recording.heardAyahs ?: return getSurahName(surah)
    return "${getSurahName(surah)} · ${getAyahNumbers(ayahs)}"
}

private fun getTimeText(recording: SavedRecording): String {
    val start = recording.startedAt.toLocalDateTime(TimeZone.currentSystemDefault())
    val time = "%d:%02d".format(start.hour, start.minute)
    val length = recording.length.toComponents { minutes, seconds, _ -> "%d:%02d".format(minutes, seconds) }
    return "${start.date.format("d MMM")}, $time · $length min"
}
