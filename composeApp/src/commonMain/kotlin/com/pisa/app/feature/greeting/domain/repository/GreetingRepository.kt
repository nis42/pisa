package com.pisa.app.feature.greeting.domain.repository

import com.pisa.app.feature.greeting.domain.model.Greeting
import kotlinx.coroutines.flow.Flow

/** Domain contract; implemented in the data layer. Domain code never sees entities or DTOs. */
interface GreetingRepository {
    /** Emits the locally stored greeting (`null` until the first successful sync or edit). */
    fun observeGreeting(): Flow<Greeting?>

    /** Saves locally right away, then tries to sync. A failure means "saved, sync pending". */
    suspend fun updateGreeting(message: String): Result<Unit>

    /** Pushes pending local changes and pulls the latest remote state. */
    suspend fun sync(): Result<Unit>
}
