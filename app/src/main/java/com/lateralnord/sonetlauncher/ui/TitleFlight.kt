package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * A folder's name on its way from its row in the main list to the top of the open folder, or back. The
 * name in both of those places stays unseen meanwhile. It can turn around halfway.
 */
@Stable
class TitleFlight(private val landing: Landing) {
    /** The folder whose name is on its way, if there is one. */
    var folder by mutableStateOf<String?>(null)
        private set
    /** From 0 (its row) to 1 (the open folder). */
    private val progress = Animatable(0f)
    private var row: Rect? = null
    private var title: Rect? = null

    /** Moves the name of [id] to the open folder, or to its row if it's not [open] any more. */
    suspend fun fly(id: String, open: Boolean) {
        // Its row may be scrolled off the screen.
        val rowNow = landing.boundsOf(LandingPlace.Folder(id))
        if (rowNow == null || (!open && folder != id && landing.boundsOf(LandingPlace.FolderTitle(id)) == null)) return stop()
        if (folder != id) {
            stop()
            row = rowNow
            progress.snapTo(if (open) 0f else 1f)
            folder = id
            landing.away += setOf(LandingPlace.Folder(id), LandingPlace.FolderTitle(id))
        }
        // The folder has only just opened.
        val ready = withTimeoutOrNull(TitleTimeout) { while (title == null && titleBounds() == null) withFrameNanos { } } != null
        if (ready) progress.animateTo(if (open) 1f else 0f, Motion.Large)
        stop()
    }

    /** The name shows in its place, wherever that is. */
    fun stop() {
        val id = folder ?: return
        landing.away -= setOf(LandingPlace.Folder(id), LandingPlace.FolderTitle(id))
        folder = null
        row = null
        title = null
    }

    private fun titleBounds() = folder?.let { landing.boundsOf(LandingPlace.FolderTitle(it)) }?.also { title = it }

    /** Where the name is now. Its ends can move, or go away, while it's on its way. */
    internal fun bounds(): Rect? {
        val t = progress.value
        val from = folder?.let { landing.boundsOf(LandingPlace.Folder(it)) }?.also { row = it } ?: row ?: return null
        return lerp(from, titleBounds() ?: title ?: from, t)
    }
}

/** The [name] that's on its way in [flight]. [style] is its row's. */
@Composable
fun FlyingTitle(flight: TitleFlight, name: String, style: RowStyle) {
    if (flight.folder == null) return
    Box(
        Modifier
            .clearAndSetSemantics {}
            .layout { measurable, constraints ->
                val text = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(0, 0) {
                    text.placeWithLayer(0, 0) {
                        val bounds = flight.bounds() ?: Rect.Zero
                        val scale = if (text.height == 0) 0f else bounds.height / text.height
                        translationX = bounds.left
                        translationY = bounds.top
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            }
    ) {
        Text(
            text = name,
            style = rowTitleStyle(style).copy(shadow = style.textShadow),
            color = style.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val TitleTimeout = 250.milliseconds
