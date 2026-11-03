package com.pisa.app.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class LeaveGuardTest {

    private val guard = LeaveGuard()
    private var left = 0
    private val proceed: () -> Unit = { left++ }

    @Test
    fun `leaves right away without an interceptor`() {
        // When
        guard.leave(proceed)

        // Then
        assertEquals(1, left)
    }

    @Test
    fun `an interceptor holds back leaving until it proceeds`() {
        // Given
        val held = mutableListOf<() -> Unit>()
        guard.intercept { held += it }

        // When
        guard.leave(proceed)

        // Then
        assertEquals(0, left)
        held.single().invoke()
        assertEquals(1, left)
    }

    @Test
    fun `leaves right away again after release`() {
        // Given
        val interceptor: (() -> Unit) -> Unit = {}
        guard.intercept(interceptor)

        // When
        guard.release(interceptor)
        guard.leave(proceed)

        // Then
        assertEquals(1, left)
    }

    @Test
    fun `releasing a replaced interceptor keeps the new one`() {
        // Given
        val old: (() -> Unit) -> Unit = {}
        val held = mutableListOf<() -> Unit>()
        guard.intercept(old)
        guard.intercept { held += it }

        // When
        guard.release(old)
        guard.leave(proceed)

        // Then
        assertEquals(0, left)
        assertEquals(1, held.size)
    }
}
