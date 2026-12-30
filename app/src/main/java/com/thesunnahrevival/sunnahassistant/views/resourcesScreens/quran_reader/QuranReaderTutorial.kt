package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Teaches to tap the page, and then to long press an ayah. Each step is shown only once, also when
 * the user leaves without trying it. One that was swiped away too soon to be read comes back.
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

    fun showIfNeeded() {
        scope.launch {
            if (!canShow()) return@launch
            if (viewModel.hasSeenTapTutorial()) showLongPressIfNeeded() else show(QuranTutorialStep.TAP)
        }
    }

    fun onPageTap() {
        val tappedStep = step
        dismiss()
        scope.launch {
            setHasSeen(if (tappedStep == QuranTutorialStep.NONE) QuranTutorialStep.TAP else tappedStep)
            if (tappedStep == QuranTutorialStep.TAP) showLongPressIfNeeded()
        }
    }

    fun onPageLongPress() {
        dismiss()
        scope.launch { viewModel.setHasSeenLongPressTutorial() }
    }

    fun onPageChange(newPage: Int) {
        if (pageNumber == newPage) return
        dismiss()
        showIfNeeded()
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

    private suspend fun show(newStep: QuranTutorialStep) {
        if (!canShow()) return
        val page = getCurrentPage()
        pageNumber = page
        step = newStep
        onLinesLoaded(page, viewModel.getLoadedLines(page))
        delay(READING_TIME)
        if (step == newStep && pageNumber == page) setHasSeen(newStep)
    }

    private suspend fun setHasSeen(seenStep: QuranTutorialStep) {
        if (seenStep == QuranTutorialStep.TAP) {
            viewModel.setHasSeenTapTutorial()
        } else {
            viewModel.setHasSeenLongPressTutorial()
        }
    }

    private suspend fun showLongPressIfNeeded() {
        if (!canShow() || viewModel.hasSeenLongPressTutorial()) return
        show(QuranTutorialStep.LONG_PRESS)
    }

    private fun dismiss() {
        step = QuranTutorialStep.NONE
        pageNumber = null
        highlights = emptyList()
    }

    private companion object {
        val READING_TIME = 1.5.seconds
    }
}
