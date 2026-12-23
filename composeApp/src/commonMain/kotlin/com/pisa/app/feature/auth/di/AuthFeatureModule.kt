package com.pisa.app.feature.auth.di

import com.pisa.app.feature.auth.domain.repository.AuthRepository
import com.pisa.app.feature.auth.domain.usecase.ObserveUserUseCase
import com.pisa.app.feature.auth.domain.usecase.SignInUseCase
import com.pisa.app.feature.auth.domain.usecase.SignOutUseCase
import com.pisa.app.feature.auth.domain.usecase.SignUpUseCase
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module

/**
 * All bindings of the auth feature. Named `AuthFeatureModule` because `core/auth` has its own
 * `AuthModule` for the shared session infrastructure.
 */
@Module
@ComponentScan("com.pisa.app.feature.auth")
class AuthFeatureModule {
    @Factory
    fun observeUserUseCase(repository: AuthRepository): ObserveUserUseCase = ObserveUserUseCase(repository)

    @Factory
    fun signInUseCase(repository: AuthRepository): SignInUseCase = SignInUseCase(repository)

    @Factory
    fun signUpUseCase(repository: AuthRepository): SignUpUseCase = SignUpUseCase(repository)

    @Factory
    fun signOutUseCase(repository: AuthRepository): SignOutUseCase = SignOutUseCase(repository)
}
