package com.pisa.app.feature.question.data.mapper

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.remote.AnswerRemoteDto
import com.pisa.app.feature.question.domain.entity.Answer
import kotlin.time.Instant

fun AnswerDto.toEntity(): Answer = Answer(
    questionNumber = questionNumber,
    text = text,
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis),
    isSynced = syncStatus == SyncStatus.SYNCED,
)

fun AnswerDto.toRemoteDto(userId: String): AnswerRemoteDto = AnswerRemoteDto(
    userId = userId,
    questionNumber = questionNumber,
    text = text,
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis).toString(),
)

/** A pulled answer is, by definition, in sync with the backend. */
fun AnswerRemoteDto.toDto(): AnswerDto = AnswerDto(
    questionNumber = questionNumber,
    text = text,
    updatedAtMillis = Instant.parse(updatedAt).toEpochMilliseconds(),
    syncStatus = SyncStatus.SYNCED,
)
