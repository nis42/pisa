package com.pisa.app.core.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.pisa.app.feature.greeting.data.local.GreetingDao
import com.pisa.app.feature.greeting.data.local.GreetingEntity

/**
 * Single Room database for the app — the local source of truth (offline-first).
 *
 * Like [com.pisa.app.core.di.appModule], this is an aggregation point and the only place in `core/`
 * allowed to reference feature types: register each feature's entities and DAO here.
 */
@Database(entities = [GreetingEntity::class], version = 1)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun greetingDao(): GreetingDao

    companion object {
        const val FILE_NAME: String = "pisa.db"
    }
}

// Room generates the `actual` implementations per target.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
