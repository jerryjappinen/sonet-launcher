package com.lateralnord.sonetlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class GapMiddleTest {
    private val contents = listOf(Extent(0f, 40f), Extent(60f, 100f), Extent(200f, 500f))

    private fun middle(y: Float, contents: List<Extent> = this.contents) = gapMiddle(contents, y, edge = 26f)

    @Test
    fun `halfway between what's above and below, wherever in the space`() {
        assertEquals(150f, middle(101f))
        assertEquals(150f, middle(150f))
        assertEquals(150f, middle(199f))
        assertEquals(50f, middle(55f))
    }

    @Test
    fun `a little away from the first and the last`() {
        assertEquals(-26f, middle(-5f))
        assertEquals(526f, middle(600f))
    }

    @Test
    fun `stays put with nothing around`() = assertEquals(70f, middle(70f, emptyList()))

    private fun assertEquals(expected: Float, actual: Float) = assertEquals(expected, actual, 0.01f)
}
