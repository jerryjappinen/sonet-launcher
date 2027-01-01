package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Slots are listed from the bottom up. */
class ButtonSlotsTest {
    private val full = listOf("camera", "wallet", "phone", "music")

    @Test
    fun `a new one goes between the others, or at either end`() {
        assertEquals(listOf("maps"), emptyList<String>().withSlotAt("maps", 0))
        assertEquals(listOf("maps", "camera", "wallet"), listOf("camera", "wallet").withSlotAt("maps", 0))
        assertEquals(listOf("camera", "maps", "wallet"), listOf("camera", "wallet").withSlotAt("maps", 1))
        assertEquals(listOf("camera", "wallet", "maps"), listOf("camera", "wallet").withSlotAt("maps", 9))
    }

    @Test
    fun `a fifth doesn't fit`() = assertEquals(full, full.withSlotAt("maps", 1))

    @Test
    fun `one that's there moves among the others`() {
        assertEquals(listOf("wallet", "phone", "music", "camera"), full.withSlotAt("camera", 3))
        assertEquals(listOf("camera", "music", "wallet", "phone"), full.withSlotAt("music", 1))
        assertEquals(full, full.withSlotAt("wallet", 1))
    }

    private val folder = AppGroup("f", "Folder", listOf("a", "b"))
    private val slots = listOf("camera", folderSlot("f"))

    private fun List<String>.after(vararg groups: AppGroup) = groups.toList().let { afterGroups(it, it.tidied()) }

    @Test
    fun `a folder stays on its button`() = assertEquals(slots, slots.after(folder))

    @Test
    fun `the last app of a folder takes over its button`() {
        assertEquals(listOf("camera", "b"), slots.after(folder.copy(members = listOf("b"))))
        assertEquals(listOf("camera", null), slots.after(folder.copy(members = emptyList())))
        assertEquals(listOf("camera", null), slots.after())
        // It has one already.
        assertEquals(listOf("b", null), listOf("b", folderSlot("f")).after(folder.copy(members = listOf("b"))))
    }

    @Test
    fun `so does what's left inside it`() {
        val inside = AppGroup("n", "Nested", listOf("c", "d"), parent = "f")
        assertEquals(slots, slots.after(folder.copy(members = listOf("a")), inside))
        assertEquals(listOf("camera", folderSlot("n")), slots.after(folder.copy(members = emptyList()), inside))
        assertEquals(listOf("camera", "c"), slots.after(folder.copy(members = emptyList()), inside.copy(members = listOf("c"))))
    }

    @Test
    fun `a folder inside another isn't on a button`() =
        assertEquals(listOf("camera", null), slots.after(folder.copy(parent = "p"), AppGroup("p", "Parent", listOf("x", "y"))))
}
