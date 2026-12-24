package com.pisa.app.feature.auth.domain.entity

/**
 * Settings of the signed-in user that other features rely on.
 *
 * [displayName] is public: it is shown on the user's published answers, which therefore need one.
 * [publishAnswersByDefault] is private: the initial "publish" choice for a new answer.
 * [isSynced] is false while the latest change has not reached the backend yet.
 */
data class Profile(
    val displayName: String?,
    val publishAnswersByDefault: Boolean,
    val isSynced: Boolean,
) {
    /** Answers can only be published under a name. */
    val canPublish: Boolean get() = displayName != null

    companion object {
        /** A signed-in user who never changed their profile. */
        val Empty: Profile = Profile(displayName = null, publishAnswersByDefault = false, isSynced = true)
    }
}

/** Rules for [Profile.displayName], shared by validation in the app and the check in the backend. */
object DisplayName {
    const val MIN_LENGTH: Int = 2
    const val MAX_LENGTH: Int = 40

    /** The name as stored: trimmed, or `null` if blank (no name). */
    fun normalize(input: String): String? = input.trim().ifEmpty { null }

    /** Whether a normalized, non-null name is acceptable. */
    fun isValid(name: String): Boolean = name.length in MIN_LENGTH..MAX_LENGTH
}

/** Another user already has this display name (names are unique, ignoring case and surrounding spaces). */
class DisplayNameTakenException : IllegalStateException("display name is already taken")

/** Changing the display name needs a connection: its uniqueness is checked by the backend. */
class DisplayNameNeedsConnectionException(cause: Throwable) :
    IllegalStateException("changing the display name needs a connection", cause)

/** The display name is too short or too long (see [DisplayName]). */
class InvalidDisplayNameException :
    IllegalArgumentException("display name must be ${DisplayName.MIN_LENGTH}-${DisplayName.MAX_LENGTH} characters")
