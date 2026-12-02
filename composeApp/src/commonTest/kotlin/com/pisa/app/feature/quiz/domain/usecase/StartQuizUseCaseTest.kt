package com.pisa.app.feature.quiz.domain.usecase

import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import com.pisa.app.feature.question.domain.usecase.GetQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.question.fake.FakeQuestionRepository
import com.pisa.app.feature.quiz.domain.entity.QuizCard
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class StartQuizUseCaseTest {

    private fun questions(count: Int) = (1..count).map { Question(number = it, text = "Frage $it", points = 2) }

    private fun useCase(
        questionRepository: FakeQuestionRepository,
        answerRepository: FakeAnswerRepository,
        random: Random = Random.Default,
    ): StartQuizUseCase = StartQuizUseCase(
        syncQuestions = SyncQuestionsUseCase(questionRepository),
        getQuestions = GetQuestionsUseCase(questionRepository),
        observeAnswers = ObserveAnswersUseCase(answerRepository),
        random = random,
    )

    private fun answer(number: Int, text: String) =
        Answer(questionNumber = number, text = text, updatedAt = Instant.fromEpochMilliseconds(0), isSynced = true)

    @Test
    fun `picks ten distinct questions from a larger catalog`() = runTest {
        // Given
        val questionRepository = FakeQuestionRepository(initial = questions(25))
        val useCase = useCase(questionRepository, FakeAnswerRepository(), Random(42))

        // When
        val cards = useCase().getOrThrow()

        // Then
        assertEquals(StartQuizUseCase.QUIZ_SIZE, cards.size)
        assertEquals(cards.size, cards.map { it.question.number }.toSet().size)
        assertTrue(cards.all { it.question.number in 1..25 })
    }

    @Test
    fun `uses every question when the catalog is smaller than a quiz`() = runTest {
        // Given
        val useCase = useCase(FakeQuestionRepository(initial = questions(3)), FakeAnswerRepository(), Random(1))

        // When
        val cards = useCase().getOrThrow()

        // Then
        assertEquals(setOf(1, 2, 3), cards.map { it.question.number }.toSet())
    }

    @Test
    fun `attaches the stored answer and leaves missing or blank answers empty`() = runTest {
        // Given
        val answers = FakeAnswerRepository(initial = listOf(answer(1, "Das **Myzel**"), answer(2, "  ")))
        val useCase = useCase(FakeQuestionRepository(initial = questions(3)), answers, Random(1))

        // When
        val cards = useCase().getOrThrow().associateBy { it.question.number }

        // Then
        assertEquals("Das **Myzel**", cards.getValue(1).answer)
        assertEquals(null, cards.getValue(2).answer)
        assertEquals(null, cards.getValue(3).answer)
        assertEquals(1, answers.observeAnswersCalls)
    }

    @Test
    fun `syncs the catalog first and still starts when the sync fails`() = runTest {
        // Given
        val questionRepository = FakeQuestionRepository(
            initial = questions(2),
            syncResult = Result.failure(IllegalStateException("offline")),
        )
        val useCase = useCase(questionRepository, FakeAnswerRepository(), Random(1))

        // When
        val result = useCase()

        // Then
        assertEquals(1, questionRepository.syncCalls)
        assertEquals(2, result.getOrThrow().size)
    }

    @Test
    fun `fails when the answers cannot be read`() = runTest {
        // Given
        val answers = FakeAnswerRepository().apply { observeError = IllegalStateException("corrupt") }
        val useCase = useCase(FakeQuestionRepository(initial = questions(2)), answers, Random(1))

        // When
        val result = useCase()

        // Then
        assertEquals("corrupt", result.exceptionOrNull()?.message)
    }

    @Test
    fun `an empty catalog gives an empty quiz`() = runTest {
        val result = useCase(FakeQuestionRepository(), FakeAnswerRepository()).invoke()

        assertEquals(emptyList<QuizCard>(), result.getOrThrow())
    }
}
