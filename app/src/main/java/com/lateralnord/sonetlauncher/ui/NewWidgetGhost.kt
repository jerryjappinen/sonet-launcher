package com.lateralnord.sonetlauncher.ui

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer

/** A widget held in the sheet, and dragged out of it once it has [moved]. */
@Stable
internal class NewWidgetDrag(val info: AppWidgetProviderInfo, val start: Offset) {
    var pointer by mutableStateOf(start)
    var moved by mutableStateOf(false)
    /** The widget as it looks in the sheet. */
    var picture by mutableStateOf<ImageBitmap?>(null)
}

/** What follows the finger while a new widget is dragged: its picture, centered on the finger. */
@Composable
internal fun NewWidgetGhost(held: NewWidgetDrag) {
    val picture = held.picture ?: return
    Image(
        picture,
        contentDescription = null,
        modifier = Modifier
            .fromTopLeft()
            .graphicsLayer {
                translationX = held.pointer.x - size.width / 2
                translationY = held.pointer.y - size.height / 2
                alpha = NewWidgetAlpha
            },
    )
}

/** So the line where the widget lands shows through. */
internal const val NewWidgetAlpha = 0.85f
