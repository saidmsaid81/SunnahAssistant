package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.AudioTrack
import com.thesunnahrevival.sunnahassistant.audio.AyahPosition
import com.thesunnahrevival.sunnahassistant.audio.PlaybackStatus
import com.thesunnahrevival.sunnahassistant.audio.QuranPlayback
import com.thesunnahrevival.sunnahassistant.audio.RepeatOptions
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber

internal val MiniPillHeight = 40.dp

/** Takes the place of the dock while the user listens. When [isMini], only what is needed to pause. */
@Composable
internal fun QuranAudioDock(
    playback: QuranPlayback,
    isMini: Boolean,
    /** The user has turned to another page than the one that is played. */
    isAwayFromAyah: Boolean,
    whatFollows: AyahPosition?,
    nextAction: QuranNextAction?,
    onPlayOrPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onBackToAyahClick: () -> Unit,
    onOptionsClick: () -> Unit,
    onStopClick: () -> Unit,
    onPlayWhatFollowsClick: () -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val needsWholeDock = playback.status.isProblem || playback.status == PlaybackStatus.FINISHED
    if (isMini && !needsWholeDock) {
        MiniPill(playback, isAwayFromAyah, onPlayOrPauseClick, onBackToAyahClick, modifier)
        return
    }
    VoiceDockSurface(modifier) {
        when {
            playback.status.isProblem -> ProblemContent(playback.status, onPlayOrPauseClick)
            playback.status == PlaybackStatus.FINISHED -> FinishedContent(
                playback, whatFollows, nextAction,
                onPlayOrPauseClick, onPlayWhatFollowsClick, onNextActionClick, onAllActionsClick
            )
            else -> {
                PlayButton(playback, onPlayOrPauseClick, size = 38.dp)
                if (isAwayFromAyah) {
                    DockAction(
                        text = getBackToAyahText(playback.position),
                        onClick = onBackToAyahClick,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    PlayingAyah(playback, onOptionsClick, Modifier.weight(1f))
                    SkipButtons(onPreviousClick, onNextClick, getDockButtonWidth())
                }
                DockButton(Icons.Filled.Tune, R.string.audio_options, onOptionsClick)
            }
        }
        DockButton(Icons.Filled.Close, R.string.audio_stop, onStopClick)
    }
}

private val PlaybackStatus.isProblem
    get() = this == PlaybackStatus.OFFLINE || this == PlaybackStatus.FAILED

@Composable
internal fun VoiceDockSurface(modifier: Modifier, content: @Composable RowScope.() -> Unit) = Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.extendedColors.quranDockBackground,
    elevation = 3.dp,
    modifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .height(QuranDockHeight)
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        content = content
    )
}

@Composable
private fun PlayingAyah(playback: QuranPlayback, onClick: () -> Unit, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = getVoiceName(playback.source),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            // A long name moves, so that all of it can be read.
            modifier = Modifier.basicMarquee()
        )
        DockDetails(getPlayingDetails(playback))
    }
}

@Composable
internal fun DockDetails(text: String) = Text(
    text = text,
    color = MaterialTheme.extendedColors.textSecondary,
    fontSize = 10.sp,
    lineHeight = 13.sp,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
)

@Composable
private fun getPlayingDetails(playback: QuranPlayback): String {
    val repeats = playback.setup.repeats
    val repetition = if (repeats.ayahTimes > 1 && playback.track.part == AudioTrack.Part.RECITATION) {
        val times = if (repeats.ayahTimes == RepeatOptions.FOREVER) "∞" else formatNumber(repeats.ayahTimes)
        "${formatNumber(playback.track.repetition + 1)}/$times"
    } else {
        null
    }
    return listOfNotNull(getAyahName(playback), repetition, playback.source.provider.title).joinToString(" · ")
}

/** With the surah, because the page that is open can have an ayah with the same number. */
@Composable
private fun getBackToAyahText(position: AyahPosition): String = stringResource(
    if (isNarrowScreen()) R.string.audio_single_ayah else R.string.audio_back_to_ayah,
    getSurahName(position.surah),
    position.number
)

@Composable
private fun getAyahName(playback: QuranPlayback): String = if (playback.track.isBasmalah) {
    stringResource(R.string.basmalah)
} else {
    stringResource(R.string.ayah_number, playback.position.number)
}

@Composable
private fun RowScope.ProblemContent(status: PlaybackStatus, onRetryClick: () -> Unit) {
    Text(
        text = stringResource(
            if (status == PlaybackStatus.OFFLINE) R.string.audio_offline else R.string.audio_failed
        ),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 12.dp)
    )
    DockAction(stringResource(R.string.try_again), onRetryClick)
}

/** The next action of the page, such as marking a to-do as complete, comes before more to listen to. */
@Composable
private fun RowScope.FinishedContent(
    playback: QuranPlayback,
    whatFollows: AyahPosition?,
    nextAction: QuranNextAction?,
    onPlayAgainClick: () -> Unit,
    onPlayWhatFollowsClick: () -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit
) {
    DockButton(Icons.Filled.Replay, R.string.audio_play_again, onPlayAgainClick)
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = getSurahName(playback.position.surah),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.audio_finished),
            color = MaterialTheme.extendedColors.textSecondary,
            fontSize = 10.sp,
            lineHeight = 13.sp
        )
    }
    if (nextAction != null) {
        QuranNextActionPill(
            nextAction, onNextActionClick, onAllActionsClick, Modifier.weight(1.4f, fill = false)
        )
    } else if (whatFollows != null) {
        val isNewSurah = whatFollows.number == 1
        DockAction(
            text = if (isNewSurah) getSurahName(whatFollows.surah) else stringResource(R.string.audio_continue),
            onClick = onPlayWhatFollowsClick,
            modifier = Modifier.weight(1.4f, fill = false),
            hasArrow = true
        )
    }
}

@Composable
private fun DockAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasArrow: Boolean = false
) = Surface(
    shape = RoundedCornerShape(17.dp),
    color = MaterialTheme.extendedColors.brand,
    contentColor = Color.White,
    modifier = modifier
        .padding(horizontal = 4.dp)
        .height(34.dp)
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = if (hasArrow) 6.dp else 14.dp)
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (hasArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MiniPill(
    playback: QuranPlayback,
    isAwayFromAyah: Boolean,
    onPlayOrPauseClick: () -> Unit,
    onBackToAyahClick: () -> Unit,
    modifier: Modifier
) = Surface(
    shape = CircleShape,
    color = MaterialTheme.extendedColors.quranDockBackground,
    elevation = 3.dp,
    modifier = modifier
        .padding(bottom = 2.dp)
        .height(MiniPillHeight)
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 2.dp, end = 4.dp)) {
        PlayButton(playback, onPlayOrPauseClick, size = 36.dp)
        if (isAwayFromAyah) {
            DockAction(getBackToAyahText(playback.position), onBackToAyahClick)
        } else {
            Column(modifier = Modifier.padding(horizontal = 10.dp)) {
                Text(
                    text = getAyahName(playback),
                    color = MaterialTheme.extendedColors.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                DockDetails(stringResource(R.string.audio_source, playback.source.provider.title))
            }
        }
    }
}

/** The ring around it shows how much of the selection has been played. */
@Composable
internal fun PlayButton(playback: QuranPlayback?, onClick: () -> Unit, size: Dp, modifier: Modifier = Modifier) {
    val extendedColors = MaterialTheme.extendedColors
    val isLoading = playback?.status == PlaybackStatus.LOADING
    val isPlaying = playback?.isPlaying == true
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        if (playback != null) {
            CircularProgressIndicator(
                progress = 1f,
                color = extendedColors.divider,
                strokeWidth = 2.5.dp,
                modifier = Modifier.fillMaxSize()
            )
            if (isLoading) {
                CircularProgressIndicator(
                    color = extendedColors.brand,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(
                    progress = playback.progress,
                    color = extendedColors.brand,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size * 0.8f)
                .clip(CircleShape)
                .background(extendedColors.brand)
                .clickable(role = Role.Button, onClick = onClick)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (isPlaying) R.string.audio_pause else R.string.audio_play),
                tint = Color.White,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

/** Like on every player, previous is on the left, also in Arabic. */
@Composable
internal fun SkipButtons(
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    buttonWidth: Dp,
    enabled: Boolean = true,
    between: @Composable () -> Unit = {}
) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DockButton(
            Icons.Filled.SkipPrevious, R.string.audio_previous_ayah, onPreviousClick, buttonWidth, enabled
        )
        between()
        DockButton(Icons.Filled.SkipNext, R.string.audio_next_ayah, onNextClick, buttonWidth, enabled)
    }
}

@Composable
internal fun DockButton(
    icon: ImageVector,
    @StringRes label: Int,
    onClick: () -> Unit,
    width: Dp = getDockButtonWidth(),
    enabled: Boolean = true
) {
    val extendedColors = MaterialTheme.extendedColors
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .width(width)
            .height(maxOf(width, QuranDockHeight))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(label),
            tint = if (enabled) extendedColors.textPrimary else extendedColors.textTertiary,
            modifier = Modifier.size(width * 0.62f)
        )
    }
}

@Composable
private fun getDockButtonWidth(): Dp = if (isNarrowScreen()) 28.dp else 36.dp
