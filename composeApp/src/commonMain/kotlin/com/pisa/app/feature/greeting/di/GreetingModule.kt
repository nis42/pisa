package com.pisa.app.feature.greeting.di

import com.pisa.app.core.database.AppDatabase
import com.pisa.app.feature.greeting.data.local.GreetingDao
import com.pisa.app.feature.greeting.data.local.GreetingLocalDataSource
import com.pisa.app.feature.greeting.data.local.RoomGreetingLocalDataSource
import com.pisa.app.feature.greeting.data.remote.GreetingRemoteDataSource
import com.pisa.app.feature.greeting.data.remote.KtorGreetingRemoteDataSource
import com.pisa.app.feature.greeting.data.repository.OfflineFirstGreetingRepository
import com.pisa.app.feature.greeting.domain.repository.GreetingRepository
import com.pisa.app.feature.greeting.domain.usecase.ObserveGreetingUseCase
import com.pisa.app.feature.greeting.domain.usecase.SyncGreetingUseCase
import com.pisa.app.feature.greeting.domain.usecase.UpdateGreetingUseCase
import com.pisa.app.feature.greeting.presentation.GreetingViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** All bindings of the greeting feature (data → domain → presentation). */
val greetingModule: Module = module {
    // Data
    single<GreetingDao> { get<AppDatabase>().greetingDao() }
    singleOf(::RoomGreetingLocalDataSource) { bind<GreetingLocalDataSource>() }
    singleOf(::KtorGreetingRemoteDataSource) { bind<GreetingRemoteDataSource>() }
    singleOf(::OfflineFirstGreetingRepository) { bind<GreetingRepository>() }

    // Domain
    factoryOf(::ObserveGreetingUseCase)
    factoryOf(::SyncGreetingUseCase)
    factoryOf(::UpdateGreetingUseCase)

    // Presentation
    viewModelOf(::GreetingViewModel)
}
