package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.data.OwnWidget
import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.WidgetSlot
import com.lateralnord.sonetlauncher.data.widgetRows
import com.lateralnord.sonetlauncher.data.withOwnOnTop
import com.lateralnord.sonetlauncher.data.withoutWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Two widgets side by side. 1 and 2 are, at the top, then 3 by itself, and 4 at the bottom. */
class WidgetPairsTest {
    private val between = WidgetSlot.beforeDivider("1")
    private val slots = listOf(WidgetSlot.TOP, between, WidgetSlot.BOTTOM)
    private val widgets = listOf(
        PlacedWidget(1, WidgetSlot.TOP, width = 200f),
        PlacedWidget(2, WidgetSlot.TOP, split = 0.25f),
        PlacedWidget(3, WidgetSlot.TOP),
        PlacedWidget(4, WidgetSlot.BOTTOM),
    )

    private fun List<PlacedWidget>.rows() = slots.map { slot -> inSlot(slot, slots).widgetRows().map { row -> row.map { it.id } } }
    private fun List<PlacedWidget>.drop(id: Int, drop: WidgetDrop) = applyWidgetDrop(this, id, drop, slots)

    @Test
    fun `two share a row`() = assertEquals(listOf(listOf(listOf(1, 2), listOf(3)), listOf(), listOf(listOf(4))), widgets.rows())

    @Test
    fun `never three`() {
        val three = widgets.map { if (it.id == 3) it.copy(split = 0.5f) else it }
        assertEquals(listOf(listOf(1, 2), listOf(3)), three.rows().first())
    }

    @Test
    fun `without one, the other is as it was before, and not beside the next`() {
        assertEquals(listOf(PlacedWidget(2, WidgetSlot.TOP), widgets[2], widgets[3]), widgets.withoutWidget(1))
        assertEquals(listOf(widgets[0], widgets[2], widgets[3]), widgets.withoutWidget(2))
        val after = listOf(widgets[2], widgets[0], widgets[1])
        assertEquals(listOf(listOf(3), listOf(2)), after.withoutWidget(1).rows().first())
    }

    @Test
    fun `one goes before or after another`() {
        val after = widgets.drop(4, WidgetDrop(WidgetSlot.TOP, 0, Beside(3, after = true, split = 0.5f)))
        assertEquals(listOf(listOf(listOf(1, 2), listOf(3, 4)), listOf(), listOf()), after.rows())
        val before = widgets.drop(4, WidgetDrop(WidgetSlot.TOP, 0, Beside(3, after = false, split = 0.5f)))
        assertEquals(listOf(listOf(listOf(1, 2), listOf(4, 3)), listOf(), listOf()), before.rows())
    }

    @Test
    fun `one leaves another for a third`() {
        val next = widgets.drop(1, WidgetDrop(WidgetSlot.BOTTOM, 0, Beside(4, after = true, split = 0.4f)))
        assertEquals(listOf(listOf(listOf(2), listOf(3)), listOf(), listOf(listOf(4, 1))), next.rows())
        assertEquals(200f, next.first { it.id == 1 }.width)
    }

    @Test
    fun `they change places`() {
        val next = widgets.drop(1, WidgetDrop(WidgetSlot.TOP, 0, Beside(2, after = true, split = 0.75f)))
        assertEquals(listOf(listOf(2, 1), listOf(3)), next.rows().first())
        assertEquals(0.75f, next.first { it.id == 1 }.split)
        assertNull(next.first { it.id == 2 }.split)
    }

    @Test
    fun `one goes to a row of its own`() {
        assertEquals(listOf(listOf(2), listOf(1), listOf(3)), widgets.drop(1, WidgetDrop(WidgetSlot.TOP, 1)).rows().first())
        assertEquals(listOf(listOf(2), listOf(1), listOf(3)), widgets.drop(2, WidgetDrop(WidgetSlot.TOP, 0)).rows().first())
    }

    @Test
    fun `nothing goes between two, or beside them`() {
        assertEquals(listOf(listOf(1, 2), listOf(4), listOf(3)), widgets.drop(4, WidgetDrop(WidgetSlot.TOP, 1)).rows().first())
        val beside = WidgetDrop(WidgetSlot.TOP, 2, Beside(1, after = true, split = 0.5f))
        assertEquals(listOf(listOf(1, 2), listOf(4), listOf(3)), widgets.drop(4, beside).rows().first())
        val media = PlacedWidget(-3, WidgetSlot.BOTTOM, own = OwnWidget.Media)
        assertEquals(listOf(listOf(1, 2), listOf(-3), listOf(3)), widgets.withOwnOnTop(media) { it.id == 1 }.rows().first())
    }

    @Test
    fun `they stay together as an app starts a section above them`() {
        val old = listOf(SectionKeys(null, listOf("a", "b")))
        val new = listOf(SectionKeys(null, listOf("a")), SectionKeys("1", listOf("b")))
        val next = widgetsAfterDrop(widgets, old, new, "a", DropTarget.NewFirstSection(aboveWidget = 1), hasFolders = false)
        assertEquals(listOf(listOf(), listOf(listOf(1, 2), listOf(3)), listOf(listOf(4))), next.rows())
    }

    @Test
    fun `lines are above and below two, not between`() {
        val bounds = mapOf(
            WidgetBoundsKeys.widget(1) to Rect(0f, 0f, 400f, 100f),
            WidgetBoundsKeys.widget(2) to Rect(0f, 0f, 400f, 100f),
            WidgetBoundsKeys.widget(3) to Rect(0f, 100f, 400f, 200f),
            WidgetBoundsKeys.START_GAP to Rect(0f, 200f, 400f, 200f),
        )
        fun at(y: Float) = nearestWidgetDrop(widgets, 4, slots, bounds, y)
        assertEquals(WidgetDrop(WidgetSlot.TOP, 0) to 0f, at(40f))
        assertEquals(WidgetDrop(WidgetSlot.TOP, 2) to 100f, at(60f))
        assertEquals(WidgetDrop(WidgetSlot.TOP, 3) to 200f, widgetDropBelow(widgets, 4, 3, slots, bounds))
    }

    private val frames = mapOf(1 to Rect(20f, 0f, 190f, 100f), 2 to Rect(210f, 0f, 380f, 100f), 3 to Rect(20f, 120f, 380f, 220f))
    private fun side(id: Int, x: Float, y: Float, rtl: Boolean = false, share: Float? = 0.4f) =
        sideDrop(widgets, id, frames::get, x, y, edge = 20f, rtl = rtl) { share }

    @Test
    fun `the sides of a widget are for beside it`() {
        assertEquals(SideDrop.Fits(Beside(3, after = false, split = 0.6f)), side(4, 40f, 170f))
        assertEquals(SideDrop.Fits(Beside(3, after = true, split = 0.4f)), side(4, 360f, 170f))
        assertEquals(SideDrop.Below(3), side(4, 360f, 170f, share = null))
        assertNull("the middle", side(4, 200f, 170f))
        assertNull("near the top", side(4, 40f, 130f))
        assertNull("two already", side(4, 40f, 50f))
    }

    @Test
    fun `right to left, after is on the left`() {
        assertEquals(SideDrop.Fits(Beside(3, after = true, split = 0.4f)), side(4, 40f, 170f, rtl = true))
        assertEquals(SideDrop.Fits(Beside(3, after = false, split = 0.6f)), side(4, 360f, 170f, rtl = true))
    }

    @Test
    fun `two that share a row keep their widths`() {
        assertEquals("its own place", SideDrop.Fits(Beside(1, after = true, split = 0.25f)), side(2, 300f, 50f))
        assertEquals("the other side", SideDrop.Fits(Beside(1, after = false, split = 0.75f)), side(2, 30f, 50f))
        assertEquals("its own place", SideDrop.Fits(Beside(2, after = false, split = 0.25f)), side(1, 230f, 50f))
        assertEquals("they don't fit on this screen", SideDrop.Below(2), side(1, 230f, 50f, share = null))
    }

    private fun widths(min: Int, preferred: Int = min, max: Int = 1000) = WidgetWidths(min.dp, max.dp, preferred.dp)
    // 300 for both.
    private val available = 300.dp + WidgetPairGap

    @Test
    fun `a full width widget makes room for half`() {
        assertEquals(0.5f, shareFor(widths(100), null, widths(100), available))
        assertEquals("as much as it can", 0.6f, shareFor(widths(180), null, widths(100), available)!!, 0.001f)
        assertEquals("more, if the other needs it", 0.4f, shareFor(widths(100), null, widths(180), available)!!, 0.001f)
        assertNull(shareFor(widths(180), null, widths(130), available))
    }

    @Test
    fun `a narrower one stays as it is, if there's room`() {
        assertEquals(0.3f, shareFor(widths(50), 90.dp, widths(100), available)!!, 0.001f)
        assertEquals("for its usual width", 0.6f, shareFor(widths(50), 200.dp, widths(100, preferred = 120), available)!!, 0.001f)
        assertEquals("up to half", 0.5f, shareFor(widths(50), 200.dp, widths(100, preferred = 250), available)!!, 0.001f)
    }

    @Test
    fun `both keep to how narrow and wide they can be`() {
        assertEquals(100.dp to 200.dp, pairWidths(0.1f, widths(100), widths(100), available))
        assertEquals(200.dp to 100.dp, pairWidths(0.9f, widths(100), widths(100), available))
        assertEquals(150.dp to 120.dp, pairWidths(0.5f, widths(100), widths(100, max = 120), available))
        assertEquals(100.dp..200.dp, firstWidthRange(widths(100), widths(100), available))
    }

    @Test
    fun `they snap to thirds and halves, where they can`() {
        assertEquals(listOf(100.dp, 150.dp, 200.dp, 90.dp, 210.dp), pairSnapWidths(90.dp..210.dp, available))
        assertEquals(listOf(150.dp, 140.dp, 160.dp), pairSnapWidths(140.dp..160.dp, available))
    }
}
