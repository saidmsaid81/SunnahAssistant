package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.School
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.recitation.EngineState
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.recitation.EngineInfo
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton

/** What the user can do before the app can listen. */
internal class RecitationSetupActions(
    val onClose: () -> Unit,
    val onDownload: () -> Unit,
    val onRetryDownload: () -> Unit,
    val onCancelDownload: () -> Unit,
    val onAllowMicrophone: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onLinkClick: (String) -> Unit
)

@Composable
internal fun IntroSheet(
    @StringRes title: Int,
    @StringRes summary: Int,
    actions: RecitationSetupActions,
    @StringRes limits: Int = R.string.recite_limits_details
) = ScrollingColumn {
    ExperimentalHeader(stringResource(title), stringResource(summary))
    PrivacyAndLimits(limits)
    PrimaryButton(
        text = stringResource(R.string.recite_download, EngineInfo.DOWNLOAD_MEGABYTES),
        onClick = actions.onDownload,
        modifier = Modifier.padding(top = 8.dp)
    )
    LinkButton(stringResource(R.string.recite_not_now), actions.onClose, Modifier.fillMaxWidth())
    EngineCredit(actions.onLinkClick)
}

@Composable
internal fun PrivacyAndLimits(@StringRes limits: Int = R.string.recite_limits_details) {
    IconText(Icons.Outlined.Lock, R.string.recite_private, R.string.recite_private_details)
    IconText(Icons.Outlined.AirplanemodeActive, R.string.recite_offline, R.string.recite_offline_details)
    IconText(Icons.Outlined.School, R.string.recite_limits, limits)
}

@Composable
internal fun PreparingSheet(
    downloadState: RecitationDownloadState,
    engineState: EngineState,
    actions: RecitationSetupActions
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
private fun Downloading(state: RecitationDownloadState.Running, actions: RecitationSetupActions) {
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
private fun PreparingFailed(problem: RecitationDownloadState.Problem, actions: RecitationSetupActions) {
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
internal fun MicrophoneSheet(isBlocked: Boolean, actions: RecitationSetupActions) = ScrollingColumn {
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
internal fun EngineCredit(onLinkClick: (String) -> Unit) = Credit(
    text = stringResource(R.string.recite_engine_credit),
    source = stringResource(R.string.audio_source, EngineInfo.NAME),
    onClick = { onLinkClick(EngineInfo.LINK) }
)

@Composable
internal fun ExperimentalHeader(title: String, subtitle: String? = null) {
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
internal fun IconText(icon: ImageVector, @StringRes title: Int, @StringRes details: Int, modifier: Modifier = Modifier) = Row(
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
