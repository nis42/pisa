package com.pisa.app.feature.quiz.domain.usecase

import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import com.pisa.app.feature.quiz.domain.entity.QuizCard
import kotlinx.coroutines.flow.first
import kotlin.random.Random

/**
 * Starts a new quiz: up to [QUIZ_SIZE] questions picked at random from the local catalog, each with
 * the user's stored answer. Questions without an answer are included; their back stays empty.
 *
 * The catalog is synced first, so a quiz also works before the question list was ever opened. A failed
 * sync is not a failed quiz: the questions stored so far are used.
 */
class StartQuizUseCase(
    private val questionRepository: QuestionRepository,
    private val answerRepository: AnswerRepository,
    private val random: Random = Random.Default,
) {
    suspend operator fun invoke(size: Int = QUIZ_SIZE): Result<List<QuizCard>> = suspendRunCatching {
        questionRepository.sync()
        questionRepository.observeQuestions().first()
            .shuffled(random)
            .take(size)
            .map { question ->
                val answer = answerRepository.observeAnswer(question.number).first()
                QuizCard(question = question, answer = answer?.text?.takeIf { it.isNotBlank() })
            }
    }

    companion object {
        const val QUIZ_SIZE: Int = 10
    }
}
