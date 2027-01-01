package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFontTest {
    private fun offered(script: String) = AppFont.offeredFor(script, systemIsGoogleSans = false)

    @Test
    fun `each script gets the fonts that have its letters`() {
        assertEquals(AppFont.entries, offered("Latn"))
        for (script in listOf("Grek", "Cyrl")) assertEquals(AppFont.entries - AppFont.GoogleSansFlex, offered(script))
        for (script in listOf("Hans", "Hant", "Jpan", "Kore", "Hebr", "Deva", "Thai")) {
            assertEquals(listOf(AppFont.System, AppFont.Serif), offered(script))
        }
        // Also one that nobody has thought of.
        for (script in listOf("Arab", "Xyzw", "")) assertEquals(listOf(AppFont.System), offered(script))
    }

    @Test
    fun `one that doesn't support the language isn't used`() {
        fun AppFont.used(script: String) = usedFor(script, systemIsGoogleSans = false)
        assertEquals(AppFont.Manrope, AppFont.Manrope.used("Latn"))
        assertEquals(AppFont.System, AppFont.Manrope.used("Jpan"))
        assertEquals(AppFont.Serif, AppFont.Serif.used("Jpan"))
        assertEquals(AppFont.System, AppFont.Serif.used("Arab"))
        assertEquals(AppFont.GoogleSansFlex, AppFont.GoogleSansFlex.used("Latn"))
        assertEquals(AppFont.System, AppFont.GoogleSansFlex.used("Grek"))
    }

    @Test
    fun `Google Sans Flex isn't there twice, and the one that is has the sliders`() {
        assertEquals(AppFont.entries - AppFont.GoogleSansFlex, AppFont.offeredFor("Latn", systemIsGoogleSans = true))
        // Picked on another phone.
        assertEquals(AppFont.System, AppFont.GoogleSansFlex.usedFor("Latn", systemIsGoogleSans = true))
        for (same in listOf(true, false)) {
            val withSliders = AppFont.entries.filter { it.hasLook("Latn", same) }
            assertEquals(listOf(if (same) AppFont.System else AppFont.GoogleSansFlex), withSliders)
            assertTrue(withSliders.single() in AppFont.offeredFor("Latn", same))
            assertFalse(AppFont.entries.any { it.hasLook("Grek", same) })
        }
    }
}
