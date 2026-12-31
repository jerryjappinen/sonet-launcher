package com.lateralnord.sonetlauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * The folder that's open on the main level, or inside another folder. There are two places for it, taking
 * turns: an app dragged out of the folder in one can be held over another folder, which then opens in the
 * other place. The first one has to stay (unseen) until the finger lifts, or the drag would end.
 * [drags] are for dragging inside the folder in each place.
 */
@Stable
internal class FolderLevel(val drags: List<DragState>) {
    /** Its id, or [HIDDEN_APPS]. */
    var open by mutableStateOf<String?>(null)
    /**
     * Where on screen (y, in pixels) the open folder's row was when it was opened: the folder's
     * apps appear around there. Null (the hidden apps, opened from a menu): mid-screen.
     */
    var anchorY by mutableStateOf<Float?>(null)
    /** Where [open] is, 0 or 1. */
    var place by mutableIntStateOf(0)
    /** The folder in the other place, and its [anchorY]. */
    var behind by mutableStateOf<String?>(null)
        private set
    private var behindAnchorY by mutableStateOf<Float?>(null)

    /** For drags inside the open folder. */
    val drag: DragState get() = drags[place]

    fun idAt(place: Int) = if (place == this.place) open else behind
    fun anchorAt(place: Int) = if (place == this.place) anchorY else behindAnchorY

    /** Closes [id], if it's still what's in [place]. */
    fun close(place: Int, id: String?) {
        if (idAt(place) != id) return
        if (place == this.place) open = null else behind = null
    }

    /** Opens [id] in the other place, for as long as something is dragged over it. */
    fun openOver(id: String, anchorY: Float?) {
        behind = open
        behindAnchorY = this.anchorY
        place = 1 - place
        this.anchorY = anchorY
        open = id
    }

    /** Back to how it was before [openOver]. */
    fun goBack() {
        place = 1 - place
        open = behind
        anchorY = behindAnchorY
        behind = null
    }

    fun forgetBehind() { behind = null }
}

/** The open folder, and the one that's open inside it, if any. */
@Stable
internal class OpenFolders(val top: FolderLevel, val nested: FolderLevel) {
    /** The one on the main level. The one inside it closes with it. */
    var open: String?
        get() = top.open
        set(id) {
            if (id == null) closedTogether = nested.open != null
            if (id != top.open) nested.open = null
            top.open = id
        }

    /** They have both just closed at once: the outer one stays out of view meanwhile. */
    var closedTogether by mutableStateOf(false)
}

@Composable
internal fun rememberOpenFolders(): OpenFolders {
    val moveThreshold = with(LocalDensity.current) { 16.dp.toPx() }
    fun new() = OpenFolders(
        top = FolderLevel(List(2) { DragState(moveThreshold, level = 1) }),
        nested = FolderLevel(List(2) { DragState(moveThreshold, level = 2) }),
    )
    val saver = listSaver<OpenFolders, Any?>(
        save = { folders -> listOf(folders.top, folders.nested).flatMap { listOf(it.open, it.anchorY, it.place) } },
        restore = { saved ->
            new().apply {
                listOf(top, nested).zip(saved.chunked(3)).forEach { (level, values) ->
                    level.open = values[0] as String?
                    level.anchorY = values[1] as Float?
                    level.place = values[2] as Int
                }
            }
        },
    )
    return rememberSaveable(saver = saver) { new() }
}
