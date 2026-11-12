package com.pisa.app.feature.question.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Room row for a question; the question [number] is unique and serves as primary key.
 *
 * [searchText] is [text] folded to lower case in Kotlin, which (unlike SQLite's `LIKE`) also folds
 * non-ASCII letters such as umlauts. Search queries are folded the same way, see [toSearchPattern].
 */
@Entity(tableName = "question")
data class QuestionDto(
    @PrimaryKey val number: Int,
    val text: String,
    val points: Int,
    @ColumnInfo(defaultValue = "") val searchText: String = text.toSearchText(),
)

/** Case-folds text for searching, for both stored rows and queries. */
internal fun String.toSearchText(): String = lowercase()
