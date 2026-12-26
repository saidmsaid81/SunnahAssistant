package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import kotlin.math.hypot

private const val TOUCH_TOLERANCE = 15f

internal fun Line.toHighlightBox() = HighlightBox(minX, minY, maxX, maxY)

/** The line at a point of the page image, or the nearest one when the point is just outside it. */
internal fun List<Line>.findLineAt(imageX: Float, imageY: Float): Line? =
    minByOrNull { line -> line.distanceTo(imageX, imageY) }
        ?.takeIf { line -> line.distanceTo(imageX, imageY) <= TOUCH_TOLERANCE }

private fun Line.distanceTo(x: Float, y: Float): Float = hypot(
    maxOf(minX - x, x - maxX, 0f),
    maxOf(minY - y, y - maxY, 0f)
)
