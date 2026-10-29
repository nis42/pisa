package com.pisa.app.feature.question.di

import com.pisa.app.core.database.AppDatabase
import com.pisa.app.feature.question.data.bundled.QuestionBundledDataSource
import com.pisa.app.feature.question.data.bundled.ResourceQuestionBundledDataSource
import com.pisa.app.feature.question.data.local.QuestionDao
import com.pisa.app.feature.question.data.local.QuestionLocalDataSource
import com.pisa.app.feature.question.data.local.RoomQuestionLocalDataSource
import com.pisa.app.feature.question.data.repository.OfflineFirstQuestionRepository
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import com.pisa.app.feature.question.domain.usecase.GetPagedQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.GetQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.question.presentation.QuestionListViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** All bindings of the question feature (data → domain → presentation). */
val questionModule: Module = module {
    // Data
    single<QuestionDao> { get<AppDatabase>().questionDao() }
    singleOf(::RoomQuestionLocalDataSource) { bind<QuestionLocalDataSource>() }
    singleOf(::ResourceQuestionBundledDataSource) { bind<QuestionBundledDataSource>() }
    singleOf(::OfflineFirstQuestionRepository) { bind<QuestionRepository>() }

    // Domain
    factoryOf(::GetQuestionsUseCase)
    factoryOf(::GetPagedQuestionsUseCase)
    factoryOf(::SyncQuestionsUseCase)

    // Presentation
    viewModelOf(::QuestionListViewModel)
}
