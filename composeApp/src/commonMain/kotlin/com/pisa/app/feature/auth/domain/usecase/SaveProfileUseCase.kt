package com.pisa.app.feature.auth.domain.usecase

import com.pisa.app.feature.auth.domain.entity.DisplayName
import com.pisa.app.feature.auth.domain.entity.InvalidDisplayNameException
import com.pisa.app.feature.auth.domain.repository.ProfileRepository

/**
 * Saves the display name and the publishing default. The name is trimmed; a blank name removes it
 * (the user's answers then can't be seen by others). Fails with [InvalidDisplayNameException] if the
 * name is too short or too long.
 */
class SaveProfileUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(displayName: String, publishAnswersByDefault: Boolean): Result<Unit> {
        val name = DisplayName.normalize(displayName)
        if (name != null && !DisplayName.isValid(name)) return Result.failure(InvalidDisplayNameException())
        return repository.saveProfile(name, publishAnswersByDefault)
    }
}
