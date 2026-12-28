package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.TipBubble
import com.thesunnahrevival.sunnahassistant.views.utilities.getFeatureText
import com.thesunnahrevival.sunnahassistant.views.utilities.getFeatureTitle
import kotlin.math.roundToInt

private val EDGE_MARGIN = 16.dp

/** Points at the button of [feature] in the dock, whose middle is [buttonCenterX] from the left. */
@Composable
internal fun QuranFeatureTip(
    feature: QuranFeature?,
    buttonCenterX: Float?,
    onClick: (QuranFeature) -> Unit,
    onDismiss: (QuranFeature) -> Unit,
    modifier: Modifier = Modifier
) {
    if (feature == null || buttonCenterX == null) return
    val extendedColors = MaterialTheme.extendedColors
    val margin = with(LocalDensity.current) { EDGE_MARGIN.toPx() }

    // The bubble is right above the button, unless it would leave the screen.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val screenWidth = constraints.maxWidth
        fun getLeft(width: Float): Float = (buttonCenterX - width / 2)
            .coerceAtMost(screenWidth - margin - width)
            .coerceAtLeast(margin)

        TipBubble(
            title = getFeatureTitle(feature),
            text = getFeatureText(feature),
            containerColor = extendedColors.snackbarBackground,
            titleColor = extendedColors.snackbarContent,
            textColor = extendedColors.snackbarContent,
            isPointerAtTop = false,
            onDismiss = { onDismiss(feature) },
            getPointerCenter = { width -> buttonCenterX - getLeft(width) },
            modifier = Modifier
                .layout { measurable, constraints ->
                    val bubble = measurable.measure(constraints.copy(minWidth = 0))
                    layout(screenWidth, bubble.height) {
                        bubble.place(getLeft(bubble.width.toFloat()).roundToInt(), 0)
                    }
                }
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) { onClick(feature) }
        )
    }
}
