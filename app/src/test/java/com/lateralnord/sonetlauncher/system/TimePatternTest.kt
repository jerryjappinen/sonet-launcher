package com.lateralnord.sonetlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Test

class TimePatternTest {
    @Test
    fun `a 24-hour time is the same in every language`() {
        // English, with Finland as the region, Danish, French in Canada, Bulgarian.
        for (pattern in listOf("HH:mm", "H.mm", "HH.mm", "HH 'h' mm", "H:mm 'ч'.")) assertEquals("H:mm", pattern.asInStatusBar(is24Hour = true))
    }

    @Test
    fun `AM and PM stay where the language has them`() {
        assertEquals("h:mm\u202Fa", "h:mm\u202Fa".asInStatusBar(is24Hour = false))
        assertEquals("h:mm\u202Fa", "h.mm\u202Fa".asInStatusBar(is24Hour = false))
        assertEquals("ah:mm", "aK:mm".asInStatusBar(is24Hour = false))
        assertEquals("a h:mm", "a hh:mm".asInStatusBar(is24Hour = false))
    }
}
