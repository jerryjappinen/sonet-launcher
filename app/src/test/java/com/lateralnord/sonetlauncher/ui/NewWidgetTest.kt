package com.lateralnord.sonetlauncher.ui

import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.WidgetSlot
import org.junit.Assert.assertEquals
import org.junit.Test

class NewWidgetTest {
    private val between = WidgetSlot.beforeDivider("1")
    private val slots = listOf(WidgetSlot.TOP, between, WidgetSlot.BOTTOM)
    private val widgets = listOf(
        PlacedWidget(1, WidgetSlot.TOP),
        PlacedWidget(2, WidgetSlot.TOP),
        PlacedWidget(3, WidgetSlot.BOTTOM),
    )

    private fun shown(slot: String, index: Int): List<List<Int>> {
        val next = withNewWidget(widgets, 9, WidgetDrop(slot, index), slots)
        return slots.map { s -> next.inSlot(s, slots).map { it.id } }
    }

    @Test
    fun `goes where it was dropped among the widgets there`() {
        assertEquals(listOf(listOf(9, 1, 2), listOf(), listOf(3)), shown(WidgetSlot.TOP, 0))
        assertEquals(listOf(listOf(1, 9, 2), listOf(), listOf(3)), shown(WidgetSlot.TOP, 1))
        assertEquals(listOf(listOf(1, 2, 9), listOf(), listOf(3)), shown(WidgetSlot.TOP, 2))
    }

    @Test
    fun `can be alone in its place`() =
        assertEquals(listOf(listOf(1, 2), listOf(9), listOf(3)), shown(between, 0))

    @Test
    fun `can go at the very end`() =
        assertEquals(listOf(listOf(1, 2), listOf(), listOf(3, 9)), shown(WidgetSlot.BOTTOM, 1))
}
