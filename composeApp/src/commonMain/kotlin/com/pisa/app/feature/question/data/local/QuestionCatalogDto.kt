package com.pisa.app.feature.question.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Single Room row remembering which version of the bundled question catalog is imported. */
@Entity(tableName = "question_catalog")
data class QuestionCatalogDto(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val version: Int,
) {
    companion object {
        const val SINGLETON_ID: Int = 0
    }
}
