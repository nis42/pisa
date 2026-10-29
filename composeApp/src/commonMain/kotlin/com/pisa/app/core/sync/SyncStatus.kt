package com.pisa.app.core.sync

/** Sync state of a locally stored record relative to the backend. */
enum class SyncStatus {
    /** Local and remote are in sync. */
    SYNCED,

    /** Changed locally and not yet pushed to the backend. Pulls must not overwrite it. */
    PENDING,
}
