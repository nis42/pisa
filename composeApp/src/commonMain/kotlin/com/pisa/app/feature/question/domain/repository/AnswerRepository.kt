package com.pisa.app.feature.question.domain.repository

import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.entity.ReportReason
import kotlinx.coroutines.flow.Flow

/** Domain contract for the user's answers and other users' published answers; implemented in the data layer. */
interface AnswerRepository {
    /** Emits the stored answer to the question with [questionNumber], or `null` if there is none yet. */
    fun observeAnswer(questionNumber: Int): Flow<Answer?>

    /** Emits the stored answers to [questionNumbers] in one query; questions without an answer are left out. */
    fun observeAnswers(questionNumbers: List<Int>): Flow<List<Answer>>

    /**
     * Stores [text] as the answer to the question with [questionNumber]. [publish] is the author's choice:
     * the new status follows [AnswerStatus.afterAuthorSave][com.pisa.app.feature.question.domain.entity.AnswerStatus.Companion.afterAuthorSave]
     * (private, or kept / back to review). Saved locally first and marked for sync; a failure means the local
     * save failed, not that the sync failed.
     */
    suspend fun saveAnswer(questionNumber: Int, text: String, publish: Boolean): Result<Unit>

    /**
     * Pushes answers that are not synced yet and pulls the user's answers from the backend. Does nothing
     * (successfully) while no user is signed in. A failure leaves the local answers untouched.
     */
    suspend fun sync(): Result<Unit>

    /**
     * Runs [sync] whenever a user signs in, including at collection start if one already is, and emits
     * each result. Never completes; collect it for as long as answers should be kept in sync.
     */
    fun syncWhenSignedIn(): Flow<Result<Unit>>

    /**
     * Emits other users' published answers to the question as last pulled, newest first. The signed-in
     * user's own answer is never part of it.
     */
    fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswer>>

    /** Pulls the published answers to the question; on failure the cached ones stay as they are. */
    suspend fun syncPublishedAnswers(questionNumber: Int): Result<Unit>

    /** Emits how many published answers each question has (by question number), as last pulled. */
    fun observePublishedAnswerCounts(): Flow<Map<Int, Int>>

    /** Pulls the published answer counts of all questions; on failure the cached ones stay as they are. */
    suspend fun syncPublishedAnswerCounts(): Result<Unit>

    /**
     * Reports the published answer of [authorId] to the question (needs a connection and a signed-in user); it
     * stays visible to this user, marked with the report ([PublishedAnswer.myReport]). Fails with [ReportLimitReachedException][com.pisa.app.feature.question.domain.entity.ReportLimitReachedException]
     * after too many reports today.
     */
    suspend fun reportAnswer(questionNumber: Int, authorId: String, reason: ReportReason, comment: String?): Result<Unit>
}
