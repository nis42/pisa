package com.pisa.app.feature.question.data.bundled

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Validates the real `files/questions.json` shipped with the app, so editing mistakes fail the build. */
class BundledQuestionCatalogTest {

    @Test
    fun `bundled catalog is valid`() = runTest {
        // When
        val catalog = ResourceQuestionBundledDataSource().load()

        // Then
        val numbers = catalog.questions.map { it.number }
        assertTrue(catalog.version > 0, "version must be positive")
        assertTrue(catalog.questions.isNotEmpty(), "catalog must contain questions")
        assertEquals(numbers.size, numbers.toSet().size, "duplicate question numbers: ${numbers.groupBy { it }.filterValues { it.size > 1 }.keys}")
        catalog.questions.forEach { question ->
            assertTrue(question.text.isNotBlank(), "question ${question.number} has no text")
            assertTrue(question.points > 0, "question ${question.number} must be worth points")
        }
    }
}
