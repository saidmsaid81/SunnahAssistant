package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

private val PEEK_DISTANCE = 76.dp

// The numbers of ItemTouchHelper, which moved these cards before Compose. Users are used to them.
private val MIN_FLICK_SPEED = 120.dp
private val MAX_MEASURED_SPEED = 800.dp
private const val DISTANCE_TO_SWIPE = 0.5f
private const val SLIDE_MILLIS = 120
private const val REAPPEAR_MILLIS = 250

/** What a swipe does: to the right it completes and to the left it deletes, in every language. */
enum class SwipeAction { COMPLETE, DELETE }

/**
 * A card that can be swiped away. It then stays away until [key] changes or the list removes it,
 * except after the actions that [isCardKept] names. With a [hint], the card keeps moving a little
 * in that direction by itself, to show what the user can do.
 */
@Composable
fun SwipeBox(
    key: Any,
    onSwipe: (SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
    actions: List<SwipeAction> = SwipeAction.entries,
    hint: SwipeAction? = null,
    isCardKept: (SwipeAction) -> Boolean = { false },
    card: @Composable (Modifier) -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val currentIsCardKept by rememberUpdatedState(isCardKept)
    val swipeState = remember(key) {
        SwipeState(
            scope = scope,
            onSwipe = { currentOnSwipe(it) },
            isCardKept = { currentIsCardKept(it) }
        )
    }
    val peekedBy = rememberPeekOffset(key, hint.takeIf { abs(swipeState.offset) <= 1f })
    val offset = swipeState.offset + peekedBy

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { swipeState.width = it.width.toFloat() }
            .padding(horizontal = 22.dp, vertical = 3.dp)
            .height(IntrinsicSize.Min)
            // Here and not on the card, which may have just moved away from the finger by itself.
            // Not mirrored in Arabic, so that a swipe means the same as it always did.
            .pointerInput(swipeState, actions) { detectSwipes(swipeState, actions) }
    ) {
        if (abs(offset) > 1f) {
            SwipeBackground(if (offset > 0f) SwipeAction.COMPLETE else SwipeAction.DELETE)
        }
        card(
            Modifier.graphicsLayer {
                translationX = offset
                alpha = swipeState.alpha
            }
        )
    }
}

/** Where the card is, and what happens to it when the finger is lifted. */
@Stable
private class SwipeState(
    private val scope: CoroutineScope,
    private val onSwipe: (SwipeAction) -> Unit,
    private val isCardKept: (SwipeAction) -> Boolean
) {
    var offset by mutableFloatStateOf(0f)
        private set
    var alpha by mutableFloatStateOf(1f)
        private set
    var width = 0f
    var isSwipedAway = false
        private set
    private var slide: Job? = null

    fun moveTo(newOffset: Float) {
        slide?.cancel()
        offset = newOffset
    }

    fun slideBack() = slideTo(0f)

    fun swipeAway(action: SwipeAction) {
        isSwipedAway = true
        slideTo(if (action == SwipeAction.COMPLETE) width else -width) {
            onSwipe(action)
            if (isCardKept(action)) reappear()
        }
    }

    private fun slideTo(target: Float, onEnd: suspend () -> Unit = {}) {
        slide?.cancel()
        slide = scope.launch {
            animate(offset, target, animationSpec = tween(SLIDE_MILLIS, easing = EaseInOutSine)) { value, _ ->
                offset = value
            }
            onEnd()
        }
    }

    private suspend fun reappear() {
        alpha = 0f
        offset = 0f
        isSwipedAway = false
        animate(0f, 1f, animationSpec = tween(REAPPEAR_MILLIS)) { value, _ -> alpha = value }
    }
}

/**
 * Follows the finger only when it moves more sideways than up or down, so that scrolling the list
 * at an angle does not swipe a card.
 */
private suspend fun PointerInputScope.detectSwipes(state: SwipeState, actions: List<SwipeAction>) {
    awaitEachGesture {
        // The list takes the finger that stops its scrolling before the cards see it.
        val isTakenByList = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).isConsumed
        val down = awaitFirstDown(requireUnconsumed = false)
        if (isTakenByList || state.isSwipedAway) return@awaitEachGesture

        val velocityTracker = VelocityTracker().apply { addPointerInputChange(down) }
        var startOffset: Float? = null
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
            if (change == null || (change.isConsumed && !change.changedToUpIgnoreConsumed())) {
                if (startOffset != null) state.slideBack()
                return@awaitEachGesture
            }
            velocityTracker.addPointerInputChange(change)
            if (change.changedToUpIgnoreConsumed()) break

            val moved = change.position - down.position
            if (startOffset == null) {
                if (max(abs(moved.x), abs(moved.y)) < viewConfiguration.touchSlop) continue
                if (abs(moved.x) <= abs(moved.y) || moved.x.toSwipeAction() !in actions) {
                    return@awaitEachGesture
                }
                startOffset = state.offset
            }
            val offset = startOffset + moved.x
            state.moveTo(if (offset.toSwipeAction() in actions) offset else 0f)
            change.consume()
        }
        if (startOffset == null) return@awaitEachGesture

        val maxSpeed = MAX_MEASURED_SPEED.toPx()
        val velocity = velocityTracker.calculateVelocity(Velocity(maxSpeed, maxSpeed))
        if (isSwipe(state.offset, state.width, velocity, MIN_FLICK_SPEED.toPx())) {
            state.swipeAway(state.offset.toSwipeAction())
        } else {
            state.slideBack()
        }
    }
}

private fun isSwipe(offset: Float, width: Float, velocity: Velocity, minFlickSpeed: Float): Boolean {
    val isFlick = offset * velocity.x > 0f &&
            abs(velocity.x) >= minFlickSpeed &&
            abs(velocity.x) > abs(velocity.y)
    return isFlick || abs(offset) > width * DISTANCE_TO_SWIPE
}

private fun Float.toSwipeAction() = if (this > 0f) SwipeAction.COMPLETE else SwipeAction.DELETE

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
            contentDescription = null,
            tint = MaterialTheme.colors.onPrimary,
            modifier = Modifier.size(32.dp)
        )
    }
}
