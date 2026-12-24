package com.pisa.app.core.di

import com.pisa.app.core.auth.AuthModule
import com.pisa.app.core.config.ConfigModule
import com.pisa.app.core.database.DatabaseModule
import com.pisa.app.core.network.NetworkModule
import com.pisa.app.core.time.TimeModule
import com.pisa.app.feature.auth.di.AuthFeatureModule
import com.pisa.app.feature.moderation.di.ModerationModule
import com.pisa.app.feature.question.di.QuestionModule
import com.pisa.app.feature.quiz.di.QuizModule
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module

/**
 * Aggregate of all modules, including the per-target [PlatformModule].
 *
 * Each feature contributes exactly one module; register new features here.
 */
@Module(
    includes = [
        ConfigModule::class,
        NetworkModule::class,
        DatabaseModule::class,
        TimeModule::class,
        AuthModule::class,
        PlatformModule::class,
        AuthFeatureModule::class,
        QuestionModule::class,
        QuizModule::class,
        ModerationModule::class,
    ],
)
class AppModule

/** Koin entry point; started from [com.pisa.app.App] via `koinConfiguration<PisaKoinApplication>()`. */
@KoinApplication(modules = [AppModule::class])
class PisaKoinApplication
