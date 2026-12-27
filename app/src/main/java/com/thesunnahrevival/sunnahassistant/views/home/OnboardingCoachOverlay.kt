package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import kotlin.math.roundToInt

private enum class CaretDirection { Up, Down }

@Immutable
private data class CoachMarkStep(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val targetRect: Rect?,
    val isCircularTarget: Boolean,
    val showSwipeDemo: Boolean,
    val pointsToTopEndToolbar: Boolean
)

@Composable
fun OnboardingCoachOverlay(
    fabBounds: Rect?,
    firstCardBounds: Rect?,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val steps = listOf(
        CoachMarkStep(
            title = stringResource(R.string.add_new_to_do).trim(),
            description = stringResource(R.string.add_new_to_do_description).trim(),
            icon = Icons.Rounded.Add,
            targetRect = fabBounds,
            isCircularTarget = true,
            showSwipeDemo = false,
            pointsToTopEndToolbar = false
        ),
        CoachMarkStep(
            title = stringResource(R.string.edit_to_do).trim(),
            description = stringResource(R.string.edit_to_do_description).trim(),
            icon = Icons.Rounded.Edit,
            targetRect = firstCardBounds,
            isCircularTarget = false,
            showSwipeDemo = false,
            pointsToTopEndToolbar = false
        ),
        CoachMarkStep(
            title = stringResource(R.string.gestures_demo).trim(),
            description = stringResource(R.string.gestures_description).trim(),
            icon = Icons.Rounded.Swipe,
            targetRect = firstCardBounds,
            isCircularTarget = false,
            showSwipeDemo = true,
            pointsToTopEndToolbar = false
        ),
        CoachMarkStep(
            title = stringResource(R.string.change_theme).trim(),
            description = stringResource(R.string.change_theme_description).trim(),
            icon = Icons.Rounded.Tune,
            targetRect = null,
            isCircularTarget = false,
            showSwipeDemo = false,
            pointsToTopEndToolbar = true
        )
    )

    var stepIndex by remember { mutableIntStateOf(0) }
    val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    val isLastStep = stepIndex >= steps.lastIndex

    val advance: () -> Unit = {
        if (isLastStep) onFinish() else stepIndex++
    }
    val goBack: () -> Unit = {
        if (stepIndex > 0) stepIndex--
    }

    val infiniteTransition = rememberInfiniteTransition(label = "coach_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )
    val toolbarArrowBob by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "toolbar_bob"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = advance
            )
    ) {
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 8.dp.toPx() }

        val target = currentStep.targetRect
        val hasSpotlight = target != null && target.width > 0f && target.height > 0f

        val targetLeft = if (hasSpotlight) (target.left - padPx).coerceIn(0f, rootWidthPx) else rootWidthPx / 2f
        val targetTop = if (hasSpotlight) (target.top - padPx).coerceIn(0f, rootHeightPx) else rootHeightPx * 0.12f
        val targetWidth = if (hasSpotlight) {
            (target.width + padPx * 2).coerceIn(0f, (rootWidthPx - targetLeft).coerceAtLeast(0f))
        } else {
            0f
        }
        val targetHeight = if (hasSpotlight) {
            (target.height + padPx * 2).coerceIn(0f, (rootHeightPx - targetTop).coerceAtLeast(0f))
        } else {
            0f
        }
        val targetCorner = if (currentStep.isCircularTarget && hasSpotlight) {
            targetWidth / 2f
        } else {
            with(density) { 12.dp.toPx() }
        }

        val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
        val animLeft by animateFloatAsState(targetLeft, animSpec, label = "cutout_left")
        val animTop by animateFloatAsState(targetTop, animSpec, label = "cutout_top")
        val animWidth by animateFloatAsState(targetWidth, animSpec, label = "cutout_width")
        val animHeight by animateFloatAsState(targetHeight, animSpec, label = "cutout_height")
        val animCorner by animateFloatAsState(targetCorner, animSpec, label = "cutout_corner")
        val animAlpha by animateFloatAsState(if (hasSpotlight) 1f else 0f, tween(220), label = "cutout_alpha")

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.64f))

            if (animAlpha > 0.02f && animWidth > 1f && animHeight > 1f) {
                val expand = 14.dp.toPx() * pulseProgress
                val haloAlpha = (1f - pulseProgress) * 0.55f * animAlpha

                // Expanding outer coral pulse halo
                drawRoundRect(
                    color = extendedColors.brand.copy(alpha = haloAlpha),
                    topLeft = Offset(animLeft - expand, animTop - expand),
                    size = Size(animWidth + expand * 2, animHeight + expand * 2),
                    cornerRadius = CornerRadius(animCorner + expand, animCorner + expand),
                    style = Stroke(width = 2.dp.toPx())
                )

                // Clear spotlight cutout
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animLeft, animTop),
                    size = Size(animWidth, animHeight),
                    cornerRadius = CornerRadius(animCorner, animCorner),
                    blendMode = BlendMode.Clear
                )

                // Crisp inner coral border ring
                drawRoundRect(
                    color = extendedColors.brand.copy(alpha = 0.92f * animAlpha),
                    topLeft = Offset(animLeft, animTop),
                    size = Size(animWidth, animHeight),
                    cornerRadius = CornerRadius(animCorner, animCorner),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Compute callout anchor & caret direction
        val cardMarginPx = with(density) { 20.dp.toPx() }
        val gapFromTargetPx = with(density) { 10.dp.toPx() }
        val isTargetInLowerHalf = hasSpotlight && (targetTop + targetHeight / 2f) > rootHeightPx * 0.55f

        val caretDirection = if (isTargetInLowerHalf) CaretDirection.Down else CaretDirection.Up
        val targetCenterXPx = when {
            currentStep.pointsToTopEndToolbar -> {
                val endOffset = with(density) { 42.dp.toPx() }
                if (isRtl) endOffset else rootWidthPx - endOffset
            }
            hasSpotlight -> targetLeft + targetWidth / 2f
            else -> rootWidthPx / 2f
        }
        val caretHorizontalBias = ((targetCenterXPx - cardMarginPx) / (rootWidthPx - cardMarginPx * 2))
            .coerceIn(0.08f, 0.93f)

        val calloutAlignment = when {
            isTargetInLowerHalf -> Alignment.BottomCenter
            else -> Alignment.TopCenter
        }

        val calloutVerticalOffsetPx = when {
            currentStep.pointsToTopEndToolbar -> with(density) { (12.dp.toPx() + toolbarArrowBob.dp.toPx()).roundToInt() }
            isTargetInLowerHalf -> {
                val distFromBottom = (rootHeightPx - targetTop + gapFromTargetPx).roundToInt()
                -distFromBottom.coerceAtLeast(with(density) { 96.dp.toPx() }.roundToInt())
            }
            hasSpotlight -> (targetTop + targetHeight + gapFromTargetPx).roundToInt()
            else -> (rootHeightPx * 0.25f).roundToInt()
        }

        Box(
            modifier = Modifier
                .align(calloutAlignment)
                .offset { IntOffset(x = 0, y = calloutVerticalOffsetPx) }
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            CoachCalloutCard(
                step = currentStep,
                stepIndex = stepIndex,
                totalSteps = steps.size,
                caretDirection = caretDirection,
                caretHorizontalBias = caretHorizontalBias,
                onBack = if (stepIndex > 0) goBack else null,
                onDismiss = onFinish,
                onNext = advance
            )
        }
    }
}

@Composable
private fun CoachCalloutCard(
    step: CoachMarkStep,
    stepIndex: Int,
    totalSteps: Int,
    caretDirection: CaretDirection,
    caretHorizontalBias: Float,
    onBack: (() -> Unit)?,
    onDismiss: () -> Unit,
    onNext: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val isLastStep = stepIndex >= totalSteps - 1

    Column(modifier = Modifier.fillMaxWidth()) {
        if (caretDirection == CaretDirection.Up) {
            CoachCaret(
                direction = CaretDirection.Up,
                horizontalBias = caretHorizontalBias,
                fillColor = extendedColors.cardBackground,
                borderColor = extendedColors.brandBorder
            )
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            backgroundColor = extendedColors.cardBackground,
            border = BorderStroke(1.dp, extendedColors.brandBorder),
            elevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    },
                    label = "coach_step_content"
                ) { activeStep ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extendedColors.brandTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = activeStep.icon,
                                    contentDescription = null,
                                    tint = extendedColors.brand,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeStep.title,
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.Bold,
                                    color = extendedColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = activeStep.description,
                                    style = MaterialTheme.typography.body2,
                                    color = extendedColors.textSecondary
                                )
                            }
                        }

                        if (activeStep.showSwipeDemo) {
                            Spacer(modifier = Modifier.height(12.dp))
                            SwipeGestureVisualHint()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Animated pill progress indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(totalSteps) { index ->
                            val isActive = index == stepIndex
                            val dotWidth by animateDpAsState(
                                targetValue = if (isActive) 18.dp else 6.dp,
                                animationSpec = tween(220),
                                label = "dot_width_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) extendedColors.brand
                                        else extendedColors.textTertiary.copy(alpha = 0.45f)
                                    )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onBack != null) {
                            Text(
                                text = stringResource(R.string.back),
                                style = MaterialTheme.typography.button,
                                color = extendedColors.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button, onClick = onBack)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.dismiss),
                                style = MaterialTheme.typography.button,
                                color = extendedColors.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button, onClick = onDismiss)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extendedColors.brand,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(role = Role.Button, onClick = onNext)
                        ) {
                            Text(
                                text = stringResource(if (isLastStep) R.string.got_it else R.string.next),
                                style = MaterialTheme.typography.button,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colors.onPrimary,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (caretDirection == CaretDirection.Down) {
            CoachCaret(
                direction = CaretDirection.Down,
                horizontalBias = caretHorizontalBias,
                fillColor = extendedColors.cardBackground,
                borderColor = extendedColors.brandBorder
            )
        }
    }
}

@Composable
private fun SwipeGestureVisualHint() {
    val extendedColors = MaterialTheme.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = extendedColors.brandTint,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = extendedColors.brand,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = extendedColors.brand,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.mark_as_complete),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = extendedColors.brand,
                    maxLines = 1
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = extendedColors.danger.copy(alpha = 0.14f),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = extendedColors.danger,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = extendedColors.danger,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.delete),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = extendedColors.danger,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CoachCaret(
    direction: CaretDirection,
    horizontalBias: Float,
    fillColor: Color,
    borderColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
    ) {
        val caretWidth = 18.dp.toPx()
        val caretHeight = size.height
        val tipX = (size.width * horizontalBias).coerceIn(caretWidth, size.width - caretWidth)
        val half = caretWidth / 2f

        val fillPath = Path().apply {
            if (direction == CaretDirection.Up) {
                moveTo(tipX, 0f)
                lineTo(tipX + half, caretHeight + 1.dp.toPx())
                lineTo(tipX - half, caretHeight + 1.dp.toPx())
                close()
            } else {
                moveTo(tipX, caretHeight)
                lineTo(tipX + half, -1.dp.toPx())
                lineTo(tipX - half, -1.dp.toPx())
                close()
            }
        }
        drawPath(path = fillPath, color = fillColor)

        val strokePath = Path().apply {
            if (direction == CaretDirection.Up) {
                moveTo(tipX - half, caretHeight)
                lineTo(tipX, 0f)
                lineTo(tipX + half, caretHeight)
            } else {
                moveTo(tipX - half, 0f)
                lineTo(tipX, caretHeight)
                lineTo(tipX + half, 0f)
            }
        }
        drawPath(path = strokePath, color = borderColor, style = Stroke(width = 1.dp.toPx()))
    }
}
