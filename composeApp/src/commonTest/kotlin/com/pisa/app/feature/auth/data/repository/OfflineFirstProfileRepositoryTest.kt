package com.pisa.app.feature.auth.data.repository

import app.cash.turbine.test
import com.pisa.app.core.auth.AuthSession
import com.pisa.app.core.auth.FakeSessionStore
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.auth.data.local.ProfileDto
import com.pisa.app.feature.auth.data.remote.ProfileRemoteDto
import com.pisa.app.feature.auth.domain.entity.DisplayNameNeedsConnectionException
import com.pisa.app.feature.auth.domain.entity.DisplayNameTakenException
import com.pisa.app.feature.auth.domain.entity.Profile
import com.pisa.app.feature.auth.fake.FakeProfileLocalDataSource
import com.pisa.app.feature.auth.fake.FakeProfileRemoteDataSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class OfflineFirstProfileRepositoryTest {

    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = this@OfflineFirstProfileRepositoryTest.now
    }
    private val local = FakeProfileLocalDataSource()
    private val remote = FakeProfileRemoteDataSource()
    private val sessions = FakeSessionStore()
    private val repository = OfflineFirstProfileRepository(local, remote, sessions, clock)

    private fun signIn(userId: String = "user-1") {
        sessions.session.value = AuthSession(accessToken = "token", refreshToken = "refresh", userId = userId, email = null)
    }

    private fun profileDto(
        name: String?,
        updatedAtMillis: Long,
        syncStatus: SyncStatus,
        userId: String = "user-1",
        publish: Boolean = false,
    ) = ProfileDto(userId, name, publish, updatedAtMillis, syncStatus)

    private fun remoteProfile(name: String?, updatedAtMillis: Long, publish: Boolean = false) = ProfileRemoteDto(
        userId = "user-1",
        displayName = name,
        publishAnswersByDefault = publish,
        updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis).toString(),
    )

    // ---------------------------------------------------------------------------------------------
    // observeProfile
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `observeProfile is null while signed out`() = runTest {
        repository.observeProfile().test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun `observeProfile is empty for a signed-in user without a stored profile`() = runTest {
        signIn()

        repository.observeProfile().test {
            assertEquals(Profile.Empty, awaitItem())
        }
    }

    @Test
    fun `observeProfile maps the stored profile of the signed-in user`() = runTest {
        // Given
        signIn()
        local.profiles.value = mapOf("user-1" to profileDto("Pilzfreund", 1, SyncStatus.PENDING, publish = true))

        // When / Then
        repository.observeProfile().test {
            assertEquals(Profile("Pilzfreund", publishAnswersByDefault = true, isSynced = false), awaitItem())
        }
    }

    @Test
    fun `observeProfile follows the signed-in user`() = runTest {
        // Given: two accounts used on this device
        local.profiles.value = mapOf(
            "user-1" to profileDto("Eins", 1, SyncStatus.SYNCED, userId = "user-1"),
            "user-2" to profileDto("Zwei", 1, SyncStatus.SYNCED, userId = "user-2"),
        )

        repository.observeProfile().test {
            assertNull(awaitItem())

            signIn("user-1")
            assertEquals("Eins", awaitItem()?.displayName)

            signIn("user-2")
            assertEquals("Zwei", awaitItem()?.displayName)

            sessions.session.value = null
            assertNull(awaitItem())
        }
    }

    // ---------------------------------------------------------------------------------------------
    // saveProfile
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `saveProfile fails while signed out and stores nothing`() = runTest {
        // When
        val result = repository.saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = true)

        // Then
        assertTrue(result.isFailure)
        assertTrue(local.profiles.value.isEmpty())
    }

    @Test
    fun `saveProfile with a new name pushes it first and then stores it as synced`() = runTest {
        // Given
        signIn()

        // When
        val result = repository.saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = true)

        // Then
        assertTrue(result.isSuccess)
        assertEquals("push", remote.calls.first())
        assertEquals(
            profileDto("Pilzfreund", now.toEpochMilliseconds(), SyncStatus.SYNCED, publish = true),
            local.profiles.value["user-1"],
        )
        assertEquals(remoteProfile("Pilzfreund", now.toEpochMilliseconds(), publish = true), remote.rows["user-1"])
    }

    @Test
    fun `saveProfile with a taken name fails and keeps the local profile`() = runTest {
        // Given
        signIn()
        val before = profileDto("Alt", 1, SyncStatus.SYNCED)
        local.profiles.value = mapOf("user-1" to before)
        remote.takenNames += "Pilzfreund"

        // When
        val result = repository.saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = true)

        // Then
        assertIs<DisplayNameTakenException>(result.exceptionOrNull())
        assertEquals(before, local.profiles.value["user-1"])
        assertTrue(remote.pushes.isEmpty())
    }

    @Test
    fun `saveProfile with a new name offline fails because it needs a connection`() = runTest {
        // Given
        signIn()
        val before = profileDto("Alt", 1, SyncStatus.SYNCED)
        local.profiles.value = mapOf("user-1" to before)
        remote.error = IllegalStateException("offline")

        // When
        val result = repository.saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = false)

        // Then
        assertIs<DisplayNameNeedsConnectionException>(result.exceptionOrNull())
        assertEquals(before, local.profiles.value["user-1"])
    }

    @Test
    fun `saveProfile with the same name is still successful and stays pending when the backend is unreachable`() =
        runTest {
            // Given: only the publishing default changes
            signIn()
            local.profiles.value = mapOf("user-1" to profileDto("Pilzfreund", 1, SyncStatus.SYNCED, publish = false))
            remote.error = IllegalStateException("offline")

            // When
            val result = repository.saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = true)

            // Then
            assertTrue(result.isSuccess)
            assertEquals(
                profileDto("Pilzfreund", now.toEpochMilliseconds(), SyncStatus.PENDING, publish = true),
                local.profiles.value["user-1"],
            )
        }

    @Test
    fun `saveProfile with the same name while signed in syncs it`() = runTest {
        // Given
        signIn()
        local.profiles.value = mapOf("user-1" to profileDto("Pilzfreund", 1, SyncStatus.SYNCED, publish = false))

        // When
        repository.saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = true)

        // Then
        assertEquals(SyncStatus.SYNCED, local.profiles.value.getValue("user-1").syncStatus)
        assertEquals(true, remote.rows.getValue("user-1").publishAnswersByDefault)
    }

    @Test
    fun `saveProfile can remove the display name`() = runTest {
        // Given
        signIn()
        local.profiles.value = mapOf("user-1" to profileDto("Pilzfreund", 1, SyncStatus.SYNCED))

        // When
        repository.saveProfile(displayName = null, publishAnswersByDefault = false)

        // Then
        assertNull(local.profiles.value.getValue("user-1").displayName)
        assertNull(remote.rows.getValue("user-1").displayName)
    }

    @Test
    fun `saveProfile fails when the local write fails`() = runTest {
        // Given
        signIn()
        local.upsertError = IllegalStateException("disk full")

        // When / Then
        assertTrue(repository.saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = false).isFailure)
    }

    // ---------------------------------------------------------------------------------------------
    // sync
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `sync does nothing while signed out`() = runTest {
        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertTrue(remote.calls.isEmpty())
    }

    @Test
    fun `sync pulls the stored profile as synced`() = runTest {
        // Given: a profile set on another device
        signIn()
        remote.rows["user-1"] = remoteProfile("Von anderem Gerät", 5_000, publish = true)

        // When
        repository.sync()

        // Then
        assertEquals(
            profileDto("Von anderem Gerät", 5_000, SyncStatus.SYNCED, publish = true),
            local.profiles.value["user-1"],
        )
    }

    @Test
    fun `sync pushes a pending profile before pulling`() = runTest {
        // Given
        signIn()
        local.profiles.value = mapOf("user-1" to profileDto("Lokal neu", 2_000, SyncStatus.PENDING))
        remote.rows["user-1"] = remoteProfile("Remote alt", 1_000)

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf("push", "fetch"), remote.calls)
        assertEquals("Lokal neu", remote.rows.getValue("user-1").displayName)
        assertEquals(profileDto("Lokal neu", 2_000, SyncStatus.SYNCED), local.profiles.value["user-1"])
    }

    @Test
    fun `sync does not push a synced profile`() = runTest {
        // Given
        signIn()
        local.profiles.value = mapOf("user-1" to profileDto("Synchron", 1_000, SyncStatus.SYNCED))

        // When
        repository.sync()

        // Then
        assertEquals(listOf("fetch"), remote.calls)
    }

    @Test
    fun `sync never overwrites a profile that changed while it was being pushed`() = runTest {
        // Given: the user edits the profile after it was pushed but before it is marked synced
        signIn()
        val pushed = profileDto("Gepusht", 1_000, SyncStatus.PENDING)
        local.profiles.value = mapOf("user-1" to pushed)
        local.beforeMarkSynced = {
            local.profiles.value = mapOf("user-1" to pushed.copy(displayName = "Danach bearbeitet", updatedAtMillis = 2_000))
        }

        // When
        repository.sync()

        // Then: the edit stays pending and the pull did not overwrite it
        assertEquals(profileDto("Danach bearbeitet", 2_000, SyncStatus.PENDING), local.profiles.value["user-1"])
    }

    @Test
    fun `sync failure keeps a pending profile pending`() = runTest {
        // Given
        signIn()
        local.profiles.value = mapOf("user-1" to profileDto("Lokal", 1, SyncStatus.PENDING))
        remote.error = IllegalStateException("offline")

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isFailure)
        assertEquals(SyncStatus.PENDING, local.profiles.value.getValue("user-1").syncStatus)
    }

    @Test
    fun `sync keeps the stored name when a pending name is taken and still syncs the default`() = runTest {
        // Given: a name saved offline (before names were unique) that another user has by now
        signIn()
        remote.rows["user-1"] = remoteProfile("Gespeichert", 1_000, publish = false)
        remote.takenNames += "Vergeben"
        local.profiles.value = mapOf("user-1" to profileDto("Vergeben", 2_000, SyncStatus.PENDING, publish = true))

        // When
        val result = repository.sync()

        // Then: the stored name is kept, the new publishing default reaches the backend
        assertTrue(result.isSuccess)
        assertEquals(profileDto("Gespeichert", 2_000, SyncStatus.SYNCED, publish = true), local.profiles.value["user-1"])
        assertEquals(remoteProfile("Gespeichert", 2_000, publish = true), remote.rows["user-1"])
        assertEquals(listOf("push-taken", "fetch", "push", "fetch"), remote.calls)
    }

    @Test
    fun `sync drops a taken pending name when the backend has no name yet`() = runTest {
        // Given
        signIn()
        remote.takenNames += "Vergeben"
        local.profiles.value = mapOf("user-1" to profileDto("Vergeben", 2_000, SyncStatus.PENDING, publish = true))

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(profileDto(name = null, 2_000, SyncStatus.SYNCED, publish = true), local.profiles.value["user-1"])
        assertNull(remote.rows.getValue("user-1").displayName)
    }

    @Test
    fun `syncWhenSignedIn syncs when a user signs in but not on token refresh`() = runTest {
        // Given
        remote.rows["user-1"] = remoteProfile("Pilzfreund", 1_000)

        repository.syncWhenSignedIn().test {
            expectNoEvents()

            // When
            signIn()

            // Then
            assertTrue(awaitItem().isSuccess)
            assertEquals("Pilzfreund", local.profiles.value.getValue("user-1").displayName)

            // Same user, new tokens: no further sync
            sessions.session.value = AuthSession(accessToken = "neu", refreshToken = "neu", userId = "user-1", email = null)
            expectNoEvents()
        }
    }
}
