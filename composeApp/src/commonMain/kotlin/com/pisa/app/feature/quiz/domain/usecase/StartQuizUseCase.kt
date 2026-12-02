package com.pisa.app.feature.quiz.domain.usecase

import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.question.domain.usecase.GetQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.quiz.domain.entity.QuizCard
import kotlinx.coroutines.flow.first
import kotlin.random.Random

/**
 * Starts a new quiz: up to [QUIZ_SIZE] questions picked at random from the local catalog, each with
 * the user's stored answer. Questions without an answer are included; their back stays empty.
 *
 * The catalog is synced first, so a quiz also works before the question list was ever opened. A failed
 * sync is not a failed quiz: the questions stored so far are used. The answers are read in one query.
 */
class StartQuizUseCase(
    private val syncQuestions: SyncQuestionsUseCase,
    private val getQuestions: GetQuestionsUseCase,
    private val observeAnswers: ObserveAnswersUseCase,
    private val random: Random = Random.Default,
) {
    suspend operator fun invoke(size: Int = QUIZ_SIZE): Result<List<QuizCard>> = suspendRunCatching {
        syncQuestions()
        val questions = getQuestions().first().shuffled(random).take(size)
        val answers = observeAnswers(questions.map { it.number }).first()
        questions.map { question ->
            QuizCard(question = question, answer = answers[question.number]?.text?.takeIf { it.isNotBlank() })
        }
    }

    companion object {
        const val QUIZ_SIZE: Int = 10
    }
}
