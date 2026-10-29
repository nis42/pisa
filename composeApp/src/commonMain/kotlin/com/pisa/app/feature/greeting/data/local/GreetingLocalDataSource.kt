package com.pisa.app.feature.greeting.data.local

import com.pisa.app.core.sync.SyncStatus
import kotlinx.coroutines.flow.Flow

/** Local (Room) access for greetings — the single source of truth the UI observes. */
interface GreetingLocalDataSource {
    fun observeGreeting(): Flow<GreetingEntity?>
    suspend fun getPending(): List<GreetingEntity>
    suspend fun save(entity: GreetingEntity)
    suspend fun saveFromRemote(entity: GreetingEntity)
    suspend fun markSynced(entity: GreetingEntity)
}

class RoomGreetingLocalDataSource(
    private val dao: GreetingDao,
) : GreetingLocalDataSource {
    override fun observeGreeting(): Flow<GreetingEntity?> = dao.observe(GreetingEntity.SINGLETON_ID)
    override suspend fun getPending(): List<GreetingEntity> = dao.getByStatus(SyncStatus.PENDING)
    override suspend fun save(entity: GreetingEntity) = dao.upsert(entity)
    override suspend fun saveFromRemote(entity: GreetingEntity) = dao.upsertIfNotPending(entity)
    override suspend fun markSynced(entity: GreetingEntity) = dao.markSynced(entity.id, entity.message)
}
