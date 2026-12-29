package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranReaderTip
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import kotlin.math.roundToInt

private const val DOCK_FADE_MS = 150
private const val COACH_FADE_IN_MS = 220
private const val COACH_FADE_OUT_MS = 150
private const val TAP_RIPPLE_DURATION_MS = 1800
private const val TAP_RIPPLE_STAGGER_MS = 650
private const val COACH_BREATH_DURATION_MS = 1100
private const val COACH_FILL_ALPHA_MIN = 28f / 255f
private const val COACH_FILL_ALPHA_MAX = 58f / 255f
private const val COACH_STROKE_ALPHA_MIN = 80f / 255f
private const val COACH_STROKE_ALPHA_MAX = 135f / 255f

internal val QuranDockHeight = 44.dp
private val NextActionPillHeight = 34.dp

internal fun computeCoachHighlightRects(
    coachHighlights: List<HighlightBox>,
    transform: QuranImageTransform,
    horizontalPadPx: Float,
    verticalPadPx: Float
): List<Rect> {
    return coachHighlights.map { box ->
        val raw = transform.imageToViewRect(box)
        Rect(
            left = (raw.left - horizontalPadPx).coerceAtLeast(0f),
            top = (raw.top - verticalPadPx).coerceAtLeast(0f),
            right = (raw.right + horizontalPadPx).coerceAtMost(transform.viewWidth),
            bottom = (raw.bottom + verticalPadPx).coerceAtMost(transform.viewHeight)
        )
    }
}

internal fun computeCoachUnionRect(rects: List<Rect>): Rect? {
    if (rects.isEmpty()) return null
    var left = Float.POSITIVE_INFINITY
    var top = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    var bottom = Float.NEGATIVE_INFINITY
    for (rect in rects) {
        if (rect.left < left) left = rect.left
        if (rect.top < top) top = rect.top
        if (rect.right > right) right = rect.right
        if (rect.bottom > bottom) bottom = rect.bottom
    }
    return Rect(left, top, right, bottom)
}

@Composable
internal fun QuranHighlightCanvas(
    transform: QuranImageTransform?,
    selectedHighlights: List<HighlightBox>,
    selectedHighlightColor: Color,
    coachHighlights: List<HighlightBox>,
    modifier: Modifier = Modifier
) {
    if (transform == null || (selectedHighlights.isEmpty() && coachHighlights.isEmpty())) {
        return
    }

    val extendedColors = MaterialTheme.extendedColors
    val density = LocalDensity.current
    val coachCornerRadiusPx = with(density) { 10.dp.toPx() }
    val coachHorizontalPadPx = with(density) { 6.dp.toPx() }
    val coachVerticalPadPx = with(density) { 2.dp.toPx() }
    val coachStrokeWidthPx = with(density) { 1.5.dp.toPx() }

    val coachRects = remember(coachHighlights, transform, coachHorizontalPadPx, coachVerticalPadPx) {
        computeCoachHighlightRects(
            coachHighlights = coachHighlights,
            transform = transform,
            horizontalPadPx = coachHorizontalPadPx,
            verticalPadPx = coachVerticalPadPx
        )
    }

    val connectedSelectedRects = remember(selectedHighlights, transform) {
        if (selectedHighlights.isEmpty()) {
            emptyList()
        } else {
            val lefts = FloatArray(selectedHighlights.size)
            val tops = FloatArray(selectedHighlights.size)
            val rights = FloatArray(selectedHighlights.size)
            val bottoms = FloatArray(selectedHighlights.size)

            selectedHighlights.forEachIndexed { index, box ->
                val scaled = transform.imageToViewRect(box)
                lefts[index] = scaled.left
                tops[index] = scaled.top
                rights[index] = scaled.right
                bottoms[index] = scaled.bottom

                if (index > 0) {
                    val midY = (bottoms[index - 1] + tops[index]) / 2f
                    bottoms[index - 1] = midY
                    tops[index] = midY
                }
            }

            List(selectedHighlights.size) { index ->
                Rect(
                    left = lefts[index],
                    top = tops[index],
                    right = rights[index],
                    bottom = bottoms[index]
                )
            }
        }
    }

    val breathProgressState = if (coachRects.isNotEmpty()) {
        val transition = rememberInfiniteTransition(label = "coach_highlight_breath")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = COACH_BREATH_DURATION_MS,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "coach_breath_progress"
        )
    } else {
        null
    }

    val brandColor = extendedColors.brand

    Canvas(modifier = modifier) {
        if (coachRects.isNotEmpty()) {
            val breathProgress = breathProgressState?.value ?: 0f
            val coachFillColor = brandColor.copy(
                alpha = COACH_FILL_ALPHA_MIN + (COACH_FILL_ALPHA_MAX - COACH_FILL_ALPHA_MIN) * breathProgress
            )
            val coachStrokeColor = brandColor.copy(
                alpha = COACH_STROKE_ALPHA_MIN + (COACH_STROKE_ALPHA_MAX - COACH_STROKE_ALPHA_MIN) * breathProgress
            )
            val cornerRadius = CornerRadius(coachCornerRadiusPx, coachCornerRadiusPx)
            val stroke = Stroke(width = coachStrokeWidthPx)
            coachRects.forEach { rect ->
                val topLeft = Offset(rect.left, rect.top)
                val size = Size(
                    width = (rect.right - rect.left).coerceAtLeast(0f),
                    height = (rect.bottom - rect.top).coerceAtLeast(0f)
                )
                drawRoundRect(
                    color = coachFillColor,
                    topLeft = topLeft,
                    size = size,
                    cornerRadius = cornerRadius
                )
                drawRoundRect(
                    color = coachStrokeColor,
                    topLeft = topLeft,
                    size = size,
                    cornerRadius = cornerRadius,
                    style = stroke
                )
            }
        }

        connectedSelectedRects.forEach { rect ->
            drawRect(
                color = selectedHighlightColor,
                topLeft = Offset(rect.left, rect.top),
                size = Size(
                    width = (rect.right - rect.left).coerceAtLeast(0f),
                    height = (rect.bottom - rect.top).coerceAtLeast(0f)
                )
            )
        }
    }
}

@Composable
internal fun QuranTapTutorialCoach(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(COACH_FADE_IN_MS, easing = LinearOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(COACH_FADE_IN_MS, easing = LinearOutSlowInEasing)
            ),
        exit = fadeOut(tween(COACH_FADE_OUT_MS)) +
            scaleOut(targetScale = 0.95f, animationSpec = tween(COACH_FADE_OUT_MS)),
        modifier = modifier
    ) {
        val extendedColors = MaterialTheme.extendedColors
        val rippleTransition = rememberInfiniteTransition(label = "tap_tutorial_ripples")

        val ring1Scale by rippleTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(TAP_RIPPLE_DURATION_MS, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring1_scale"
        )
        val ring1Alpha by rippleTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(TAP_RIPPLE_DURATION_MS, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring1_alpha"
        )
        val ring2Scale by rippleTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(TAP_RIPPLE_DURATION_MS, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
                initialStartOffset = StartOffset(TAP_RIPPLE_STAGGER_MS)
            ),
            label = "ring2_scale"
        )
        val ring2Alpha by rippleTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(TAP_RIPPLE_DURATION_MS, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
                initialStartOffset = StartOffset(TAP_RIPPLE_STAGGER_MS)
            ),
            label = "ring2_alpha"
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(88.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = ring1Scale
                            scaleY = ring1Scale
                            alpha = ring1Alpha
                        }
                        .border(1.5.dp, extendedColors.brand, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = ring2Scale
                            scaleY = ring2Scale
                            alpha = ring2Alpha
                        }
                        .border(1.5.dp, extendedColors.brand, CircleShape)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(extendedColors.quranCoachRippleFill)
                        .border(1.5.dp, extendedColors.quranCoachRippleStroke, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_gesture_tap),
                        contentDescription = null,
                        tint = extendedColors.brand,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extendedColors.quranCoachBackground,
                border = BorderStroke(1.dp, extendedColors.quranCoachBorder),
                elevation = 4.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        start = 12.dp,
                        top = 10.dp,
                        end = 14.dp,
                        bottom = 10.dp
                    )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(extendedColors.quranCoachBadgeBackground)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_gesture_tap),
                            contentDescription = null,
                            tint = extendedColors.brand,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = stringResource(R.string.tap_the_page_to_enter_leave_full_screen_mode),
                            color = extendedColors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(max = 252.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.quran_tap_tutorial_subtitle),
                            color = extendedColors.textSecondary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.widthIn(max = 252.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuranLongPressTutorialCoach(
    visible: Boolean,
    containerSize: IntSize,
    anchorRectInContainer: Rect?,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val extendedColors = MaterialTheme.extendedColors
    var coachSize by remember { mutableStateOf(IntSize.Zero) }

    val gapPx = with(density) { 8.dp.toPx() }
    val topSafeMarginPx = with(density) { 56.dp.toPx() }
    val bottomSafeMarginPx = with(density) { 72.dp.toPx() }
    val horizontalMarginPx = with(density) { 20.dp.toPx() }
    val caretEdgeMarginPx = with(density) { 28.dp.toPx() }

    val placeAbove: Boolean
    val translationYPx: Float
    val caretShiftXPx: Float

    if (anchorRectInContainer != null && containerSize.height > 0 && coachSize.height > 0) {
        placeAbove = (anchorRectInContainer.top - coachSize.height - gapPx) >= topSafeMarginPx
        val rawTop = if (placeAbove) {
            anchorRectInContainer.top - coachSize.height - gapPx
        } else {
            anchorRectInContainer.bottom + gapPx
        }
        val maxTop = (containerSize.height - bottomSafeMarginPx - coachSize.height)
            .coerceAtLeast(topSafeMarginPx)
        translationYPx = rawTop.coerceIn(topSafeMarginPx, maxTop)

        val coachCenterX = horizontalMarginPx + coachSize.width / 2f
        val maxCaretShift = (coachSize.width / 2f - caretEdgeMarginPx).coerceAtLeast(0f)
        caretShiftXPx = (anchorRectInContainer.center.x - coachCenterX)
            .coerceIn(-maxCaretShift, maxCaretShift)
    } else {
        placeAbove = true
        translationYPx = containerSize.height * 0.22f
        caretShiftXPx = 0f
    }

    val caretOverlapPx = with(density) { 1.dp.roundToPx() }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(COACH_FADE_IN_MS, easing = LinearOutSlowInEasing)),
        exit = fadeOut(tween(COACH_FADE_OUT_MS)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .offset { IntOffset(x = 0, y = translationYPx.roundToInt()) }
            .onSizeChanged { coachSize = it }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!placeAbove) {
                CoachCaret(
                    pointUp = true,
                    fillColor = extendedColors.quranCoachBackground,
                    borderColor = extendedColors.quranCoachBorder,
                    modifier = Modifier.absoluteOffset {
                        IntOffset(x = caretShiftXPx.roundToInt(), y = caretOverlapPx)
                    }
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extendedColors.quranCoachBackground,
                border = BorderStroke(1.dp, extendedColors.quranCoachBorder),
                elevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 12.dp,
                            top = 10.dp,
                            end = 14.dp,
                            bottom = 10.dp
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(extendedColors.quranCoachBadgeBackground)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_gesture_hold),
                            contentDescription = null,
                            tint = extendedColors.brand,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.hold_long_tap_ayah_to_view_its_translation),
                            color = extendedColors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.quran_hold_tutorial_subtitle),
                            color = extendedColors.textSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            if (placeAbove) {
                CoachCaret(
                    pointUp = false,
                    fillColor = extendedColors.quranCoachBackground,
                    borderColor = extendedColors.quranCoachBorder,
                    modifier = Modifier.absoluteOffset {
                        IntOffset(x = caretShiftXPx.roundToInt(), y = -caretOverlapPx)
                    }
                )
            }
        }
    }
}

@Composable
private fun CoachCaret(
    pointUp: Boolean,
    fillColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 16.dp, height = 9.dp)
            .drawWithCache {
                val strokeWidthPx = 1.2.dp.toPx()
                val w = size.width
                val h = size.height
                val fillPath = Path().apply {
                    if (pointUp) {
                        moveTo(0f, h)
                        lineTo(w, h)
                        lineTo(w / 2f, h * 0.11f)
                        close()
                    } else {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w / 2f, h * 0.89f)
                        close()
                    }
                }
                val strokePath = Path().apply {
                    if (pointUp) {
                        moveTo(w * 0.04f, h)
                        lineTo(w / 2f, h * 0.15f)
                        lineTo(w * 0.96f, h)
                    } else {
                        moveTo(w * 0.04f, 0f)
                        lineTo(w / 2f, h * 0.85f)
                        lineTo(w * 0.96f, 0f)
                    }
                }
                val stroke = Stroke(width = strokeWidthPx, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path = fillPath, color = fillColor)
                    drawPath(path = strokePath, color = borderColor, style = stroke)
                }
            }
    )
}

/** Does what it says when tapped. The arrow shows all the actions, if there are others. */
@Composable
internal fun QuranNextActionPill(
    nextAction: QuranNextAction,
    onClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit,
    modifier: Modifier = Modifier,
    elevationDp: Float = 0f
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.extendedColors.brand,
        contentColor = Color.White,
        elevation = elevationDp.dp,
        modifier = modifier.height(NextActionPillHeight)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxHeight()
                    .clickable(role = Role.Button) { onClick(nextAction.action) }
                    .padding(start = 10.dp, end = if (nextAction.hasMoreActions) 4.dp else 10.dp)
            ) {
                Text(
                    text = nextAction.label,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (nextAction.hasMoreActions) AllActionsArrow(onAllActionsClick)
        }
    }
}

@Composable
private fun AllActionsArrow(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(Color.White.copy(alpha = 0.45f))
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(26.dp)
            .fillMaxHeight()
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowUp,
            contentDescription = stringResource(R.string.suggested_actions),
            modifier = Modifier.size(20.dp)
        )
    }
}

/** The buttons in the dock are then smaller, to leave enough room for the text. */
@Composable
internal fun isNarrowScreen(): Boolean = LocalConfiguration.current.screenWidthDp < 360

/** The next action needs enough room for its text. */
@Composable
private fun getReaderDockButtonSize(hasNextAction: Boolean): Dp {
    val screenWidth = LocalConfiguration.current.screenWidthDp
    return when {
        hasNextAction && isNarrowScreen() -> 32.dp
        hasNextAction && screenWidth < 400 -> 36.dp
        isNarrowScreen() -> 40.dp
        else -> 44.dp
    }
}

@Composable
internal fun QuranReaderDock(
    visible: Boolean,
    currentPage: Int,
    isBookmarked: Boolean,
    nextAction: QuranNextAction?,
    onBackClick: () -> Unit,
    onTranslationsClick: () -> Unit,
    onFeatureClick: (QuranFeature) -> Unit,
    tip: QuranReaderTip?,
    /** Tells where the button of [tip] is, from the left of the root. */
    onTipButtonMove: (centerX: Float) -> Unit,
    onBookmarkClick: () -> Unit,
    onSurahsClick: () -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onAllActionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    val buttonModifier = Modifier.size(getReaderDockButtonSize(hasNextAction = nextAction != null))
    fun Modifier.trackTip(buttonTip: QuranReaderTip) = if (buttonTip == tip) {
        onGloballyPositioned { onTipButtonMove(it.boundsInRoot().center.x) }
    } else {
        this
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(DOCK_FADE_MS)),
        exit = fadeOut(tween(DOCK_FADE_MS)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = extendedColors.quranDockBackground,
            elevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(QuranDockHeight)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp)
            ) {
                // The page number is in the middle. The next action takes all the room that is left.
                val sideModifier = if (nextAction == null) Modifier.weight(1f) else Modifier
                val centerModifier = if (nextAction == null) Modifier else Modifier.weight(1f)
                Row(modifier = sideModifier, horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = buttonModifier
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                            tint = extendedColors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onTranslationsClick,
                        modifier = buttonModifier.trackTip(QuranReaderTip.TRANSLATIONS)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_translation),
                            contentDescription = stringResource(R.string.translations),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = { onFeatureClick(QuranFeature.LISTEN) },
                        modifier = buttonModifier.trackTip(QuranReaderTip.LISTEN)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_headphones),
                            contentDescription = stringResource(R.string.listen_to_quran),
                            tint = extendedColors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = centerModifier.fillMaxHeight()
                ) {
                    if (nextAction != null) {
                        QuranNextActionPill(
                            nextAction = nextAction,
                            onClick = onNextActionClick,
                            onAllActionsClick = onAllActionsClick
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = currentPage.toString(),
                                color = extendedColors.textPrimary,
                                fontSize = 15.sp
                            )
                            Text(
                                text = stringResource(R.string.quran_page_of_total, TOTAL_QURAN_PAGES.toString()),
                                color = extendedColors.textSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Row(modifier = sideModifier, horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(
                        onClick = { onFeatureClick(QuranFeature.RECITE) },
                        modifier = buttonModifier.trackTip(QuranReaderTip.RECITE)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = stringResource(R.string.recite),
                            tint = extendedColors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onBookmarkClick,
                        modifier = buttonModifier.trackTip(QuranReaderTip.BOOKMARK)
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
                            ),
                            contentDescription = stringResource(R.string.bookmark_page),
                            tint = extendedColors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onSurahsClick,
                        modifier = buttonModifier
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_surah_list),
                            contentDescription = stringResource(R.string.surahs),
                            tint = extendedColors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
