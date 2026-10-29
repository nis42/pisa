package com.pisa.app.feature.greeting.data.repository

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.greeting.data.local.GreetingEntity
import com.pisa.app.feature.greeting.data.local.GreetingLocalDataSource
import com.pisa.app.feature.greeting.data.mapper.toDomain
import com.pisa.app.feature.greeting.data.mapper.toDto
import com.pisa.app.feature.greeting.data.mapper.toEntity
import com.pisa.app.feature.greeting.data.remote.GreetingRemoteDataSource
import com.pisa.app.feature.greeting.domain.model.Greeting
import com.pisa.app.feature.greeting.domain.repository.GreetingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Offline-first: reads always come from the local database; writes go to the database first
 * (marked [SyncStatus.PENDING]) and are pushed to the backend by [sync].
 */
class OfflineFirstGreetingRepository(
    private val local: GreetingLocalDataSource,
    private val remote: GreetingRemoteDataSource,
) : GreetingRepository {

    override fun observeGreeting(): Flow<Greeting?> =
        local.observeGreeting().map { it?.toDomain() }

    override suspend fun updateGreeting(message: String): Result<Unit> {
        local.save(GreetingEntity(message = message, syncStatus = SyncStatus.PENDING))
        return sync()
    }

    /** Pushes pending local changes first, then pulls the latest remote state. */
    override suspend fun sync(): Result<Unit> = suspendRunCatching {
        local.getPending().forEach { pending ->
            remote.pushGreeting(pending.toDto())
            local.markSynced(pending)
        }
        local.saveFromRemote(remote.fetchGreeting().toEntity(SyncStatus.SYNCED))
    }
}
