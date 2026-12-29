package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.debug

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationDebugState
import com.thesunnahrevival.sunnahassistant.recitation.debug.SavedRecording
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.format
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationViewModel
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.AudioSheetHeader
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.BodyText
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.HearButton
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.IconText
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.NavigationRow
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.ScrollingColumn
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.SheetRow
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.formatNumber
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.getAyahNumbers
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.getSurahName
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSwitchRow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** What the views in this file can do. They are only there in debug builds. */
internal class RecitationDebugActions(
    val onSoundSavingChange: (Boolean) -> Unit,
    val onLoadRecordings: () -> Unit,
    val onDeleteRecordings: () -> Unit,
    /** Null closes the one that is open. */
    val onRecordingClick: (SavedRecording?) -> Unit,
    val onPlayRecording: () -> Unit,
    val onReplayRecording: (RecitationMode) -> Unit,
    val onPlayOwnWord: () -> Unit,
    val onStop: () -> Unit
)

internal fun getRecitationDebugActions(viewModel: RecitationViewModel): RecitationDebugActions {
    val tools = viewModel.debugTools
    return RecitationDebugActions(
        onSoundSavingChange = tools::setSoundSaving,
        onLoadRecordings = tools::loadRecordings,
        onDeleteRecordings = tools::deleteRecordings,
        onRecordingClick = tools::openRecording,
        onPlayRecording = tools::playRecording,
        onReplayRecording = viewModel::replayRecording,
        onPlayOwnWord = viewModel::hearOwnWord,
        onStop = tools::stop
    )
}

/** Below the privacy text. */
@Composable
internal fun RecitationDebugOptions(
    state: RecitationDebugState,
    actions: RecitationDebugActions,
    onRecordingsClick: () -> Unit
) {
    LaunchedEffect(Unit) { actions.onLoadRecordings() }
    Divider(color = MaterialTheme.extendedColors.divider)
    SettingsSwitchRow(
        title = stringResource(R.string.recite_debug_save_sound),
        subtitle = stringResource(R.string.recite_debug_save_sound_details),
        checked = state.isSavingSound,
        onCheckedChange = actions.onSoundSavingChange
    )
    val count = state.recordings.size
    if (count == 0) return
    NavigationRow(stringResource(R.string.recite_debug_recordings), formatNumber(count), onRecordingsClick)
    LinkButton(
        stringResource(R.string.recite_debug_delete_sounds, count), actions.onDeleteRecordings, Modifier.fillMaxWidth()
    )
}

/** All of them, or the one that is open. */
@Composable
internal fun RecordingsSheet(
    state: RecitationDebugState,
    surahs: List<Surah>,
    actions: RecitationDebugActions,
    onBack: () -> Unit
) {
    val recording = state.openRecording
    if (recording == null) {
        RecordingList(state.recordings, surahs, actions, onBack)
    } else {
        BackHandler { actions.onRecordingClick(null) }
        OpenRecording(recording, state, surahs, actions)
    }
}

@Composable
private fun RecordingList(
    recordings: List<SavedRecording>,
    surahs: List<Surah>,
    actions: RecitationDebugActions,
    onBack: () -> Unit
) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_debug_recordings), onBackClick = onBack)
    recordings.forEach { recording ->
        SheetRow(Modifier.clickable(role = Role.Button) { actions.onRecordingClick(recording) }) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    text = getTitle(recording, surahs),
                    color = MaterialTheme.extendedColors.textPrimary,
                    fontSize = 16.sp
                )
                BodyText(getTimeText(recording))
            }
        }
    }
}

@Composable
private fun OpenRecording(
    recording: SavedRecording,
    state: RecitationDebugState,
    surahs: List<Surah>,
    actions: RecitationDebugActions
) = ScrollingColumn {
    AudioSheetHeader(
        title = getTitle(recording, surahs),
        subtitle = getTimeText(recording),
        onBackClick = { actions.onRecordingClick(null) }
    )
    PlayButton(R.string.recite_debug_listen, state, actions.onPlayRecording, actions.onStop)
    if (recording.passage == null) return@ScrollingColumn
    BodyText(stringResource(R.string.recite_debug_replay_details), Modifier.fillMaxWidth().padding(vertical = 12.dp))
    ModeButton(Icons.Outlined.Mic, R.string.recite_debug_replay_read, R.string.recite_debug_replay_read_details) {
        actions.onReplayRecording(RecitationMode.READ)
    }
    ModeButton(
        Icons.Outlined.VisibilityOff, R.string.recite_debug_replay_hifdh, R.string.recite_debug_replay_hifdh_details
    ) {
        actions.onReplayRecording(RecitationMode.HIFDH)
    }
}

/** For one word to check. */
@Composable
internal fun HearYourselfButton(state: RecitationDebugState, actions: RecitationDebugActions) {
    if (state.isSavingSound) PlayButton(R.string.recite_debug_hear_yourself, state, actions.onPlayOwnWord, actions.onStop)
}

/** Stops when the sheet is closed. */
@Composable
private fun PlayButton(label: Int, state: RecitationDebugState, onPlay: () -> Unit, onStop: () -> Unit) {
    DisposableEffect(Unit) { onDispose(onStop) }
    HearButton(label, state.isPlaying, onPlay, onStop)
    if (state.isSoundMissing) BodyText(stringResource(R.string.recite_debug_no_sound))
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

@Composable
private fun ModeButton(icon: ImageVector, title: Int, details: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    IconText(
        icon, title, details,
        Modifier
            .padding(bottom = 12.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.extendedColors.divider, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    )
}
