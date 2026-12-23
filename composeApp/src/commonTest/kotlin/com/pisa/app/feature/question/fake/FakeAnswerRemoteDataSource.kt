package com.pisa.app.feature.question.fake

import com.pisa.app.feature.question.data.remote.AnswerRemoteDataSource
import com.pisa.app.feature.question.data.remote.AnswerRemoteDto

/**
 * Mirrors the backend table: one row per question for the user, a push keeps the newer `updated_at`
 * (like the `answers_keep_newest` trigger).
 */
class FakeAnswerRemoteDataSource(
    initial: List<AnswerRemoteDto> = emptyList(),
) : AnswerRemoteDataSource {
    val rows: MutableMap<Int, AnswerRemoteDto> = initial.associateBy { it.questionNumber }.toMutableMap()

    /** When set, [push] and [fetch] throw it, like an unreachable backend. */
    var error: Exception? = null

    /** Every pushed batch, in call order. */
    val pushes: MutableList<List<AnswerRemoteDto>> = mutableListOf()

    override suspend fun push(answers: List<AnswerRemoteDto>) {
        error?.let { throw it }
        pushes += answers
        for (answer in answers) {
            val existing = rows[answer.questionNumber]
            if (existing == null || answer.updatedAt > existing.updatedAt) rows[answer.questionNumber] = answer
        }
    }

    override suspend fun fetch(offset: Int, limit: Int): List<AnswerRemoteDto> {
        error?.let { throw it }
        return rows.values.sortedBy { it.questionNumber }.drop(offset).take(limit)
    }
}
