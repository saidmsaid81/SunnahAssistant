package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackIdea
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackQuestion
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackPrompter
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

const val MAX_CHOSEN_IDEAS = 3

@Immutable
data class FeedbackIdeasUiState(
    val ideas: List<FeedbackIdea> = emptyList(),
    val chosenCodes: List<String> = emptyList(),
    val isSent: Boolean = false
) {
    val chosenIdeas: List<FeedbackIdea>
        get() = ideas.filter { it.code in chosenCodes }

    val canChooseMore: Boolean
        get() = chosenIdeas.size < MAX_CHOSEN_IDEAS
}

class FeedbackIdeasViewModel(
    private val savedState: SavedStateHandle,
    private val feedbackRepository: FeedbackRepository,
    private val feedbackPrompter: FeedbackPrompter
) : ViewModel() {

    val uiState: StateFlow<FeedbackIdeasUiState> = combine(
        feedbackRepository.ideas,
        savedState.getStateFlow(STATE_CHOSEN_CODES, arrayListOf<String>()),
        savedState.getStateFlow(STATE_IS_SENT, false),
        ::FeedbackIdeasUiState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FeedbackIdeasUiState())

    fun toggleIdea(idea: FeedbackIdea) {
        val state = uiState.value
        val codes = state.chosenIdeas.map { it.code }
        when {
            idea.code in codes -> savedState[STATE_CHOSEN_CODES] = ArrayList(codes - idea.code)
            state.canChooseMore -> savedState[STATE_CHOSEN_CODES] = ArrayList(codes + idea.code)
        }
    }

    fun send() {
        val state = uiState.value
        if (state.isSent || state.chosenIdeas.isEmpty()) return
        feedbackRepository.sendVote(state.chosenIdeas)
        feedbackPrompter.onQuestionDone(FeedbackQuestion.NEXT_IDEA)
        savedState[STATE_IS_SENT] = true
    }

    private companion object {
        const val STATE_CHOSEN_CODES = "chosen_codes"
        const val STATE_IS_SENT = "is_sent"
    }
}
