package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class FolderSectionsTest {
    private val folder = AppGroup(
        id = "folder",
        name = "Folder",
        members = listOf("a", "b", "c", "d", "e"),
        dividers = listOf(Divider("1", listOf("c", "d")), Divider("2", listOf("e"))),
    )

    @Test
    fun newAppsJoinTheFirstSection() {
        val next = folder.with(listOf("f"))
        assertEquals(folder.members + "f", next.members)
        assertEquals(folder.dividers, next.dividers)
    }

    @Test
    fun cloneJoinsItsOriginalsSection() {
        val next = folder.with(listOf("c#11"), nextTo = "c")
        assertEquals(folder.members + "c#11", next.members)
        assertEquals(listOf("c", "d", "c#11"), next.dividers.first().members)
    }

    @Test
    fun appsAlreadyThereStayInTheirSection() = assertEquals(folder, folder.with(listOf("c", "e")))

    @Test
    fun anEmptySectionGoesWithItsDivider() {
        val next = folder.without(setOf("c", "d"))
        assertEquals(listOf("a", "b", "e"), next.members)
        assertEquals(listOf("2"), next.dividers.map { it.id })
    }

    @Test
    fun theNextSectionTakesTheFirstOnesPlace() {
        val next = folder.without(setOf("a", "b"))
        assertEquals(listOf("c", "d", "e"), next.members)
        assertEquals(listOf("2"), next.dividers.map { it.id })
    }

    @Test
    fun otherAppsLeavingChangeNothing() = assertSame(folder, folder.without(setOf("x")))

    @Test
    fun appsThatDontShowKeepTheirSection() {
        // "d" is on a round button while "b" moves into its section.
        val next = folder.withSections(listOf(null to listOf("a"), "1" to listOf("b", "c"), "2" to listOf("e")))
        assertEquals(folder.members, next.members)
        assertEquals(listOf(Divider("1", listOf("b", "c", "d")), Divider("2", listOf("e"))), next.dividers)
    }

    @Test
    fun aNewAppCanStartASection() {
        val sections = listOf(null to listOf("a", "b"), "new" to listOf("f"), "1" to listOf("c", "d"), "2" to listOf("e"))
        val next = folder.with(listOf("f")).withSections(sections)
        assertEquals(folder.members + "f", next.members)
        assertEquals(listOf("new", "1", "2"), next.dividers.map { it.id })
        assertEquals(listOf("f"), next.dividers.first().members)
    }

    @Test
    fun theFirstSectionHasNoDivider() {
        val next = folder.withSections(listOf("1" to listOf("a", "b", "c", "d"), "2" to listOf("e")))
        assertEquals(listOf(Divider("2", listOf("e"))), next.dividers)
    }
}
