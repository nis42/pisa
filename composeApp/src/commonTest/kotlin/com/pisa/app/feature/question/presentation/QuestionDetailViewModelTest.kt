package com.pisa.app.feature.question.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.usecase.ObserveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveQuestionUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SyncAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.question.fake.FakeAnswerRepository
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
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionDetailViewModelTest {

    // Shared with runTest(...) so viewModelScope (Dispatchers.Main) and the test body use one scheduler.
    private val testDispatcher = StandardTestDispatcher()

    private val question = Question(number = 1, text = "Erste Frage", points = 3)
    private val questions = FakeQuestionRepository(initial = listOf(question))
    private val answers = FakeAnswerRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Navigation puts the route's arguments into the SavedStateHandle under their property names. */
    private fun viewModel(number: Int = 1) = QuestionDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("number" to number)),
        observeQuestion = ObserveQuestionUseCase(questions),
        observeAnswer = ObserveAnswerUseCase(answers),
        saveAnswer = SaveAnswerUseCase(answers),
        syncQuestions = SyncQuestionsUseCase(questions),
        syncAnswers = SyncAnswersUseCase(answers),
    )

    @Test
    fun `refresh syncs the questions and the answers`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertEquals(1, questions.syncCalls)
        assertEquals(1, answers.syncCalls)
        assertEquals(false, viewModel.uiState.value.isRefreshing)
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    @Test
    fun `is refreshing while the sync runs`() = runTest(testDispatcher) {
        // Given
        val gate = CompletableDeferred<Unit>()
        questions.syncGate = gate
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.isRefreshing)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(false, viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `a refresh that is already running is not started twice`() = runTest(testDispatcher) {
        // Given
        val gate = CompletableDeferred<Unit>()
        questions.syncGate = gate
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        viewModel.onAction(QuestionDetailAction.Refresh)
        gate.complete(Unit)
        advanceUntilIdle()

        // Then
        assertEquals(1, questions.syncCalls)
    }

    @Test
    fun `a failed question sync is reported and keeps the shown question`() = runTest(testDispatcher) {
        // Given
        questions.syncResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.refreshFailed)
        assertEquals(false, viewModel.uiState.value.isRefreshing)
        assertEquals(question.toUiModel(), viewModel.uiState.value.question)
    }

    @Test
    fun `a failed answer sync alone is not reported as a refresh failure`() = runTest(testDispatcher) {
        // Given: unsynced answers are marked as pending where they are shown
        answers.syncResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    @Test
    fun `a later successful refresh clears the failure`() = runTest(testDispatcher) {
        // Given
        questions.syncResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // When
        questions.syncResult = Result.success(Unit)
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    @Test
    fun `starts loading the question from the route`() {
        // When
        val viewModel = viewModel(number = 1)

        // Then
        assertEquals(QuestionDetailUiState(questionNumber = 1), viewModel.uiState.value)
    }

    @Test
    fun `shows the question without an answer`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertEquals(
            QuestionDetailUiState(questionNumber = 1, isLoading = false, question = question.toUiModel()),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `shows the stored answer and whether it is synced`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(
            1 to Answer(questionNumber = 1, text = "Notiz", updatedAt = Instant.fromEpochMilliseconds(0), isSynced = false),
        )

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("Notiz", state.answer)
        assertEquals(false, state.isAnswerSynced)
    }

    @Test
    fun `reports an unknown question as not found`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel(number = 99)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.isNotFound)
    }

    @Test
    fun `saving stores the answer and shows it as saved but not synced`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        answers.saveGate = gate

        viewModel.uiState.test {
            assertEquals(false, awaitItem().isSaving)

            // When
            viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))

            // Then
            assertEquals(true, awaitItem().isSaving)
            gate.complete(Unit)
            advanceUntilIdle()
            val saved = expectMostRecentItem()
            assertEquals(false, saved.isSaving)
            assertEquals("Fliegenpilz", saved.answer)
            assertEquals(false, saved.isAnswerSynced)
            assertEquals(false, saved.saveFailed)
        }
        assertEquals(listOf(1 to "Fliegenpilz"), answers.saved)
    }

    @Test
    fun `save and leave closes the screen once the answer is saved`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(1 to "Fliegenpilz"), answers.saved)
        assertEquals(true, viewModel.uiState.value.closeScreen)
    }

    @Test
    fun `a handled close request does not close the screen again`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.CloseScreenHandled)

        // Then
        assertEquals(false, viewModel.uiState.value.closeScreen)
    }

    @Test
    fun `save and leave keeps the screen open when saving fails`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(false, state.closeScreen)
        assertEquals(true, state.saveFailed)
    }

    @Test
    fun `shows the error when saving fails`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(true, state.saveFailed)
        assertEquals(false, state.isSaving)
        assertEquals("", state.answer)
    }

    @Test
    fun `a new save clears the previous save failure`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // When
        answers.saveResult = Result.success(Unit)
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // Then
        assertEquals(false, viewModel.uiState.value.saveFailed)
    }

    @Test
    fun `overlapping saves run in order and the last text stays`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        answers.saveGate = gate

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("erste"))
        viewModel.onAction(QuestionDetailAction.SaveAnswer("zweite"))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(1 to "erste"), answers.saved)
        assertEquals(true, viewModel.uiState.value.isSaving)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(1 to "erste", 1 to "zweite"), answers.saved)
        assertEquals("zweite", viewModel.uiState.value.answer)
        assertEquals(false, viewModel.uiState.value.isSaving)
    }

    @Test
    fun `a plain save finishing later does not undo save and leave`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("erste", leaveAfterwards = true))
        viewModel.onAction(QuestionDetailAction.SaveAnswer("zweite"))
        advanceUntilIdle()

        // Then
        assertEquals(true, viewModel.uiState.value.closeScreen)
    }

    @Test
    fun `reports a failing read instead of loading forever`() = runTest(testDispatcher) {
        // Given
        answers.observeError = IllegalStateException("database unavailable")

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(true, state.loadFailed)
        assertEquals(false, state.isNotFound)
    }

    @Test
    fun `a draft that only differs by trailing whitespace has no unsaved changes`() {
        // Given
        val state = QuestionDetailUiState(questionNumber = 1, isLoading = false, answer = "Hallo")

        // Then
        assertEquals(false, state.hasUnsavedChanges("Hallo "))
        assertEquals(false, state.hasUnsavedChanges("Hallo\n\n"))
        assertEquals(true, state.hasUnsavedChanges("Hallo Welt"))
    }

    @Test
    fun `a restored draft has no unsaved changes while the answer is still loading`() {
        // Given
        val state = QuestionDetailUiState(questionNumber = 1, isLoading = true)

        // Then
        assertEquals(false, state.hasUnsavedChanges("Notiz"))
    }
}
