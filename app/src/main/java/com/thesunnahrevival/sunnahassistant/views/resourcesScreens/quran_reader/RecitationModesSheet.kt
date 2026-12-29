package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.recitation.RecitationChecks
import com.thesunnahrevival.sunnahassistant.recitation.EngineInfo
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState

/** The checks and alerts are for the two ways to recite, and not for finding an ayah. */
@Composable
internal fun ModesSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    ExperimentalHeader(stringResource(R.string.recite))
    RemovedChecksNotice(uiState.removedChecks)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(bottom = 12.dp).height(IntrinsicSize.Min)
    ) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        ModeTile(Icons.Outlined.Mic, R.string.recite_mode_read, R.string.recite_mode_read_details, tile, actions.onRead)
        ModeTile(Icons.Outlined.VisibilityOff, R.string.recite_mode_hifdh, R.string.recite_mode_hifdh_details, tile) {
            actions.onSheetChange(RecitationSheet.HIFDH_SETUP)
        }
    }
    ExtraChecks(uiState, actions.onOptionsChange)
    AlertOptions(uiState.options, actions.onOptionsChange)
    Divider(color = MaterialTheme.extendedColors.divider, modifier = Modifier.padding(top = 8.dp))
    FindAyahRow(actions.onFindAyah)
    Divider(color = MaterialTheme.extendedColors.divider)
    PrivacyAndSource(
        onPrivacyClick = { actions.onSheetChange(RecitationSheet.PRIVACY) },
        onSourceClick = { actions.setup.onLinkClick(EngineInfo.LINK) }
    )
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

@Composable
private fun ModeTile(icon: ImageVector, @StringRes title: Int, @StringRes details: Int, modifier: Modifier, onClick: () -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .border(1.dp, extendedColors.divider, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = extendedColors.brand,
            modifier = Modifier
                .padding(bottom = 12.dp)
                .background(extendedColors.brandTint, CircleShape)
                .padding(10.dp)
                .size(24.dp)
        )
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
