package com.pisa.app.feature.greeting.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import com.pisa.app.core.sync.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Runs the real Room DAO SQL against an in-memory SQLite database (JVM only). */
class RoomGreetingLocalDataSourceTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dataSource = RoomGreetingLocalDataSource(database.greetingDao())

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `saveFromRemote does not overwrite a pending local change`() = runTest {
        // Given
        val pending = GreetingEntity(message = "Lokal", syncStatus = SyncStatus.PENDING)
        dataSource.save(pending)

        // When
        dataSource.saveFromRemote(GreetingEntity(message = "Server", syncStatus = SyncStatus.SYNCED))

        // Then
        assertEquals(pending, dataSource.observeGreeting().first())
    }

    @Test
    fun `saveFromRemote replaces synced data`() = runTest {
        // Given
        dataSource.save(GreetingEntity(message = "Alt", syncStatus = SyncStatus.SYNCED))
        val remote = GreetingEntity(message = "Server", syncStatus = SyncStatus.SYNCED)

        // When
        dataSource.saveFromRemote(remote)

        // Then
        assertEquals(remote, dataSource.observeGreeting().first())
        assertEquals(emptyList(), dataSource.getPending())
    }

    @Test
    fun `markSynced ignores a newer local edit made during the push`() = runTest {
        // Given: "A" is being pushed while the user saves "B"
        val pushed = GreetingEntity(message = "A", syncStatus = SyncStatus.PENDING)
        dataSource.save(pushed)
        val newer = GreetingEntity(message = "B", syncStatus = SyncStatus.PENDING)
        dataSource.save(newer)

        // When
        dataSource.markSynced(pushed)

        // Then
        assertEquals(listOf(newer), dataSource.getPending())
    }

    @Test
    fun `markSynced marks the pushed version as synced`() = runTest {
        // Given
        val pushed = GreetingEntity(message = "A", syncStatus = SyncStatus.PENDING)
        dataSource.save(pushed)

        // When
        dataSource.markSynced(pushed)

        // Then
        assertEquals(pushed.copy(syncStatus = SyncStatus.SYNCED), dataSource.observeGreeting().first())
    }
}
