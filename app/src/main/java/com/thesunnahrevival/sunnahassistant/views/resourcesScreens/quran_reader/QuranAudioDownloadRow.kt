package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioDownloadUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.AudioDownloadUiState.Status

/** Without [onDelete], what is downloaded only gets a check mark. */
@Composable
internal fun DownloadRow(
    title: String,
    download: AudioDownloadUiState,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: (() -> Unit)?
) = SheetRow {
    val extendedColors = MaterialTheme.extendedColors
    DownloadTexts(title, getDescription(download), Modifier.weight(1f))
    val canDelete = download.status in setOf(Status.SAVED, Status.PARTLY_SAVED, Status.STOPPED)
    if (canDelete && onDelete != null) {
        ActionIcon(Icons.Outlined.Delete, stringResource(R.string.delete), onDelete)
    }
    when (download.status) {
        Status.NOT_SAVED, Status.PARTLY_SAVED ->
            ActionIcon(Icons.Filled.Download, stringResource(R.string.download), onDownload)
        Status.STOPPED -> ActionIcon(Icons.Filled.Replay, stringResource(R.string.try_again), onDownload)
        Status.WAITING, Status.RUNNING -> CancelButton(download, onCancel)
        Status.SAVED -> if (onDelete == null) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = extendedColors.brand,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .size(24.dp)
            )
        }
    }
}

@Composable
internal fun DownloadTexts(title: String, description: String, modifier: Modifier) = Column(
    modifier = modifier
        .heightIn(min = 56.dp)
        .wrapContentHeight()
        .padding(vertical = 6.dp)
) {
    Text(text = title, color = MaterialTheme.extendedColors.textPrimary, fontSize = 16.sp)
    Text(text = description, color = MaterialTheme.extendedColors.textSecondary, fontSize = 13.sp)
}

@Composable
private fun getDescription(download: AudioDownloadUiState): String = when (download.status) {
    Status.NOT_SAVED -> stringResource(R.string.audio_megabytes, download.megabytes)
    Status.PARTLY_SAVED -> stringResource(R.string.audio_partly_downloaded, download.percentage)
    Status.WAITING -> stringResource(R.string.audio_download_waiting)
    Status.RUNNING -> stringResource(R.string.audio_downloading_percent, download.percentage)
    Status.STOPPED -> stringResource(R.string.audio_download_stopped)
    Status.SAVED -> stringResource(R.string.audio_downloaded_size, download.megabytes)
}

@Composable
private fun CancelButton(download: AudioDownloadUiState, onClick: () -> Unit) =
    Box(contentAlignment = Alignment.Center) {
        val color = MaterialTheme.extendedColors.brand
        val modifier = Modifier.size(32.dp)
        if (download.status == Status.RUNNING) {
            CircularProgressIndicator(download.percentage / 100f, modifier, color, strokeWidth = 2.5.dp)
        } else {
            CircularProgressIndicator(modifier, color, strokeWidth = 2.5.dp)
        }
        ActionIcon(Icons.Filled.Close, stringResource(R.string.cancel), onClick, isSmall = true)
    }

@Composable
internal fun ActionIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isSmall: Boolean = false
) = IconButton(onClick = onClick) {
    Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.extendedColors.textSecondary,
        modifier = Modifier.size(if (isSmall) 18.dp else 24.dp)
    )
}
