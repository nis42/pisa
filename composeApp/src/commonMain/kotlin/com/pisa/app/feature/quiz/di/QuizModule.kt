package com.pisa.app.feature.quiz.di

import com.pisa.app.feature.question.domain.repository.AnswerRepository
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import com.pisa.app.feature.quiz.domain.usecase.StartQuizUseCase
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module

/**
 * Bindings of the quiz feature. It has no data layer of its own: questions and answers come from the
 * question feature's domain repositories.
 */
@Module
@ComponentScan("com.pisa.app.feature.quiz")
class QuizModule {
    @Factory
    fun startQuizUseCase(questionRepository: QuestionRepository, answerRepository: AnswerRepository): StartQuizUseCase =
        StartQuizUseCase(questionRepository, answerRepository)
}
