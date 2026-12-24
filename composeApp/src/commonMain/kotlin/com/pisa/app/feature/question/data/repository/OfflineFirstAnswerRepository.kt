package com.pisa.app.feature.question.data.repository

import com.pisa.app.core.auth.SessionStore
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.core.util.AppLog
import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.AnswerLocalDataSource
import com.pisa.app.feature.question.data.local.PublishedAnswerCountDto
import com.pisa.app.feature.question.data.mapper.toDto
import com.pisa.app.feature.question.data.mapper.toEntity
import com.pisa.app.feature.question.data.mapper.toPushDto
import com.pisa.app.feature.question.data.mapper.toRemote
import com.pisa.app.feature.question.data.remote.AnswerRemoteDataSource
import com.pisa.app.feature.question.data.remote.AnswerReportRemoteDto
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Answers live in the local database, the single source of truth. Every save is stored as
 * [SyncStatus.PENDING] and then synced; a failed sync is not a failed save, the answer stays queued.
 *
 * Answers are stored per account: the app only shows and syncs those of the signed-in user. Answers written
 * while signed out are guest answers; the next account that syncs adopts them (newer wins per question).
 * Another account's answers on the same device stay stored, hidden, until that account signs in again.
 *
 * [sync] needs a signed-in user: signed out, answers just stay on the device and are pushed after the
 * next sign-in.
 *
 * Other users' published answers are cached per question and only pulled ([syncPublishedAnswers]).
 */
@Single
class OfflineFirstAnswerRepository(
    private val local: AnswerLocalDataSource,
    private val remote: AnswerRemoteDataSource,
    private val sessions: SessionStore,
    private val clock: Clock,
) : AnswerRepository {

    private val syncMutex = Mutex()

    /** Whose answers are shown: the signed-in user, or the guest. Token refreshes don't re-emit. */
    private val owners: Flow<String> =
        sessions.observe().map { it?.userId ?: AnswerDto.GUEST_OWNER }.distinctUntilChanged()

    private suspend fun currentOwner(): String = sessions.get()?.userId ?: AnswerDto.GUEST_OWNER

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAnswer(questionNumber: Int): Flow<Answer?> =
        owners.flatMapLatest { owner -> local.observeAnswer(owner, questionNumber) }.map { it?.toEntity() }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<Answer>> =
        owners.flatMapLatest { owner -> local.observeAnswers(owner, questionNumbers) }
            .map { answers -> answers.map { it.toEntity() } }

    override suspend fun saveAnswer(questionNumber: Int, text: String, publish: Boolean): Result<Unit> =
        suspendRunCatching {
            val owner = currentOwner()
            val current = local.get(owner, questionNumber)?.toEntity()
            val status = AnswerStatus.afterAuthorSave(current, text, publish)
            local.upsert(
                AnswerDto(
                    questionNumber = questionNumber,
                    text = text,
                    updatedAtMillis = clock.now().toEpochMilliseconds(),
                    syncStatus = SyncStatus.PENDING,
                    status = status,
                    // The reason belongs to the rejected version; any change by the author drops it.
                    rejectionReason = current?.rejectionReason?.takeIf { status == AnswerStatus.REJECTED },
                    // Like the backend: the approved version stays online during review, private takes it offline.
                    publishedText = current?.publishedText?.takeIf { status != AnswerStatus.PRIVATE },
                    ownerId = owner,
                ),
            )
            // Best effort and bounded, so saving offline or on a bad connection doesn't hang the caller.
            if (withTimeoutOrNull(SAVE_SYNC_TIMEOUT) { sync() } == null) {
                AppLog.warn(TAG, "sync after save took longer than $SAVE_SYNC_TIMEOUT, the answer stays pending")
            }
        }

    // The backend already leaves out the caller's own answer; filtering here too keeps it out when the
    // cache was pulled signed out or by another account.
    override fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswer>> =
        combine(local.observePublishedAnswers(questionNumber), sessions.observe()) { answers, session ->
            answers.filter { it.authorId != session?.userId }.map { it.toEntity() }
        }

    override suspend fun syncPublishedAnswers(questionNumber: Int): Result<Unit> = suspendRunCatching {
        val answers = remote.fetchPublished(questionNumber)
        local.replacePublishedAnswers(questionNumber, answers.map { it.toDto(questionNumber) })
        AppLog.info(TAG, "pulled ${answers.size} published answer(s) to question $questionNumber")
    }.onFailure { AppLog.warn(TAG, "pulling published answers to question $questionNumber failed", it) }

    override fun observePublishedAnswerCounts(): Flow<Map<Int, Int>> =
        local.observePublishedAnswerCounts().map { counts -> counts.associate { it.questionNumber to it.count } }

    override suspend fun syncPublishedAnswerCounts(): Result<Unit> = suspendRunCatching {
        val counts = remote.fetchPublishedCounts()
        local.replacePublishedAnswerCounts(counts.map { PublishedAnswerCountDto(it.questionNumber, it.answerCount) })
        AppLog.info(TAG, "pulled published answer counts of ${counts.size} question(s)")
    }.onFailure { AppLog.warn(TAG, "pulling published answer counts failed", it) }

    // Online only: a report has to reach moderators, so there is no point in queueing it.
    override suspend fun reportAnswer(
        questionNumber: Int,
        authorId: String,
        reason: ReportReason,
        comment: String?,
    ): Result<Unit> = suspendRunCatching {
        val trimmedComment = comment?.trim()?.ifEmpty { null }
        remote.report(
            AnswerReportRemoteDto(
                authorId = authorId,
                questionNumber = questionNumber,
                reason = reason.toRemote(),
                comment = trimmedComment,
            ),
        )
        // Stays visible, marked with the report; the backend returns the same mark on the next pull.
        local.markPublishedAnswerReported(questionNumber, authorId, reason, trimmedComment)
        AppLog.info(TAG, "reported the answer of $authorId to question $questionNumber")
    }.onFailure { AppLog.warn(TAG, "reporting an answer to question $questionNumber failed", it) }

    override suspend fun sync(): Result<Unit> = suspendRunCatching {
        val userId = sessions.get()?.userId
        if (userId == null) {
            AppLog.info(TAG, "sync skipped: no signed-in user")
            return@suspendRunCatching
        }
        syncMutex.withLock {
            local.adoptGuestAnswers(userId)
            pushPending(userId)
            pullRemote(userId)
        }
    }.onFailure { AppLog.warn(TAG, "sync failed, pending answers stay pending", it) }

    // Only the user id matters: refreshed tokens re-emit the session but must not trigger another sync.
    override fun syncWhenSignedIn(): Flow<Result<Unit>> =
        sessions.observe()
            .map { it?.userId }
            .distinctUntilChanged()
            .filterNotNull()
            .map { sync() }

    private suspend fun pushPending(userId: String) {
        val pending = local.getPending(userId)
        if (pending.isEmpty()) return
        AppLog.info(TAG, "pushing ${pending.size} pending answer(s)")
        remote.push(pending.map { it.toPushDto(userId) })
        pending.forEach { local.markSynced(it) }
    }

    private suspend fun pullRemote(userId: String) {
        val answers = buildList {
            var offset = 0
            do {
                val page = remote.fetch(offset = offset, limit = REMOTE_PAGE_SIZE)
                addAll(page)
                offset += page.size
            } while (page.size == REMOTE_PAGE_SIZE)
        }
        local.upsertSyncedIfNotPending(userId, answers.map { it.toDto() })
        AppLog.info(TAG, "pulled ${answers.size} answer(s)")
    }

    companion object {
        private const val TAG = "AnswerSync"

        val SAVE_SYNC_TIMEOUT: Duration = 5.seconds

        /** Rows per request to the backend, below PostgREST's default limit of 1000. */
        const val REMOTE_PAGE_SIZE: Int = 500
    }
}
