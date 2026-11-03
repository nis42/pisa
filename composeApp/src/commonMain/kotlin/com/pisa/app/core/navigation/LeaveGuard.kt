package com.pisa.app.core.navigation

import androidx.compose.runtime.Stable

/**
 * Lets the shown screen hold back navigation it doesn't start itself, e.g. the bottom navigation bar:
 * the app shell routes such navigation through [leave], a screen with unsaved changes [intercept]s it.
 */
@Stable
class LeaveGuard {
    private var interceptor: ((proceed: () -> Unit) -> Unit)? = null

    /** Runs [proceed] now, or hands it to the interceptor, which runs it once leaving is settled. */
    fun leave(proceed: () -> Unit) {
        val current = interceptor
        if (current != null) current(proceed) else proceed()
    }

    fun intercept(newInterceptor: (proceed: () -> Unit) -> Unit) {
        interceptor = newInterceptor
    }

    /** Removes [oldInterceptor], unless another screen has replaced it in the meantime. */
    fun release(oldInterceptor: (proceed: () -> Unit) -> Unit) {
        if (interceptor === oldInterceptor) interceptor = null
    }
}
