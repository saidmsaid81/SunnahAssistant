package com.thesunnahrevival.sunnahassistant.views.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class AdhanColumnUiModel(
    val adhanTimeText: String,
    val isSetBeforeAdhan: Boolean
)

@Immutable
data class ToDoCardUiModel(
    val id: Int,
    val title: String,
    val category: String,
    val timeText: String,
    val isComplete: Boolean,
    val isReminderEnabled: Boolean,
    val isReminderDisabled: Boolean,
    val hasAdditionalInfo: Boolean,
    val isRepeating: Boolean,
    val sunriseTimeText: String?,
    val adhanColumn: AdhanColumnUiModel?,
    val isReadable: Boolean
)

private enum class SwipeAnchor {
    Start,
    Settled,
    End
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToDoSwipeCard(
    item: ToDoCardUiModel,
    onClick: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onSwipeComplete: () -> Unit,
    onSwipeDelete: () -> Unit,
    onReadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSwipeComplete by rememberUpdatedState(onSwipeComplete)
    val currentOnSwipeDelete by rememberUpdatedState(onSwipeDelete)
    val density = LocalDensity.current
    val decaySpec = rememberSplineBasedDecay<Float>()
    val extendedColors = MaterialTheme.extendedColors

    val swipeState = remember(item.id, item.isComplete, density) {
        AnchoredDraggableState(
            initialValue = SwipeAnchor.Settled,
            positionalThreshold = { totalDistance: Float -> totalDistance * 0.5f },
            velocityThreshold = { with(density) { 1000.dp.toPx() } },
            snapAnimationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            decayAnimationSpec = decaySpec
        )
    }

    LaunchedEffect(swipeState.settledValue) {
        when (swipeState.settledValue) {
            SwipeAnchor.End -> {
                currentOnSwipeComplete()
                delay(150)
                swipeState.animateTo(SwipeAnchor.Settled)
            }
            SwipeAnchor.Start -> {
                currentOnSwipeDelete()
                delay(150)
                swipeState.animateTo(SwipeAnchor.Settled)
            }
            SwipeAnchor.Settled -> Unit
        }
    }

    val currentOffset = if (swipeState.offset.isNaN()) 0f else swipeState.offset
    val isSwiping = abs(currentOffset) > 1f
    val isCompleteSwipe = currentOffset > 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 3.dp)
            .height(IntrinsicSize.Min)
            .onSizeChanged { size ->
                val widthPx = size.width.toFloat()
                if (widthPx > 0f) {
                    swipeState.updateAnchors(
                        DraggableAnchors {
                            SwipeAnchor.Start at -widthPx
                            SwipeAnchor.Settled at 0f
                            SwipeAnchor.End at widthPx
                        }
                    )
                }
            }
    ) {
        if (isSwiping) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCompleteSwipe) extendedColors.brand else extendedColors.danger)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isCompleteSwipe) {
                    androidx.compose.ui.AbsoluteAlignment.CenterLeft
                } else {
                    androidx.compose.ui.AbsoluteAlignment.CenterRight
                }
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isCompleteSwipe) R.drawable.ic_mark_as_complete else R.drawable.ic_delete
                    ),
                    contentDescription = stringResource(
                        id = if (isCompleteSwipe) R.string.mark_as_complete else R.string.delete
                    ),
                    tint = MaterialTheme.colors.onPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        ToDoCard(
            item = item,
            onClick = onClick,
            onToggleComplete = onToggleComplete,
            onReadClick = onReadClick,
            modifier = Modifier
                .offset { IntOffset(x = currentOffset.roundToInt(), y = 0) }
                .anchoredDraggable(
                    state = swipeState,
                    orientation = Orientation.Horizontal
                )
        )
    }
}

@Composable
fun ToDoCard(
    item: ToDoCardUiModel,
    onClick: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onReadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    val primaryTextColor = if (item.isComplete) extendedColors.textTertiary else extendedColors.textPrimary
    val secondaryTextColor = if (item.isComplete) extendedColors.textTertiary else extendedColors.textSecondary

    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isComplete,
                onCheckedChange = onToggleComplete,
                colors = CheckboxDefaults.colors(
                    checkedColor = extendedColors.brand,
                    uncheckedColor = extendedColors.textSecondary,
                    checkmarkColor = MaterialTheme.colors.onPrimary
                ),
                modifier = Modifier.padding(start = 6.dp, end = 2.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .padding(
                        top = 14.dp,
                        bottom = 14.dp,
                        end = if (item.adhanColumn == null && !item.isReadable) 16.dp else 8.dp
                    )
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = FontWeight.Medium,
                    color = primaryTextColor,
                    textDecoration = if (item.isComplete) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.category,
                        fontSize = 13.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 104.dp)
                    )
                    Text(
                        text = ", ",
                        fontSize = 13.sp,
                        color = secondaryTextColor
                    )
                    Text(
                        text = item.timeText,
                        fontSize = 13.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 8.dp)
                    )

                    if (item.isReminderEnabled) {
                        StatusIcon(
                            iconRes = R.drawable.ic_notifications_on,
                            contentDescription = stringResource(R.string.reminder_on)
                        )
                    }
                    if (item.isReminderDisabled) {
                        StatusIcon(
                            iconRes = R.drawable.ic_notifications_off,
                            contentDescription = stringResource(R.string.reminder_off)
                        )
                    }
                    if (item.hasAdditionalInfo) {
                        StatusIcon(
                            iconRes = R.drawable.ic_additional_details,
                            contentDescription = stringResource(R.string.more_details)
                        )
                    }
                    if (item.isRepeating) {
                        StatusIcon(
                            iconRes = R.drawable.ic_repeat,
                            contentDescription = stringResource(R.string.repeating_to_do)
                        )
                    }
                }

                if (item.sunriseTimeText != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sunrise),
                            fontSize = 13.sp,
                            color = secondaryTextColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.sunriseTimeText,
                            fontSize = 13.sp,
                            color = secondaryTextColor
                        )
                    }
                }
            }

            if (item.isReadable) ReadButton(item.title, onReadClick)

            item.adhanColumn?.let { adhan ->
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable(onClick = onClick),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 10.dp)
                            .width(1.dp)
                            .background(extendedColors.divider)
                    )

                    Column(
                        modifier = Modifier
                            .widthIn(min = 96.dp)
                            .padding(start = 10.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.adhan_label),
                            fontSize = 11.sp,
                            color = secondaryTextColor,
                            maxLines = 1
                        )
                        Text(
                            text = adhan.adhanTimeText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (adhan.isSetBeforeAdhan && !item.isComplete) {
                                extendedColors.adhanWarning
                            } else {
                                primaryTextColor
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadButton(toDoTitle: String, onClick: () -> Unit) {
    val description = stringResource(R.string.read_to_do, toDoTitle)
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .padding(end = 8.dp)
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description }
    ) {
        Text(
            text = stringResource(R.string.read),
            color = MaterialTheme.extendedColors.brand,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun StatusIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String
) {
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = contentDescription,
        tint = MaterialTheme.extendedColors.textTertiary,
        modifier = Modifier
            .padding(end = 8.dp)
            .size(14.dp)
    )
}
