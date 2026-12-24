package com.pisa.app.feature.question.fake

import com.pisa.app.feature.question.data.remote.AnswerPushDto
import com.pisa.app.feature.question.data.remote.AnswerRemoteDataSource
import com.pisa.app.feature.question.data.remote.AnswerRemoteDto
import com.pisa.app.feature.question.data.remote.AnswerReportRemoteDto
import com.pisa.app.feature.question.data.remote.PublishedAnswerCountRemoteDto
import com.pisa.app.feature.question.data.remote.PublishedAnswerRemoteDto

/**
 * Mirrors the backend table: one row per question for the user, a push keeps the newer `updated_at`
 * (like the `answers_keep_newest` trigger) and clears the rejection reason, which only reviewers set. Like
 * `answers_review_rules`, it keeps the published version on author pushes and drops it for `private`.
 * [publishedRows] is what `published_answers` returns, [publishedCounts] what `published_answer_counts` returns.
 */
class FakeAnswerRemoteDataSource(
    initial: List<AnswerRemoteDto> = emptyList(),
) : AnswerRemoteDataSource {
    val rows: MutableMap<Int, AnswerRemoteDto> = initial.associateBy { it.questionNumber }.toMutableMap()

    /** Other users' published answers by question number, returned as stored. */
    val publishedRows: MutableMap<Int, List<PublishedAnswerRemoteDto>> = mutableMapOf()

    /** Published answer counts of all questions, returned as stored. */
    val publishedCounts: MutableList<PublishedAnswerCountRemoteDto> = mutableListOf()

    /** When set, every call throws it, like an unreachable backend. */
    var error: Exception? = null

    /** Every pushed batch, in call order. */
    val pushes: MutableList<List<AnswerPushDto>> = mutableListOf()

    override suspend fun push(answers: List<AnswerPushDto>) {
        error?.let { throw it }
        pushes += answers
        for (answer in answers) {
            val existing = rows[answer.questionNumber]
            if (existing == null || answer.updatedAt > existing.updatedAt) {
                rows[answer.questionNumber] = AnswerRemoteDto(
                    userId = answer.userId,
                    questionNumber = answer.questionNumber,
                    text = answer.text,
                    updatedAt = answer.updatedAt,
                    status = answer.status,
                    publishedText = existing?.publishedText?.takeIf { answer.status != "private" },
                )
            }
        }
    }

    override suspend fun fetch(offset: Int, limit: Int): List<AnswerRemoteDto> {
        error?.let { throw it }
        return rows.values.sortedBy { it.questionNumber }.drop(offset).take(limit)
    }

    override suspend fun fetchPublished(questionNumber: Int): List<PublishedAnswerRemoteDto> {
        error?.let { throw it }
        return publishedRows[questionNumber].orEmpty()
    }

    override suspend fun fetchPublishedCounts(): List<PublishedAnswerCountRemoteDto> {
        error?.let { throw it }
        return publishedCounts.toList()
    }

    /** Every accepted report, in call order. */
    val reports: MutableList<AnswerReportRemoteDto> = mutableListOf()

    /** When set, [report] throws it (e.g. a reached report limit); [error] also applies. */
    var reportError: Exception? = null

    override suspend fun report(report: AnswerReportRemoteDto) {
        error?.let { throw it }
        reportError?.let { throw it }
        reports += report
    }
}
