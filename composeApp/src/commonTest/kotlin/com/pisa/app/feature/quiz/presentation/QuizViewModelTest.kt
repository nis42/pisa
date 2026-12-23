package com.pisa.app.feature.quiz.presentation

import com.pisa.app.feature.auth.fake.FakeProfileRepository
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.usecase.GetQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import com.pisa.app.feature.question.fake.FakeQuestionRepository
import com.pisa.app.feature.quiz.domain.entity.QuizRating
import com.pisa.app.feature.quiz.domain.usecase.StartQuizUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun questionRepository(count: Int) =
        FakeQuestionRepository(initial = (1..count).map { Question(number = it, text = "Frage $it", points = 2) })

    private fun viewModel(
        questionRepository: FakeQuestionRepository = questionRepository(3),
        answerRepository: FakeAnswerRepository = FakeAnswerRepository(),
    ) = QuizViewModel(
        startQuiz = StartQuizUseCase(
            syncQuestions = SyncQuestionsUseCase(questionRepository),
            getQuestions = GetQuestionsUseCase(questionRepository),
            observeAnswers = ObserveAnswersUseCase(answerRepository),
            random = Random(7),
        ),
        saveAnswer = SaveAnswerUseCase(answerRepository, FakeProfileRepository()),
    )

    private fun QuizViewModel.inProgress(): QuizUiState.InProgress = assertIs<QuizUiState.InProgress>(uiState.value)

    @Test
    fun `starts with loading and then shows the first card face up`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        assertEquals(QuizUiState.Loading, viewModel.uiState.value)

        // When
        advanceUntilIdle()

        // Then
        val state = viewModel.inProgress()
        assertEquals(3, state.cards.size)
        assertEquals(0, state.currentIndex)
        assertEquals(false, state.isFlipped)
        assertEquals(emptyMap(), state.ratings)
    }

    @Test
    fun `shows empty when there are no questions`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel(questionRepository(0))
        advanceUntilIdle()

        // Then
        assertEquals(QuizUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `flip turns the card over and back`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When / Then
        viewModel.onAction(QuizAction.Flip)
        assertEquals(true, viewModel.inProgress().isFlipped)
        viewModel.onAction(QuizAction.Flip)
        assertEquals(false, viewModel.inProgress().isFlipped)
    }

    @Test
    fun `next and previous move within the cards and show the question side`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When / Then
        viewModel.onAction(QuizAction.Previous)
        assertEquals(0, viewModel.inProgress().currentIndex)

        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.Next)
        assertEquals(1, viewModel.inProgress().currentIndex)
        assertEquals(false, viewModel.inProgress().isFlipped)

        viewModel.onAction(QuizAction.Next)
        viewModel.onAction(QuizAction.Next)
        assertEquals(2, viewModel.inProgress().currentIndex)

        viewModel.onAction(QuizAction.Previous)
        assertEquals(1, viewModel.inProgress().currentIndex)
    }

    @Test
    fun `rating records the judgement and shows the next card`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        val first = viewModel.inProgress().current
        viewModel.onAction(QuizAction.Flip)

        // When
        viewModel.onAction(QuizAction.Rate(QuizRating.GOOD))

        // Then
        val state = viewModel.inProgress()
        assertEquals(mapOf(first.number to QuizRating.GOOD), state.ratings)
        assertEquals(1, state.currentIndex)
        assertEquals(false, state.isFlipped)
    }

    @Test
    fun `rating the last card goes back to a skipped card`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuizAction.Next)
        viewModel.onAction(QuizAction.Rate(QuizRating.BAD))

        // When
        viewModel.onAction(QuizAction.Rate(QuizRating.PERFECT))

        // Then
        assertEquals(0, viewModel.inProgress().currentIndex)
        assertEquals(2, viewModel.inProgress().ratings.size)
    }

    @Test
    fun `the quiz is finished once every card is rated`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuizAction.Rate(QuizRating.BAD))
        viewModel.onAction(QuizAction.Rate(QuizRating.PERFECT))
        viewModel.onAction(QuizAction.Rate(QuizRating.PERFECT))

        // Then
        assertEquals(
            QuizUiState.Finished(
                total = 3,
                counts = mapOf(QuizRating.BAD to 1, QuizRating.GOOD to 0, QuizRating.PERFECT to 2),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `rating a card again replaces its judgement`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        val first = viewModel.inProgress().current
        viewModel.onAction(QuizAction.Rate(QuizRating.BAD))
        viewModel.onAction(QuizAction.Previous)

        // When
        viewModel.onAction(QuizAction.Rate(QuizRating.PERFECT))

        // Then
        assertEquals(mapOf(first.number to QuizRating.PERFECT), viewModel.inProgress().ratings)
    }

    @Test
    fun `restart picks a new quiz with no ratings`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        repeat(3) { viewModel.onAction(QuizAction.Rate(QuizRating.GOOD)) }
        assertIs<QuizUiState.Finished>(viewModel.uiState.value)

        // When
        viewModel.onAction(QuizAction.Restart)
        advanceUntilIdle()

        // Then
        val state = viewModel.inProgress()
        assertEquals(0, state.currentIndex)
        assertEquals(emptyMap(), state.ratings)
    }

    @Test
    fun `shows an error when the quiz cannot be started and retries on restart`() = runTest(testDispatcher) {
        // Given
        val answers = FakeAnswerRepository().apply { observeError = IllegalStateException("corrupt") }
        val viewModel = viewModel(questionRepository(2), answers)
        advanceUntilIdle()
        assertEquals(QuizUiState.Error("corrupt"), viewModel.uiState.value)

        // When
        answers.observeError = null
        viewModel.onAction(QuizAction.Restart)
        advanceUntilIdle()

        // Then
        assertEquals(2, viewModel.inProgress().cards.size)
    }

    @Test
    fun `editing blocks flipping moving and rating`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuizAction.Flip)

        // When
        viewModel.onAction(QuizAction.EditAnswer)
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.Next)
        viewModel.onAction(QuizAction.Rate(QuizRating.GOOD))

        // Then
        val state = viewModel.inProgress()
        assertEquals(true, state.isEditing)
        assertEquals(true, state.isFlipped)
        assertEquals(0, state.currentIndex)
        assertEquals(emptyMap(), state.ratings)
    }

    @Test
    fun `editing is only possible on the answer side`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuizAction.EditAnswer)

        // Then
        assertEquals(false, viewModel.inProgress().isEditing)
    }

    @Test
    fun `saving stores the answer and shows it on the card`() = runTest(testDispatcher) {
        // Given
        val answers = FakeAnswerRepository()
        val viewModel = viewModel(answerRepository = answers)
        advanceUntilIdle()
        val number = viewModel.inProgress().current.number
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.EditAnswer)

        // When
        viewModel.onAction(QuizAction.SaveAnswer("Das **Myzel**"))
        assertEquals(true, viewModel.inProgress().isSaving)
        advanceUntilIdle()

        // Then
        val state = viewModel.inProgress()
        assertEquals(listOf(number to "Das **Myzel**"), answers.saved)
        assertEquals("Das **Myzel**", state.current.answer)
        assertEquals(false, state.isEditing)
        assertEquals(false, state.isSaving)
        assertEquals(true, state.isFlipped)
    }

    @Test
    fun `a failed save keeps editing and reports the error`() = runTest(testDispatcher) {
        // Given
        val answers = FakeAnswerRepository(saveResult = Result.failure(IllegalStateException("disk full")))
        val viewModel = viewModel(answerRepository = answers)
        advanceUntilIdle()
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.EditAnswer)

        // When
        viewModel.onAction(QuizAction.SaveAnswer("Neu"))
        advanceUntilIdle()

        // Then
        val state = viewModel.inProgress()
        assertEquals(true, state.isEditing)
        assertEquals(true, state.saveFailed)
        assertEquals(null, state.current.answer)
    }

    @Test
    fun `cancel stops editing without saving`() = runTest(testDispatcher) {
        // Given
        val answers = FakeAnswerRepository()
        val viewModel = viewModel(answerRepository = answers)
        advanceUntilIdle()
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.EditAnswer)

        // When
        viewModel.onAction(QuizAction.CancelEdit)

        // Then
        assertEquals(false, viewModel.inProgress().isEditing)
        assertEquals(emptyList(), answers.saved)
    }

    @Test
    fun `shows an error without a message when the cause has none`() = runTest(testDispatcher) {
        // Given
        val answers = FakeAnswerRepository().apply { observeError = IllegalStateException() }

        // When
        val viewModel = viewModel(questionRepository(2), answers)
        advanceUntilIdle()

        // Then
        assertEquals(QuizUiState.Error(null), viewModel.uiState.value)
    }

    @Test
    fun `saving stores the answer in normalized form`() = runTest(testDispatcher) {
        // Given
        val answers = FakeAnswerRepository()
        val viewModel = viewModel(answerRepository = answers)
        advanceUntilIdle()
        val number = viewModel.inProgress().current.number
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.EditAnswer)

        // When
        viewModel.onAction(QuizAction.SaveAnswer("_Amanita_"))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(number to "*Amanita*"), answers.saved)
        assertEquals("*Amanita*", viewModel.inProgress().current.answer)
    }

    @Test
    fun `saving a blank answer shows no answer on the card`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.EditAnswer)

        // When
        viewModel.onAction(QuizAction.SaveAnswer("  \n "))
        advanceUntilIdle()

        // Then
        assertEquals(null, viewModel.inProgress().current.answer)
    }

    @Test
    fun `a save that ends after a restart leaves the new quiz alone`() = runTest(testDispatcher) {
        // Given a save still in progress
        val gate = CompletableDeferred<Unit>()
        val answers = FakeAnswerRepository().apply { saveGate = gate }
        val viewModel = viewModel(answerRepository = answers)
        advanceUntilIdle()
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.EditAnswer)
        viewModel.onAction(QuizAction.SaveAnswer("Alt"))
        advanceUntilIdle()

        // When the quiz restarts and the new one is flipped and edited, then the old save finishes
        viewModel.onAction(QuizAction.Restart)
        advanceUntilIdle()
        viewModel.onAction(QuizAction.Flip)
        viewModel.onAction(QuizAction.EditAnswer)
        gate.complete(Unit)
        advanceUntilIdle()

        // Then the new quiz is still being edited
        val state = viewModel.inProgress()
        assertEquals(true, state.isEditing)
        assertEquals(false, state.isSaving)
    }

    @Test
    fun `restarting twice ends with one running quiz`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuizAction.Restart)
        viewModel.onAction(QuizAction.Restart)
        assertEquals(QuizUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        // Then
        assertEquals(3, viewModel.inProgress().cards.size)
    }
}
