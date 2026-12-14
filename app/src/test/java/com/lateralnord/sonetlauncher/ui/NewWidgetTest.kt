package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.geometry.Rect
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
    fun `can go between the apps and the folders`() {
        val places = widgetSlots(emptyList(), hasFolders = true)
        assertEquals(listOf(WidgetSlot.TOP, WidgetSlot.FOLDERS, WidgetSlot.BOTTOM), places)
        val bounds = mapOf(
            WidgetBoundsKeys.START_GAP to Rect(0f, 100f, 400f, 100f),
            WidgetBoundsKeys.FOLDERS_GAP to Rect(0f, 500f, 400f, 520f),
            WidgetBoundsKeys.LIST_END to Rect(0f, 900f, 400f, 900f),
        )
        assertEquals(WidgetDrop(WidgetSlot.FOLDERS, 0), nearestWidgetDrop(emptyList(), NEW_WIDGET, places, bounds, 550f)?.first)
    }

    @Test
    fun `without folders, widgets above them are at the end`() {
        val places = widgetSlots(emptyList(), hasFolders = false)
        assertEquals(WidgetSlot.BOTTOM, effectiveSlot(PlacedWidget(1, WidgetSlot.FOLDERS), places))
    }

    @Test
    fun `can go at the very end`() =
        assertEquals(listOf(listOf(1, 2), listOf(), listOf(3, 9)), shown(WidgetSlot.BOTTOM, 1))

    @Test
    fun `a new section goes below the widgets between the sections`() {
        val places = listOf(WidgetSlot.TOP, between, WidgetSlot.FOLDERS, WidgetSlot.BOTTOM)
        val all = places.mapIndexed { id, slot -> PlacedWidget(id, slot) }
        val new = WidgetSlot.beforeDivider("new")
        assertEquals(
            listOf(WidgetSlot.TOP, new, WidgetSlot.FOLDERS, WidgetSlot.BOTTOM),
            widgetsAboveNewSection(all, "1", "new", places).map { it.slot },
        )
        assertEquals(
            listOf(WidgetSlot.TOP, between, new, WidgetSlot.BOTTOM),
            widgetsAboveNewSection(all, null, "new", places).map { it.slot },
        )
        // No folders.
        assertEquals(all, widgetsAboveNewSection(all, null, "new", places - WidgetSlot.FOLDERS))
    }
}
