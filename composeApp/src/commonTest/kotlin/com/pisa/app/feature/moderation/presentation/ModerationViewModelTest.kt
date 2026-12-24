package com.pisa.app.feature.moderation.presentation

import com.pisa.app.feature.moderation.domain.entity.AnswerChangedException
import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.entity.NotAModeratorException
import com.pisa.app.feature.moderation.domain.usecase.DismissReportsUseCase
import com.pisa.app.feature.moderation.domain.usecase.GetModerationQueueUseCase
import com.pisa.app.feature.moderation.domain.usecase.PublishAnswerUseCase
import com.pisa.app.feature.moderation.domain.usecase.RejectAnswerUseCase
import com.pisa.app.feature.moderation.fake.FakeModerationRepository
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.domain.usecase.GetQuestionsUseCase
import com.pisa.app.feature.question.fake.FakeQuestionRepository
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ModerationViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakeModerationRepository()
    private val questions = FakeQuestionRepository(initial = listOf(Question(number = 7, text = "Was ist ein Hut?", points = 2)))

    private val inReview = ModerationItem(
        authorId = "user-2",
        authorName = "Anni",
        questionNumber = 7,
        text = "Neue Antwort",
        status = AnswerStatus.IN_REVIEW,
        publishedText = "Alte Antwort",
        isHiddenByReports = false,
        reportCount = 0,
        reportReasons = emptyList(),
        reportComments = emptyList(),
        version = "2026-12-24T10:00:00.123456+00:00",
    )
    private val reported = inReview.copy(
        authorId = "user-3",
        authorName = null,
        status = AnswerStatus.PUBLISHED,
        text = "Geteilt",
        publishedText = "Geteilt",
        isHiddenByReports = true,
        reportCount = 3,
        reportReasons = listOf(ReportReason.SPAM),
        reportComments = listOf("Werbung"),
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = ModerationViewModel(
        getQueue = GetModerationQueueUseCase(repository),
        getQuestions = GetQuestionsUseCase(questions),
        publishAnswer = PublishAnswerUseCase(repository),
        rejectAnswer = RejectAnswerUseCase(repository),
        dismissReports = DismissReportsUseCase(repository),
    )

    @Test
    fun `loads the queue with the question texts`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.success(listOf(inReview, reported))

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(listOf("user-2/7", "user-3/7"), state.items.map { it.key })
        val first = state.items.first()
        assertEquals("Was ist ein Hut?", first.questionText)
        assertEquals("Alte Antwort", first.currentlyOnline)
        // The online version is only shown when it differs from the version to decide on.
        assertNull(state.items[1].currentlyOnline)
        assertEquals(3, state.items[1].reportCount)
    }

    @Test
    fun `a failed load is shown instead of the list`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.failure(IllegalStateException("offline"))

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.loadFailed)
        assertEquals(false, viewModel.uiState.value.notAModerator)
    }

    @Test
    fun `a user without the role is told so`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.failure(NotAModeratorException())

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.notAModerator)
    }

    @Test
    fun `publishing removes the answer from the list`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.success(listOf(inReview, reported))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(ModerationAction.Publish("user-2/7"))
        advanceUntilIdle()

        // Then: the exact version shown is published
        assertEquals(listOf(inReview), repository.published)
        assertEquals(listOf("user-3/7"), viewModel.uiState.value.items.map { it.key })
        assertTrue(viewModel.uiState.value.busyKeys.isEmpty())
    }

    @Test
    fun `rejecting sends the reason and removes the answer`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.success(listOf(inReview))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(ModerationAction.Reject("user-2/7", " Fachlich falsch "))
        advanceUntilIdle()

        // Then: the use case trims the reason
        assertEquals(listOf(inReview to "Fachlich falsch"), repository.rejected)
        assertTrue(viewModel.uiState.value.items.isEmpty())
    }

    @Test
    fun `dismissing reports removes the answer`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.success(listOf(reported))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(ModerationAction.DismissReports("user-3/7"))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(reported), repository.dismissed)
        assertTrue(viewModel.uiState.value.items.isEmpty())
    }

    @Test
    fun `a changed answer is reported and the queue reloaded`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.success(listOf(inReview))
        repository.publishResult = Result.failure(AnswerChangedException())
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(ModerationAction.Publish("user-2/7"))
        advanceUntilIdle()

        // Then
        assertEquals(ModerationError.ANSWER_CHANGED, viewModel.uiState.value.actionError)
        assertEquals(2, repository.getQueueCalls)
        assertEquals(1, viewModel.uiState.value.items.size)
    }

    @Test
    fun `a failed decision keeps the answer and shows the error until confirmed`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.success(listOf(inReview))
        repository.rejectResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(ModerationAction.Reject("user-2/7", "Grund"))
        advanceUntilIdle()

        // Then
        assertEquals(ModerationError.FAILED, viewModel.uiState.value.actionError)
        assertEquals(1, viewModel.uiState.value.items.size)
        viewModel.onAction(ModerationAction.ErrorShown)
        assertNull(viewModel.uiState.value.actionError)
    }

    @Test
    fun `refresh loads the queue again`() = runTest(testDispatcher) {
        // Given
        repository.queue = Result.success(emptyList())
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        repository.queue = Result.success(listOf(inReview))
        viewModel.onAction(ModerationAction.Refresh)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.getQueueCalls)
        assertEquals(1, viewModel.uiState.value.items.size)
    }
}
