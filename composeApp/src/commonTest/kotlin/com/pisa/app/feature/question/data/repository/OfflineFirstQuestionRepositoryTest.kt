package com.pisa.app.feature.question.data.repository

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.pisa.app.feature.question.data.bundled.QuestionCatalogJson
import com.pisa.app.feature.question.data.bundled.QuestionJson
import com.pisa.app.feature.question.data.local.QuestionDto
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.entity.QuestionSearchQuery
import com.pisa.app.feature.question.fake.FakeQuestionBundledDataSource
import com.pisa.app.feature.question.fake.FakeQuestionLocalDataSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OfflineFirstQuestionRepositoryTest {

    private val local = FakeQuestionLocalDataSource()
    private val bundled = FakeQuestionBundledDataSource(
        catalog = QuestionCatalogJson(
            version = 2,
            questions = listOf(QuestionJson(number = 1, text = "Erste Frage", points = 3)),
        ),
    )
    private val repository = OfflineFirstQuestionRepository(local, bundled)

    @Test
    fun `observeQuestions maps local rows to domain questions`() = runTest {
        // Given
        local.questions.value = listOf(QuestionDto(number = 1, text = "Erste Frage", points = 3))

        // When / Then
        repository.observeQuestions().test {
            assertEquals(listOf(Question(number = 1, text = "Erste Frage", points = 3)), awaitItem())
        }
    }

    @Test
    fun `observeQuestion emits the question with the number or null`() = runTest {
        // Given
        local.questions.value = listOf(QuestionDto(number = 1, text = "Erste Frage", points = 3))

        // When / Then
        repository.observeQuestion(1).test {
            assertEquals(Question(number = 1, text = "Erste Frage", points = 3), awaitItem())
        }
        repository.observeQuestion(2).test {
            assertEquals(null, awaitItem())
        }
    }

    @Test
    fun `observeQuestions re-emits when local data changes`() = runTest {
        repository.observeQuestions().test {
            assertEquals(emptyList(), awaitItem())

            // When
            local.questions.value = listOf(QuestionDto(number = 1, text = "Neu", points = 2))

            // Then
            assertEquals(listOf(Question(number = 1, text = "Neu", points = 2)), awaitItem())
        }
    }

    @Test
    fun `observePagedQuestions pages local rows as domain questions ordered by number`() = runTest {
        // Given
        local.questions.value = listOf(
            QuestionDto(number = 2, text = "Zweite Frage", points = 5),
            QuestionDto(number = 1, text = "Erste Frage", points = 3),
        )

        // When
        val snapshot = repository.observePagedQuestions().asSnapshot()

        // Then
        assertEquals(
            listOf(
                Question(number = 1, text = "Erste Frage", points = 3),
                Question(number = 2, text = "Zweite Frage", points = 5),
            ),
            snapshot,
        )
    }

    @Test
    fun `observePagedQuestions passes the trimmed search query to the local source`() = runTest {
        // Given
        local.questions.value = listOf(
            QuestionDto(number = 12, text = "Zwölfte Frage", points = 2),
            QuestionDto(number = 3, text = "Dritte Frage", points = 1),
        )

        // When
        val snapshot = repository.observePagedQuestions(QuestionSearchQuery(" 12 ")).asSnapshot()

        // Then
        assertEquals(listOf("12"), local.pagingQueries)
        assertEquals(listOf(Question(number = 12, text = "Zwölfte Frage", points = 2)), snapshot)
    }

    @Test
    fun `sync imports the bundled catalog when nothing is imported yet`() = runTest {
        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(QuestionDto(number = 1, text = "Erste Frage", points = 3)), local.questions.value)
        assertEquals(2, local.catalogVersion)
    }

    @Test
    fun `sync skips the import when the catalog version is unchanged`() = runTest {
        // Given
        local.catalogVersion = 2

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(0, local.replaceCalls)
    }

    @Test
    fun `sync re-imports when the bundled catalog has a new version`() = runTest {
        // Given
        local.catalogVersion = 1
        local.questions.value = listOf(QuestionDto(number = 1, text = "Alt", points = 1))

        // When
        repository.sync()

        // Then
        assertEquals(listOf(QuestionDto(number = 1, text = "Erste Frage", points = 3)), local.questions.value)
        assertEquals(2, local.catalogVersion)
    }

    @Test
    fun `sync failure keeps the stored questions`() = runTest {
        // Given
        val stored = listOf(QuestionDto(number = 1, text = "Alt", points = 1))
        local.questions.value = stored
        bundled.error = IllegalStateException("corrupt resource")

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isFailure)
        assertEquals(stored, local.questions.value)
    }
}
