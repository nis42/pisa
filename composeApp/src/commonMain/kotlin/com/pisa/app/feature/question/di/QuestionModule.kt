package com.pisa.app.feature.question.di

import com.pisa.app.core.database.AppDatabase
import com.pisa.app.feature.auth.domain.repository.ProfileRepository
import com.pisa.app.feature.question.data.local.AnswerDao
import com.pisa.app.feature.question.data.local.PublishedAnswerCountDao
import com.pisa.app.feature.question.data.local.PublishedAnswerDao
import com.pisa.app.feature.question.data.local.QuestionDao
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import com.pisa.app.feature.question.domain.usecase.GetPagedQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.GetQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.ObservePublishedAnswerCountsUseCase
import com.pisa.app.feature.question.domain.usecase.ObservePublishedAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveQuestionUseCase
import com.pisa.app.feature.question.domain.usecase.ReportAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SyncAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncAnswersWhenSignedInUseCase
import com.pisa.app.feature.question.domain.usecase.SyncPublishedAnswerCountsUseCase
import com.pisa.app.feature.question.domain.usecase.SyncPublishedAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * All bindings of the question feature (data → domain → presentation).
 *
 * Data and presentation classes are annotated themselves (`@Single`, `@KoinViewModel`) and picked up
 * by the scan; interfaces they implement are bound automatically. Use cases are declared here so the
 * domain layer stays free of DI annotations.
 */
@Module
@ComponentScan("com.pisa.app.feature.question")
class QuestionModule {
    // Data
    @Single
    fun questionDao(database: AppDatabase): QuestionDao = database.questionDao()

    @Single
    fun answerDao(database: AppDatabase): AnswerDao = database.answerDao()

    @Single
    fun publishedAnswerDao(database: AppDatabase): PublishedAnswerDao = database.publishedAnswerDao()

    @Single
    fun publishedAnswerCountDao(database: AppDatabase): PublishedAnswerCountDao = database.publishedAnswerCountDao()

    // Domain
    @Factory
    fun getQuestionsUseCase(repository: QuestionRepository): GetQuestionsUseCase = GetQuestionsUseCase(repository)

    @Factory
    fun getPagedQuestionsUseCase(repository: QuestionRepository): GetPagedQuestionsUseCase =
        GetPagedQuestionsUseCase(repository)

    @Factory
    fun syncQuestionsUseCase(repository: QuestionRepository): SyncQuestionsUseCase = SyncQuestionsUseCase(repository)

    @Factory
    fun observeQuestionUseCase(repository: QuestionRepository): ObserveQuestionUseCase =
        ObserveQuestionUseCase(repository)

    @Factory
    fun observeAnswerUseCase(repository: AnswerRepository): ObserveAnswerUseCase = ObserveAnswerUseCase(repository)

    @Factory
    fun observeAnswersUseCase(repository: AnswerRepository): ObserveAnswersUseCase = ObserveAnswersUseCase(repository)

    @Factory
    fun syncAnswersUseCase(repository: AnswerRepository): SyncAnswersUseCase = SyncAnswersUseCase(repository)

    @Factory
    fun syncAnswersWhenSignedInUseCase(repository: AnswerRepository): SyncAnswersWhenSignedInUseCase =
        SyncAnswersWhenSignedInUseCase(repository)

    @Factory
    fun saveAnswerUseCase(repository: AnswerRepository, profiles: ProfileRepository): SaveAnswerUseCase =
        SaveAnswerUseCase(repository, profiles)

    @Factory
    fun observePublishedAnswersUseCase(repository: AnswerRepository): ObservePublishedAnswersUseCase =
        ObservePublishedAnswersUseCase(repository)

    @Factory
    fun syncPublishedAnswersUseCase(repository: AnswerRepository): SyncPublishedAnswersUseCase =
        SyncPublishedAnswersUseCase(repository)

    @Factory
    fun observePublishedAnswerCountsUseCase(repository: AnswerRepository): ObservePublishedAnswerCountsUseCase =
        ObservePublishedAnswerCountsUseCase(repository)

    @Factory
    fun syncPublishedAnswerCountsUseCase(repository: AnswerRepository): SyncPublishedAnswerCountsUseCase =
        SyncPublishedAnswerCountsUseCase(repository)

    @Factory
    fun reportAnswerUseCase(repository: AnswerRepository): ReportAnswerUseCase = ReportAnswerUseCase(repository)
}
