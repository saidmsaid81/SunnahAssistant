package com.thesunnahrevival.sunnahassistant.views.customviews

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.content.ContextCompat
import com.thesunnahrevival.sunnahassistant.R

class HighlightOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val highlightPaint = Paint().apply {
        color = Color.YELLOW
        alpha = 30
        style = Paint.Style.FILL
    }

    private val coachColor = ContextCompat.getColor(context, R.color.fabColor)
    private val coachCornerRadius = 10f * resources.displayMetrics.density
    private val coachHorizontalPad = 6f * resources.displayMetrics.density
    private val coachVerticalPad = 2f * resources.displayMetrics.density

    private val coachFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = coachColor
        alpha = COACH_FILL_ALPHA_MIN
        style = Paint.Style.FILL
    }

    private val coachStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = coachColor
        alpha = COACH_STROKE_ALPHA_MIN
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * resources.displayMetrics.density
    }

    private val highlights = mutableListOf<List<RectF>>()
    private val coachHighlights = mutableListOf<RectF>()
    private var pendingCoachCoordinates: List<Coordinates>? = null
    private var onCoachBoundsReady: ((RectF) -> Unit)? = null
    private var coachBreathAnimator: ValueAnimator? = null

    private var imageWidth: Int = 0
    private var imageHeight: Int = 0
    private var viewWidth: Int = 0
    private var viewHeight: Int = 0
    private var scaleX: Float = 1f
    private var scaleY: Float = 1f
    private var offsetX: Float = 0f
    private var offsetY: Float = 0f

    fun clearHighlights() {
        highlights.clear()
        invalidate()
    }

    fun clearCoachHighlight() {
        coachBreathAnimator?.cancel()
        coachBreathAnimator = null
        pendingCoachCoordinates = null
        onCoachBoundsReady = null
        if (coachHighlights.isNotEmpty()) {
            coachHighlights.clear()
            invalidate()
        }
    }

    fun setCoachHighlightCoordinates(
        multiLineCoordinates: List<Coordinates>,
        onBoundsReady: ((RectF) -> Unit)? = null
    ) {
        if (multiLineCoordinates.isEmpty()) {
            clearCoachHighlight()
            return
        }
        pendingCoachCoordinates = multiLineCoordinates
        onCoachBoundsReady = onBoundsReady

        if (imageWidth > 0 && viewWidth > 0) {
            applyCoachCoordinates(multiLineCoordinates)
        }
    }

    private fun applyCoachCoordinates(multiLineCoordinates: List<Coordinates>) {
        coachHighlights.clear()
        var unionRect: RectF? = null

        multiLineCoordinates.forEach { coord ->
            val rect = RectF(
                (coord.minX * scaleX + offsetX - coachHorizontalPad).coerceAtLeast(0f),
                (coord.minY * scaleY + offsetY - coachVerticalPad).coerceAtLeast(0f),
                (coord.maxX * scaleX + offsetX + coachHorizontalPad).coerceAtMost(viewWidth.toFloat()),
                (coord.maxY * scaleY + offsetY + coachVerticalPad).coerceAtMost(viewHeight.toFloat())
            )
            coachHighlights.add(rect)
            unionRect = unionRect?.also { it.union(rect) } ?: RectF(rect)
        }

        startCoachBreathAnimation()
        invalidate()
        unionRect?.let { bounds -> onCoachBoundsReady?.invoke(bounds) }
    }

    private fun startCoachBreathAnimation() {
        if (coachBreathAnimator?.isRunning == true) return
        coachBreathAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = COACH_BREATH_DURATION_MS
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                coachFillPaint.alpha =
                    (COACH_FILL_ALPHA_MIN + (COACH_FILL_ALPHA_MAX - COACH_FILL_ALPHA_MIN) * t).toInt()
                coachStrokePaint.alpha =
                    (COACH_STROKE_ALPHA_MIN + (COACH_STROKE_ALPHA_MAX - COACH_STROKE_ALPHA_MIN) * t).toInt()
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        coachBreathAnimator?.cancel()
        coachBreathAnimator = null
    }

    fun setImageDimensions(
        originalWidth: Int,
        originalHeight: Int,
        displayedWidth: Int,
        displayedHeight: Int
    ) {
        if (originalWidth <= 0 || originalHeight <= 0 || displayedWidth <= 0 || displayedHeight <= 0) {
            return
        }
        imageWidth = originalWidth
        imageHeight = originalHeight
        viewWidth = displayedWidth
        viewHeight = displayedHeight

        val scale = minOf(
            viewWidth.toFloat() / imageWidth.toFloat(),
            viewHeight.toFloat() / imageHeight.toFloat()
        )
        scaleX = scale
        scaleY = scale

        val scaledImageWidth = imageWidth * scaleX
        val scaledImageHeight = imageHeight * scaleY

        offsetX = (viewWidth - scaledImageWidth) / 2f
        offsetY = (viewHeight - scaledImageHeight) / 2f

        pendingCoachCoordinates?.let { applyCoachCoordinates(it) }
        invalidate()
    }

    fun setHighlightCoordinates(multiLineCoordinates: List<Coordinates>) {
        highlights.clear()

        val connectedRects = mutableListOf<RectF>()

        multiLineCoordinates.forEachIndexed { index, coord ->
            val scaledRect = RectF(
                coord.minX * scaleX + offsetX,
                coord.minY * scaleY + offsetY,
                coord.maxX * scaleX + offsetX,
                coord.maxY * scaleY + offsetY
            )

            if (index > 0) {
                val previousRect = connectedRects.last()
                previousRect.bottom = (previousRect.bottom + scaledRect.top) / 2
                scaledRect.top = previousRect.bottom
            }

            connectedRects.add(scaledRect)
        }

        highlights.add(connectedRects)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        coachHighlights.forEach { rect ->
            canvas.drawRoundRect(rect, coachCornerRadius, coachCornerRadius, coachFillPaint)
            canvas.drawRoundRect(rect, coachCornerRadius, coachCornerRadius, coachStrokePaint)
        }
        highlights.forEach { connectedRects ->
            connectedRects.forEach { rect ->
                canvas.drawRect(rect, highlightPaint)
            }
        }
    }

    override fun getScaleX(): Float = scaleX
    override fun getScaleY(): Float = scaleY
    fun getOffsetX(): Float = offsetX
    fun getOffsetY(): Float = offsetY

    data class Coordinates(
        val minX: Int,
        val minY: Int,
        val maxX: Int,
        val maxY: Int
    )

    companion object {
        private const val COACH_BREATH_DURATION_MS = 1100L
        private const val COACH_FILL_ALPHA_MIN = 28
        private const val COACH_FILL_ALPHA_MAX = 58
        private const val COACH_STROKE_ALPHA_MIN = 80
        private const val COACH_STROKE_ALPHA_MAX = 135
    }
}