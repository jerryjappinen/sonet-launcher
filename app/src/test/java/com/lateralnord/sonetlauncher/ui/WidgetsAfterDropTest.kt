package com.lateralnord.sonetlauncher.ui

import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.WidgetSlot
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetsAfterDropTest {
    private fun section(id: String?, vararg apps: String) = SectionKeys(id, apps.toList())

    private val old = listOf(section(null, "a", "b"), section("x", "c"), section("y", "d", "e"))
    private val widgets = listOf(
        PlacedWidget(1, WidgetSlot.BOTTOM),
        PlacedWidget(2, WidgetSlot.beforeDivider("x")),
        PlacedWidget(3, WidgetSlot.TOP),
        PlacedWidget(4, WidgetSlot.beforeDivider("x")),
        PlacedWidget(5, WidgetSlot.FOLDERS),
        PlacedWidget(6, WidgetSlot.beforeDivider("y")),
    )

    /** The list after the drop, down to the folders: sections by their apps, and widgets. */
    private fun shown(app: String, target: DropTarget, new: List<SectionKeys>, from: List<SectionKeys> = old): String {
        val after = widgetsAfterDrop(widgets, from, new, app, target, hasFolders = true)
        assertEquals(widgets.map { it.id }.toSet(), after.map { it.id }.toSet())
        fun at(slot: String) = after.filter { it.slot == slot }.map { it.id.toString() }
        return new.flatMapIndexed { i, s ->
            at(if (i == 0) WidgetSlot.TOP else WidgetSlot.beforeDivider(s.dividerId!!)) + s.apps.joinToString("")
        }.plus(at(WidgetSlot.FOLDERS)).plus("|").plus(at(WidgetSlot.BOTTOM)).joinToString(" ")
    }

    @Test
    fun `a new section goes above, between or below widgets`() {
        val new = listOf(section(null, "b"), section("n", "a"), section("x", "c"), section("y", "d", "e"))
        assertEquals("3 b a 2 4 c 6 de 5 | 1", shown("a", DropTarget.NewSection("x", aboveWidget = 2), new))
        assertEquals("3 b 2 a 4 c 6 de 5 | 1", shown("a", DropTarget.NewSection("x", aboveWidget = 4), new))
        assertEquals("3 b 2 4 a c 6 de 5 | 1", shown("a", DropTarget.NewSection("x"), new))
    }

    @Test
    fun `above or below the widget above the folders`() {
        val new = listOf(section(null, "b"), section("x", "c"), section("y", "d", "e"), section("n", "a"))
        assertEquals("3 b 2 4 c 6 de a 5 | 1", shown("a", DropTarget.NewSection(null, aboveWidget = 5), new))
        assertEquals("3 b 2 4 c 6 de 5 a | 1", shown("a", DropTarget.NewSection(null), new))
    }

    @Test
    fun `above or below the widget at the top`() {
        val new = listOf(section(null, "a"), section("n", "b"), section("x", "c"), section("y", "d", "e"))
        assertEquals("a 3 b 2 4 c 6 de 5 | 1", shown("a", DropTarget.NewFirstSection(aboveWidget = 3), new))
        assertEquals("3 a b 2 4 c 6 de 5 | 1", shown("a", DropTarget.NewFirstSection(), new))
    }

    @Test
    fun `widgets stay put when the app's own section is gone`() {
        val alone = listOf(section(null, "a", "b"), section("n", "c"), section("y", "d", "e"))
        assertEquals("3 ab c 2 4 6 de 5 | 1", shown("c", DropTarget.NewSection("x", aboveWidget = 2), alone))
        assertEquals("3 ab 2 4 6 c de 5 | 1", shown("c", DropTarget.NewSection("y"), alone))
        assertEquals("3 ab 2 4 6 cde 5 | 1", shown("c", DropTarget.Section("y"), listOf(old[0], section("y", "c", "d", "e"))))
        // The list shows it that way while the app is dragged, too.
        assertEquals("3 ab c 2 4 6 de 5 | 1", shown("c", DropTarget.NewSection("y", aboveWidget = 2), alone))
        // The first section.
        val first = listOf(section(null, "a"), section("x", "c"), section("y", "d", "e"))
        val new = listOf(section("n", "a"), section("x", "c"), section("y", "d", "e"))
        assertEquals("3 2 4 a c 6 de 5 | 1", shown("a", DropTarget.NewSection("x"), new, first))
    }

    @Test
    fun `nothing changes when the sections stay`() =
        assertEquals("3 bf 2 4 c 6 ade 5 | 1", shown("a", DropTarget.Section("y"), listOf(section(null, "b", "f"), old[1], section("y", "a", "d", "e"))))
}
