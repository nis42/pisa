package com.pisa.app.feature.auth.domain.entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserRoleTest {

    @Test
    fun `maps the known claims`() {
        assertEquals(UserRole.MODERATOR, UserRole.fromClaim("moderator"))
        assertEquals(UserRole.ADMIN, UserRole.fromClaim("admin"))
    }

    @Test
    fun `a missing or unknown claim means a normal user`() {
        assertEquals(UserRole.USER, UserRole.fromClaim(null))
        assertEquals(UserRole.USER, UserRole.fromClaim("superuser"))
        assertEquals(UserRole.USER, UserRole.fromClaim("Moderator"))
    }

    @Test
    fun `moderators and admins can moderate`() {
        assertFalse(UserRole.USER.canModerate)
        assertTrue(UserRole.MODERATOR.canModerate)
        assertTrue(UserRole.ADMIN.canModerate)
    }
}
