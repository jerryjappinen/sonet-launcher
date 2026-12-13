package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class IconFilesTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun sameIconHasTheSameName() {
        assertEquals(iconFileName("app/.Main", 0L, 95, false), iconFileName("app/.Main", 0L, 95, false))
    }

    @Test
    fun anyDifferenceGivesAnotherName() {
        val name = iconFileName("app/.Main", 0L, 95, "/data/app/1")
        assertNotEquals(name, iconFileName("app/.Main", 10L, 95, "/data/app/1"))
        assertNotEquals(name, iconFileName("app/.Main", 0L, 137, "/data/app/1"))
        assertNotEquals(name, iconFileName("app/.Main", 0L, 95, "/data/app/2"))
        assertNotEquals(iconFileName("a", "bc"), iconFileName("ab", "c"))
    }

    @Test
    fun nameIsSafeForAFile() {
        assertTrue(iconFileName("app/.Main", "../..").matches(Regex("[0-9a-f]{32}\\.png")))
    }

    @Test
    fun removesWhatIsNoLongerCurrent() {
        listOf("current.png", "old.png", "current.png.new").forEach { File(folder.root, it).writeText("") }
        IconFiles(folder.root).keepOnly(setOf("current.png", "not saved yet.png"))
        assertEquals(listOf("current.png"), folder.root.list()!!.toList())
    }

    @Test
    fun nothingToRemoveBeforeAnythingIsSaved() {
        IconFiles(File(folder.root, "missing")).keepOnly(emptySet())
    }
}
