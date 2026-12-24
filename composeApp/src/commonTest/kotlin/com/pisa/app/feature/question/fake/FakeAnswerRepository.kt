package com.pisa.app.feature.question.fake

import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.MyReport
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

class FakeAnswerRepository(
    initial: List<Answer> = emptyList(),
    var saveResult: Result<Unit> = Result.success(Unit),
) : AnswerRepository {
    val answers = MutableStateFlow(initial.associateBy { it.questionNumber })

    /** Every [saveAnswer] call: question number and text. */
    val saved = mutableListOf<Pair<Int, String>>()

    /** The `publish` argument of every [saveAnswer] call, in call order. */
    val savedPublish = mutableListOf<Boolean>()

    /** When set, [saveAnswer] suspends until it completes, so tests can observe the in-flight state. */
    var saveGate: CompletableDeferred<Unit>? = null

    /** When set, [observeAnswer] fails with it, like a database that can't be read. */
    var observeError: Throwable? = null

    override fun observeAnswer(questionNumber: Int): Flow<Answer?> = answers.map {
        observeError?.let { error -> throw error }
        it[questionNumber]
    }

    /** How often [observeAnswers] was called, so tests can check answers are loaded in one go. */
    var observeAnswersCalls = 0

    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<Answer>> {
        observeAnswersCalls++
        return answers.map { all ->
            observeError?.let { error -> throw error }
            questionNumbers.mapNotNull { all[it] }
        }
    }

    var syncResult: Result<Unit> = Result.success(Unit)
    var syncCalls: Int = 0
        private set

    override suspend fun sync(): Result<Unit> {
        syncCalls++
        return syncResult
    }

    /** Tests emit the results of "sync when signed in" here. */
    val signedInSyncResults = MutableSharedFlow<Result<Unit>>()

    override fun syncWhenSignedIn(): Flow<Result<Unit>> = signedInSyncResults

    /**
     * Like the real repository: a successful save is stored locally as not yet synced, with the status from
     * [AnswerStatus.afterAuthorSave]; the rejection reason only stays while the answer stays rejected.
     */
    override suspend fun saveAnswer(questionNumber: Int, text: String, publish: Boolean): Result<Unit> {
        saved += questionNumber to text
        savedPublish += publish
        saveGate?.await()
        if (saveResult.isSuccess) {
            val current = answers.value[questionNumber]
            val status = AnswerStatus.afterAuthorSave(current, text, publish)
            val answer = Answer(
                questionNumber,
                text,
                updatedAt = Instant.fromEpochMilliseconds(0),
                isSynced = false,
                status = status,
                rejectionReason = current?.rejectionReason?.takeIf { status == AnswerStatus.REJECTED },
            )
            answers.value = answers.value + (questionNumber to answer)
        }
        return saveResult
    }

    /** Other users' published answers by question number; tests set them directly. */
    val publishedAnswers = MutableStateFlow<Map<Int, List<PublishedAnswer>>>(emptyMap())

    /** When set, [observePublishedAnswers] fails with it. */
    var observePublishedError: Throwable? = null

    override fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswer>> =
        publishedAnswers.map {
            observePublishedError?.let { error -> throw error }
            it[questionNumber].orEmpty()
        }

    var syncPublishedResult: Result<Unit> = Result.success(Unit)

    /** The question numbers of every [syncPublishedAnswers] call, in call order. */
    val syncedPublished = mutableListOf<Int>()

    /** When set, [syncPublishedAnswers] suspends until it completes. */
    var syncPublishedGate: CompletableDeferred<Unit>? = null

    override suspend fun syncPublishedAnswers(questionNumber: Int): Result<Unit> {
        syncedPublished += questionNumber
        syncPublishedGate?.await()
        return syncPublishedResult
    }

    /** Published answer counts by question number; tests set them directly. */
    val publishedAnswerCounts = MutableStateFlow<Map<Int, Int>>(emptyMap())

    override fun observePublishedAnswerCounts(): Flow<Map<Int, Int>> = publishedAnswerCounts

    var syncPublishedCountsResult: Result<Unit> = Result.success(Unit)
    var syncPublishedCountsCalls: Int = 0
        private set

    override suspend fun syncPublishedAnswerCounts(): Result<Unit> {
        syncPublishedCountsCalls++
        return syncPublishedCountsResult
    }

    /** Every [reportAnswer] call: question number, author and reason (the comment is in [reportComments]). */
    val reports = mutableListOf<Triple<Int, String, ReportReason>>()

    /** The comment of every [reportAnswer] call, in call order. */
    val reportComments = mutableListOf<String?>()

    var reportResult: Result<Unit> = Result.success(Unit)

    /**
     * Like the real repository: a successful report marks the answer in [publishedAnswers] with the user's report
     * (blank comment = none); an answer reported before keeps its first report.
     */
    override suspend fun reportAnswer(
        questionNumber: Int,
        authorId: String,
        reason: ReportReason,
        comment: String?,
    ): Result<Unit> {
        reports += Triple(questionNumber, authorId, reason)
        reportComments += comment
        if (reportResult.isSuccess) {
            val report = MyReport(reason, comment?.trim()?.ifEmpty { null })
            val marked = publishedAnswers.value[questionNumber].orEmpty().map {
                if (it.authorId == authorId && it.myReport == null) it.copy(myReport = report) else it
            }
            publishedAnswers.value = publishedAnswers.value + (questionNumber to marked)
        }
        return reportResult
    }
}
