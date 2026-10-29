package com.pisa.app.feature.question.data.local

import androidx.paging.PagingSource
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Runs the real Room DAO SQL against an in-memory SQLite database (JVM only). */
class QuestionDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.questionDao()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `observeAll returns questions ordered by number`() = runTest {
        // Given
        val second = QuestionDto(number = 2, text = "Zweite Frage", points = 5)
        val first = QuestionDto(number = 1, text = "Erste Frage", points = 3)

        // When
        dao.upsert(listOf(second, first))

        // Then
        assertEquals(listOf(first, second), dao.observeAll().first())
    }

    @Test
    fun `upsert replaces a question with the same number`() = runTest {
        // Given
        dao.upsert(listOf(QuestionDto(number = 1, text = "Alt", points = 1)))
        val updated = QuestionDto(number = 1, text = "Neu", points = 4)

        // When
        dao.upsert(listOf(updated))

        // Then
        assertEquals(listOf(updated), dao.observeAll().first())
    }

    @Test
    fun `delete removes the question`() = runTest {
        // Given
        dao.upsert(listOf(QuestionDto(number = 1, text = "Frage", points = 2)))

        // When
        dao.delete(1)

        // Then
        assertNull(dao.observe(1).first())
    }

    @Test
    fun `pagingSource loads the first page ordered by number`() = runTest {
        // Given
        dao.upsert((3 downTo 1).map { QuestionDto(number = it, text = "Frage $it", points = it) })

        // When
        val page = dao.pagingSource().load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 2, placeholdersEnabled = false),
        )

        // Then
        assertIs<PagingSource.LoadResult.Page<Int, QuestionDto>>(page)
        assertEquals(listOf(1, 2), page.data.map { it.number })
    }

    @Test
    fun `getCatalogVersion is null before the first import`() = runTest {
        assertNull(dao.getCatalogVersion())
    }

    @Test
    fun `replaceCatalog updates, adds and removes questions and records the version`() = runTest {
        // Given
        dao.upsert(
            listOf(
                QuestionDto(number = 1, text = "Alt", points = 1),
                QuestionDto(number = 2, text = "Entfällt", points = 2),
            ),
        )
        val catalog = listOf(
            QuestionDto(number = 1, text = "Neu", points = 4),
            QuestionDto(number = 3, text = "Hinzugefügt", points = 5),
        )

        // When
        dao.replaceCatalog(version = 2, questions = catalog)

        // Then
        assertEquals(catalog, dao.observeAll().first())
        assertEquals(2, dao.getCatalogVersion())
    }
}
