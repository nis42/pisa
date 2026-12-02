package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Retrieves the user's answers to several questions at once, by question number; unanswered ones are missing. */
class ObserveAnswersUseCase(
    private val repository: AnswerRepository,
) {
    operator fun invoke(questionNumbers: List<Int>): Flow<Map<Int, Answer>> =
        repository.observeAnswers(questionNumbers).map { answers -> answers.associateBy { it.questionNumber } }
}
