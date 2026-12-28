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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.School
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
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.RecitationAlert
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.TilawaDownload
import com.thesunnahrevival.sunnahassistant.recitation.TilawaRecitationEngine
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationOptions
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import com.thesunnahrevival.sunnahassistant.views.utilities.GrayLine
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsRadioOptionRow
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSwitchRow

private const val LIST_HEIGHT_FRACTION = 0.8f

/** What the user can do in the sheets. */
internal class RecitationSheetActions(
    val onSheetChange: (RecitationSheet) -> Unit,
    val onBack: () -> Unit,
    val onClose: () -> Unit,
    val onDownload: () -> Unit,
    val onRetryDownload: () -> Unit,
    val onCancelDownload: () -> Unit,
    val onAllowMicrophone: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onRead: () -> Unit,
    val onSelectionChange: (ListeningSelection) -> Unit,
    val onRepeatingChange: (Boolean) -> Unit,
    val onStartHifdh: () -> Unit,
    val onOptionsChange: (RecitationOptions) -> Unit,
    val onHear: (word: QuranWord, isWholeAyah: Boolean) -> Unit,
    val onStopAudio: () -> Unit,
    val onAcceptWord: () -> Unit,
    /** The user went back on purpose. */
    val onAcceptDeparture: (Departure) -> Unit,
    val onWordClick: (QuranWord) -> Unit,
    /** The ayah of one word to check, or all when it is null. */
    val onRepeatAyahs: (word: QuranWord?) -> Unit,
    val onLinkClick: (String) -> Unit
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
                RecitationSheet.INTRO -> IntroSheet(actions)
                RecitationSheet.PREPARING -> PreparingSheet(uiState.downloadState, uiState.engineState, actions)
                RecitationSheet.MICROPHONE -> MicrophoneSheet(uiState.isMicrophoneBlocked, actions)
                RecitationSheet.MODES -> ModesSheet(uiState.options, actions)
                RecitationSheet.HIFDH_SETUP -> HifdhSetupSheet(uiState, actions)
                RecitationSheet.SURAHS, RecitationSheet.PAGES, RecitationSheet.AYAHS -> SelectionSheet(
                    sheet, uiState, currentPage, actions,
                    Modifier.fillMaxHeight(if (isLandscape) 1f else LIST_HEIGHT_FRACTION)
                )
                RecitationSheet.ALERTS -> AlertsSheet(uiState.options, actions)
                RecitationSheet.PRIVACY -> PrivacySheet(actions)
                RecitationSheet.OPTIONS -> OptionsSheet(uiState.options, actions)
                RecitationSheet.WORD -> WordToCheckSheet(uiState, actions)
                RecitationSheet.RESULT -> RecitationResultSheet(uiState, actions)
            }
        }
    }
}

@Composable
private fun IntroSheet(actions: RecitationSheetActions) = ScrollingColumn {
    ExperimentalHeader(stringResource(R.string.recite), stringResource(R.string.recite_summary))
    PrivacyAndLimits()
    PrimaryButton(
        text = stringResource(R.string.recite_download, TilawaDownload.MEGABYTES),
        onClick = actions.onDownload,
        modifier = Modifier.padding(top = 8.dp)
    )
    LinkButton(stringResource(R.string.recite_not_now), actions.onClose, Modifier.fillMaxWidth())
    EngineCredit(actions.onLinkClick)
}

@Composable
private fun PrivacySheet(actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_privacy), onBackClick = actions.onBack)
    PrivacyAndLimits()
    EngineCredit(actions.onLinkClick)
}

@Composable
private fun PrivacyAndLimits() {
    IconText(Icons.Outlined.Lock, R.string.recite_private, R.string.recite_private_details)
    IconText(Icons.Outlined.AirplanemodeActive, R.string.recite_offline, R.string.recite_offline_details)
    IconText(Icons.Outlined.School, R.string.recite_limits, R.string.recite_limits_details)
}

@Composable
private fun PreparingSheet(
    downloadState: RecitationDownloadState,
    engineState: EngineState,
    actions: RecitationSheetActions
) = ScrollingColumn {
    when {
        downloadState is RecitationDownloadState.Failed -> PreparingFailed(downloadState.problem, actions)
        engineState == EngineState.Failed -> PreparingFailed(RecitationDownloadState.Problem.OTHER, actions)
        downloadState is RecitationDownloadState.Running -> Downloading(downloadState, actions)
        // The files are there, and are opened now.
        else -> {
            AudioSheetHeader(stringResource(R.string.recite_preparing))
            LinearProgressIndicator(color = MaterialTheme.extendedColors.brand, modifier = progressBarModifier)
            LinkButton(stringResource(R.string.cancel), actions.onClose, Modifier.fillMaxWidth())
        }
    }
}

private val progressBarModifier = Modifier
    .fillMaxWidth()
    .padding(vertical = 16.dp)
    .clip(RoundedCornerShape(2.dp))

@Composable
private fun Downloading(state: RecitationDownloadState.Running, actions: RecitationSheetActions) {
    AudioSheetHeader(
        title = stringResource(R.string.recite_preparing),
        subtitle = stringResource(
            if (state.isWaitingForInternet) R.string.recite_waiting_for_internet else R.string.recite_preparing_details
        )
    )
    LinearProgressIndicator(
        progress = state.progress,
        color = MaterialTheme.extendedColors.brand,
        modifier = progressBarModifier
    )
    BodyText(stringResource(R.string.recite_downloaded_megabytes, state.megabytes, state.totalMegabytes))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
        SecondaryButton(stringResource(R.string.cancel), actions.onCancelDownload, Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.background), actions.onClose, Modifier.weight(1f))
    }
}

@Composable
private fun PreparingFailed(problem: RecitationDownloadState.Problem, actions: RecitationSheetActions) {
    AudioSheetHeader(
        title = stringResource(R.string.recite_download_failed),
        subtitle = stringResource(
            when (problem) {
                RecitationDownloadState.Problem.CONNECTION -> R.string.recite_download_failed_connection
                RecitationDownloadState.Problem.NO_SPACE -> R.string.recite_download_failed_space
                RecitationDownloadState.Problem.OTHER -> R.string.recite_download_failed_other
            }
        )
    )
    PrimaryButton(stringResource(R.string.try_again), actions.onRetryDownload, Modifier.padding(top = 12.dp))
    LinkButton(stringResource(R.string.recite_not_now), actions.onClose, Modifier.fillMaxWidth())
}

@Composable
private fun MicrophoneSheet(isBlocked: Boolean, actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_allow_microphone))
    BodyText(
        stringResource(if (isBlocked) R.string.recite_microphone_blocked else R.string.recite_microphone_details),
        Modifier.padding(bottom = 16.dp)
    )
    if (isBlocked) {
        PrimaryButton(stringResource(R.string.recite_open_settings), actions.onOpenSettings)
    } else {
        PrimaryButton(stringResource(R.string.audio_continue), actions.onAllowMicrophone)
    }
}

@Composable
private fun ModesSheet(options: RecitationOptions, actions: RecitationSheetActions) = ScrollingColumn {
    ExperimentalHeader(stringResource(R.string.recite))
    ModeButton(Icons.Outlined.Mic, R.string.recite_mode_read, R.string.recite_mode_read_details, actions.onRead)
    ModeButton(Icons.Outlined.VisibilityOff, R.string.recite_mode_hifdh, R.string.recite_mode_hifdh_details) {
        actions.onSheetChange(RecitationSheet.HIFDH_SETUP)
    }
    ExtraChecks(options, actions.onOptionsChange)
    NavigationRow(stringResource(R.string.recite_alerts), "", { actions.onSheetChange(RecitationSheet.ALERTS) })
    NavigationRow(stringResource(R.string.recite_privacy), "", { actions.onSheetChange(RecitationSheet.PRIVACY) })
    EngineCredit(actions.onLinkClick)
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
private fun OptionsSheet(options: RecitationOptions, actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_options))
    ExtraChecks(options, actions.onOptionsChange)
    AlertOptions(options, actions.onOptionsChange)
    NavigationRow(stringResource(R.string.recite_privacy), "", { actions.onSheetChange(RecitationSheet.PRIVACY) })
    PrimaryButton(stringResource(R.string.audio_done), actions.onClose, Modifier.padding(top = 12.dp))
}

@Composable
private fun AlertsSheet(options: RecitationOptions, actions: RecitationSheetActions) = ScrollingColumn {
    AudioSheetHeader(stringResource(R.string.recite_alerts), onBackClick = actions.onBack)
    AlertOptions(options, actions.onOptionsChange)
    PrimaryButton(stringResource(R.string.audio_done), actions.onBack, Modifier.padding(top = 12.dp))
}

/** What is checked besides the words themselves. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtraChecks(options: RecitationOptions, onOptionsChange: (RecitationOptions) -> Unit) = Column {
    Text(
        text = stringResource(R.string.recite_also_check),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 4.dp)
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckChip(R.string.recite_similar_letters, options.hasSimilarLetters) {
            onOptionsChange(options.copy(hasSimilarLetters = it))
        }
        CheckChip(R.string.recite_harakat, options.hasHarakat) { onOptionsChange(options.copy(hasHarakat = it)) }
        CheckChip(R.string.recite_shadda, options.hasShadda) { onOptionsChange(options.copy(hasShadda = it)) }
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
private fun EngineCredit(onLinkClick: (String) -> Unit) = Credit(
    text = stringResource(R.string.recite_engine_credit),
    source = stringResource(R.string.audio_source, TilawaRecitationEngine.NAME),
    onClick = { onLinkClick(TilawaRecitationEngine.LINK) }
)

@Composable
private fun ExperimentalHeader(title: String, subtitle: String? = null) {
    val extendedColors = MaterialTheme.extendedColors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = extendedColors.textPrimary
        )
        Text(
            text = stringResource(R.string.recite_experimental),
            color = extendedColors.brand,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(start = 10.dp)
                .background(extendedColors.brandTint, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
    if (subtitle != null) BodyText(subtitle, Modifier.padding(bottom = 8.dp))
}

@Composable
private fun IconText(icon: ImageVector, title: Int, details: Int, modifier: Modifier = Modifier) = Row(
    modifier = modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp)
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.extendedColors.brand,
        modifier = Modifier
            .padding(top = 2.dp, end = 14.dp)
            .size(24.dp)
    )
    Column {
        Text(
            text = stringResource(title),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        BodyText(stringResource(details))
    }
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
