package com.pisa.app.feature.greeting.data.repository

import app.cash.turbine.test
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.greeting.data.local.GreetingEntity
import com.pisa.app.feature.greeting.data.remote.GreetingDto
import com.pisa.app.feature.greeting.domain.model.Greeting
import com.pisa.app.feature.greeting.fake.FakeGreetingLocalDataSource
import com.pisa.app.feature.greeting.fake.FakeGreetingRemoteDataSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OfflineFirstGreetingRepositoryTest {

    private val local = FakeGreetingLocalDataSource()
    private val remote = FakeGreetingRemoteDataSource(serverGreeting = GreetingDto("Hallo vom Server"))
    private val repository = OfflineFirstGreetingRepository(local, remote)

    @Test
    fun `observeGreeting emits local data mapped to the domain model`() = runTest {
        repository.observeGreeting().test {
            assertNull(awaitItem())
            local.save(GreetingEntity(message = "Lokal", syncStatus = SyncStatus.PENDING))
            assertEquals(Greeting(message = "Lokal", isSynced = false), awaitItem())
        }
    }

    @Test
    fun `sync pulls the remote greeting into local storage`() = runTest {
        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(GreetingEntity(message = "Hallo vom Server", syncStatus = SyncStatus.SYNCED), local.greeting.value)
    }

    @Test
    fun `sync failure keeps the cached local data`() = runTest {
        // Given
        val cached = GreetingEntity(message = "Gecacht", syncStatus = SyncStatus.SYNCED)
        local.save(cached)
        remote.isOnline = false

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isFailure)
        assertEquals(cached, local.greeting.value)
    }

    @Test
    fun `updateGreeting saves locally and pushes when online`() = runTest {
        // When
        val result = repository.updateGreeting("Servus")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(GreetingDto("Servus")), remote.pushed)
        assertEquals(GreetingEntity(message = "Servus", syncStatus = SyncStatus.SYNCED), local.greeting.value)
    }

    @Test
    fun `updateGreeting while offline stays pending and is not overwritten by later pulls`() = runTest {
        // Given
        remote.isOnline = false

        // When
        val result = repository.updateGreeting("Offline-Gruß")

        // Then
        assertTrue(result.isFailure)
        assertEquals(GreetingEntity(message = "Offline-Gruß", syncStatus = SyncStatus.PENDING), local.greeting.value)
        assertTrue(remote.pushed.isEmpty())
    }

    @Test
    fun `sync pushes pending changes before pulling`() = runTest {
        // Given: an edit made while offline
        remote.isOnline = false
        repository.updateGreeting("Offline-Gruß")
        remote.isOnline = true

        // When
        val result = repository.sync()

        // Then: pushed, and the pull returns the pushed value instead of the old server value
        assertTrue(result.isSuccess)
        assertEquals(listOf(GreetingDto("Offline-Gruß")), remote.pushed)
        assertEquals(GreetingEntity(message = "Offline-Gruß", syncStatus = SyncStatus.SYNCED), local.greeting.value)
    }
}
