package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperTileSizeTest {
    @Test
    fun `on a phone, they're as wide as there's room for`() {
        assertEquals(DpSize(66.dp, 88.dp), wallpaperTileSize(DpSize(366.dp, 230.dp), columns = 5, rows = 2))
    }

    @Test
    fun `on a small phone, they're narrower, and lower if they have to be`() {
        val size = wallpaperTileSize(DpSize(312.dp, 140.dp), columns = 5, rows = 2)
        assertEquals(DpSize(56.dp, 66.dp), size)
        assertTrue(size.width * 5 + 8.dp * 4 <= 312.dp)
    }

    @Test
    fun `they're never too low to tap`() {
        assertEquals(48.dp, wallpaperTileSize(DpSize(240.dp, 20.dp), columns = 5, rows = 2).height)
        assertEquals(48.dp, wallpaperTileSize(DpSize(160.dp, 200.dp), columns = 5, rows = 2).height)
    }

    @Test
    fun `in one row, they're taller`() {
        assertEquals(DpSize(66.dp, 99.dp), wallpaperTileSize(DpSize(1000.dp, 400.dp), columns = 10, rows = 1))
    }
}
