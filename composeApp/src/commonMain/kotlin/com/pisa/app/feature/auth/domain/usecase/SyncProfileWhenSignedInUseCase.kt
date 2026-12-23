package com.pisa.app.feature.auth.domain.usecase

import com.pisa.app.feature.auth.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow

/** Keeps the profile in sync whenever someone signs in; see [ProfileRepository.syncWhenSignedIn]. */
class SyncProfileWhenSignedInUseCase(private val repository: ProfileRepository) {
    operator fun invoke(): Flow<Result<Unit>> = repository.syncWhenSignedIn()
}
