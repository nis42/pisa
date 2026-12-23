package com.pisa.app.feature.question.domain.entity

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class AnswerTest {

    private fun answer(status: AnswerStatus, publishedText: String?) = Answer(
        questionNumber = 1,
        text = "Neu",
        updatedAt = Instant.fromEpochMilliseconds(0),
        isSynced = true,
        status = status,
        publishedText = publishedText,
    )

    @Test
    fun `a revision in review or rejected has an older published version when one is online`() {
        assertTrue(answer(AnswerStatus.IN_REVIEW, publishedText = "Alt").hasOlderPublishedVersion)
        assertTrue(answer(AnswerStatus.REJECTED, publishedText = "Alt").hasOlderPublishedVersion)
    }

    @Test
    fun `a published answer is itself the online version`() {
        assertFalse(answer(AnswerStatus.PUBLISHED, publishedText = "Neu").hasOlderPublishedVersion)
    }

    @Test
    fun `without a published version there is no older one`() {
        assertFalse(answer(AnswerStatus.IN_REVIEW, publishedText = null).hasOlderPublishedVersion)
        assertFalse(answer(AnswerStatus.PRIVATE, publishedText = null).hasOlderPublishedVersion)
    }
}
