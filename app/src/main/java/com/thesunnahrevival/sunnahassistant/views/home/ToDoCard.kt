package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.DismissDirection
import androidx.compose.material.DismissValue
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FractionalThreshold
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SwipeToDismiss
import androidx.compose.material.Text
import androidx.compose.material.rememberDismissState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Immutable
data class AdhanColumnUiModel(
    val adhanTimeText: String,
    val isSetBeforeAdhan: Boolean,
    val countdownText: String?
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
    val adhanColumn: AdhanColumnUiModel?
)

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ToDoSwipeCard(
    item: ToDoCardUiModel,
    onClick: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onSwipeComplete: () -> Unit,
    onSwipeDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSwipeComplete by rememberUpdatedState(onSwipeComplete)
    val currentOnSwipeDelete by rememberUpdatedState(onSwipeDelete)

    val dismissState = rememberDismissState(
        confirmStateChange = { targetValue ->
            when (targetValue) {
                DismissValue.DismissedToEnd -> {
                    currentOnSwipeComplete()
                    false
                }
                DismissValue.DismissedToStart -> {
                    currentOnSwipeDelete()
                    false
                }
                DismissValue.Default -> true
            }
        }
    )

    SwipeToDismiss(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        directions = setOf(DismissDirection.StartToEnd, DismissDirection.EndToStart),
        dismissThresholds = { FractionalThreshold(0.35f) },
        background = {
            val direction = dismissState.dismissDirection
            val extendedColors = MaterialTheme.extendedColors
            if (direction != null) {
                val isCompleteSwipe = direction == DismissDirection.StartToEnd
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isCompleteSwipe) extendedColors.brand else extendedColors.danger)
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (isCompleteSwipe) Alignment.CenterStart else Alignment.CenterEnd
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
        },
        dismissContent = {
            ToDoCard(
                item = item,
                onClick = onClick,
                onToggleComplete = onToggleComplete
            )
        }
    )
}

@Composable
fun ToDoCard(
    item: ToDoCardUiModel,
    onClick: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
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
                        end = if (item.adhanColumn == null) 16.dp else 8.dp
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
                            color = extendedColors.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = adhan.adhanTimeText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (adhan.isSetBeforeAdhan) {
                                extendedColors.adhanWarning
                            } else {
                                extendedColors.textPrimary
                            },
                            maxLines = 1
                        )
                        adhan.countdownText?.let { countdown ->
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.caption,
                                color = if (adhan.isSetBeforeAdhan) {
                                    extendedColors.adhanWarning
                                } else {
                                    extendedColors.adhanUpcoming
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusIcon(
    @androidx.annotation.DrawableRes iconRes: Int,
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
