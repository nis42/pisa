package com.pisa.app.feature.greeting.presentation

import app.cash.turbine.test
import com.pisa.app.feature.greeting.domain.model.Greeting
import com.pisa.app.feature.greeting.domain.usecase.ObserveGreetingUseCase
import com.pisa.app.feature.greeting.domain.usecase.SyncGreetingUseCase
import com.pisa.app.feature.greeting.domain.usecase.UpdateGreetingUseCase
import com.pisa.app.feature.greeting.fake.FakeGreetingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class GreetingViewModelTest {

    // Shared with runTest(...) below so viewModelScope (Dispatchers.Main) and the test body
    // advance on the exact same virtual-time scheduler.
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: FakeGreetingRepository) = GreetingViewModel(
        observeGreeting = ObserveGreetingUseCase(repository),
        syncGreeting = SyncGreetingUseCase(repository),
        updateGreeting = UpdateGreetingUseCase(repository),
    )

    @Test
    fun `shows the synced greeting after the initial sync`() = runTest(testDispatcher) {
        // Given
        val repository = FakeGreetingRepository(remoteGreeting = Greeting(message = "Hallo von Ktor", isSynced = true))

        // When
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // Then
        assertEquals(GreetingUiState(message = "Hallo von Ktor"), viewModel.uiState.value)
    }

    @Test
    fun `shows the error when the initial sync fails and nothing is cached`() = runTest(testDispatcher) {
        // Given
        val repository = FakeGreetingRepository(syncResult = Result.failure(IllegalStateException("boom")))

        // When
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // Then
        assertEquals(GreetingUiState(syncError = "boom"), viewModel.uiState.value)
    }

    @Test
    fun `keeps showing cached data when the sync fails - offline-first`() = runTest(testDispatcher) {
        // Given
        val repository = FakeGreetingRepository(
            initial = Greeting(message = "Gecacht", isSynced = true),
            syncResult = Result.failure(IllegalStateException("offline")),
        )

        // When
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // Then
        assertEquals(GreetingUiState(message = "Gecacht", syncError = "offline"), viewModel.uiState.value)
    }

    @Test
    fun `Retry syncs again and clears the error`() = runTest(testDispatcher) {
        // Given
        val repository = FakeGreetingRepository(syncResult = Result.failure(IllegalStateException("offline")))
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        repository.syncResult = Result.success(Unit)
        repository.remoteGreeting = Greeting(message = "Wieder online", isSynced = true)

        viewModel.uiState.test {
            assertEquals(GreetingUiState(syncError = "offline"), awaitItem())

            // When
            viewModel.onAction(GreetingAction.Retry)

            // Then: the error is cleared while syncing...
            assertEquals(GreetingUiState(isSyncing = true), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        // ...and the freshly synced greeting is shown once everything settled.
        advanceUntilIdle()
        assertEquals(GreetingUiState(message = "Wieder online"), viewModel.uiState.value)
        assertEquals(2, repository.syncCalls)
    }

    @Test
    fun `UpdateGreeting offline shows the new message as pending sync`() = runTest(testDispatcher) {
        // Given
        val repository = FakeGreetingRepository(initial = Greeting(message = "Alt", isSynced = true))
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        repository.syncResult = Result.failure(IllegalStateException("offline"))

        // When
        viewModel.onAction(GreetingAction.UpdateGreeting("Neu"))
        advanceUntilIdle()

        // Then
        assertEquals(
            GreetingUiState(message = "Neu", isPendingSync = true, syncError = "offline"),
            viewModel.uiState.value,
        )
    }
}
