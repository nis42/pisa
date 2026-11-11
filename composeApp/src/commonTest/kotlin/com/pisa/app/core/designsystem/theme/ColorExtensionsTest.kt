package com.pisa.app.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ColorExtensionsTest {

    @Test
    fun `fraction 0 leaves the color unchanged`() {
        val darkened = PisaBrand.darken(0f)

        assertEquals(PisaBrand.red, darkened.red, absoluteTolerance = 0.001f)
        assertEquals(PisaBrand.green, darkened.green, absoluteTolerance = 0.001f)
        assertEquals(PisaBrand.blue, darkened.blue, absoluteTolerance = 0.001f)
    }

    @Test
    fun `fraction 1 gives black`() {
        val darkened = PisaBrand.darken(1f)

        assertEquals(0f, darkened.red, absoluteTolerance = 0.001f)
        assertEquals(0f, darkened.green, absoluteTolerance = 0.001f)
        assertEquals(0f, darkened.blue, absoluteTolerance = 0.001f)
    }

    @Test
    fun `darkening lowers every channel`() {
        val darkened = PisaBrand.darken(0.4f)

        assertTrue(darkened.red < PisaBrand.red)
        assertTrue(darkened.green < PisaBrand.green)
        assertTrue(darkened.blue < PisaBrand.blue)
    }

    @Test
    fun `alpha is kept`() {
        val translucent = PisaBrand.copy(alpha = 0.5f)

        assertEquals(0.5f, translucent.darken(0.6f).alpha, absoluteTolerance = 0.01f)
    }

    @Test
    fun `fraction outside 0 to 1 is rejected`() {
        assertFailsWith<IllegalArgumentException> { Color.Red.darken(1.5f) }
        assertFailsWith<IllegalArgumentException> { Color.Red.darken(-0.1f) }
    }
}
