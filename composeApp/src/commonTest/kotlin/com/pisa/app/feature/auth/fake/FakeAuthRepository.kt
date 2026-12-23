package com.pisa.app.feature.auth.fake

import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.entity.User
import com.pisa.app.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository(initialUser: User? = null) : AuthRepository {
    val user = MutableStateFlow(initialUser)

    var signInResult: Result<Unit> = Result.success(Unit)
    var signUpResult: Result<SignUpResult> = Result.success(SignUpResult.SIGNED_IN)

    /** Credentials of every sign-in / sign-up attempt, in call order. */
    val signIns = mutableListOf<Pair<String, String>>()
    val signUps = mutableListOf<Pair<String, String>>()
    var signOutCalls = 0
        private set

    /** When set, [signIn] suspends until it completes, so tests can observe the busy state. */
    var signInGate: CompletableDeferred<Unit>? = null

    override fun observeUser(): Flow<User?> = user

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        signIns += email to password
        signInGate?.await()
        if (signInResult.isSuccess) user.value = User(id = "user-1", email = email)
        return signInResult
    }

    override suspend fun signUp(email: String, password: String): Result<SignUpResult> {
        signUps += email to password
        if (signUpResult.getOrNull() == SignUpResult.SIGNED_IN) user.value = User(id = "user-1", email = email)
        return signUpResult
    }

    override suspend fun signOut() {
        signOutCalls++
        user.value = null
    }
}
