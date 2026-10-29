package com.pisa.app.feature.question.presentation

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.usecase.GetPagedQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.question.fake.FakeQuestionRepository
import kotlinx.coroutines.CompletableDeferred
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
class QuestionListViewModelTest {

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

    private fun viewModel(repository: FakeQuestionRepository) = QuestionListViewModel(
        getPagedQuestions = GetPagedQuestionsUseCase(repository),
        syncQuestions = SyncQuestionsUseCase(repository),
    )

    @Test
    fun `syncs on start and is idle afterwards`() = runTest(testDispatcher) {
        // Given
        val repository = FakeQuestionRepository()

        // When
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // Then
        assertEquals(1, repository.syncCalls)
        assertEquals(QuestionListUiState(), viewModel.uiState.value)
    }

    @Test
    fun `shows the error when the sync fails`() = runTest(testDispatcher) {
        // Given
        val repository = FakeQuestionRepository(syncResult = Result.failure(IllegalStateException("corrupt")))

        // When
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // Then
        assertEquals(QuestionListUiState(syncError = "corrupt"), viewModel.uiState.value)
    }

    @Test
    fun `retry syncs again and clears the error on success`() = runTest(testDispatcher) {
        // Given
        val repository = FakeQuestionRepository(syncResult = Result.failure(IllegalStateException("corrupt")))
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        repository.syncResult = Result.success(Unit)

        // When
        viewModel.onAction(QuestionListAction.Retry)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.syncCalls)
        assertEquals(QuestionListUiState(), viewModel.uiState.value)
    }

    @Test
    fun `falls back to a generic message when the error has none`() = runTest(testDispatcher) {
        // Given
        val repository = FakeQuestionRepository(syncResult = Result.failure(IllegalStateException()))

        // When
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // Then
        assertEquals(QuestionListUiState(syncError = "Unknown error"), viewModel.uiState.value)
    }

    @Test
    fun `retry clears the error while syncing`() = runTest(testDispatcher) {
        // Given
        val repository = FakeQuestionRepository(syncResult = Result.failure(IllegalStateException("corrupt")))
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        repository.syncGate = gate
        repository.syncResult = Result.success(Unit)

        viewModel.uiState.test {
            assertEquals(QuestionListUiState(syncError = "corrupt"), awaitItem())

            // When
            viewModel.onAction(QuestionListAction.Retry)

            // Then
            assertEquals(QuestionListUiState(isSyncing = true), awaitItem())
            gate.complete(Unit)
            assertEquals(QuestionListUiState(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exposes the paged questions as ui models`() = runTest(testDispatcher) {
        // Given
        val repository = FakeQuestionRepository(
            initial = listOf(
                Question(number = 1, text = "Erste Frage", points = 3),
                Question(number = 2, text = "Zweite Frage", points = 5),
            ),
        )
        val viewModel = viewModel(repository)

        // When
        val snapshot = viewModel.questions.asSnapshot()

        // Then
        assertEquals(
            listOf(
                QuestionUiModel(number = 1, text = "Erste Frage", points = 3),
                QuestionUiModel(number = 2, text = "Zweite Frage", points = 5),
            ),
            snapshot,
        )
    }
}
