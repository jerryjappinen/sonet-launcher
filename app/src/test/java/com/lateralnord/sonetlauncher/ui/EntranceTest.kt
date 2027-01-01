package com.lateralnord.sonetlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntranceTest {
    @Test fun `the wave starts fast and slows down`() {
        val gaps = entranceStarts(11).zipWithNext { a, b -> b - a }
        assertEquals(0, entranceStarts(11).first())
        assertTrue(gaps.first() > 0)
        assertTrue(gaps.zipWithNext().all { (a, b) -> b > a })
    }

    @Test fun `a long list doesn't take longer`() {
        assertEquals(LongestWaveMillis, entranceStarts(40).last())
        assertTrue(entranceStarts(8).last() < LongestWaveMillis)
    }

    @Test fun `nothing to show, or one part, is fine`() {
        assertEquals(emptyList<Int>(), entranceStarts(0))
        assertEquals(listOf(0), entranceStarts(1))
    }

    @Test fun `parts are invisible until the entrance plays, and there is none for existing users`() {
        assertEquals(0f, Entrance(play = true).alphaOf("app"))
        assertEquals(1f, Entrance(play = false).alphaOf("app"))
        assertEquals(1f, Entrance(play = false).progressOf("app"))
    }
}
