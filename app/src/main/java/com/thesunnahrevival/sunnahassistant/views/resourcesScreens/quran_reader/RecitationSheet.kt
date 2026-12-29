package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.recitation.Departure
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.RecitationAlert
import com.thesunnahrevival.sunnahassistant.recitation.RecitationChecks
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.SavedRecording
import com.thesunnahrevival.sunnahassistant.recitation.SoundSaving
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationOptions
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import com.thesunnahrevival.sunnahassistant.views.utilities.GrayLine
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsRadioOptionRow
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSwitchRow

private const val LIST_HEIGHT_FRACTION = 0.8f

/** What the user can do in the sheets. */
internal class RecitationSheetActions(
    val onSheetChange: (RecitationSheet) -> Unit,
    val onBack: () -> Unit,
    val onClose: () -> Unit,
    val setup: RecitationSetupActions,
    val onFindAyah: () -> Unit,
    val onRead: () -> Unit,
    val onSelectionChange: (ListeningSelection) -> Unit,
    val onRepeatingChange: (Boolean) -> Unit,
    val onStartHifdh: () -> Unit,
    val onOptionsChange: (RecitationOptions) -> Unit,
    /** To checks that can be wrong. */
    val onAgree: () -> Unit,
    val onHear: (word: QuranWord, isWholeAyah: Boolean) -> Unit,
    val onStopAudio: () -> Unit,
    val onAcceptWord: () -> Unit,
    /** The user went back on purpose. */
    val onAcceptDeparture: (Departure) -> Unit,
    val onWordClick: (QuranWord) -> Unit,
    /** The ayah of one word to check, or all when it is null. */
    val onRepeatAyahs: (word: QuranWord?) -> Unit,
    val onSoundSavingChange: (Boolean) -> Unit,
    val onDeleteSounds: () -> Unit,
    val onHearOwnWord: () -> Unit,
    val onRecordingClick: (SavedRecording) -> Unit,
    val onHearRecording: () -> Unit,
    val onReplayRecording: (RecitationMode) -> Unit,
    val onStopOwnSound: () -> Unit
)

@Composable
internal fun RecitationSheet(uiState: RecitationUiState, currentPage: Int, actions: RecitationSheetActions) {
    val sheet = uiState.sheet ?: return
    if (uiState.surahs.isEmpty()) return

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    SunnahAssistantBottomSheet(onDismissRequest = actions.onClose) {
        BackHandler(enabled = uiState.hasPreviousSheet, onBack = actions.onBack)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
        ) {
            GrayLine(Modifier)
            Spacer(Modifier.height(8.dp))
            when (sheet) {
                RecitationSheet.INTRO -> IntroSheet(R.string.recite, R.string.recite_summary, actions.setup)
                RecitationSheet.PREPARING -> PreparingSheet(uiState.downloadState, uiState.engineState, actions.setup)
                RecitationSheet.MICROPHONE -> MicrophoneSheet(uiState.isMicrophoneBlocked, actions.setup)
                RecitationSheet.MODES -> ModesSheet(uiState, actions)
                RecitationSheet.HIFDH_SETUP -> HifdhSetupSheet(uiState, actions)
                RecitationSheet.SURAHS, RecitationSheet.PAGES, RecitationSheet.AYAHS -> SelectionSheet(
                    sheet, uiState, currentPage, actions,
                    Modifier.fillMaxHeight(if (isLandscape) 1f else LIST_HEIGHT_FRACTION)
                )
                RecitationSheet.ALERTS -> AlertsSheet(uiState.options, actions)
                RecitationSheet.PRIVACY -> PrivacySheet(uiState.soundSaving, actions)
                RecitationSheet.RECORDINGS -> RecordingsSheet(uiState, actions)
                RecitationSheet.RECORDING -> RecordingSheet(uiState, actions)
                RecitationSheet.OPTIONS -> OptionsSheet(uiState, actions)
                RecitationSheet.AGREEMENT -> AgreementSheet(actions)
                RecitationSheet.WORD -> WordToCheckSheet(uiState, actions)
                RecitationSheet.RESULT -> RecitationResultSheet(uiState, actions)
            }
        }
    }
}

@Composable
private fun PrivacySheet(soundSaving: SoundSaving?, actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_privacy), onBackClick = actions.onBack)
    PrivacyAndLimits()
    if (soundSaving != null) SoundSavingOptions(soundSaving, actions)
    EngineCredit(actions.setup.onLinkClick)
}

/** Only in debug builds. */
@Composable
private fun SoundSavingOptions(soundSaving: SoundSaving, actions: RecitationSheetActions) {
    Divider(color = MaterialTheme.extendedColors.divider)
    SettingsSwitchRow(
        title = stringResource(R.string.recite_debug_save_sound),
        subtitle = stringResource(R.string.recite_debug_save_sound_details),
        checked = soundSaving.isOn,
        onCheckedChange = actions.onSoundSavingChange
    )
    val count = soundSaving.recordings.size
    if (count > 0) {
        NavigationRow(
            title = stringResource(R.string.recite_debug_recordings),
            value = formatNumber(count),
            onClick = { actions.onSheetChange(RecitationSheet.RECORDINGS) }
        )
        LinkButton(
            stringResource(R.string.recite_debug_delete_sounds, count), actions.onDeleteSounds, Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ModesSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    ExperimentalHeader(stringResource(R.string.recite))
    RemovedChecksNotice(uiState.removedChecks)
    ModeButton(Icons.Outlined.Mic, R.string.recite_mode_read, R.string.recite_mode_read_details, actions.onRead)
    ModeButton(Icons.Outlined.VisibilityOff, R.string.recite_mode_hifdh, R.string.recite_mode_hifdh_details) {
        actions.onSheetChange(RecitationSheet.HIFDH_SETUP)
    }
    ModeButton(Icons.Outlined.Search, R.string.find_ayah, R.string.find_ayah_details, actions.onFindAyah)
    ExtraChecks(uiState, actions.onOptionsChange)
    NavigationRow(stringResource(R.string.recite_alerts), "", { actions.onSheetChange(RecitationSheet.ALERTS) })
    NavigationRow(stringResource(R.string.recite_privacy), "", { actions.onSheetChange(RecitationSheet.PRIVACY) })
    EngineCredit(actions.setup.onLinkClick)
}

@Composable
internal fun ModeButton(icon: ImageVector, title: Int, details: Int, onClick: () -> Unit) {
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

@Composable
private fun HifdhSetupSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    val selection = uiState.selection ?: return@ScrollingColumn
    AudioSheetHeader(
        title = stringResource(R.string.recite_mode_hifdh),
        subtitle = stringResource(R.string.recite_what),
        onBackClick = actions.onBack
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
        SelectionButton(R.string.audio_mode_surahs, selection is ListeningSelection.Surahs) {
            actions.onSheetChange(RecitationSheet.SURAHS)
        }
        SelectionButton(R.string.audio_mode_pages, selection is ListeningSelection.Pages) {
            actions.onSheetChange(RecitationSheet.PAGES)
        }
        SelectionButton(R.string.audio_mode_ayahs, selection is ListeningSelection.Ayahs) {
            actions.onSheetChange(RecitationSheet.AYAHS)
        }
    }
    Text(
        text = getSelectionName(selection, uiState.surahs),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium
    )
    BodyText(getAyahCount(uiState.selectedAyahCount), Modifier.padding(bottom = 8.dp))
    SettingsSwitchRow(
        title = stringResource(R.string.recite_repeat_until_stopped),
        subtitle = stringResource(R.string.recite_repeat_until_stopped_details),
        checked = uiState.isRepeating,
        onCheckedChange = actions.onRepeatingChange
    )
    PrimaryButton(stringResource(R.string.recite_hide_and_start), actions.onStartHifdh, Modifier.padding(top = 8.dp))
}

@Composable
private fun SelectionSheet(
    sheet: RecitationSheet,
    uiState: RecitationUiState,
    currentPage: Int,
    actions: RecitationSheetActions,
    modifier: Modifier
) = QuranAudioSelectionSheet(
    sheet = when (sheet) {
        RecitationSheet.PAGES -> AudioSheet.PAGES
        RecitationSheet.AYAHS -> AudioSheet.AYAHS
        else -> AudioSheet.SURAHS
    },
    selection = uiState.selection ?: ListeningSelection.Pages(currentPage, currentPage),
    surahs = uiState.surahs,
    currentPage = currentPage,
    onBackClick = actions.onBack,
    onDone = actions.onSelectionChange,
    modifier = modifier
)

/** All options in one place, while the user recites. */
@Composable
private fun OptionsSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_options))
    ExtraChecks(uiState, actions.onOptionsChange)
    AlertOptions(uiState.options, actions.onOptionsChange)
    NavigationRow(stringResource(R.string.recite_privacy), "", { actions.onSheetChange(RecitationSheet.PRIVACY) })
    PrimaryButton(stringResource(R.string.audio_done), actions.onClose, Modifier.padding(top = 12.dp))
}

@Composable
private fun AlertsSheet(options: RecitationOptions, actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_alerts), onBackClick = actions.onBack)
    AlertOptions(options, actions.onOptionsChange)
    PrimaryButton(stringResource(R.string.audio_done), actions.onBack, Modifier.padding(top = 12.dp))
}

@Composable
private fun AgreementSheet(actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_agreement))
    BodyText(stringResource(R.string.recite_agreement_details), Modifier.padding(bottom = 16.dp))
    PrimaryButton(stringResource(R.string.recite_agree), actions.onAgree)
    LinkButton(stringResource(R.string.recite_not_now), actions.onBack, Modifier.fillMaxWidth())
}

@Composable
private fun RemovedChecksNotice(removed: RecitationChecks) {
    val text = when {
        removed.hasSimilarLetters && removed.hasHarakat -> R.string.recite_checks_are_off
        removed.hasSimilarLetters -> R.string.recite_similar_letters_is_off
        removed.hasHarakat -> R.string.recite_harakat_is_off
        else -> return
    }
    Text(
        text = stringResource(text),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        modifier = Modifier
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .background(MaterialTheme.extendedColors.brandTint, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

/** What is checked besides the words themselves. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtraChecks(uiState: RecitationUiState, onOptionsChange: (RecitationOptions) -> Unit) = Column {
    val options = uiState.options
    val available = uiState.availableChecks
    if (available == RecitationChecks()) return@Column
    Text(
        text = stringResource(R.string.recite_also_check),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 4.dp)
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (available.hasSimilarLetters) {
            CheckChip(R.string.recite_similar_letters, options.hasSimilarLetters) {
                onOptionsChange(options.copy(hasSimilarLetters = it))
            }
        }
        if (available.hasHarakat) {
            CheckChip(R.string.recite_harakat, options.hasHarakat) { onOptionsChange(options.copy(hasHarakat = it)) }
        }
    }
    BodyText(stringResource(R.string.recite_also_check_details), Modifier.padding(bottom = 12.dp))
    Divider(color = MaterialTheme.extendedColors.divider)
}

@Composable
private fun CheckChip(label: Int, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) = Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
        .heightIn(min = 48.dp)
        .clip(CircleShape)
        .toggleable(value = isChecked, role = Role.Checkbox, onValueChange = onCheckedChange)
) {
    val extendedColors = MaterialTheme.extendedColors
    Text(
        text = stringResource(label),
        color = if (isChecked) Color.White else extendedColors.textPrimary,
        fontSize = 14.sp,
        modifier = Modifier
            .background(if (isChecked) extendedColors.brand else extendedColors.divider, CircleShape)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun AlertOptions(options: RecitationOptions, onOptionsChange: (RecitationOptions) -> Unit) {
    SettingsSwitchRow(
        title = stringResource(R.string.recite_point_out),
        subtitle = stringResource(R.string.recite_point_out_details),
        checked = options.pointsOutWords,
        onCheckedChange = { onOptionsChange(options.copy(pointsOutWords = it)) }
    )
    Text(
        text = stringResource(R.string.recite_alert),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 16.sp,
        modifier = Modifier.padding(top = 8.dp)
    )
    BodyText(stringResource(R.string.recite_alert_details))
    RecitationAlert.entries.forEach { alert ->
        SettingsRadioOptionRow(
            label = stringResource(alert.title),
            selected = alert == options.alert,
            onClick = { onOptionsChange(options.copy(alert = alert)) }
        )
    }
    Divider(color = MaterialTheme.extendedColors.divider)
}

private val RecitationAlert.title: Int
    get() = when (this) {
        RecitationAlert.VIBRATION -> R.string.recite_alert_vibration
        RecitationAlert.KNOCK -> R.string.recite_alert_knock
        RecitationAlert.NONE -> R.string.recite_alert_none
    }

@Composable
internal fun BodyText(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    color = MaterialTheme.extendedColors.textSecondary,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    modifier = modifier
)

@Composable
internal fun ScrollingColumn(content: @Composable () -> Unit) =
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { content() }
