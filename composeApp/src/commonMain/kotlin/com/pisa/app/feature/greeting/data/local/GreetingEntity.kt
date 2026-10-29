package com.pisa.app.feature.greeting.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.pisa.app.core.sync.SyncStatus

/** Room row for the (single) greeting; [syncStatus] tracks whether it still needs to be pushed. */
@Entity(tableName = "greeting")
data class GreetingEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val message: String,
    val syncStatus: SyncStatus,
) {
    companion object {
        /** The backend exposes exactly one greeting, so it is stored as a single row. */
        const val SINGLETON_ID: Int = 0
    }
}
