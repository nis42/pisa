package com.pisa.app.feature.auth.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.entity.User
import com.pisa.app.feature.auth.fake.FakeAuthRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthUseCasesTest {

    private val repository = FakeAuthRepository()

    @Test
    fun `sign in trims the email address but not the password`() = runTest {
        SignInUseCase(repository)("  a@b.de ", " geheim ")

        assertEquals(listOf("a@b.de" to " geheim "), repository.signIns)
    }

    @Test
    fun `sign up trims the email address and returns the outcome`() = runTest {
        repository.signUpResult = Result.success(SignUpResult.CONFIRMATION_REQUIRED)

        val result = SignUpUseCase(repository)(" a@b.de", "geheim")

        assertEquals(listOf("a@b.de" to "geheim"), repository.signUps)
        assertEquals(SignUpResult.CONFIRMATION_REQUIRED, result.getOrNull())
    }

    @Test
    fun `observe user emits the signed-in user`() = runTest {
        repository.user.value = User(id = "user-1", email = "a@b.de")

        ObserveUserUseCase(repository)().test {
            assertEquals(User(id = "user-1", email = "a@b.de"), awaitItem())
        }
    }

    @Test
    fun `sign out signs the user out`() = runTest {
        repository.user.value = User(id = "user-1", email = "a@b.de")

        SignOutUseCase(repository)()

        assertEquals(1, repository.signOutCalls)
        assertNull(repository.user.value)
    }
}
