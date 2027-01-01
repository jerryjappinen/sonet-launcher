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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * A folder's name on its way from its row in the main list to the top of the open folder, or back. The
 * name in both of those places stays unseen meanwhile. It can turn around halfway. [pulled] is how far
 * a swipe has taken it back towards its row, from 0 to 1.
 */
@Stable
class TitleFlight(private val landing: Landing, private val pulled: () -> Float) {
    /** The folder whose name is on its way, if there is one. */
    var folder by mutableStateOf<String?>(null)
        private set
    /** From 0 (its row) to 1 (the open folder). */
    private val progress = Animatable(0f)
    private val place get() = progress.value * (1f - pulled())
    /** A swipe is moving it. */
    private var held = false
    private var row: Rect? = null
    private var title: Rect? = null
    private var rowScale = 1f
    private var titleScale = 1f

    /** Moves the name of [id] to the open folder, or to its row if it's not [open] any more. */
    suspend fun fly(id: String, open: Boolean) {
        held = false
        if (!start(id, fromRow = open)) return stop()
        // The folder has only just opened.
        val ready = withTimeoutOrNull(TitleTimeout) { while (title == null && titleBounds() == null) withFrameNanos { } } != null
        if (ready) progress.animateTo(if (open) 1f else 0f, if (open) Motion.Large else Motion.LargeBack)
        if (!held) stop()
    }

    /**
     * Lets a swipe move the name of the open folder [id], until it's [letGo] of or flies on to its row.
     * If the swipe is [opening] the folder, where the name is, is all up to that.
     */
    suspend fun hold(id: String, opening: Boolean) {
        // The folder may have only just started to open.
        withTimeoutOrNull(TitleTimeout) { while (folder != id && landing.boundsOf(LandingPlace.FolderTitle(id)) == null) withFrameNanos { } }
        held = start(id, fromRow = false)
        // It may not have got all the way back to its row since the folder was last open. It would
        // stay about there, with nothing left to move it.
        if (held && opening) progress.snapTo(1f)
    }

    /** The swipe is over, and the folder still open. */
    fun letGo() {
        if (!held) return
        held = false
        // Otherwise it's still on its way there.
        if (!progress.isRunning) stop()
    }

    /** False if it can't fly: its row may be scrolled off the screen. */
    private suspend fun start(id: String, fromRow: Boolean): Boolean {
        val rowNow = landing.boundsOf(LandingPlace.Folder(id)) ?: return false
        if (folder == id) return true
        if (!fromRow && landing.boundsOf(LandingPlace.FolderTitle(id)) == null) return false
        stop()
        row = rowNow
        progress.snapTo(if (fromRow) 0f else 1f)
        folder = id
        landing.away += setOf(LandingPlace.Folder(id), LandingPlace.FolderTitle(id))
        return true
    }

    /** The name shows in its place, wherever that is. */
    fun stop() {
        held = false
        val id = folder ?: return
        landing.away -= setOf(LandingPlace.Folder(id), LandingPlace.FolderTitle(id))
        folder = null
        row = null
        title = null
        rowScale = 1f
        titleScale = 1f
    }

    private fun titleBounds() = folder?.let { landing.boundsOf(LandingPlace.FolderTitle(it)) }?.also { title = it }

    /** Where the name is now. Its ends can move, or go away, while it's on its way. */
    internal fun bounds(): Rect? {
        val t = place
        val from = folder?.let { landing.boundsOf(LandingPlace.Folder(it)) }?.also { row = it } ?: row ?: return null
        return lerp(from, titleBounds() ?: title ?: from, t)
    }

    /** How much of its shadow shows now: none in its row, which has none. */
    internal fun glow(): Float = (place / GlowFullAt).coerceIn(0f, 1f)

    /** How much larger than at the top of the folder the name is now, if it's [rowSize] times as large in its row. */
    internal fun scale(rowSize: Float): Float {
        folder?.let {
            rowScale = landing.scaleOf(LandingPlace.Folder(it)) ?: rowScale
            titleScale = landing.scaleOf(LandingPlace.FolderTitle(it)) ?: titleScale
        }
        return lerp(rowScale * rowSize, titleScale, place)
    }
}

/**
 * The [name] that's on its way in [flight]. [style] is its row's. It's the same text as at the top of
 * the open folder, so nothing about it changes as it gets there. It's drawn outside the folder, so it has to
 * fade and blur by [cover] (0 to 1) as that does, if another folder opens over it meanwhile.
 */
@Composable
fun FlyingTitle(flight: TitleFlight, name: String, style: RowStyle, cover: () -> Float) {
    if (flight.folder == null) return
    val rowSize = with(LocalDensity.current) { rowTitleStyle(style).fontSize.toPx() / FolderTitleSize.toPx() }
    Box(
        Modifier
            // Around all of the screen (see [fromTopLeft]), so that the blur isn't cut off around the name.
            .fadedBehind(cover)
            .clearAndSetSemantics {}
            .fromTopLeft()
            .layout { measurable, constraints ->
                val text = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(0, 0) {
                    text.placeWithLayer(0, 0) {
                        val bounds = flight.bounds() ?: Rect.Zero
                        val scale = flight.scale(rowSize)
                        translationX = bounds.left
                        // Heights are whole pixels, so they may not be in proportion.
                        translationY = bounds.center.y - text.height * scale / 2
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            }
    ) {
        Text(
            text = name,
            modifier = Modifier.titleGlow(style.titleGlow) { flight.glow() },
            style = folderTitleStyle(style),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** How far from its row a folder's name has its full shadow. */
private const val GlowFullAt = 0.3f

private val TitleTimeout = 250.milliseconds
