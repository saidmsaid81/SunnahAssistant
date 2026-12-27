package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private val PEEK_DISTANCE = 76.dp

/** What a swipe does: to the right it completes and to the left it deletes, in every language. */
enum class SwipeAction { COMPLETE, DELETE }

private enum class SwipeAnchor { LEFT, SETTLED, RIGHT }

/**
 * A card that can be swiped away. It starts over when [key] changes. With a [hint], the card keeps
 * moving a little in that direction by itself, to show what the user can do.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeBox(
    key: Any,
    onSwipe: (SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
    actions: List<SwipeAction> = SwipeAction.entries,
    hint: SwipeAction? = null,
    card: @Composable (Modifier) -> Unit
) {
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val density = LocalDensity.current
    val decaySpec = rememberSplineBasedDecay<Float>()

    val swipeState = remember(key, density) {
        AnchoredDraggableState(
            initialValue = SwipeAnchor.SETTLED,
            positionalThreshold = { totalDistance: Float -> totalDistance * 0.5f },
            velocityThreshold = { with(density) { 1000.dp.toPx() } },
            snapAnimationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            decayAnimationSpec = decaySpec
        )
    }

    LaunchedEffect(swipeState.settledValue) {
        when (swipeState.settledValue) {
            SwipeAnchor.RIGHT -> currentOnSwipe(SwipeAction.COMPLETE)
            SwipeAnchor.LEFT -> currentOnSwipe(SwipeAction.DELETE)
            SwipeAnchor.SETTLED -> return@LaunchedEffect
        }
        delay(150)
        swipeState.animateTo(SwipeAnchor.SETTLED)
    }

    val swipedBy = if (swipeState.offset.isNaN()) 0f else swipeState.offset
    val peekedBy = rememberPeekOffset(key, hint.takeIf { abs(swipedBy) <= 1f })
    val offset = swipedBy + peekedBy

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 3.dp)
            .height(IntrinsicSize.Min)
            // Here and not on the card, which may have just moved away from the finger by itself.
            // Not mirrored in Arabic, so that a swipe means the same as it always did.
            .anchoredDraggable(
                state = swipeState,
                reverseDirection = false,
                orientation = Orientation.Horizontal
            )
            .onSizeChanged { size ->
                val width = size.width.toFloat()
                if (width > 0f) {
                    swipeState.updateAnchors(
                        DraggableAnchors {
                            SwipeAnchor.SETTLED at 0f
                            if (SwipeAction.DELETE in actions) SwipeAnchor.LEFT at -width
                            if (SwipeAction.COMPLETE in actions) SwipeAnchor.RIGHT at width
                        }
                    )
                }
            }
    ) {
        if (abs(offset) > 1f) {
            SwipeBackground(if (offset > 0f) SwipeAction.COMPLETE else SwipeAction.DELETE)
        }
        card(Modifier.absoluteOffset { IntOffset(x = offset.roundToInt(), y = 0) })
    }
}

@Composable
private fun rememberPeekOffset(key: Any, hint: SwipeAction?): Float {
    val offset = remember(key) { Animatable(0f) }
    val distance = with(LocalDensity.current) { PEEK_DISTANCE.toPx() }
    LaunchedEffect(offset, hint) {
        if (hint == null) {
            offset.animateTo(0f, tween(durationMillis = 120))
            return@LaunchedEffect
        }
        while (true) {
            delay(900)
            offset.animateTo(
                targetValue = if (hint == SwipeAction.COMPLETE) distance else -distance,
                animationSpec = tween(durationMillis = 480)
            )
            delay(600)
            offset.animateTo(0f, tween(durationMillis = 600))
        }
    }
    return offset.value
}

@Composable
private fun SwipeBackground(action: SwipeAction) {
    val extendedColors = MaterialTheme.extendedColors
    val isComplete = action == SwipeAction.COMPLETE
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isComplete) extendedColors.brand else extendedColors.danger)
            .padding(horizontal = 20.dp),
        contentAlignment = if (isComplete) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight
    ) {
        Icon(
            painter = painterResource(
                if (isComplete) R.drawable.ic_mark_as_complete else R.drawable.ic_delete
            ),
            contentDescription = stringResource(
                if (isComplete) R.string.mark_as_complete else R.string.delete
            ),
            tint = MaterialTheme.colors.onPrimary,
            modifier = Modifier.size(32.dp)
        )
    }
}
