package com.pisa.app.feature.greeting.fake

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.greeting.data.local.GreetingEntity
import com.pisa.app.feature.greeting.data.local.GreetingLocalDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory stand-in mirroring the Room DAO semantics (pending rows win over remote data). */
class FakeGreetingLocalDataSource(initial: GreetingEntity? = null) : GreetingLocalDataSource {
    val greeting = MutableStateFlow(initial)

    override fun observeGreeting(): Flow<GreetingEntity?> = greeting

    override suspend fun getPending(): List<GreetingEntity> =
        listOfNotNull(greeting.value?.takeIf { it.syncStatus == SyncStatus.PENDING })

    override suspend fun save(entity: GreetingEntity) {
        greeting.value = entity
    }

    override suspend fun saveFromRemote(entity: GreetingEntity) {
        if (greeting.value?.syncStatus != SyncStatus.PENDING) greeting.value = entity
    }

    override suspend fun markSynced(entity: GreetingEntity) {
        val current = greeting.value
        if (current == entity) greeting.value = current.copy(syncStatus = SyncStatus.SYNCED)
    }
}
