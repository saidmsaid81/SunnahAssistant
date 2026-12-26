package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap

internal const val TOTAL_QURAN_PAGES = 604
internal const val QURAN_PAGE_LOAD_TIMEOUT_MS = 5000L

private val JUZ_START_PAGES = intArrayOf(
    1, 22, 42, 62, 82, 102, 122, 142, 162, 182,
    202, 222, 242, 262, 282, 302, 322, 342, 362, 382,
    402, 422, 442, 462, 482, 502, 522, 542, 562, 582
)

internal fun getJuzForPage(pageNumber: Int): Int {
    return (JUZ_START_PAGES.indexOfLast { it <= pageNumber } + 1).coerceIn(1, 30)
}

enum class QuranTutorialStep {
    NONE,
    TAP,
    LONG_PRESS
}

@Immutable
data class HighlightBox(
    val minX: Int,
    val minY: Int,
    val maxX: Int,
    val maxY: Int
)

@Immutable
data class QuranPageImage(
    val bitmap: ImageBitmap,
    val originalWidth: Int,
    val originalHeight: Int
)

@Immutable
sealed interface QuranPageLoadResult {
    @Immutable
    data class Loaded(val image: QuranPageImage) : QuranPageLoadResult

    @Immutable
    data object NotFound : QuranPageLoadResult
}

@Immutable
data class QuranPageMeta(
    val surahName: String? = null,
    val nextActionLabel: String? = null
)

@Immutable
data class PageJumpRequest(
    val pageNumber: Int,
    val animate: Boolean,
    val requestId: Long
)

@Immutable
data class QuranImageTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val viewWidth: Float,
    val viewHeight: Float
) {
    fun viewToImage(viewOffset: Offset): Offset = Offset(
        x = (viewOffset.x - offsetX) / scale,
        y = (viewOffset.y - offsetY) / scale
    )

    fun imageToViewRect(box: HighlightBox): Rect = Rect(
        left = box.minX * scale + offsetX,
        top = box.minY * scale + offsetY,
        right = box.maxX * scale + offsetX,
        bottom = box.maxY * scale + offsetY
    )
}

internal fun computeQuranImageTransform(
    imageWidth: Int,
    imageHeight: Int,
    viewWidth: Int,
    viewHeight: Int
): QuranImageTransform? {
    if (imageWidth <= 0 || imageHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) {
        return null
    }
    val scale = minOf(
        viewWidth.toFloat() / imageWidth.toFloat(),
        viewHeight.toFloat() / imageHeight.toFloat()
    )
    val offsetX = (viewWidth - imageWidth * scale) / 2f
    val offsetY = (viewHeight - imageHeight * scale) / 2f
    return QuranImageTransform(
        scale = scale,
        offsetX = offsetX,
        offsetY = offsetY,
        viewWidth = viewWidth.toFloat(),
        viewHeight = viewHeight.toFloat()
    )
}

@Immutable
data class QuranReaderUiState(
    val isQuranDataReady: Boolean = false,
    val initialPage: Int = 1,
    val currentPage: Int = 1,
    val isImmersive: Boolean = false,
    val isCurrentPageBookmarked: Boolean = false,
    val currentPageNextActionLabel: String? = null,
    val activeTutorialStep: QuranTutorialStep = QuranTutorialStep.NONE,
    val selectedAyahPage: Int? = null,
    val selectedAyahHighlights: List<HighlightBox> = emptyList(),
    val coachHighlightPage: Int? = null,
    val coachHighlights: List<HighlightBox> = emptyList(),
    val pageJumpRequest: PageJumpRequest? = null,
    val topInsetPx: Int = 0,
    val bottomInsetPx: Int = 0,
    val profileRevision: Int = 0,
    val nextActionRevision: Int = 0,
    val pageReloadRevisions: Map<Int, Int> = emptyMap()
)
