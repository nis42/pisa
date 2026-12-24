package com.pisa.app.feature.moderation.presentation

import app.cash.turbine.test
import com.pisa.app.feature.auth.domain.entity.User
import com.pisa.app.feature.auth.domain.entity.UserRole
import com.pisa.app.feature.auth.domain.usecase.ObserveUserUseCase
import com.pisa.app.feature.auth.fake.FakeAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ModerationEntryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val auth = FakeAuthRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `only moderators and admins can moderate`() = runTest(testDispatcher) {
        val viewModel = ModerationEntryViewModel(ObserveUserUseCase(auth))

        viewModel.canModerate.test {
            // Signed out
            assertFalse(awaitItem())

            auth.user.value = User(id = "user-1", email = null, role = UserRole.MODERATOR)
            assertTrue(awaitItem())

            auth.user.value = User(id = "user-1", email = null, role = UserRole.USER)
            assertFalse(awaitItem())

            auth.user.value = User(id = "user-1", email = null, role = UserRole.ADMIN)
            assertTrue(awaitItem())
        }
    }
}
