package com.lateralnord.sonetlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LicensesTest {
    @Test
    fun `a paragraph becomes one line, and paragraphs stay apart`() {
        val text = "\n   First line\n   and its second.\n\n      (a) Another\n          one.\n  \n   Last.\n"
        assertEquals(listOf("First line and its second.", "(a) Another one.", "Last."), reflow(text))
    }
}
