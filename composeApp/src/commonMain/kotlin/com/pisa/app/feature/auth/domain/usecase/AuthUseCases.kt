package com.pisa.app.feature.auth.domain.usecase

import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.entity.User
import com.pisa.app.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class ObserveUserUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Flow<User?> = repository.observeUser()
}

class SignInUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<Unit> =
        repository.signIn(email = email.trim(), password = password)
}

class SignUpUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<SignUpResult> =
        repository.signUp(email = email.trim(), password = password)
}

class SignOutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke() = repository.signOut()
}
