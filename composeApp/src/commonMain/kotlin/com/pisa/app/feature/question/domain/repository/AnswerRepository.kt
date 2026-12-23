package com.pisa.app.feature.question.domain.repository

import com.pisa.app.feature.question.domain.entity.Answer
import kotlinx.coroutines.flow.Flow

/** Domain contract for the user's answers; implemented in the data layer. */
interface AnswerRepository {
    /** Emits the stored answer to the question with [questionNumber], or `null` if there is none yet. */
    fun observeAnswer(questionNumber: Int): Flow<Answer?>

    /** Emits the stored answers to [questionNumbers] in one query; questions without an answer are left out. */
    fun observeAnswers(questionNumbers: List<Int>): Flow<List<Answer>>

    /**
     * Stores [text] as the answer to the question with [questionNumber]. Saved locally first and marked
     * for sync; a failure means the local save failed, not that the sync failed.
     */
    suspend fun saveAnswer(questionNumber: Int, text: String): Result<Unit>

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
}
