package com.pisa.app.feature.auth.data.mapper

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.auth.data.local.ProfileDto
import com.pisa.app.feature.auth.data.remote.ProfileRemoteDto
import com.pisa.app.feature.auth.domain.entity.Profile
import kotlin.time.Instant

fun ProfileDto.toEntity(): Profile = Profile(
    displayName = displayName,
    publishAnswersByDefault = publishAnswersByDefault,
    isSynced = syncStatus == SyncStatus.SYNCED,
)

fun ProfileDto.toRemoteDto(): ProfileRemoteDto = ProfileRemoteDto(
    userId = userId,
    displayName = displayName,
    publishAnswersByDefault = publishAnswersByDefault,
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis).toString(),
)

/** A pulled profile is, by definition, in sync with the backend. */
fun ProfileRemoteDto.toDto(): ProfileDto = ProfileDto(
    userId = userId,
    displayName = displayName,
    publishAnswersByDefault = publishAnswersByDefault,
    updatedAtMillis = Instant.parse(updatedAt).toEpochMilliseconds(),
    syncStatus = SyncStatus.SYNCED,
)
