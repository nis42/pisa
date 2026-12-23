package com.pisa.app.feature.question.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Single Room row with the catalog's sync state.
 *
 * @property version Version of the imported bundled catalog.
 * @property remoteCursor `updated_at` of the newest question pulled from the backend, so the next pull
 *   only fetches changes after it; `null` means nothing was pulled yet (pull everything). Importing the
 *   bundled catalog resets it, because that overwrites questions the backend may have newer versions of.
 */
@Entity(tableName = "question_catalog")
data class QuestionCatalogDto(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val version: Int,
    val remoteCursor: String? = null,
) {
    companion object {
        const val SINGLETON_ID: Int = 0
    }
}
