package com.pisa.app.feature.question.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Runs the real Room DAO SQL against an in-memory SQLite database (JVM only). */
class PublishedAnswerCountDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.publishedAnswerCountDao()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `observeAll is empty when nothing was pulled`() = runTest {
        assertTrue(dao.observeAll().first().isEmpty())
    }

    @Test
    fun `replaceAll stores the counts`() = runTest {
        // Given
        val counts = listOf(PublishedAnswerCountDto(3, 2), PublishedAnswerCountDto(7, 1))

        // When
        dao.replaceAll(counts)

        // Then
        assertEquals(counts.toSet(), dao.observeAll().first().toSet())
    }

    @Test
    fun `replaceAll drops questions that are no longer in the pull`() = runTest {
        // Given
        dao.replaceAll(listOf(PublishedAnswerCountDto(3, 1), PublishedAnswerCountDto(5, 1)))

        // When: question 5 lost its last published answer
        dao.replaceAll(listOf(PublishedAnswerCountDto(3, 2)))

        // Then
        assertEquals(listOf(PublishedAnswerCountDto(3, 2)), dao.observeAll().first())
    }

    @Test
    fun `replaceAll with no counts clears them`() = runTest {
        // Given
        dao.replaceAll(listOf(PublishedAnswerCountDto(3, 1)))

        // When
        dao.replaceAll(emptyList())

        // Then
        assertTrue(dao.observeAll().first().isEmpty())
    }
}
