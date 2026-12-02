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
     * for sync; a failure means the local save failed.
     */
    suspend fun saveAnswer(questionNumber: Int, text: String): Result<Unit>
}
