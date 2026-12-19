package com.lateralnord.sonetlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ShrinkToFitTest {
    @Test
    fun `stays at its usual size when there's room`() = assertEquals(1f, largestFit { true })

    @Test
    fun `shrinks only as much as it has to`() = assertEquals(0.9f, largestFit { it * 100 <= 91 })

    @Test
    fun `doesn't get too small to read`() = assertEquals(MinFit, largestFit { false })
}
