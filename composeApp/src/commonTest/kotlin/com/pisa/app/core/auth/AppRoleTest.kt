package com.pisa.app.core.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppRoleTest {

    private fun session(accessToken: String) = AuthSession(accessToken, "refresh", userId = "user-1", email = null)

    @Test
    fun `reads the moderator role from app_metadata`() {
        val token = fakeJwtWithPayload("""{"exp":1,"app_metadata":{"provider":"email","role":"moderator"}}""")

        assertEquals("moderator", session(token).appRole)
    }

    @Test
    fun `reads the admin role from app_metadata`() {
        val token = fakeJwtWithPayload("""{"app_metadata":{"role":"admin"}}""")

        assertEquals("admin", session(token).appRole)
    }

    @Test
    fun `is null without a role in app_metadata`() {
        assertNull(session(fakeJwtWithPayload("""{"app_metadata":{"provider":"email"}}""")).appRole)
    }

    @Test
    fun `is null without app_metadata`() {
        assertNull(session(fakeJwt(exp = 1)).appRole)
    }

    @Test
    fun `ignores the top-level role claim of the database`() {
        // Supabase puts the Postgres role ("authenticated") at the top level; only app_metadata counts.
        assertNull(session(fakeJwtWithPayload("""{"role":"authenticated"}""")).appRole)
    }

    @Test
    fun `is null when app_metadata or role has an unexpected shape`() {
        assertNull(session(fakeJwtWithPayload("""{"app_metadata":"moderator"}""")).appRole)
        assertNull(session(fakeJwtWithPayload("""{"app_metadata":{"role":{"name":"moderator"}}}""")).appRole)
    }

    @Test
    fun `is null for an unreadable token`() {
        assertNull(session("not-a-jwt").appRole)
        assertNull(session("header.%%%.signature").appRole)
        assertNull(session(fakeJwtWithPayload("not json")).appRole)
    }
}
