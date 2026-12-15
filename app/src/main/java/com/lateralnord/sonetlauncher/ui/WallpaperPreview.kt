package com.lateralnord.sonetlauncher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.ImageDecoder
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import com.lateralnord.sonetlauncher.data.Wallpaper
import com.lateralnord.sonetlauncher.data.WallpaperColor
import com.lateralnord.sonetlauncher.data.WallpaperPicture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * One of Sonet's wallpapers, shown in place of the real one before it's set: its picture (or
 * color), and whether dark text suits it, as [rememberWallpaperContrast] would find once it's set.
 */
@Immutable
class WallpaperPreview(val wallpaper: Wallpaper, val image: ImageBitmap?, val darkText: Boolean)

/**
 * The preview of [wallpaper], or null without one. Read in the background, at the screen's size; while
 * a picture is being read, the one before stays.
 */
@Composable
fun rememberWallpaperPreview(wallpaper: Wallpaper?): WallpaperPreview? {
    val context = LocalContext.current
    val screen = LocalWindowInfo.current.containerSize
    var preview by remember { mutableStateOf<WallpaperPreview?>(null) }
    LaunchedEffect(wallpaper) {
        preview = when (wallpaper) {
            null -> null
            is WallpaperColor -> WallpaperPreview(wallpaper, null, colorSupportsDarkText(wallpaper.color))
            is WallpaperPicture -> withContext(Dispatchers.IO) { readPicture(context, wallpaper, screen.width) } ?: return@LaunchedEffect
        }
    }
    return preview?.takeIf { wallpaper != null }
}

private fun readPicture(context: Context, wallpaper: WallpaperPicture, width: Int): WallpaperPreview? = runCatching {
    val source = ImageDecoder.createSource(context.resources, wallpaper.image)
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        // Never larger than it is, and software-drawn, so its colors can be read.
        if (info.size.width > width) decoder.setTargetSize(width, width * info.size.height / info.size.width)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    WallpaperPreview(wallpaper, bitmap.asImageBitmap(), WallpaperColors.fromBitmap(bitmap).supportsDarkText())
}.getOrNull()

/** Draws [preview] over all of this, as the wallpaper would be: cropped to fill it, in the middle. */
@Composable
fun WallpaperPreviewImage(preview: WallpaperPreview?, modifier: Modifier = Modifier) {
    when (val wallpaper = preview?.wallpaper) {
        null -> {}
        is WallpaperColor -> Box(modifier.background(Color(wallpaper.color)))
        is WallpaperPicture -> preview.image?.let { Image(it, contentDescription = null, modifier, contentScale = ContentScale.Crop) }
    }
}

/**
 * Waits until Android has a new wallpaper for the home screen, as told by its colors changing, or
 * for [timeoutMillis] at most.
 */
suspend fun awaitWallpaperChange(context: Context, timeoutMillis: Long) {
    val manager = WallpaperManager.getInstance(context)
    withTimeoutOrNull(timeoutMillis) {
        suspendCancellableCoroutine { done ->
            val listener = object : WallpaperManager.OnColorsChangedListener {
                override fun onColorsChanged(colors: WallpaperColors?, which: Int) {
                    if (which and WallpaperManager.FLAG_SYSTEM == 0) return
                    manager.removeOnColorsChangedListener(this)
                    if (done.isActive) done.resume(Unit)
                }
            }
            manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            done.invokeOnCancellation { manager.removeOnColorsChangedListener(listener) }
        }
    }
}
