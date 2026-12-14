package com.thesunnahrevival.sunnahassistant.views.customviews

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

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

    private val highlights = mutableListOf<List<RectF>>()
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
}