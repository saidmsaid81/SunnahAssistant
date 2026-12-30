package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.customviews.CoachCard

private const val FADE_MS = 200
private const val SWIPE_MS = 700
private val SWIPE_DISTANCE = 4.dp

/** Teaches to swipe to another chapter. */
@Composable
internal fun ChapterSwipeCoach(isVisible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(FADE_MS)),
        exit = fadeOut(tween(FADE_MS)),
        modifier = modifier
    ) {
        val position by rememberInfiniteTransition(label = "swipe").animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SWIPE_MS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "swipe_position"
        )
        CoachCard(
            icon = rememberVectorPainter(Icons.Default.Swipe),
            title = stringResource(R.string.swipe_between_chapters),
            text = stringResource(R.string.swipe_between_chapters_details),
            iconModifier = Modifier.graphicsLayer { translationX = position * SWIPE_DISTANCE.toPx() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .clickable(onClickLabel = stringResource(R.string.dismiss), onClick = onDismiss)
        )
    }
}
