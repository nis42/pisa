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
    fun `pagingSource with an empty pattern loads the first page ordered by number`() = runTest {
        // Given
        dao.upsert((3 downTo 1).map { QuestionDto(number = it, text = "Frage $it", points = it) })

        // When
        val numbers = dao.pagingSource("").loadNumbers(loadSize = 2)

        // Then
        assertEquals(listOf(1, 2), numbers)
    }

    @Test
    fun `search matches the number or the text ignoring case including umlauts`() = runTest {
        // Given
        dao.upsert(
            listOf(
                QuestionDto(number = 7, text = "Änderung der Hüllreste", points = 1),
                QuestionDto(number = 12, text = "Myzel", points = 2),
                QuestionDto(number = 120, text = "Sporen", points = 3),
            ),
        )

        // When / Then
        assertEquals(listOf(7), search("änderung"))
        assertEquals(listOf(7), search("HÜLL"))
        assertEquals(listOf(12, 120), search("12"))
        assertEquals(listOf(12), search("  myzel  "))
        assertEquals(listOf(7, 12, 120), search("   "))
    }

    @Test
    fun `search matches like wildcards literally`() = runTest {
        // Given
        dao.upsert(
            listOf(
                QuestionDto(number = 1, text = "Zu 50% essbar", points = 1),
                QuestionDto(number = 2, text = "snake_case", points = 1),
                QuestionDto(number = 3, text = "Pfad c:\\pilze", points = 1),
                QuestionDto(number = 4, text = "Anderes", points = 1),
            ),
        )

        // When / Then
        assertEquals(listOf(1), search("%"))
        assertEquals(listOf(2), search("_"))
        assertEquals(listOf(3), search("\\"))
    }

    /** Searches through the real data source, so its escaping is exercised together with the DAO SQL. */
    private suspend fun search(query: String): List<Int> =
        RoomQuestionLocalDataSource(dao).questionsPagingSource(query).loadNumbers(loadSize = 50)

    private suspend fun PagingSource<Int, QuestionDto>.loadNumbers(loadSize: Int): List<Int> {
        val page = load(PagingSource.LoadParams.Refresh(key = null, loadSize = loadSize, placeholdersEnabled = false))
        assertIs<PagingSource.LoadResult.Page<Int, QuestionDto>>(page)
        return page.data.map { it.number }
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
