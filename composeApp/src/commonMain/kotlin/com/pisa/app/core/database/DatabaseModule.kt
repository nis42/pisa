package com.pisa.app.core.database

import androidx.room3.RoomDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Builds the [AppDatabase] from the platform-specific [RoomDatabase.Builder] (file location and
 * SQLite driver differ per target and are provided by `platformModule()`).
 */
val databaseModule: Module = module {
    single<AppDatabase> { get<RoomDatabase.Builder<AppDatabase>>().build() }
}
