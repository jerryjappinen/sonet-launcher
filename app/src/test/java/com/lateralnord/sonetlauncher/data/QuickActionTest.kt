package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickActionTest {
    private fun choose(fixed: Int, changing: Int) =
        chooseQuickActions(List(fixed) { "f${it + 1}" }, List(changing) { "c${it + 1}" })

    @Test
    fun `a few all show, those that are always there first`() {
        assertEquals(emptyList<String>(), choose(0, 0))
        assertEquals(listOf("f1", "c1", "c2"), choose(1, 2))
        assertEquals(listOf("f1", "f2", "f3", "c1"), choose(3, 1))
    }

    @Test
    fun `there are never more than four`() {
        assertEquals(listOf("f1", "f2", "f3", "f4"), choose(6, 0))
        assertEquals(listOf("c1", "c2", "c3", "c4"), choose(0, 6))
        assertEquals(listOf("f1", "c1", "c2", "c3"), choose(1, 6))
    }

    @Test
    fun `with many of both, there's room for two that change`() {
        assertEquals(listOf("f1", "f2", "c1", "c2"), choose(6, 6))
        assertEquals(listOf("f1", "f2", "f3", "c1"), choose(6, 1))
    }

    @Test
    fun `the longer label is used unless it's too long`() {
        assertEquals("Start stopwatch", quickActionLabel("Start", "Start stopwatch"))
        assertEquals("Start", quickActionLabel("Start", "Start the stopwatch right away"))
        assertEquals("Start", quickActionLabel("Start", " "))
        assertEquals("Start stopwatch", quickActionLabel(null, "Start stopwatch"))
        assertEquals(null, quickActionLabel("", null))
    }
}
