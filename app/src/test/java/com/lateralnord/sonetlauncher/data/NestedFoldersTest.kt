package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NestedFoldersTest {
    private val files = SavedFiles()
    private val store = GroupStore(files)

    private fun group(id: String) = store.groups.value.single { it.id == id }
    private fun ids() = store.groups.value.map { it.id }

    @Test
    fun `two apps in a folder become a folder inside it`() {
        val parent = store.create("Parent", listOf("a", "b", "c"))
        val nested = store.create("Nested", listOf("a", "b"), parent = parent)
        assertEquals(listOf("c"), group(parent).members)
        assertEquals(parent, group(nested).parent)
        // One app and one folder are enough to stay a folder. It's all still there after a restart.
        assertEquals(store.groups.value, GroupStore(files).groups.value)
    }

    @Test
    fun `made from the only two apps, it takes the folder's place`() {
        val parent = store.create("Parent", listOf("a", "b"))
        val nested = store.create("Nested", listOf("a", "b"), parent = parent)
        assertEquals(listOf(nested), ids())
        assertNull(group(nested).parent)
    }

    @Test
    fun `the last app of a nested folder goes to its parent, in a section of its own`() {
        val parent = store.create("Parent", listOf("a", "b", "c", "d"), listOf(Divider("1", listOf("d"))))
        store.create("Nested", listOf("a", "b"), parent = parent)
        store.removeMember("a")
        assertEquals(listOf(parent), ids())
        assertEquals(setOf("b", "c", "d"), group(parent).members.toSet())
        assertEquals(listOf(listOf("d"), listOf("b")), group(parent).dividers.map { it.members })
        assertEquals(store.groups.value, GroupStore(files).groups.value)
    }

    @Test
    fun `it has no divider if there are no other apps`() {
        val parent = store.create("Parent", listOf("a", "b", "c", "d"))
        store.create("One", listOf("a", "b"), parent = parent)
        store.create("Two", listOf("c", "d"), parent = parent)
        store.removeMember("a")
        assertEquals(listOf("b"), group(parent).members)
        assertEquals(emptyList<Divider>(), group(parent).dividers)
    }

    @Test
    fun `the last app of a folder on the main level is reported, and only that`() {
        val left = mutableListOf<String>()
        val store = GroupStore(SavedFiles(), onUngrouped = left::add)
        store.create("Two", listOf("a", "b"))
        val three = store.create("Three", listOf("c", "d", "e"))
        store.create("In three", listOf("c", "d"), parent = three)
        store.removeMember("c")
        assertEquals(emptyList<String>(), left)
        store.removeMember("a")
        assertEquals(listOf("b"), left)
        // To another folder, which leaves one behind too.
        store.create("New", listOf("d", "x"))
        assertEquals(listOf("b", "e"), left)
    }

    @Test
    fun `an app only shown in the parent can have its own section there, and leaves it again`() {
        val parent = store.create("Parent", listOf("a", "b", "c"))
        val nested = store.create("Nested", listOf("a", "b"), parent = parent)
        store.giveOwnSection(parent, "b")
        assertEquals(listOf("c"), group(parent).members)
        assertEquals(listOf("b"), group(parent).dividers.single().members)
        assertEquals(listOf("a", "b"), group(nested).members)
        store.removeMember("a")
        assertEquals(listOf("b"), group(parent).dividers.single().members)
    }

    @Test
    fun `a folder moved into another takes the ones in it along, side by side`() {
        val into = store.create("Into", listOf("x", "y"))
        val moved = store.create("Moved", listOf("a", "b", "c", "d"))
        val nested = store.create("Nested", listOf("c", "d"), parent = moved)
        store.move(moved, into)
        assertEquals(into, group(moved).parent)
        assertEquals(into, group(nested).parent)
        assertEquals(listOf("a", "b"), group(moved).members)
        assertEquals(listOf("c", "d"), group(nested).members)
    }

    @Test
    fun `a moved folder with too few apps of its own leaves them where it goes`() {
        val into = store.create("Into", listOf("x", "y"))
        val moved = store.create("Moved", listOf("a", "c", "d"))
        val nested = store.create("Nested", listOf("c", "d"), parent = moved)
        store.move(moved, into)
        assertEquals(setOf(into, nested), ids().toSet())
        assertEquals(setOf("x", "y", "a"), group(into).members.toSet())
        assertEquals(into, group(nested).parent)
    }

    @Test
    fun `a nested folder can move out, and the folder it leaves needs two things`() {
        val parent = store.create("Parent", listOf("a", "b", "c"))
        val nested = store.create("Nested", listOf("a", "b"), parent = parent)
        store.move(nested, null)
        assertEquals(listOf(nested), ids())
        assertNull(group(nested).parent)
    }

    @Test
    fun `folders can't be in themselves, in a nested one or in one that's gone`() {
        val parent = store.create("Parent", listOf("a", "b", "c"))
        val nested = store.create("Nested", listOf("a", "b"), parent = parent)
        val other = store.create("Other", listOf("x", "y"))
        val before = store.groups.value
        store.move(other, nested)
        store.move(other, other)
        store.move(other, "gone")
        store.move(parent, nested)
        assertEquals(before, store.groups.value)
    }

    @Test
    fun `saved too deep, or in one that's gone, a folder is on the main level`() {
        val groups = listOf(
            AppGroup("1", "1", listOf("a", "b")),
            AppGroup("2", "2", listOf("c", "d"), parent = "1"),
            AppGroup("3", "3", listOf("e", "f"), parent = "2"),
            AppGroup("4", "4", listOf("g", "h"), parent = "gone"),
            AppGroup("5", "5", listOf("i", "j"), parent = "5"),
        ).tidied()
        assertEquals(listOf(null, "1", null, null, null), groups.map { it.parent })
    }

    private val saved = listOf(AppGroup("p", "Parent", listOf("a")), AppGroup("n", "Nested", listOf("b", "c"), parent = "p"))

    @Test
    fun `with one of two apps on a round button, the other shows in the parent`() {
        val shown = saved.showing(setOf("a", "b"))
        assertEquals(listOf("p" to listOf("a", "b")), shown.map { it.id to it.members })
    }

    @Test
    fun `a folder with nothing else to show makes way for the one in it`() {
        val shown = saved.showing(setOf("b", "c"))
        assertEquals(listOf("n" to null), shown.map { it.id to it.parent })
    }
}
