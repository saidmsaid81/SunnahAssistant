@file:OptIn(ExperimentalFoundationApi::class)

package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp

private const val CLOSING_FRACTION = 0.4f
private val CLOSING_VELOCITY = 700.dp

private enum class SheetPosition { OPEN, CLOSED }

/** For a sheet at the bottom of the screen. A list in it scrolls to its top before the sheet moves. */
@Composable
internal fun Modifier.dragDownToDismiss(onDismiss: () -> Unit): Modifier {
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val density = LocalDensity.current
    val decaySpec = rememberSplineBasedDecay<Float>()
    val state = remember(density) {
        AnchoredDraggableState(
            initialValue = SheetPosition.OPEN,
            positionalThreshold = { distance: Float -> distance * CLOSING_FRACTION },
            velocityThreshold = { with(density) { CLOSING_VELOCITY.toPx() } },
            snapAnimationSpec = tween(durationMillis = 220),
            decayAnimationSpec = decaySpec
        )
    }
    LaunchedEffect(state.settledValue) {
        if (state.settledValue == SheetPosition.CLOSED) currentOnDismiss()
    }

    return this
        .onSizeChanged { size ->
            state.updateAnchors(
                DraggableAnchors {
                    SheetPosition.OPEN at 0f
                    SheetPosition.CLOSED at size.height.toFloat()
                }
            )
        }
        .graphicsLayer { translationY = state.draggedBy }
        .nestedScroll(remember(state) { SheetNestedScrollConnection(state) })
        .anchoredDraggable(state = state, reverseDirection = false, orientation = Orientation.Vertical)
}

/** 0 before the sheet has been measured. */
private val AnchoredDraggableState<SheetPosition>.draggedBy: Float
    get() = if (offset.isNaN()) 0f else offset

private class SheetNestedScrollConnection(
    private val state: AnchoredDraggableState<SheetPosition>
) : NestedScrollConnection {

    /** Moves the sheet back up before the list scrolls. */
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0 && state.draggedBy > 0) drag(available, source) else Offset.Zero

    /** Moves the sheet down with what the list has no use for. */
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0) drag(available, source) else Offset.Zero

    /** The finger is lifted while the sheet is between its two positions. */
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (state.draggedBy == 0f) return Velocity.Zero
        state.settle(available.y)
        return available
    }

    /** Not for a fling, so that scrolling fast to the top does not close the sheet. */
    private fun drag(available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput) Offset(0f, state.dispatchRawDelta(available.y)) else Offset.Zero
}
