package com.pisa.app.feature.question.fake

import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.AnswerLocalDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Mirrors the DAO: one row per question number, upsert replaces it. */
class FakeAnswerLocalDataSource(
    initial: List<AnswerDto> = emptyList(),
) : AnswerLocalDataSource {
    val answers = MutableStateFlow(initial.associateBy { it.questionNumber })

    /** When set, [upsert] throws it, e.g. to simulate a failing database write. */
    var upsertError: Exception? = null

    override fun observeAnswer(questionNumber: Int): Flow<AnswerDto?> = answers.map { it[questionNumber] }

    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>> =
        answers.map { all -> questionNumbers.mapNotNull { all[it] } }

    override suspend fun upsert(answer: AnswerDto) {
        upsertError?.let { throw it }
        answers.value = answers.value + (answer.questionNumber to answer)
    }
}
