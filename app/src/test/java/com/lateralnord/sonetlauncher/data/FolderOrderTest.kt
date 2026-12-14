package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderOrderTest {
    @Test
    fun namesStartingWithSymbolsComeLast() {
        val names = listOf("...", "Work", "(old)", "Äänet", "\u2193", "Games", "\uD83C\uDFAE Play", "2024")
        val sorted = names.sortedWith(folderOrder(String.CASE_INSENSITIVE_ORDER))
        assertEquals(listOf("2024", "Games", "Work", "Äänet"), sorted.take(4))
        assertEquals(setOf("...", "(old)", "\u2193", "\uD83C\uDFAE Play"), sorted.drop(4).toSet())
    }

    @Test
    fun lettersOfAnyAlphabetAreNotSymbols() {
        // With a kanji that takes two chars, and a name after a mark for the direction of the text.
        val names = listOf("Öljy", "éclair", "Ελλάδα", "Музыка", "漢字", "ゲーム", "한국어", "עברית", "\u200Fالعربية", "हिन्दी", "\uD842\uDFB7", "٣", "7")
        names.forEach { assertFalse(it, startsWithSymbol(it)) }
    }

    @Test
    fun punctuationArrowsAndEmojiAreSymbols() {
        // The last two are 1 and i as emoji.
        val names = listOf("...", "\u2026", "(a)", "-", "_", "#1", "\"a\"", "\u2193", "\u2605", "$", "+", "\u2764\uFE0F", "\uD83D\uDE00", "\uD83C\uDDEB\uD83C\uDDEE", "1\uFE0F\u20E3", "\u2139\uFE0F")
        names.forEach { assertTrue(it, startsWithSymbol(it)) }
    }

    @Test
    fun onlyTheStartCounts() = assertFalse(startsWithSymbol("Games \uD83C\uDFAE"))
}
