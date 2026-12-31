package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahPlace
import com.thesunnahrevival.sunnahassistant.viewmodels.FindAyahSheet
import com.thesunnahrevival.sunnahassistant.viewmodels.FindAyahUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.ListeningStatus
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.utilities.GrayLine

private const val PULSE_MS = 1_500

/** What the user can do in the sheets. */
internal class FindAyahActions(
    val setup: RecitationSetupActions,
    val onPlaceClick: (AyahPlace) -> Unit,
    val onPlayOrStop: () -> Unit,
    val onOpenPage: (AyahPlace) -> Unit,
    val onOpenTranslation: (AyahPlace) -> Unit,
    val onSearchAgain: () -> Unit
)

@Composable
internal fun FindAyahSheet(uiState: FindAyahUiState, actions: FindAyahActions) {
    val sheet = uiState.sheet ?: return
    SunnahAssistantBottomSheet(
        onDismissRequest = actions.setup.onClose,
        analyticsSheet = com.thesunnahrevival.sunnahassistant.views.utilities.AnalyticsSheet.FIND_AYAH
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
        ) {
            GrayLine(Modifier.padding(bottom = 8.dp))
            when (sheet) {
                FindAyahSheet.INTRO -> IntroSheet(
                    R.string.find_ayah, R.string.find_ayah_details, actions.setup, R.string.find_ayah_limits
                )
                FindAyahSheet.PREPARING -> PreparingSheet(uiState.downloadState, uiState.engineState, actions.setup)
                FindAyahSheet.MICROPHONE -> MicrophoneSheet(uiState.isMicrophoneBlocked, actions.setup)
                FindAyahSheet.LISTENING -> ListeningSheet(uiState, actions)
                FindAyahSheet.FOUND -> uiState.foundPlace?.let { FoundSheet(it, uiState, actions) }
            }
        }
    }
}

@Composable
private fun ListeningSheet(uiState: FindAyahUiState, actions: FindAyahActions) = ScrollingColumn {
    KeepScreenOn()
    ListeningHeader(uiState)
    PossiblePlaces(uiState, actions.onPlaceClick)
    if (uiState.status.isStopped) {
        PrimaryButton(stringResource(R.string.find_ayah_again), actions.onSearchAgain, Modifier.padding(top = 12.dp))
    }
    LinkButton(stringResource(R.string.cancel), actions.setup.onClose, Modifier.fillMaxWidth())
    CenteredText(stringResource(R.string.recite_private))
    if (uiState.isSoundSaved) CenteredText(stringResource(R.string.recite_debug_sound_saved))
    EngineCredit(actions.setup.onLinkClick)
}

@Composable
private fun ListeningHeader(uiState: FindAyahUiState) {
    val (title, details) = when (uiState.status) {
        ListeningStatus.LISTENING -> when {
            uiState.isSameText -> R.string.find_ayah_same_text to R.string.find_ayah_same_text_details
            uiState.places.size == 1 -> R.string.find_ayah_likely to R.string.find_ayah_possible_details
            uiState.places.isNotEmpty() -> R.string.find_ayah_possible to R.string.find_ayah_possible_details
            else -> R.string.find_ayah_listening to R.string.find_ayah_listening_details
        }
        ListeningStatus.NOT_FOUND_YET -> R.string.find_ayah_not_found to R.string.find_ayah_not_found_details
        ListeningStatus.MICROPHONE_BUSY -> R.string.recite_microphone_busy to null
        ListeningStatus.FAILED -> R.string.find_ayah_failed to null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
    ) {
        MicrophoneIcon(isListening = !uiState.status.isStopped)
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.extendedColors.textPrimary,
            textAlign = TextAlign.Center
        )
        if (details != null) CenteredText(stringResource(details), Modifier.padding(top = 4.dp, bottom = 8.dp))
    }
}

/** A ring grows around it, for as long as it listens. */
@Composable
private fun MicrophoneIcon(isListening: Boolean) {
    val brand = MaterialTheme.extendedColors.brand
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp).size(72.dp)) {
        if (isListening) GrowingRing(brand)
        Box(
            Modifier
                .fillMaxSize()
                .background(if (isListening) brand else MaterialTheme.extendedColors.divider, CircleShape)
        )
        Icon(
            imageVector = if (isListening) Icons.Filled.Mic else Icons.Filled.MicOff,
            contentDescription = null,
            tint = if (isListening) Color.White else MaterialTheme.extendedColors.textPrimary,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun GrowingRing(color: Color) {
    val growth by rememberInfiniteTransition(label = "microphone").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Restart),
        label = "ring"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(color.copy(alpha = (1 - growth) / 2), radius = size.minDimension / 2 + growth * 22.dp.toPx())
    }
}

@Composable
private fun PossiblePlaces(uiState: FindAyahUiState, onPlaceClick: (AyahPlace) -> Unit) {
    val places = uiState.places
    if (uiState.isSameText) places.firstOrNull()?.let { AyahText(it.text) }
    places.forEach { place ->
        Divider(color = MaterialTheme.extendedColors.divider)
        PlaceRow(place, isTextShown = !uiState.isSameText, onClick = { onPlaceClick(place) })
    }
    val otherCount = uiState.otherPlaceCount
    if (otherCount > 0) {
        BodyText(pluralStringResource(R.plurals.find_ayah_other_places, otherCount, otherCount))
    }
}

@Composable
private fun PlaceRow(place: AyahPlace, isTextShown: Boolean, onClick: () -> Unit) = Column(
    modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 10.dp)
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 28.dp)) {
        Text(
            text = "${getSurahName(place.surah)} · ${stringResource(R.string.ayah_number, place.ayahNumber)}",
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        BodyText(stringResource(R.string.page_number, place.page))
    }
    if (isTextShown) {
        QuranText(place.text, 21.sp, TextAlign.Right, Modifier.fillMaxWidth(), maxLines = 1)
    }
}

@Composable
private fun FoundSheet(place: AyahPlace, uiState: FindAyahUiState, actions: FindAyahActions) = ScrollingColumn {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = getSurahName(place.surah),
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.extendedColors.textPrimary
            )
            BodyText(
                "${stringResource(R.string.ayah_number, place.ayahNumber)} · ${stringResource(R.string.page_number, place.page)}"
            )
        }
        HeaderButton(
            label = if (uiState.isPlaying) R.string.recite_stop_audio else R.string.listen_to_quran,
            icon = if (uiState.isPlaying) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
            onClick = actions.onPlayOrStop
        )
    }
    AyahText(place.text)
    PrimaryButton(stringResource(R.string.find_ayah_open_page), { actions.onOpenPage(place) })
    SecondaryButton(
        text = stringResource(R.string.find_ayah_open_translation),
        onClick = { actions.onOpenTranslation(place) },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
    LinkButton(stringResource(R.string.find_ayah_again), actions.onSearchAgain, Modifier.fillMaxWidth())
    CenteredText(stringResource(R.string.find_ayah_microphone_off))
    AyahCredit(uiState.reciter, actions.setup.onLinkClick)
    EngineCredit(actions.setup.onLinkClick)
}

/** Only the start of a long ayah, so that the buttons below it stay visible. */
@Composable
private fun AyahText(text: String) = QuranText(
    text = text,
    fontSize = 25.sp,
    textAlign = TextAlign.Center,
    maxLines = 5,
    modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp)
)

@Composable
private fun CenteredText(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    color = MaterialTheme.extendedColors.textSecondary,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    textAlign = TextAlign.Center,
    modifier = modifier.fillMaxWidth()
)
