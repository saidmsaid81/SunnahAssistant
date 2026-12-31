package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.recitation.EngineInfo
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsSwitchRow

/** With less height, the button to start scrolls with the rest. */
private val MIN_HEIGHT_FOR_FIXED_START = 480.dp

/** How to recite, and only the options that belong to it. */
@Composable
internal fun ModesSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = BoxWithConstraints {
    val isStartFixed = maxHeight >= MIN_HEIGHT_FOR_FIXED_START * LocalDensity.current.fontScale
    if (isStartFixed) {
        Column {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { ModeAndOptions(uiState, actions) }
            StartAndLinks(uiState.options.mode, actions)
        }
    } else {
        ScrollingColumn {
            ModeAndOptions(uiState, actions)
            StartAndLinks(uiState.options.mode, actions)
        }
    }
}

@Composable
private fun ModeAndOptions(uiState: RecitationUiState, actions: RecitationSheetActions) {
    val options = uiState.options
    ExperimentalHeader(stringResource(R.string.recite))
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(bottom = 8.dp).height(IntrinsicSize.Min).selectableGroup()
    ) {
        val card = Modifier.weight(1f).fillMaxHeight()
        ModeCard(
            Icons.Outlined.Mic, R.string.recite_mode_read, R.string.recite_mode_read_details,
            options.mode == RecitationMode.READ, card
        ) { actions.onOptionsChange(options.copy(mode = RecitationMode.READ)) }
        ModeCard(
            Icons.Outlined.VisibilityOff, R.string.recite_mode_hifdh, R.string.recite_mode_hifdh_details,
            options.mode == RecitationMode.HIFDH, card
        ) { actions.onOptionsChange(options.copy(mode = RecitationMode.HIFDH)) }
    }
    if (options.mode == RecitationMode.HIFDH) HifdhOptions(uiState, actions)
    CheckOptions(uiState, options.mode, actions.onOptionsChange)
}

@Composable
private fun StartAndLinks(mode: RecitationMode, actions: RecitationSheetActions) {
    PrimaryButton(
        text = stringResource(if (mode == RecitationMode.READ) R.string.recite_begin else R.string.recite_hide_and_start),
        onClick = if (mode == RecitationMode.READ) actions.onRead else actions.onStartHifdh,
        modifier = Modifier.padding(vertical = 8.dp)
    )
    Divider(color = MaterialTheme.extendedColors.divider)
    FindAyahRow(actions.onFindAyah)
    Divider(color = MaterialTheme.extendedColors.divider)
    PrivacyAndSource(
        onPrivacyClick = { actions.onSheetChange(RecitationSheet.PRIVACY) },
        onSourceClick = { actions.setup.onLinkClick(EngineInfo.LINK) }
    )
}

@Composable
private fun ModeCard(
    icon: ImageVector,
    @StringRes title: Int,
    @StringRes details: Int,
    isSelected: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) extendedColors.brandTint else Color.Transparent)
            .border(1.5.dp, if (isSelected) extendedColors.brand else extendedColors.divider, shape)
            .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
            .padding(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else extendedColors.textSecondary,
                modifier = Modifier
                    .background(if (isSelected) extendedColors.brand else extendedColors.divider, CircleShape)
                    .padding(9.dp)
                    .size(22.dp)
            )
            Spacer(Modifier.weight(1f))
            SelectionMark(isSelected)
        }
        Text(
            text = stringResource(title),
            color = extendedColors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        BodyText(stringResource(details))
    }
}

@Composable
private fun SelectionMark(isSelected: Boolean) {
    val extendedColors = MaterialTheme.extendedColors
    if (isSelected) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.background(extendedColors.brand, CircleShape).padding(4.dp).size(14.dp)
        )
    } else {
        Spacer(Modifier.size(22.dp).border(1.5.dp, extendedColors.textSecondary, CircleShape))
    }
}

@Composable
private fun HifdhOptions(uiState: RecitationUiState, actions: RecitationSheetActions) {
    val selection = uiState.selection ?: return
    SelectionCard(selection, uiState, actions.onSheetChange)
    SettingsSwitchRow(
        title = stringResource(R.string.recite_repeat_until_stopped),
        subtitle = stringResource(R.string.recite_repeat_until_stopped_details),
        checked = uiState.isRepeating,
        onCheckedChange = actions.onRepeatingChange
    )
}

/** What the user will recite. The ways to choose something else open below it. */
@Composable
private fun SelectionCard(selection: ListeningSelection, uiState: RecitationUiState, onSheetChange: (RecitationSheet) -> Unit) {
    var isChanging by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .border(1.dp, MaterialTheme.extendedColors.divider, shape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(
                    text = getSelectionName(selection, uiState.surahs),
                    color = MaterialTheme.extendedColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                BodyText(getAyahCount(uiState.selectedAyahCount))
            }
            if (!isChanging) LinkButton(stringResource(R.string.recite_change), { isChanging = true })
        }
        if (isChanging) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                SelectionButton(R.string.audio_mode_surahs, selection is ListeningSelection.Surahs) {
                    onSheetChange(RecitationSheet.SURAHS)
                }
                SelectionButton(R.string.audio_mode_pages, selection is ListeningSelection.Pages) {
                    onSheetChange(RecitationSheet.PAGES)
                }
                SelectionButton(R.string.audio_mode_ayahs, selection is ListeningSelection.Ayahs) {
                    onSheetChange(RecitationSheet.AYAHS)
                }
            }
        }
    }
}

@Composable
private fun FindAyahRow(onClick: () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
) {
    IconText(Icons.Outlined.Search, R.string.find_ayah, R.string.find_ayah_details, Modifier.weight(1f))
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.extendedColors.textTertiary,
        modifier = Modifier.size(20.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivacyAndSource(onPrivacyClick: () -> Unit, onSourceClick: () -> Unit) = FlowRow(
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier.fillMaxWidth()
) {
    SmallLink(stringResource(R.string.recite_private), onPrivacyClick, Icons.Outlined.Lock)
    SmallLink(stringResource(R.string.audio_source, EngineInfo.NAME), onSourceClick)
}

@Composable
private fun SmallLink(text: String, onClick: () -> Unit, icon: ImageVector? = null) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp)
) {
    val color = MaterialTheme.extendedColors.textSecondary
    if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
    Text(text = text, color = color, fontSize = 12.sp, textDecoration = TextDecoration.Underline)
}
