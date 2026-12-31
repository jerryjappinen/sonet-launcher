package com.lateralnord.sonetlauncher.system

import android.media.session.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaPlaybackTest {
    private val states = mutableMapOf<String, Int?>()

    private fun shown(vararg players: Pair<String, Int?>, before: String? = null): String? {
        states.putAll(players)
        return shownPlayer(players.map { it.first }, before) { states[it] }
    }

    @Test
    fun `the one that plays is shown, whatever was before`() {
        assertEquals("b", shown("a" to PAUSED, "b" to PLAYING, before = "a"))
        assertEquals("b", shown("a" to PLAYING, "b" to PLAYING, before = "b"))
        assertEquals("a", shown("a" to PLAYING, "b" to PLAYING))
        assertEquals("b", shown("a" to PAUSED, "b" to PlaybackState.STATE_BUFFERING))
    }

    @Test
    fun `one that's paused stays, until another plays`() {
        assertEquals("b", shown("a" to PAUSED, "b" to PAUSED, before = "b"))
        assertEquals("a", shown("a" to PAUSED, "b" to PAUSED, before = "gone"))
    }

    @Test
    fun `stopped players don't count`() {
        assertNull(shown())
        assertNull(shown("a" to null, "b" to PlaybackState.STATE_NONE, "c" to PlaybackState.STATE_STOPPED, "d" to PlaybackState.STATE_ERROR, before = "c"))
        assertEquals("b", shown("a" to PlaybackState.STATE_STOPPED, "b" to PAUSED, before = "a"))
    }

    private fun buttons(previous: Boolean, next: Boolean, own: Int, keepPrevious: Boolean = false, keepNext: Boolean = false) =
        mediaButtons("previous".takeIf { previous }, "next".takeIf { next }, keepPrevious, keepNext, List(own) { "own$it" })
            .let { listOf(it.before, it.after) + it.more }

    @Test
    fun `an app's own buttons go where it has no other`() {
        assertEquals(listOf("previous", "next", "own0", "own1"), buttons(previous = true, next = true, own = 3))
        assertEquals(listOf("own0", "own1", "own2"), buttons(previous = false, next = false, own = 3))
        assertEquals(listOf("own0", "next"), buttons(previous = false, next = true, own = 1))
        assertEquals(listOf(null, null), buttons(previous = false, next = false, own = 0))
    }

    @Test
    fun `an app can keep the places of previous and next`() {
        assertEquals(listOf(null, null, "own0"), buttons(previous = false, next = false, own = 1, keepPrevious = true, keepNext = true))
        assertEquals(listOf(null, "own0"), buttons(previous = false, next = false, own = 1, keepPrevious = true))
    }

    private companion object {
        const val PLAYING = PlaybackState.STATE_PLAYING
        const val PAUSED = PlaybackState.STATE_PAUSED
    }
}
