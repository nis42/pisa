package com.pisa.app.feature.question.data.mapper

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.PublishedAnswerDto
import com.pisa.app.feature.question.data.remote.AnswerPushDto
import com.pisa.app.feature.question.data.remote.AnswerRemoteDto
import com.pisa.app.feature.question.data.remote.PublishedAnswerRemoteDto
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.MyReport
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.entity.ReportReason
import kotlin.time.Instant

fun AnswerDto.toEntity(): Answer = Answer(
    questionNumber = questionNumber,
    text = text,
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis),
    isSynced = syncStatus == SyncStatus.SYNCED,
    status = status,
    rejectionReason = rejectionReason,
    publishedText = publishedText,
)

fun AnswerDto.toPushDto(userId: String): AnswerPushDto = AnswerPushDto(
    userId = userId,
    questionNumber = questionNumber,
    text = text,
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis).toString(),
    status = status.toRemote(),
)

/** A pulled answer is, by definition, in sync with the backend. */
fun AnswerRemoteDto.toDto(): AnswerDto = AnswerDto(
    questionNumber = questionNumber,
    text = text,
    updatedAtMillis = Instant.parse(updatedAt).toEpochMilliseconds(),
    syncStatus = SyncStatus.SYNCED,
    status = answerStatusFromRemote(status),
    rejectionReason = rejectionReason,
    publishedText = publishedText,
)

/** The backend's spelling of [AnswerStatus]. */
fun AnswerStatus.toRemote(): String = when (this) {
    AnswerStatus.PRIVATE -> "private"
    AnswerStatus.IN_REVIEW -> "in_review"
    AnswerStatus.REJECTED -> "rejected"
    AnswerStatus.PUBLISHED -> "published"
}

/** The backend's spelling of [ReportReason]. */
fun ReportReason.toRemote(): String = when (this) {
    ReportReason.INAPPROPRIATE -> "inappropriate"
    ReportReason.WRONG_OR_DANGEROUS -> "wrong_or_dangerous"
    ReportReason.SPAM -> "spam"
    ReportReason.OTHER -> "other"
}

/** Unknown values (a newer backend) count as [AnswerStatus.PRIVATE], the status that shows the least. */
fun answerStatusFromRemote(value: String): AnswerStatus =
    AnswerStatus.entries.firstOrNull { it.toRemote() == value } ?: AnswerStatus.PRIVATE

fun PublishedAnswerRemoteDto.toDto(questionNumber: Int): PublishedAnswerDto = PublishedAnswerDto(
    questionNumber = questionNumber,
    authorId = authorId,
    authorName = authorName,
    text = text,
    updatedAtMillis = Instant.parse(updatedAt).toEpochMilliseconds(),
    myReportReason = myReportReason?.let(::reportReasonFromRemote),
    myReportComment = myReportComment,
)

fun PublishedAnswerDto.toEntity(): PublishedAnswer = PublishedAnswer(
    questionNumber = questionNumber,
    authorId = authorId,
    authorName = authorName,
    text = text,
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis),
    myReport = myReportReason?.let { MyReport(reason = it, comment = myReportComment) },
)

/** Unknown reasons (a newer backend) count as [ReportReason.OTHER]: the answer is still marked as reported. */
fun reportReasonFromRemote(value: String): ReportReason =
    ReportReason.entries.firstOrNull { it.toRemote() == value } ?: ReportReason.OTHER
