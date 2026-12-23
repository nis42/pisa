package com.pisa.app.core.database

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.DeleteTable
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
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
    version = 6,
    autoMigrations = [
        AutoMigration(from = 1, to = 2, spec = AppDatabase.Migration1To2::class),
        // 2 → 3: new `answer` table.
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = AppDatabase.Migration3To4::class),
        // 4 → 5: new `session` table and `question_catalog.remoteCursor` (nullable: null = pull everything).
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6, spec = AppDatabase.Migration5To6::class),
    ],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun answerDao(): AnswerDao

    /** 1 → 2: the greeting feature was replaced by questions (`question`, `question_catalog`). */
    @DeleteTable(tableName = "greeting")
    class Migration1To2 : AutoMigrationSpec

    /**
     * 3 → 4: new `question.searchText` column (case-folded text for search). Existing rows get `''`,
     * so the recorded catalog version is cleared and the next sync re-imports the catalog, which fills
     * the column. Questions are updated in place, so answers referencing them survive.
     */
    class Migration3To4 : AutoMigrationSpec {
        override suspend fun onPostMigrate(connection: SQLiteConnection) {
            connection.execSQL("DELETE FROM question_catalog")
        }
    }

    /** 5 → 6: the session moved from the `session` table to the platform's secure storage. */
    @DeleteTable(tableName = "session")
    class Migration5To6 : AutoMigrationSpec

    companion object {
        const val FILE_NAME: String = "pisa.db"
    }
}

// Room generates the `actual` implementations per target.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
