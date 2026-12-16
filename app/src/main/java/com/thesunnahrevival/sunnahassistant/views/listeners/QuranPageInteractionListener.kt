package com.thesunnahrevival.sunnahassistant.views.listeners

import android.view.View
import com.thesunnahrevival.sunnahassistant.views.customviews.HighlightOverlayView

interface QuranPageInteractionListener {
    fun onQuranPageClick(view: View)
    fun onQuranPageLongClick(view: View, highlightOverlay: HighlightOverlayView)
    fun setLastTouchCoordinates(x: Float, y: Float)
    fun onPageNotFound(pageNumber: Int)
    fun onDownloadAllPagesRequested()
    fun onPageLoaded(pageNumber: Int)
    fun showNextActionIfAvailable(view: View, pageNumber: Int)
    fun updatePageHeader(view: View, pageNumber: Int)
    fun isInImmersiveMode(): Boolean
}