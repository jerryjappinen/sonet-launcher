package com.lateralnord.sonetlauncher.data

import java.io.File

/**
 * Remembers which of Sonet's wallpapers was set last, in [file], and the ID Android gave it. Every
 * wallpaper gets a new ID when it's set, by any app, so it's still in use as long as the current ID
 * is the same. That's only true on this phone: [file] mustn't be in backups.
 */
class WallpaperStore(private val file: File) {
    fun save(wallpaper: Wallpaper, id: Int) = file.writeText("$id ${wallpaper.name}")

    /** The wallpaper that was given this [id], if it's one of Sonet's. */
    fun withId(id: Int): Wallpaper? {
        val saved = runCatching { file.readText() }.getOrNull() ?: return null
        val name = saved.substringAfter(' ')
        return if (saved.substringBefore(' ') == id.toString()) Wallpaper.all.firstOrNull { it.name == name } else null
    }
}
