package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.Canvas
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.recitation.PageWord
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitedPages

/** In pixels of the page image: below the letters that go deepest. */
private const val MARK_BELOW_BASELINE = 30

/** Drawn over the page: hides words, colors the one that is recited, and marks the ones to check. */
@Composable
internal fun RecitedWordsCanvas(
    pageNumber: Int,
    pages: RecitedPages,
    pageImage: QuranPageImage,
    transform: QuranImageTransform,
    modifier: Modifier = Modifier
) {
    val words = remember(pages.words, pageNumber) { pages.words.getWords(pageNumber) }
    val extendedColors = MaterialTheme.extendedColors
    val paperColor = extendedColors.screenBackground
    val currentColor = extendedColors.brand
    val placeColor = extendedColors.textTertiary.copy(alpha = 0.35f)
    val markColor = extendedColors.quranWordToCheck

    Canvas(modifier = modifier) {
        words.forEach { word ->
            when {
                pages.isCurrent(word) -> {
                    hideWord(word, transform, paperColor)
                    drawWord(word, transform, pageImage, currentColor)
                }
                pages.isHidden(word) -> {
                    hideWord(word, transform, paperColor)
                    drawLineBelow(word, transform, placeColor, isDotted = false)
                }
            }
            if (pages.isMarked(word)) drawLineBelow(word, transform, markColor, isDotted = true)
        }
    }
}

/** Colors an ayah that is played, selected or found, like a word that is recited. */
@Composable
internal fun HighlightedAyahCanvas(
    words: List<PageWord>,
    pageImage: QuranPageImage,
    transform: QuranImageTransform,
    modifier: Modifier = Modifier
) {
    val paperColor = MaterialTheme.extendedColors.screenBackground
    val textColor = MaterialTheme.extendedColors.brand
    Canvas(modifier = modifier) {
        // First all of them, so that none hides the edge of a word that is already colored.
        words.forEach { hideWord(it, transform, paperColor) }
        words.forEach { drawWord(it, transform, pageImage, textColor) }
    }
}

private fun DrawScope.hideWord(word: PageWord, transform: QuranImageTransform, paperColor: Color) =
    word.getRects(transform).forEach { rect ->
        // The edges of the letters are a little wider when the page is scaled.
        drawRect(paperColor, rect.topLeft - Offset(0.5f, 0.5f), Size(rect.width + 1f, rect.height + 1f))
    }

private fun DrawScope.drawWord(
    word: PageWord,
    transform: QuranImageTransform,
    pageImage: QuranPageImage,
    color: Color
) {
    val area = Path().apply { word.getRects(transform).forEach(::addRect) }
    clipPath(area) {
        translate(transform.offsetX, transform.offsetY) {
            scale(transform.scale, pivot = Offset.Zero) {
                drawImage(pageImage.bitmap, colorFilter = ColorFilter.tint(color))
            }
        }
    }
}

private fun DrawScope.drawLineBelow(
    word: PageWord,
    transform: QuranImageTransform,
    color: Color,
    isDotted: Boolean
) {
    val y = (word.baseline + MARK_BELOW_BASELINE) * transform.scale + transform.offsetY
    val strokeWidth = if (isDotted) 2.5.dp.toPx() else 1.5.dp.toPx()
    drawLine(
        color = color,
        start = Offset(word.left * transform.scale + transform.offsetX + strokeWidth, y),
        end = Offset(word.right * transform.scale + transform.offsetX - strokeWidth, y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
        pathEffect = if (isDotted) PathEffect.dashPathEffect(floatArrayOf(0.1f, strokeWidth * 1.9f)) else null
    )
}

private fun PageWord.getRects(transform: QuranImageTransform): List<Rect> = areas.map { area ->
    transform.imageToViewRect(HighlightBox(area.x, area.y, area.right, area.bottom))
}
