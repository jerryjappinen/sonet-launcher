package com.lateralnord.sonetlauncher.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.File
import java.security.MessageDigest

/**
 * Drawn icons, saved in [dir] so they needn't be drawn again each time Sonet starts. An icon's
 * name (see [iconFileName]) says all that it depends on: when any of that changes, it's simply not
 * found, and [keepOnly] later removes the old one. Nothing is lost if the files are: the icons are
 * drawn again.
 */
internal class IconFiles(private val dir: File) {
    /** The icon saved as [name], if there is one and it's whole: [px] on each side. */
    fun read(name: String, px: Int): Bitmap? {
        val file = File(dir, name)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.path)?.takeIf { it.width == px && it.height == px }
    }

    fun save(name: String, icon: Bitmap) {
        runCatching {
            dir.mkdirs()
            // Under another name until it's whole, in case Sonet is stopped meanwhile.
            val unfinished = File(dir, name + UNFINISHED)
            unfinished.outputStream().use { check(icon.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            check(unfinished.renameTo(File(dir, name)))
        }.onFailure { Log.w("SonetIcons", "Could not save an icon", it) }
    }

    /** Removes every file but [names]: of apps that are gone or updated, for example. */
    fun keepOnly(names: Set<String>) {
        dir.listFiles()?.forEach { if (it.name !in names) it.delete() }
    }

    private companion object {
        const val UNFINISHED = ".new"
    }
}

/** A file name for an icon that depends on [parts], and on nothing else. */
internal fun iconFileName(vararg parts: Any): String =
    MessageDigest.getInstance("SHA-256")
        // Each part's length keeps ("a", "bc") apart from ("ab", "c").
        .digest(parts.joinToString("") { part -> part.toString().let { "${it.length}:$it" } }.toByteArray())
        // Not String.format: it's slow enough to notice with many apps.
        .take(16).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') } + ".png"
