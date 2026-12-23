package com.pisa.app.feature.auth.domain.usecase

import com.pisa.app.feature.auth.domain.entity.Profile
import com.pisa.app.feature.auth.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow

/** The signed-in user's profile, or `null` while signed out. */
class ObserveProfileUseCase(private val repository: ProfileRepository) {
    operator fun invoke(): Flow<Profile?> = repository.observeProfile()
}
