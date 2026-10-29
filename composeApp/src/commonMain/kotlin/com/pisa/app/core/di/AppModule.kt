package com.pisa.app.core.di

import com.pisa.app.core.config.configModule
import com.pisa.app.core.database.databaseModule
import com.pisa.app.core.network.networkModule
import com.pisa.app.feature.question.di.questionModule
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Aggregate module wired into Koin from [com.pisa.app.App]. Combine with [platformModule].
 *
 * Each feature contributes exactly one module; register new features here.
 */
val appModule: Module = module {
    includes(configModule, networkModule, databaseModule, questionModule)
}
