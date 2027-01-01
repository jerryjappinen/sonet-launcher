package com.lateralnord.sonetlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LicensesTest {
    @Test
    fun `a paragraph becomes one line, and paragraphs stay apart`() {
        val text = "\n   First line\n   and its second.\n\n      (a) Another\n          one.\n  \n   Last.\n"
        assertEquals(listOf("First line and its second.", "(a) Another one.", "Last."), reflow(text))
    }

    @Test
    fun `headings are found`() {
        fun heading(paragraph: String) = paragraph.take(headingLength(paragraph))
        for (all in listOf("PREAMBLE", "PERMISSION & CONDITIONS", "SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007", "1. Definitions.")) {
            assertEquals(all, heading(all))
        }
        assertEquals("3. Grant of Patent License.", heading("3. Grant of Patent License. Subject to the terms of this License, each"))
        for (none in listOf("This License", "1) Neither the Font Software", "(a) You must give", "THE FONT SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, AND")) {
            assertEquals("", heading(none))
        }
    }
}
