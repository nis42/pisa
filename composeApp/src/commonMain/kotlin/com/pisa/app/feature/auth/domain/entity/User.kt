package com.pisa.app.feature.auth.domain.entity

/** The signed-in user. */
data class User(
    val id: String,
    val email: String?,
    val role: UserRole = UserRole.USER,
)

/** What the user may do beyond their own answers. The backend enforces it; the app only adapts what it shows. */
enum class UserRole {
    USER,

    /** Reviews answers and handles reports. */
    MODERATOR,

    /** Everything a moderator can, plus administration. */
    ADMIN,
    ;

    val canModerate: Boolean get() = this != USER

    companion object {
        /** The role from the token's `app_metadata.role`; unknown or missing means [USER]. */
        fun fromClaim(value: String?): UserRole = when (value) {
            "moderator" -> MODERATOR
            "admin" -> ADMIN
            else -> USER
        }
    }
}
