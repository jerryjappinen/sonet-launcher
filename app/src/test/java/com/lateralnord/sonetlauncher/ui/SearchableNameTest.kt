package com.lateralnord.sonetlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchableNameTest {
    private fun match(name: String, query: String) = SearchableName(name).match(query)
    private fun find(query: String, vararg names: String) = names.toList().matching(query, ::SearchableName) { it }

    @Test
    fun `spaces and punctuation don't matter`() {
        assertEquals(NameMatch.Start, match("Play Store", "playstore"))
        assertEquals(NameMatch.Start, match("Play Store", "play st"))
        assertEquals(NameMatch.Start, match("Play Store", " Play  Store "))
        assertEquals(NameMatch.WordStart, match("Google Play Store", "playstore"))
        assertEquals(NameMatch.Start, match("Face-Time", "facetime"))
        assertEquals(NameMatch.Start, match("Facetime", "face-time"))
        assertEquals(NameMatch.Start, match("McDonald's", "mcdonalds"))
        assertEquals(NameMatch.Start, match("YouTube", "you tube"))
        assertEquals(NameMatch.Start, match("YouTube", "youtube"))
    }

    @Test
    fun `accents don't matter`() {
        assertEquals(NameMatch.Start, match("Pokémon GO", "pokemon"))
        assertEquals(NameMatch.Start, match("Pokemon", "poké"))
        assertEquals(NameMatch.Start, match("Sää", "saa"))
        assertEquals(NameMatch.Start, match("Übersetzer", "uber"))
        assertEquals(NameMatch.Start, match("Ρολόι", "ρολοι"))
        assertEquals(NameMatch.Start, match("Łódź", "lodz"))
        // Typed as separate marks.
        assertEquals(NameMatch.Start, match("Pokémon", "poke\u0301mon"))
    }

    @Test
    fun `initials match`() {
        assertEquals(NameMatch.Initials, match("Play Store", "ps"))
        assertEquals(NameMatch.Initials, match("Google Play Store", "ps"))
        assertEquals(NameMatch.Initials, match("YouTube", "yt"))
        assertNull(match("Play Store", "sp"))
    }

    @Test
    fun `words match in any order`() {
        assertEquals(NameMatch.EveryWord, match("Play Store", "store play"))
        assertEquals(NameMatch.EveryWord, match("Google Play Store", "store goo"))
        assertNull(match("Play Store", "store music"))
    }

    @Test
    fun `the middle of a word matches, but not across words`() {
        assertEquals(NameMatch.Within, match("Gmail", "mai"))
        assertEquals(NameMatch.Within, match("YouTube", "utu"))
        assertNull(match("Team App", "map"))
    }

    @Test
    fun `other scripts and symbols match`() {
        assertEquals(NameMatch.Start, match("カメラ", "カメ"))
        assertEquals(NameMatch.Start, match("कैमरा", "कैम"))
        assertNull(match("कैमरा", "कम"))
        assertEquals(NameMatch.Start, match("מצלמה", "מצ"))
        assertEquals(NameMatch.Within, match("🎵", "🎵"))
        assertEquals(NameMatch.Within, match("Disney+", "+"))
    }

    @Test
    fun `nothing typed matches nothing`() {
        assertNull(match("Play Store", ""))
        assertNull(match("Play Store", "  "))
        assertNull(match("🎵", ""))
    }

    @Test
    fun `the best matches come first`() {
        assertEquals(listOf("Maps", "Google Maps", "My Ads", "Gmail"), find("ma", "Gmail", "My Ads", "Google Maps", "Maps"))
        assertEquals(listOf("Psalms", "Play Store"), find("ps", "Play Store", "Psalms"))
    }

    @Test
    fun `the same accents come first`() {
        assertEquals(listOf("Ääni", "Aarre"), find("ä", "Aarre", "Ääni"))
        assertEquals(listOf("Zara", "Žabka"), find("z", "Žabka", "Zara"))
    }
}
