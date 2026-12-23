package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.flow.Flow

/** Keeps the user's answers in sync with the backend from the moment they sign in; collect it app-wide. */
class SyncAnswersWhenSignedInUseCase(
    private val repository: AnswerRepository,
) {
    operator fun invoke(): Flow<Result<Unit>> = repository.syncWhenSignedIn()
}
