package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranReaderTip
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.TipBubble
import com.thesunnahrevival.sunnahassistant.views.utilities.getFeatureText
import com.thesunnahrevival.sunnahassistant.views.utilities.getFeatureTitle
import kotlin.math.roundToInt

private val EDGE_MARGIN = 16.dp

/** Points at the button of [tip] in the dock, whose middle is [buttonCenterX] from the left. */
@Composable
internal fun QuranReaderTipBubble(
    tip: QuranReaderTip?,
    buttonCenterX: Float?,
    onDone: (QuranReaderTip) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (tip == null || buttonCenterX == null) return
    val extendedColors = MaterialTheme.extendedColors
    val margin = with(LocalDensity.current) { EDGE_MARGIN.toPx() }

    // The bubble is right above the button, unless it would leave the screen.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val screenWidth = constraints.maxWidth
        fun getLeft(width: Float): Float = (buttonCenterX - width / 2)
            .coerceAtMost(screenWidth - margin - width)
            .coerceAtLeast(margin)

        TipBubble(
            title = tip.title,
            text = tip.text,
            containerColor = extendedColors.snackbarBackground,
            titleColor = extendedColors.snackbarContent,
            textColor = extendedColors.snackbarContent,
            isPointerAtTop = false,
            onDismiss = onClose,
            getPointerCenter = { width -> buttonCenterX - getLeft(width) },
            footer = { TourProgress(tip, onDone) },
            modifier = Modifier
                .layout { measurable, constraints ->
                    val bubble = measurable.measure(constraints.copy(minWidth = 0))
                    layout(screenWidth, bubble.height) {
                        bubble.place(getLeft(bubble.width.toFloat()).roundToInt(), 0)
                    }
                }
                .widthIn(max = 280.dp)
                // Otherwise a tap goes to the page behind it.
                .pointerInput(Unit) { detectTapGestures {} }
        )
    }
}

@Composable
private fun TourProgress(tip: QuranReaderTip, onDone: (QuranReaderTip) -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    val count = QuranReaderTip.entries.size
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.tour_step_of_count, tip.ordinal + 1, count),
            style = MaterialTheme.typography.caption,
            color = extendedColors.snackbarContent,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = { onDone(tip) },
            colors = ButtonDefaults.textButtonColors(contentColor = extendedColors.snackbarAction)
        ) {
            Text(
                text = stringResource(if (tip.ordinal == count - 1) R.string.got_it else R.string.next),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private val QuranReaderTip.title: String
    @Composable get() = when (this) {
        QuranReaderTip.TRANSLATIONS -> stringResource(R.string.tour_translations_title)
        QuranReaderTip.LISTEN -> getFeatureTitle(QuranFeature.LISTEN)
        QuranReaderTip.RECITE -> getFeatureTitle(QuranFeature.RECITE)
        QuranReaderTip.BOOKMARK -> stringResource(R.string.tour_bookmark_title)
    }

private val QuranReaderTip.text: String
    @Composable get() = when (this) {
        QuranReaderTip.TRANSLATIONS -> stringResource(R.string.tour_translations_text)
        QuranReaderTip.LISTEN -> getFeatureText(QuranFeature.LISTEN)
        QuranReaderTip.RECITE -> getFeatureText(QuranFeature.RECITE)
        QuranReaderTip.BOOKMARK -> stringResource(R.string.tour_bookmark_text)
    }
