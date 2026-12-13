package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WallpaperStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private val file by lazy { folder.root.resolve("wallpaper") }
    private val store by lazy { WallpaperStore(file) }

    @Test
    fun `every wallpaper is found by its id`() {
        Wallpaper.all.forEachIndexed { id, wallpaper ->
            store.save(wallpaper, id)
            assertEquals(wallpaper, store.withId(id))
        }
    }

    @Test
    fun `names are unique, as they're what is saved`() {
        assertEquals(Wallpaper.all.size, Wallpaper.all.distinctBy { it.name }.size)
    }

    @Test
    fun `another wallpaper has been set since`() {
        store.save(WallpaperPicture.Green, 9)
        assertNull(store.withId(96))
        assertNull(store.withId(-1))
    }

    @Test
    fun `nothing saved, or nothing that makes sense`() {
        assertNull(store.withId(1))
        listOf("", "1", "1 Gone", "Green").forEach {
            file.writeText(it)
            assertNull(store.withId(1))
        }
    }
}
