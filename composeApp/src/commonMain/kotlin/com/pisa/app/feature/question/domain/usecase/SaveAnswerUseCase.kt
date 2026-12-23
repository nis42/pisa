package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.auth.domain.repository.ProfileRepository
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.flow.first

/**
 * Notes the user's answer to a question.
 *
 * With [publish] `true` the answer is submitted for publication (it goes to review, or keeps an earlier review
 * result if the text is unchanged), which needs a display name and fails with [DisplayNameRequiredException]
 * otherwise. With `false` it is private. With `null` (screens without a publish switch, like the quiz) the
 * current choice is kept; a new answer then follows the user's default if they can publish.
 */
class SaveAnswerUseCase(
    private val repository: AnswerRepository,
    private val profiles: ProfileRepository,
) {
    suspend operator fun invoke(questionNumber: Int, text: String, publish: Boolean? = null): Result<Unit> {
        val profile = profiles.observeProfile().first()
        val canPublish = profile?.canPublish == true
        val publishNow = publish
            ?: repository.observeAnswer(questionNumber).first()?.status?.isSubmitted
            ?: (canPublish && profile?.publishAnswersByDefault == true)
        if (publishNow && !canPublish) return Result.failure(DisplayNameRequiredException())
        return repository.saveAnswer(questionNumber, text, publishNow)
    }
}

/** Publishing needs a signed-in user with a display name. */
class DisplayNameRequiredException : IllegalStateException("publishing an answer needs a display name")
