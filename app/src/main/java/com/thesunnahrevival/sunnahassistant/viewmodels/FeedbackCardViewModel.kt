package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackIdea
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackQuestion
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackPrompter
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val IDEAS_ON_CARD = 4

/** With [isAnswered], the card says thank you. [ideas] are only there for [FeedbackQuestion.NEXT_IDEA]. */
@Immutable
data class FeedbackCardUiState(
    val question: FeedbackQuestion,
    val ideas: List<FeedbackIdea> = emptyList(),
    val isAnswered: Boolean = false
)

class FeedbackCardViewModel(
    private val feedbackPrompter: FeedbackPrompter,
    private val feedbackRepository: FeedbackRepository,
    private val toDoNudgeRepository: ToDoNudgeRepository,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val answeredQuestion = MutableStateFlow<FeedbackQuestion?>(null)

    /** The card stays for a moment, so a fast second tap must not answer again. */
    private var handledQuestion: FeedbackQuestion? = null

    /** Null when there is nothing to ask. */
    val card: StateFlow<FeedbackCardUiState?> = combine(
        feedbackPrompter.dueQuestion.map(::createCard), answeredQuestion
    ) { dueCard, answered ->
        answered?.let { FeedbackCardUiState(it, isAnswered = true) } ?: dueCard
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private suspend fun createCard(question: FeedbackQuestion?): FeedbackCardUiState? = question?.let {
        FeedbackCardUiState(
            question = it,
            ideas = if (it == FeedbackQuestion.NEXT_IDEA) {
                feedbackRepository.getIdeasForCard(IDEAS_ON_CARD)
            } else {
                emptyList()
            }
        )
    }

    /** Thanks for a good answer. After a bad one, the form should open. */
    fun answer(question: FeedbackQuestion, isGood: Boolean) {
        if (handledQuestion == question) return
        feedbackRepository.sendAnswer(question, isGood)
        if (isGood) answeredQuestion.value = question
        finish(question)
    }

    fun vote(idea: FeedbackIdea, shownIdeas: List<FeedbackIdea>) {
        if (handledQuestion == FeedbackQuestion.NEXT_IDEA) return
        feedbackRepository.sendVote(listOf(idea), shownIdeas)
        answeredQuestion.value = FeedbackQuestion.NEXT_IDEA
        finish(FeedbackQuestion.NEXT_IDEA)
    }

    fun close(card: FeedbackCardUiState) {
        if (card.isAnswered) answeredQuestion.value = null else finish(card.question)
    }

    /** Also keeps a nudge from taking the place of the card at once. */
    private fun finish(question: FeedbackQuestion) {
        handledQuestion = question
        feedbackPrompter.onQuestionDone(question)
        viewModelScope.launch(ioDispatcher) { toDoNudgeRepository.dismissNudgesForToday() }
    }
}
