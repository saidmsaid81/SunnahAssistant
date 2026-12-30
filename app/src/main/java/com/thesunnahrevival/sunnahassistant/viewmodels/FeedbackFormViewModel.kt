package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackKind
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackTopic
import com.thesunnahrevival.sunnahassistant.data.model.dto.SenderDetails
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackRepository
import java.io.Serializable

@Immutable
data class FeedbackForm(
    val kind: FeedbackKind? = null,
    val topic: FeedbackTopic? = null,
    val message: String = "",
    val contact: String = "",
    val isSent: Boolean = false
) : Serializable {
    val canBeSent: Boolean
        get() = message.isNotBlank()
}

/** Keeps what the user writes, also when Android closes the app. */
class FeedbackFormViewModel(
    private val savedState: SavedStateHandle,
    private val feedbackRepository: FeedbackRepository
) : ViewModel() {

    val senderDetails: SenderDetails
        get() = feedbackRepository.getSenderDetails()

    var form: FeedbackForm by mutableStateOf(
        savedState[STATE_FORM] ?: FeedbackForm(
            kind = FeedbackKind.entries.find { it.code == savedState[ARG_KIND] },
            topic = FeedbackTopic.entries.find { it.code == savedState[ARG_TOPIC] }
        )
    )
        private set

    fun updateForm(change: FeedbackForm.() -> FeedbackForm) {
        form = form.change()
        savedState[STATE_FORM] = form
    }

    fun send() {
        if (form.isSent || !form.canBeSent) return
        feedbackRepository.sendMessage(form.kind, form.topic, form.message, form.contact)
        updateForm { copy(isSent = true) }
    }

    companion object {
        /** The code of a [FeedbackKind] and of a [FeedbackTopic], chosen from the start. */
        const val ARG_KIND = "kind"
        const val ARG_TOPIC = "topic"
        private const val STATE_FORM = "form"
    }
}
