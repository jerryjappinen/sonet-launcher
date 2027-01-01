package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class NewAppsSectionTest {
    private val layout = SectionLayout(
        top = listOf("phone"),
        dividers = listOf(Divider("rest", listOf("maps"))),
        defaultDividerId = "rest",
    )

    @Test
    fun theFirstNewAppGetsASectionAtTheBottom() {
        val next = layout.withNewApps(listOf("game"), shown = setOf("rest"), newId = "new")
        assertEquals(listOf("rest", "new"), next.dividers.map { it.id })
        assertEquals(listOf("game"), next.dividers.last().members)
        assertEquals("new", next.newAppsDividerId)
        assertEquals(layout.defaultDividerId, next.defaultDividerId)
    }

    @Test
    fun laterNewAppsJoinItWhileItsThere() {
        val first = layout.withNewApps(listOf("game"), shown = setOf("rest"), newId = "new")
        // Moved up, above another section, it's still the one.
        val moved = first.copy(dividers = listOf(first.dividers[1], first.dividers[0]))
        val next = moved.withNewApps(listOf("chat", "news"), shown = setOf("rest", "new"), newId = "another")
        assertEquals(listOf("new", "rest"), next.dividers.map { it.id })
        assertEquals(listOf("game", "chat", "news"), next.dividers.first().members)
        assertEquals("new", next.newAppsDividerId)
    }

    @Test
    fun onceItsGoneTheyGetANewOne() {
        val first = layout.withNewApps(listOf("game"), shown = setOf("rest"), newId = "new")
        // Its only app uninstalled: the divider is still saved, but nothing shows below it.
        val next = first.withNewApps(listOf("chat"), shown = setOf("rest"), newId = "another")
        assertEquals(listOf("rest", "new", "another"), next.dividers.map { it.id })
        assertEquals(listOf("chat"), next.dividers.last().members)
        assertEquals("another", next.newAppsDividerId)
    }

    @Test
    fun appsWithASectionStayThere() {
        assertSame(layout, layout.withNewApps(listOf("phone", "maps"), shown = setOf("rest"), newId = "new"))
        val next = layout.withNewApps(listOf("maps", "game"), shown = setOf("rest"), newId = "new")
        assertEquals(listOf("maps"), next.dividers.first().members)
        assertEquals(listOf("game"), next.dividers.last().members)
    }

    @Test
    fun theAppLeftOfAFolderGetsASectionAtTheBottom() {
        // Wherever it was before it was in the folder.
        for (app in listOf("maps", "phone", "other")) {
            val next = layout.withOwnSection(app, newId = "own")
            assertEquals(Divider("own", listOf(app)), next.dividers.last())
            assertEquals(1, (next.top + next.dividers.flatMap { it.members }).count { it == app })
            assertEquals("rest", next.defaultDividerId)
        }
    }
}
