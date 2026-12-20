package com.lateralnord.sonetlauncher.ui

// What's selected with a keyboard, a gamepad or a switch, and where that can go.

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Something that can be on top of the rest: the home screen, an open folder, the launcher preferences. Only what's
 * in the one on top can be selected, so the selection never goes behind it. Once it's on top (again),
 * what was last selected in it is selected, or else the first thing.
 */
@Stable
class FocusLayer {
    internal class Item(val requester: FocusRequester, val first: Boolean, val over: ListEdge?) {
        var coordinates: LayoutCoordinates? = null
        val position get() = coordinates?.takeIf { it.isAttached }?.positionInRoot()
    }

    internal var onTop by mutableStateOf(true)
        private set
    private val items = mutableListOf<Item>()
    private var last: Item? = null
    private var lastInList: Item? = null
    /** What to select once this is on top again: something else may be for a moment first. */
    private var returnTo: Item? = null

    internal fun setOnTop(now: Boolean) {
        if (onTop && !now) returnTo = last
        onTop = now
    }

    internal fun onSelected(item: Item) {
        last = item
        if (item.over == null) lastInList = item
    }

    internal fun add(item: Item) { items += item }
    internal fun remove(item: Item) {
        items -= item
        if (last == item) last = null
        if (lastInList == item) lastInList = null
        if (returnTo == item) returnTo = null
    }
    internal val start get() = returnTo ?: topmost { it.first } ?: topmost { true }
    /** From beside the list, back to where it was left. */
    internal val listItem get() = lastInList ?: topmost { it.over == null }
    /** What's over the end of the list, closest to [item] in it. */
    internal fun atListEnd(item: Item): Item? {
        val y = item.position?.y ?: return null
        return items.filter { it.over == ListEdge.End && it.position != null }.minByOrNull { abs(it.position!!.y - y) }
    }

    /** They're not added from top to bottom. */
    private fun topmost(choice: (Item) -> Boolean) = items.filter { choice(it) && it.position != null }
        .minWithOrNull(compareBy({ it.position!!.y }, { it.position!!.x }))
}

/** Where something is over a list: see [focusItem]. */
internal enum class ListEdge { End, Bottom }

/** The one that what's composed in it is in. */
val LocalFocusLayer = compositionLocalOf { FocusLayer() }

@Composable
fun rememberFocusLayer(onTop: Boolean): FocusLayer {
    val layer = remember { FocusLayer() }
    val input = LocalInputModeManager.current
    SideEffect { layer.setOnTop(onTop) }
    LaunchedEffect(layer, onTop) {
        // With touch, nothing is selected.
        if (!onTop || input.inputMode != InputMode.Keyboard) return@LaunchedEffect
        // What's in it may not be there at once.
        repeat(StartFrames) {
            withFrameNanos { }
            val start = layer.start
            if (start != null && runCatching { start.requester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }
    return layer
}

/**
 * Goes before what makes something clickable: puts it in its [FocusLayer], and draws a ring around it while it's selected,
 * in [shape] and [outset] outside it (before any clip), or inside if that's negative. A null [shape] is for
 * what shows it by itself, from [onFocused]. A layer doesn't start from it unless it's a [first] choice.
 * What's [over] the edge of a list, as the round buttons are for what's [inMainList], leads back to the list, and the
 * other way around: Compose's own search for what's next doesn't expect them to overlap.
 */
@Composable
internal fun Modifier.focusItem(
    shape: Shape? = CircleShape,
    color: Color = MaterialTheme.colorScheme.onSurface,
    outset: Dp = FocusRingOutset,
    first: Boolean = true,
    over: ListEdge? = null,
    inMainList: Boolean = false,
    onFocused: (Boolean) -> Unit = {},
): Modifier {
    val layer = LocalFocusLayer.current
    val item = remember(first, over) { FocusLayer.Item(FocusRequester(), first, over) }
    var focused by remember { mutableStateOf(false) }
    DisposableEffect(layer, item) {
        layer.add(item)
        onDispose { layer.remove(item) }
    }
    return focusRequester(item.requester)
        .onFocusChanged {
            focused = it.isFocused
            if (it.isFocused) layer.onSelected(item)
            onFocused(it.isFocused)
        }
        // Never true: that would let it be selected by touch.
        .focusProperties {
            if (!layer.onTop) canFocus = false
            when (over) {
                ListEdge.End -> layer.listItem?.let { start = it.requester }
                ListEdge.Bottom -> layer.listItem?.let { up = it.requester }
                null -> if (inMainList) layer.atListEnd(item)?.let { end = it.requester }
            }
        }
        .onPlaced { item.coordinates = it }
        .then(
            if (shape == null) Modifier else Modifier.drawWithContent {
                drawContent()
                if (!focused) return@drawWithContent
                val out = outset.toPx()
                val outline = shape.createOutline(Size(size.width + 2 * out, size.height + 2 * out), layoutDirection, this)
                translate(-out, -out) { drawOutline(outline, color, style = Stroke(FocusRingWidth.toPx())) }
            }
        )
}

/**
 * Does [open] with the Menu key, or Y on a gamepad, while this is selected. Goes before [focusItem]. Nothing else
 * gets those keys then: Android would go back for a Y that nothing takes.
 */
internal fun Modifier.onMenuKey(open: (() -> Unit)?): Modifier = if (open == null) this else onKeyEvent {
    if (it.key != Key.Menu && it.key != Key.ButtonY) return@onKeyEvent false
    // As it's pressed: the same press may have just closed the menu, and its release would open it again.
    if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) open()
    true
}

internal val FocusRingWidth = 2.dp
/** The middle of the ring: leaves a gap of 2 dp. */
internal val FocusRingOutset = 3.dp
private const val StartFrames = 30
