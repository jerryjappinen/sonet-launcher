package com.lateralnord.sonetlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Test

/** What Sonet's clock shows below the time. */
class ClockLinesTest {
    private fun shown(lines: Int, notifications: Boolean, media: Boolean) =
        clockContent(lines, notifications, media).let {
            listOfNotNull("date".takeIf { _ -> it.date }, "notifications".takeIf { _ -> it.notifications }, "media ${it.mediaLines}".takeIf { _ -> it.mediaLines > 0 }).joinToString()
        }

    @Test
    fun `the date is there when nothing else is`() {
        assertEquals(listOf("", "date", "date", "date"), (1..4).map { shown(it, notifications = false, media = false) })
    }

    @Test
    fun `notifications take its place`() {
        assertEquals(listOf("", "notifications", "notifications", "notifications"), (1..4).map { shown(it, notifications = true, media = false) })
    }

    @Test
    fun `so do the media controls, on two lines if there's room`() {
        assertEquals(listOf("", "media 1", "media 2", "media 2"), (1..4).map { shown(it, notifications = false, media = true) })
    }

    @Test
    fun `both are there from three lines`() {
        assertEquals(listOf("", "media 1", "notifications, media 1", "notifications, media 2"), (1..4).map { shown(it, notifications = true, media = true) })
    }
}
