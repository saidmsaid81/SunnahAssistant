package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.DepartureToCheck
import com.thesunnahrevival.sunnahassistant.viewmodels.LostPlace
import com.thesunnahrevival.sunnahassistant.viewmodels.OngoingRecitation
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationStatus
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton

private const val PULSE_MS = 1100

/** Takes the place of the dock while the user recites. When [isMini], only what is needed to pause, which shows the rest. */
@Composable
internal fun RecitationDock(
    recitation: OngoingRecitation,
    isMini: Boolean,
    /** Who offers the recording that is played now. */
    audioProvider: String,
    onPauseOrResumeClick: () -> Unit,
    onStopAudioClick: () -> Unit,
    onHearAgainClick: () -> Unit,
    onGoElsewhereClick: () -> Unit,
    onMeantToGoBackClick: () -> Unit,
    onHintClick: () -> Unit,
    onOptionsClick: () -> Unit,
    onFinishClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = recitation.status
    val onMicrophoneClick = if (status.isPlaying) onStopAudioClick else onPauseOrResumeClick
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        if (!status.isPlaying) {
            when {
                recitation.lostPlace != null -> LostPlaceCard(recitation.lostPlace)
                recitation.wentBack != null -> WentBackCard(recitation.wentBack, onMeantToGoBackClick)
            }
        }
        if (isMini && !status.isPaused) {
            MiniPill(recitation, audioProvider, onMicrophoneClick, onHearAgainClick, onGoElsewhereClick)
        } else {
            FullDock(
                recitation = recitation,
                audioProvider = audioProvider,
                onMicrophoneClick = onMicrophoneClick,
                onStopAudioClick = onStopAudioClick,
                onHearAgainClick = onHearAgainClick,
                onGoElsewhereClick = onGoElsewhereClick,
                onHintClick = onHintClick,
                onOptionsClick = onOptionsClick,
                onFinishClick = onFinishClick
            )
        }
    }
}

/** The user has to find the way back without help, so it only says where they are. */
@Composable
private fun LostPlaceCard(lostPlace: LostPlace) {
    val (place, lastAyah, start) = lostPlace
    PlaceCard(
        title = stringResource(R.string.recite_sounds_like_place, getSurahName(place.surah), place.ayahNumber),
        details = if (lastAyah != null) {
            stringResource(R.string.recite_you_were_at, lastAyah)
        } else {
            stringResource(R.string.recite_start_from, getSurahName(start.surah), start.ayahNumber)
        }
    )
}

/** Goes away by itself when the user goes on from where they were. */
@Composable
private fun WentBackCard(departure: DepartureToCheck, onMeantToClick: () -> Unit) = PlaceCard(
    title = stringResource(R.string.recite_went_back, departure.place.ayahNumber),
    details = stringResource(R.string.recite_you_were_at, departure.lastAyah)
) {
    LinkButton(stringResource(R.string.recite_meant_to), onMeantToClick, Modifier.align(Alignment.End))
}

@Composable
private fun PlaceCard(
    title: String,
    details: String,
    button: (@Composable ColumnScope.() -> Unit)? = null
) = Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.extendedColors.quranDockBackground,
    elevation = 3.dp,
    modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
        .semantics { liveRegion = LiveRegionMode.Polite }
) {
    Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)) {
        Text(
            text = title,
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        BodyText(details)
        if (button != null) button() else Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun FullDock(
    recitation: OngoingRecitation,
    audioProvider: String,
    onMicrophoneClick: () -> Unit,
    onStopAudioClick: () -> Unit,
    onHearAgainClick: () -> Unit,
    onGoElsewhereClick: () -> Unit,
    onHintClick: () -> Unit,
    onOptionsClick: () -> Unit,
    onFinishClick: () -> Unit
) {
    val status = recitation.status
    VoiceDockSurface(Modifier) {
        MicrophoneButton(status, onMicrophoneClick, size = 38.dp)
        StatusTexts(recitation, audioProvider, Modifier.weight(1f))
        if (status.isPlaying) {
            DockButton(Icons.Filled.Close, R.string.recite_stop_audio, onStopAudioClick)
        } else if (recitation.isElsewhere) {
            LinkButton(stringResource(R.string.recite_go_there), onGoElsewhereClick)
            DockButton(Icons.Filled.Close, R.string.recite_finish, onFinishClick)
        } else {
            if (status == RecitationStatus.RETRYING) {
                HearAgainButton(onHearAgainClick)
            } else if (recitation.mode == RecitationMode.HIFDH) {
                DockButton(Icons.Outlined.Visibility, R.string.recite_hint, onHintClick)
            }
            DockButton(Icons.Filled.Tune, R.string.recite_options, onOptionsClick)
            DockButton(Icons.Filled.Close, R.string.recite_finish, onFinishClick)
        }
    }
}

/** Not while something is played, because then the user is not reciting. */
private val OngoingRecitation.isElsewhere: Boolean get() = elsewhere != null && !status.isPlaying

@Composable
private fun MiniPill(
    recitation: OngoingRecitation,
    audioProvider: String,
    onClick: () -> Unit,
    onHearAgainClick: () -> Unit,
    onGoElsewhereClick: () -> Unit
) = Surface(
    shape = CircleShape,
    color = MaterialTheme.extendedColors.quranDockBackground,
    elevation = 3.dp,
    modifier = Modifier
        .padding(bottom = 2.dp)
        .height(MiniPillHeight)
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 2.dp, end = 4.dp)) {
        MicrophoneButton(recitation.status, onClick, size = 36.dp)
        StatusTexts(recitation, audioProvider, Modifier)
        if (recitation.isElsewhere) {
            LinkButton(stringResource(R.string.recite_go_there), onGoElsewhereClick)
        } else if (recitation.status == RecitationStatus.RETRYING) {
            HearAgainButton(onHearAgainClick)
        }
    }
}

/** Plays the word or the ayah that the user has just listened to. */
@Composable
private fun HearAgainButton(onClick: () -> Unit) = DockButton(Icons.Filled.Replay, R.string.audio_play_again, onClick)

@Composable
private fun StatusTexts(recitation: OngoingRecitation, audioProvider: String, modifier: Modifier) = Column(
    verticalArrangement = Arrangement.Center,
    modifier = modifier
        .fillMaxHeight()
        .padding(horizontal = 8.dp)
) {
    val elsewhere = recitation.elsewhere.takeIf { recitation.isElsewhere }
    if (elsewhere != null) DockDetails(stringResource(R.string.recite_sounds_like))
    Text(
        text = if (elsewhere != null) {
            stringResource(R.string.audio_single_ayah, getSurahName(elsewhere.surah), elsewhere.ayahNumber)
        } else {
            getStatusText(recitation)
        },
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    if (elsewhere == null) {
        DockDetails(
            if (recitation.status.isPlaying) {
                stringResource(R.string.recite_microphone_off, audioProvider)
            } else {
                val mode = stringResource(recitation.mode.title)
                recitation.round?.let { "$mode · ${stringResource(R.string.recite_round, it)}" } ?: mode
            }
        )
    }
}

@Composable
private fun getStatusText(recitation: OngoingRecitation): String {
    val ayahNumber = recitation.ayahNumber
    return when (recitation.status) {
        RecitationStatus.STARTING ->
            if (ayahNumber == null) {
                stringResource(R.string.recite_begin)
            } else {
                stringResource(R.string.recite_begin_ayah, ayahNumber)
            }
        RecitationStatus.FINDING_PLACE -> stringResource(R.string.recite_finding_place)
        RecitationStatus.LISTENING -> stringResource(R.string.recite_listening, ayahNumber ?: 0)
        RecitationStatus.WAITING -> stringResource(R.string.recite_waiting)
        RecitationStatus.RETRYING -> stringResource(R.string.recite_your_turn)
        RecitationStatus.PAUSED -> stringResource(R.string.recite_paused)
        RecitationStatus.MICROPHONE_BUSY -> stringResource(R.string.recite_microphone_busy)
        RecitationStatus.PLAYING_WORD -> stringResource(R.string.recite_playing_word)
        RecitationStatus.PLAYING_AYAH -> stringResource(R.string.recite_playing_ayah, ayahNumber ?: 0)
    }
}

internal val RecitationMode.title: Int
    get() = when (this) {
        RecitationMode.READ -> R.string.recite_mode_read
        RecitationMode.HIFDH -> R.string.recite_mode_hifdh
    }

/** Moves while the microphone is on, so that the user can always see it. */
@Composable
private fun MicrophoneButton(status: RecitationStatus, onClick: () -> Unit, size: Dp) {
    val brand = MaterialTheme.extendedColors.brand
    val isListening = !status.isPaused && !status.isPlaying
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        if (isListening) ListeningRing(brand, Modifier.fillMaxSize())
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size * 0.8f)
                .clip(CircleShape)
                .background(brand)
                .clickable(role = Role.Button, onClick = onClick)
        ) {
            Icon(
                imageVector = when {
                    status.isPlaying -> Icons.AutoMirrored.Filled.VolumeUp
                    status.isPaused -> Icons.Filled.Mic
                    else -> Icons.Filled.Pause
                },
                contentDescription = stringResource(
                    when {
                        status.isPlaying -> R.string.recite_stop_audio
                        status.isPaused -> R.string.recite_resume
                        else -> R.string.audio_pause
                    }
                ),
                tint = Color.White,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

@Composable
private fun ListeningRing(color: Color, modifier: Modifier) {
    val pulse by rememberInfiniteTransition(label = "listening").animateFloat(
        initialValue = 0.8f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse),
        label = "listening_ring"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
            .background(color.copy(alpha = 0.35f), CircleShape)
    )
}
