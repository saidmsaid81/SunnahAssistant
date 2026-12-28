package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.Spanned
import android.text.style.LeadingMarginSpan
import androidx.annotation.ColorInt
import androidx.annotation.Px

/**
 * One line along a whole quote, where its text begins. Android's own `QuoteSpan` picks the side for
 * every paragraph, so in an Arabic quote it draws the empty ones on the left.
 */
class QuoteLineSpan(
    @ColorInt private val color: Int,
    @Px private val lineWidth: Int,
    @Px private val gap: Int
) : LeadingMarginSpan {

    override fun getLeadingMargin(first: Boolean): Int = lineWidth + gap

    override fun drawLeadingMargin(
        canvas: Canvas, paint: Paint, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int,
        text: CharSequence, start: Int, end: Int, first: Boolean, layout: Layout
    ) {
        val firstLine = layout.getLineForOffset((text as Spanned).getSpanStart(this))
        val isRtl = layout.getParagraphDirection(firstLine) == Layout.DIR_RIGHT_TO_LEFT
        val left = if (isRtl) layout.width - lineWidth else 0

        val textColor = paint.color
        val textStyle = paint.style
        paint.color = color
        paint.style = Paint.Style.FILL
        canvas.drawRect(
            left.toFloat(), top.toFloat(), (left + lineWidth).toFloat(), bottom.toFloat(), paint
        )
        paint.color = textColor
        paint.style = textStyle
    }
}
