package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Where Sonet's own widgets go when they're tapped. */
class OwnWidgetPlaceTest {
    private val calendar = PlacedWidget(1, WidgetSlot.TOP)
    private val clock = PlacedWidget(-2, WidgetSlot.TOP)
    private val media = PlacedWidget(-3, WidgetSlot.BOTTOM, own = OwnWidget.Media)

    private fun List<PlacedWidget>.ids(added: PlacedWidget) =
        withOwnOnTop(added) { it.isOwn && it.own == OwnWidget.Clock }.map { it.id to it.slot }

    private fun top(vararg ids: Int) = ids.map { it to WidgetSlot.TOP }

    @Test
    fun `the clock goes above everything`() {
        val added = clock.copy(slot = WidgetSlot.BOTTOM)
        assertEquals(top(-2, -3, 1), listOf(media.copy(slot = WidgetSlot.TOP), calendar).ids(added))
        assertEquals(top(-2), emptyList<PlacedWidget>().ids(added))
    }

    @Test
    fun `the media controls go right below the clock`() {
        assertEquals(top(-2, -3, 1), listOf(clock, calendar).ids(media))
        assertEquals(top(1, -2, -3), listOf(calendar, clock).ids(media))
    }

    @Test
    fun `without a clock at the top, they go there`() {
        assertEquals(top(-3, 1), listOf(calendar).ids(media))
        assertEquals(top(-3) + (-2 to WidgetSlot.BOTTOM), listOf(clock.copy(slot = WidgetSlot.BOTTOM)).ids(media))
    }
}
