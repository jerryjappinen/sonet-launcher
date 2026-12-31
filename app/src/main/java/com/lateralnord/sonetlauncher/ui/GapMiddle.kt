package com.lateralnord.sonetlauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/** From [top] to [bottom], in root coordinates. */
data class Extent(val top: Float, val bottom: Float) {
    val center get() = (top + bottom) / 2
}

/**
 * The middle of the empty space around [y], between the nearest of [contents] above and below.
 * With nothing on one side, it's [edge] away from the other.
 */
fun gapMiddle(contents: Collection<Extent>, y: Float, edge: Float): Float {
    val above = contents.filter { it.center < y }.maxOfOrNull { it.bottom }
    val below = contents.filter { it.center >= y }.minOfOrNull { it.top }
    return when {
        above != null && below != null -> (above + below) / 2
        below != null -> below - edge
        above != null -> above + edge
        else -> y
    }
}

/**
 * Where the things to see in a list are (icons, titles, widgets), without the space around them:
 * what a [DropLine] is centered between.
 */
@Stable
class ListContents {
    private val extents = mutableStateMapOf<Any, Extent>()
    internal fun set(key: Any, extent: Extent) { extents[key] = extent }
    internal fun remove(key: Any) { extents.remove(key) }

    /** Where the one with [key] is. */
    operator fun get(key: Any): Extent? = extents[key]

    /** See [gapMiddle]. [without]: something that's not in its place now, as it's being dragged. */
    fun middleAround(y: Float, edge: Float, without: Any? = null): Float =
        gapMiddle(extents.filterKeys { it != without }.values, y, edge)
}

/** The contents of the list that a row is in. */
val LocalListContents = compositionLocalOf<ListContents?> { null }

/** Counts this as something to see in the list, for as long as it's there. */
@Composable
fun Modifier.listContent(key: Any? = null): Modifier {
    val contents = LocalListContents.current ?: return this
    val own = remember(key) { key ?: Any() }
    DisposableEffect(contents, own) { onDispose { contents.remove(own) } }
    return onGloballyPositioned {
        val top = it.positionInRoot().y
        contents.set(own, Extent(top, top + it.size.height))
    }
}
