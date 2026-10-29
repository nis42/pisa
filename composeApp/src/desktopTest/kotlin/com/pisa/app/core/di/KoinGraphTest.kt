package com.pisa.app.core.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import com.pisa.app.feature.question.presentation.QuestionListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.dsl.module
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull

/** Starts the real annotation-generated Koin graph, so wiring mistakes fail the build. */
@OptIn(ExperimentalCoroutinesApi::class)
class KoinGraphTest {

    // The ViewModel starts syncing in viewModelScope; a never-advanced dispatcher keeps it from running.
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `resolves the question list view model from the app graph`() {
        // Given: the app graph with an in-memory database instead of the file in the user's home
        val koin = koinApplication<PisaKoinApplication> {
            allowOverride(true)
            modules(
                module {
                    single<RoomDatabase.Builder<AppDatabase>> {
                        Room.inMemoryDatabaseBuilder<AppDatabase>().setDriver(BundledSQLiteDriver())
                    }
                },
            )
        }.koin

        try {
            // When
            val viewModel = koin.getOrNull<QuestionListViewModel>()

            // Then
            assertNotNull(viewModel)
        } finally {
            koin.close()
        }
    }
}
