package com.pisa.app.feature.question.data.mapper

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.domain.entity.Answer
import kotlin.time.Instant

fun AnswerDto.toEntity(): Answer = Answer(
    questionNumber = questionNumber,
    text = text,
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis),
    isSynced = syncStatus == SyncStatus.SYNCED,
)
