package com.lateralnord.sonetlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** With buttons 60 high and 16 apart, from the bottom up. */
class ButtonPlacesTest {
    private val a = DropTarget.App("a")
    private val b = DropTarget.Group("b")
    private val c = DropTarget.App("c")
    private val d = DropTarget.App("d")
    private val new = DropTarget.App("new")

    private fun ButtonPlaces.at(height: Int) = targetAt(height.toFloat(), size = 60f, gap = 16f)

    @Test
    fun `nothing dragged, they're all in their place`() {
        val places = ButtonPlaces(listOf(a, b), null, null)
        assertEquals(listOf(a, b), places.places)
        assertFalse(places.showsFree)
    }

    @Test
    fun `something new goes on top at first`() {
        val places = ButtonPlaces(listOf(a, b), new, null)
        assertEquals(listOf(a, b, null), places.places)
        assertTrue(places.showsFree)
        assertEquals(DropTarget.Slot(2), places.at(180))
        assertEquals(DropTarget.Slot(0), ButtonPlaces(emptyList(), new, null).at(30))
    }

    @Test
    fun `the middle of a button is the button, and its edges are beside it`() {
        val places = ButtonPlaces(listOf(a, b), new, null)
        assertEquals(listOf(DropTarget.Slot(0), a, DropTarget.Slot(1), DropTarget.Slot(1), DropTarget.Slot(1), b, DropTarget.Slot(2)),
            listOf(5, 30, 50, 68, 80, 106, 130).map { places.at(it) })
    }

    @Test
    fun `what's under the finger stays the same as they move apart`() {
        for (dragged in listOf(new, a, b, c)) for (free in listOf(null, 0, 1, 2, 3)) for (height in 0..200) {
            val target = ButtonPlaces(listOf(a, b, c), dragged, free).at(height) as? DropTarget.Slot ?: continue
            assertEquals("$dragged $free $height", target, ButtonPlaces(listOf(a, b, c), dragged, target.index).at(height))
        }
    }

    @Test
    fun `one of them moves among the others`() {
        val places = ButtonPlaces(listOf(a, b, c), a, 2)
        assertEquals(listOf(b, c, null), places.places)
        assertEquals(2, places.placeOf(a))
        assertEquals(0, places.placeOf(b))
        assertFalse(places.showsFree)
    }

    @Test
    fun `with all four taken, something new only goes on a button`() {
        val places = ButtonPlaces(listOf(a, b, c, d), new, null)
        assertEquals(listOf(a, b, c, d), places.places)
        assertEquals(listOf(a, a, null, b), listOf(5, 58, 68, 78).map { places.at(it) })
        // Those there can still change places.
        assertEquals(DropTarget.Slot(3), ButtonPlaces(listOf(a, b, c, d), a, null).at(290))
    }
}
