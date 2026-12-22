package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSnapTest {
    private val range = 60.dp..360.dp

    @Test
    fun `snaps to the nearest point within reach`() {
        val points = listOf(360.dp, 180.dp, 190.dp)
        assertEquals(360.dp, snapped(353.dp, points, range))
        assertEquals(190.dp, snapped(187.dp, points, range))
        assertEquals(180.dp, snapped(173.dp, points, range))
    }

    @Test
    fun `stays as it is in between`() = assertEquals(300.dp, snapped(300.dp, listOf(360.dp, 180.dp), range))

    @Test
    fun `goes to the nearest one from anywhere, if there are any`() {
        assertEquals(360.dp, snapped(275.dp, listOf(360.dp, 180.dp, 20.dp), range, within = Dp.Infinity))
        assertEquals(180.dp, snapped(61.dp, listOf(360.dp, 180.dp, 20.dp), range, within = Dp.Infinity))
        assertEquals(100.dp, snapped(100.dp, listOf(20.dp), range, within = Dp.Infinity))
    }

    @Test
    fun `never snaps to what the widget doesn't allow`() = assertEquals(62.dp, snapped(62.dp, listOf(56.dp), range))

    @Test
    fun `full, half and a quarter, and clear of the buttons`() {
        assertEquals(listOf(360.dp, 180.dp, 90.dp, 288.dp), widgetSnapWidths(360.dp, buttonsReach = 60.dp, centered = false))
        assertEquals(listOf(360.dp, 180.dp, 90.dp, 216.dp), widgetSnapWidths(360.dp, buttonsReach = 60.dp, centered = true))
    }

    @Test
    fun `without buttons beside it, there's nothing to clear`() =
        assertEquals(listOf(360.dp, 180.dp, 90.dp), widgetSnapWidths(360.dp, buttonsReach = (-20).dp, centered = false))
}
