package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Teaches to tap the page, and then to long press an ayah. A step that is dismissed without being
 * tried does not come back during the same visit.
 */
class QuranReaderTutorial(
    private val viewModel: QuranReaderViewModel,
    private val scope: CoroutineScope,
    private val getCurrentPage: () -> Int,
    private val isCurrentPageLoaded: () -> Boolean
) {
    var step by mutableStateOf(QuranTutorialStep.NONE)
        private set

    /** The ayah that the long press step points at. */
    var highlights by mutableStateOf<List<HighlightBox>>(emptyList())
        private set

    var pageNumber by mutableStateOf<Int?>(null)
        private set

    private var isTapDismissed = false
    private var isLongPressDismissed = false

    fun showIfNeeded() {
        scope.launch {
            if (!canShow()) return@launch
            val hasSeenTap = isTapDismissed || viewModel.hasSeenTapTutorial()
            if (hasSeenTap) showLongPressIfNeeded() else show(QuranTutorialStep.TAP)
        }
    }

    fun onPageTap() {
        val tappedStep = step
        dismiss()
        if (tappedStep == QuranTutorialStep.LONG_PRESS) isLongPressDismissed = true
        scope.launch {
            if (tappedStep == QuranTutorialStep.LONG_PRESS) {
                viewModel.recordLongPressTutorialGotIt()
            } else {
                viewModel.setHasSeenTapTutorial()
                if (tappedStep == QuranTutorialStep.TAP) showLongPressIfNeeded()
            }
        }
    }

    fun onPageLongPress() {
        dismiss()
        scope.launch { viewModel.setHasSeenLongPressTutorial() }
    }

    fun onPageChange(newPage: Int) {
        when {
            step == QuranTutorialStep.NONE -> showIfNeeded()
            pageNumber != newPage -> onSwipeAway()
        }
    }

    /** The long press step can start before the lines of its page are read. */
    fun onLinesLoaded(linesPage: Int, lines: List<Line>) {
        if (step != QuranTutorialStep.LONG_PRESS || linesPage != pageNumber) return
        // Prefer the 2nd ayah on the page so there is comfortable room above it for the callout.
        val ayahs = lines.groupBy { it.ayahId }.values.toList()
        val ayah = ayahs.getOrNull(1) ?: ayahs.firstOrNull() ?: return
        highlights = ayah.map { it.toHighlightBox() }
    }

    private fun canShow() = step == QuranTutorialStep.NONE && isCurrentPageLoaded()

    private fun show(newStep: QuranTutorialStep) {
        if (!canShow()) return
        val page = getCurrentPage()
        pageNumber = page
        step = newStep
        onLinesLoaded(page, viewModel.getLoadedLines(page))
    }

    private suspend fun showLongPressIfNeeded() {
        if (isLongPressDismissed || !canShow() || viewModel.hasSeenLongPressTutorial()) return
        show(QuranTutorialStep.LONG_PRESS)
    }

    private fun onSwipeAway() {
        val dismissedStep = step
        dismiss()
        if (dismissedStep == QuranTutorialStep.TAP) isTapDismissed = true else isLongPressDismissed = true
        scope.launch {
            if (dismissedStep == QuranTutorialStep.TAP) {
                viewModel.recordTapTutorialGotIt()
                showLongPressIfNeeded()
            } else {
                viewModel.recordLongPressTutorialGotIt()
            }
        }
    }

    private fun dismiss() {
        step = QuranTutorialStep.NONE
        pageNumber = null
        highlights = emptyList()
    }
}
