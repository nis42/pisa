package com.pisa.app.feature.auth.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.pisa.app.core.sync.SyncStatus

/**
 * Room row for the profile of the user with [userId]. Keyed by user, so signing in with another account
 * on the same device doesn't mix up names. [updatedAtMillis] decides conflicts (last write wins).
 */
@Entity(tableName = "profile")
data class ProfileDto(
    @PrimaryKey val userId: String,
    val displayName: String?,
    val publishAnswersByDefault: Boolean,
    val updatedAtMillis: Long,
    val syncStatus: SyncStatus,
)
