package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportReason
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.data.model.dto.SenderDetails
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackRepository
import java.io.Serializable

@Immutable
data class MistakeReport(
    val passage: ReportedPassage,
    val reason: ReportReason? = null,
    val message: String = "",
    val isSent: Boolean = false
) : Serializable

class ReportMistakeViewModel(
    private val savedState: SavedStateHandle,
    private val feedbackRepository: FeedbackRepository
) : ViewModel() {

    val senderDetails: SenderDetails
        get() = feedbackRepository.getSenderDetails()

    /** Null while the sheet is closed. */
    var report: MistakeReport? by mutableStateOf(savedState[STATE_REPORT])
        private set

    fun open(passage: ReportedPassage) = save(MistakeReport(passage))

    fun close() = save(null)

    fun updateReport(change: MistakeReport.() -> MistakeReport) = save(report?.change())

    fun send() {
        val current = report ?: return
        val reason = current.reason ?: return
        if (current.isSent) return
        feedbackRepository.sendReport(current.passage, reason, current.message)
        save(current.copy(isSent = true))
    }

    private fun save(newReport: MistakeReport?) {
        report = newReport
        savedState[STATE_REPORT] = newReport
    }

    private companion object {
        const val STATE_REPORT = "report"
    }
}
