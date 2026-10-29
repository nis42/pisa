package com.pisa.app.feature.greeting.domain.model

/**
 * @property isSynced `false` while a local change has not yet reached the backend.
 */
data class Greeting(
    val message: String,
    val isSynced: Boolean,
)
