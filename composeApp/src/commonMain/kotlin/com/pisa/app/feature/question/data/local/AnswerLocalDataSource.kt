package com.pisa.app.feature.question.data.local

import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

/** Local (Room) access for answers, the single source of truth the UI observes. */
interface AnswerLocalDataSource {
    fun observeAnswer(questionNumber: Int): Flow<AnswerDto?>

    fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>>

    suspend fun upsert(answer: AnswerDto)
}

@Single
class RoomAnswerLocalDataSource(
    private val dao: AnswerDao,
) : AnswerLocalDataSource {
    override fun observeAnswer(questionNumber: Int): Flow<AnswerDto?> = dao.observe(questionNumber)
    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>> = dao.observeAll(questionNumbers)
    override suspend fun upsert(answer: AnswerDto) = dao.upsert(answer)
}
