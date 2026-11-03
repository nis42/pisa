package com.pisa.app.core.database

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.DeleteTable
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.migration.AutoMigrationSpec
import com.pisa.app.feature.question.data.local.AnswerDao
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.QuestionCatalogDto
import com.pisa.app.feature.question.data.local.QuestionDao
import com.pisa.app.feature.question.data.local.QuestionDto

/**
 * Single Room database for the app — the local source of truth (offline-first).
 *
 * Like [com.pisa.app.core.di.AppModule], this is an aggregation point and the only place in `core/`
 * allowed to reference feature types: register each feature's entities and DAO here.
 */
@Database(
    entities = [QuestionDto::class, QuestionCatalogDto::class, AnswerDto::class],
    version = 3,
    autoMigrations = [
        AutoMigration(from = 1, to = 2, spec = AppDatabase.Migration1To2::class),
        // 2 → 3: new `answer` table.
        AutoMigration(from = 2, to = 3),
    ],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun answerDao(): AnswerDao

    /** 1 → 2: the greeting feature was replaced by questions (`question`, `question_catalog`). */
    @DeleteTable(tableName = "greeting")
    class Migration1To2 : AutoMigrationSpec

    companion object {
        const val FILE_NAME: String = "pisa.db"
    }
}

// Room generates the `actual` implementations per target.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
