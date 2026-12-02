package com.pisa.app.feature.question.data.repository

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.AnswerLocalDataSource
import com.pisa.app.feature.question.data.mapper.toEntity
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * Answers live in the local database, the single source of truth. Every save is stored as
 * [SyncStatus.PENDING]; once a backend exists, a `sync()` pushes pending answers and then pulls
 * (see the offline-first rules in `architecture.md`).
 */
@Single
class OfflineFirstAnswerRepository(
    private val local: AnswerLocalDataSource,
    private val clock: Clock,
) : AnswerRepository {

    override fun observeAnswer(questionNumber: Int): Flow<Answer?> =
        local.observeAnswer(questionNumber).map { it?.toEntity() }

    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<Answer>> =
        local.observeAnswers(questionNumbers).map { answers -> answers.map { it.toEntity() } }

    override suspend fun saveAnswer(questionNumber: Int, text: String): Result<Unit> = suspendRunCatching {
        local.upsert(
            AnswerDto(
                questionNumber = questionNumber,
                text = text,
                updatedAtMillis = clock.now().toEpochMilliseconds(),
                syncStatus = SyncStatus.PENDING,
            ),
        )
    }
}
