package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.thesunnahrevival.sunnahassistant.data.model.dto.PracticeStep
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton

private val POINTER_HEIGHT = 8.dp

/** Today without any to-dos, with the ways to start. */
@Composable
internal fun NothingPlannedView(
    canSetPrayerAlerts: Boolean,
    onAddToDoClick: () -> Unit,
    onSetPrayerAlertsClick: () -> Unit,
    onBrowseHabitsClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(horizontal = 36.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .padding(14.dp)
            )
            Text(
                text = stringResource(R.string.nothing_planned_yet),
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.extendedColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    if (canSetPrayerAlerts) {
                        R.string.nothing_planned_with_prayers_description
                    } else {
                        R.string.nothing_planned_description
                    }
                ),
                style = MaterialTheme.typography.body2,
                color = MaterialTheme.extendedColors.textSecondary,
                textAlign = TextAlign.Center
            )
            PrimaryButton(stringResource(R.string.add_a_to_do), onAddToDoClick)
            if (canSetPrayerAlerts) {
                SecondaryButton(
                    stringResource(R.string.set_prayer_time_alerts), onSetPrayerAlertsClick
                )
            }
            LinkButton(stringResource(R.string.browse_sunnah_habits), onBrowseHabitsClick)
        }
    }
}

/** An example to try the swipes on, one after the other. It is not saved as a to-do. */
@Composable
internal fun SwipePractice(step: PracticeStep, onStepDone: (PracticeStep) -> Unit) {
    val isDeleteStep = step == PracticeStep.SWIPE_TO_DELETE
    val action = if (isDeleteStep) SwipeAction.DELETE else SwipeAction.COMPLETE
    Column {
        SwipeBox(
            key = step,
            onSwipe = { onStepDone(step) },
            actions = listOf(action),
            hint = action
        ) { modifier ->
            PracticeCard(
                isComplete = isDeleteStep,
                actionLabel = stringResource(
                    if (isDeleteStep) R.string.delete else R.string.mark_as_complete
                ),
                onAction = { onStepDone(step) },
                modifier = modifier
            )
        }
        TipBubble(
            title = stringResource(
                if (isDeleteStep) R.string.practice_delete_title else R.string.practice_complete_title
            ),
            text = stringResource(
                if (isDeleteStep) R.string.practice_delete_text else R.string.practice_complete_text
            ),
            containerColor = MaterialTheme.extendedColors.brandTint,
            titleColor = MaterialTheme.extendedColors.textPrimary,
            textColor = MaterialTheme.extendedColors.textSecondary,
            isPointerAtTop = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
        )
    }
}

/** [onAction] is for those who cannot swipe, such as with a screen reader. */
@Composable
private fun PracticeCard(
    isComplete: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    val brand = extendedColors.brand
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(extendedColors.cardBackground)
            .drawWithContent {
                drawContent()
                val width = 2.dp.toPx()
                drawRoundRect(
                    color = brand,
                    topLeft = Offset(width / 2, width / 2),
                    size = Size(size.width - width, size.height - width),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                    style = Stroke(
                        width = width,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                    )
                )
            }
            .semantics(mergeDescendants = true) {
                customActions = listOf(
                    CustomAccessibilityAction(actionLabel) {
                        onAction()
                        true
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isComplete,
            onCheckedChange = { if (!isComplete) onAction() },
            colors = CheckboxDefaults.colors(
                checkedColor = brand,
                uncheckedColor = extendedColors.textSecondary,
                checkmarkColor = MaterialTheme.colors.onPrimary
            ),
            modifier = Modifier.padding(start = 6.dp, end = 2.dp)
        )
        Column(modifier = Modifier.padding(top = 14.dp, bottom = 14.dp, end = 16.dp)) {
            Text(
                text = stringResource(R.string.practice_to_do),
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Medium,
                color = if (isComplete) extendedColors.textTertiary else extendedColors.textPrimary,
                textDecoration = if (isComplete) TextDecoration.LineThrough else TextDecoration.None
            )
            Text(
                text = stringResource(R.string.not_a_real_to_do),
                style = MaterialTheme.typography.caption,
                color = extendedColors.textSecondary
            )
        }
    }
}

/** Asks once more for what an empty Today offered. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrayerAlertsCard(onSetPrayerAlertsClick: () -> Unit, onDismiss: () -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_prayer),
                contentDescription = null,
                tint = extendedColors.brand,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = stringResource(R.string.prayer_card_title),
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = FontWeight.Bold,
                    color = extendedColors.textPrimary
                )
                Text(
                    text = stringResource(R.string.prayer_card_text),
                    style = MaterialTheme.typography.body2,
                    color = extendedColors.textSecondary
                )
                // The text of a button starts 8 dp from its edge.
                FlowRow(modifier = Modifier.offset(x = (-8).dp)) {
                    LinkButton(
                        stringResource(R.string.set_prayer_time_alerts), onSetPrayerAlertsClick
                    )
                    LinkButton(stringResource(R.string.not_now), onDismiss)
                }
            }
        }
    }
}

/** Stands right above the Resources tab and points at it. */
@Composable
internal fun ResourcesTip(
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) = TipBubble(
    title = stringResource(R.string.resources_tip_title),
    text = stringResource(R.string.resources_tip_text),
    containerColor = MaterialTheme.extendedColors.snackbarBackground,
    titleColor = MaterialTheme.extendedColors.snackbarContent,
    textColor = MaterialTheme.extendedColors.snackbarContent,
    isPointerAtTop = false,
    onDismiss = onDismiss,
    modifier = modifier
        .widthIn(max = 260.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(role = Role.Button, onClick = onClick)
)

@Composable
private fun TipBubble(
    title: String,
    text: String,
    containerColor: Color,
    titleColor: Color,
    textColor: Color,
    isPointerAtTop: Boolean,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    val density = LocalDensity.current
    val shape = remember(density, isPointerAtTop) { bubbleShape(density, isPointerAtTop) }
    Row(
        modifier = modifier
            .background(containerColor, shape)
            .padding(
                top = if (isPointerAtTop) POINTER_HEIGHT else 0.dp,
                bottom = if (isPointerAtTop) 0.dp else POINTER_HEIGHT
            )
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(
                    start = 16.dp,
                    end = if (onDismiss == null) 16.dp else 0.dp,
                    top = 12.dp,
                    bottom = 12.dp
                )
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.body1,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(text = text, style = MaterialTheme.typography.body2, color = textColor)
        }
        if (onDismiss != null) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.dismiss),
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** The pointer is near the start at the top, and near the end at the bottom. */
private fun bubbleShape(density: Density, isPointerAtTop: Boolean): Shape =
    GenericShape { size, layoutDirection ->
        with(density) {
            val pointer = POINTER_HEIGHT.toPx()
            val inset = 40.dp.toPx()
            val isPointerLeft = isPointerAtTop == (layoutDirection == LayoutDirection.Ltr)
            val center = if (isPointerLeft) inset else size.width - inset
            val top = if (isPointerAtTop) pointer else 0f
            val bottom = if (isPointerAtTop) size.height else size.height - pointer
            val base = if (isPointerAtTop) top else bottom
            val tip = if (isPointerAtTop) 0f else size.height

            addRoundRect(
                RoundRect(0f, top, size.width, bottom, CornerRadius(12.dp.toPx()))
            )
            moveTo(center - pointer, base)
            lineTo(center, tip)
            lineTo(center + pointer, base)
            close()
        }
    }
