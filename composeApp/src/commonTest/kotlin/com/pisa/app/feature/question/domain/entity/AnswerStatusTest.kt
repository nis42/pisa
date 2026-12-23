package com.pisa.app.feature.question.domain.entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class AnswerStatusTest {

    private fun answer(text: String, status: AnswerStatus) =
        Answer(1, text, Instant.fromEpochMilliseconds(0), isSynced = true, status = status)

    @Test
    fun `only private answers are not submitted`() {
        assertFalse(AnswerStatus.PRIVATE.isSubmitted)
        assertTrue(AnswerStatus.IN_REVIEW.isSubmitted)
        assertTrue(AnswerStatus.REJECTED.isSubmitted)
        assertTrue(AnswerStatus.PUBLISHED.isSubmitted)
    }

    @Test
    fun `saving without publish makes any answer private`() {
        AnswerStatus.entries.forEach { status ->
            assertEquals(AnswerStatus.PRIVATE, AnswerStatus.afterAuthorSave(answer("Text", status), "Text", publish = false))
        }
        assertEquals(AnswerStatus.PRIVATE, AnswerStatus.afterAuthorSave(null, "Text", publish = false))
    }

    @Test
    fun `publishing a new answer sends it to review`() {
        assertEquals(AnswerStatus.IN_REVIEW, AnswerStatus.afterAuthorSave(null, "Text", publish = true))
    }

    @Test
    fun `publishing a private answer sends it to review even with unchanged text`() {
        assertEquals(
            AnswerStatus.IN_REVIEW,
            AnswerStatus.afterAuthorSave(answer("Text", AnswerStatus.PRIVATE), "Text", publish = true),
        )
    }

    @Test
    fun `unchanged text keeps the review result`() {
        listOf(AnswerStatus.IN_REVIEW, AnswerStatus.REJECTED, AnswerStatus.PUBLISHED).forEach { status ->
            assertEquals(status, AnswerStatus.afterAuthorSave(answer("Text", status), "Text", publish = true))
        }
    }

    @Test
    fun `changed text goes back to review`() {
        listOf(AnswerStatus.IN_REVIEW, AnswerStatus.REJECTED, AnswerStatus.PUBLISHED).forEach { status ->
            assertEquals(
                AnswerStatus.IN_REVIEW,
                AnswerStatus.afterAuthorSave(answer("Alt", status), "Neu", publish = true),
            )
        }
    }
}
