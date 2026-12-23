package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.flow.Flow

/** Other users' published answers to a question, newest first, as last pulled. */
class ObservePublishedAnswersUseCase(private val repository: AnswerRepository) {
    operator fun invoke(questionNumber: Int): Flow<List<PublishedAnswer>> =
        repository.observePublishedAnswers(questionNumber)
}
