package com.pisa.app.core.database

import androidx.room3.RoomDatabase
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * Builds the [AppDatabase] from the platform-specific [RoomDatabase.Builder] (file location and
 * SQLite driver differ per target and are provided by `PlatformModule`).
 */
@Module
class DatabaseModule {
    @Single
    fun appDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase = builder.build()
}
