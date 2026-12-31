package com.lateralnord.sonetlauncher.data

import androidx.annotation.ColorInt
import androidx.annotation.RawRes
import com.lateralnord.sonetlauncher.R

/** A wallpaper that comes with Sonet. */
sealed interface Wallpaper {
    /** Saved by [WallpaperStore], so no two may have the same one. */
    val name: String

    companion object {
        val all: List<Wallpaper> get() = WallpaperPicture.entries + WallpaperColor.entries
    }
}

/** In the order they're shown: the light ones last. */
enum class WallpaperPicture(@param:RawRes val image: Int) : Wallpaper {
    Violet(R.raw.wallpaper_violet),
    Blue(R.raw.wallpaper_blue),
    Green(R.raw.wallpaper_green),
    Amber(R.raw.wallpaper_amber),
    Teal(R.raw.wallpaper_teal),
    Plum(R.raw.wallpaper_plum),
    Ice(R.raw.wallpaper_ice),
    Peach(R.raw.wallpaper_peach),
}

/**
 * Plain colors, in the order they're shown: from light to dark. None are in between, where neither light nor dark text is easy to read.
 */
enum class WallpaperColor(@param:ColorInt val color: Int) : Wallpaper {
    White(0xFFFFFFFF.toInt()),
    Sand(0xFFF3DBA8.toInt()),
    /** Shown as "Peach", which is a picture's name here. */
    Apricot(0xFFFFD0AE.toInt()),
    Blush(0xFFFBC8C1.toInt()),
    Lavender(0xFFD8CDF0.toInt()),
    Sky(0xFFB0D7F9.toInt()),
    Mint(0xFFB4E4DA.toInt()),
    Sage(0xFFBFE0AE.toInt()),
    Terracotta(0xFFA83C1B.toInt()),
    Burgundy(0xFF640C2A.toInt()),
    Aubergine(0xFF3C1664.toInt()),
    Navy(0xFF0A2152.toInt()),
    /** Shown as "Teal", which is a picture's name here. */
    Petrol(0xFF07454F.toInt()),
    Forest(0xFF004B29.toInt()),
    Graphite(0xFF252B38.toInt()),
    /** Fully black, so an OLED screen is off there. */
    Black(0xFF000000.toInt()),
}
