package com.pisa.app.feature.auth.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import com.pisa.app.core.sync.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Runs the real Room DAO SQL against an in-memory SQLite database (JVM only). */
class ProfileDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.profileDao()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private fun profile(
        name: String?,
        updatedAtMillis: Long,
        syncStatus: SyncStatus,
        userId: String = "user-1",
        publish: Boolean = false,
    ) = ProfileDto(userId, name, publish, updatedAtMillis, syncStatus)

    @Test
    fun `observe is null for a user without a stored profile`() = runTest {
        assertNull(dao.observe("user-1").first())
    }

    @Test
    fun `profiles are stored per user`() = runTest {
        // Given
        val first = profile("Eins", 1, SyncStatus.SYNCED, userId = "user-1")
        val second = profile("Zwei", 1, SyncStatus.PENDING, userId = "user-2", publish = true)

        // When
        dao.upsert(first)
        dao.upsert(second)

        // Then
        assertEquals(first, dao.observe("user-1").first())
        assertEquals(second, dao.get("user-2"))
    }

    @Test
    fun `markSynced marks the pushed version as synced`() = runTest {
        // Given
        dao.upsert(profile("Pilzfreund", 5, SyncStatus.PENDING, publish = true))

        // When
        dao.markSynced("user-1", "Pilzfreund", publishAnswersByDefault = true, updatedAtMillis = 5)

        // Then
        assertEquals(SyncStatus.SYNCED, dao.get("user-1")?.syncStatus)
    }

    @Test
    fun `markSynced also matches a profile without a display name`() = runTest {
        // Given
        dao.upsert(profile(name = null, updatedAtMillis = 5, syncStatus = SyncStatus.PENDING))

        // When
        dao.markSynced("user-1", displayName = null, publishAnswersByDefault = false, updatedAtMillis = 5)

        // Then
        assertEquals(SyncStatus.SYNCED, dao.get("user-1")?.syncStatus)
    }

    @Test
    fun `markSynced keeps a profile pending that changed since the push`() = runTest {
        // Given
        dao.upsert(profile("Neu", 5, SyncStatus.PENDING))

        // When
        dao.markSynced("user-1", "Alt", publishAnswersByDefault = false, updatedAtMillis = 5)

        // Then
        assertEquals(SyncStatus.PENDING, dao.get("user-1")?.syncStatus)
    }

    @Test
    fun `upsertSyncedIfNotPending stores a pulled profile as synced`() = runTest {
        // When
        dao.upsertSyncedIfNotPending(profile("Remote", 1_000, SyncStatus.PENDING))

        // Then
        assertEquals(profile("Remote", 1_000, SyncStatus.SYNCED), dao.get("user-1"))
    }

    @Test
    fun `upsertSyncedIfNotPending never overwrites a pending profile`() = runTest {
        // Given
        val pending = profile("Lokal", 1_000, SyncStatus.PENDING)
        dao.upsert(pending)

        // When
        dao.upsertSyncedIfNotPending(profile("Remote neuer", 2_000, SyncStatus.SYNCED))

        // Then
        assertEquals(pending, dao.get("user-1"))
    }

    @Test
    fun `upsertSyncedIfNotPending keeps a newer synced profile`() = runTest {
        // Given
        val newer = profile("Neuer", 2_000, SyncStatus.SYNCED)
        dao.upsert(newer)

        // When
        dao.upsertSyncedIfNotPending(profile("Älter", 1_000, SyncStatus.SYNCED))

        // Then
        assertEquals(newer, dao.get("user-1"))
    }
}
