package com.lateralnord.sonetlauncher.ui

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppGroup
import com.lateralnord.sonetlauncher.data.MainSection
import com.lateralnord.sonetlauncher.data.withAppIn
import com.lateralnord.sonetlauncher.data.withNewFirstSection
import com.lateralnord.sonetlauncher.data.withNewSection
import java.util.UUID

/** Something an app can be dropped on: in the main list, a round button's slot, or the trash. */
sealed interface DropTarget {
    /** A place of its own among the round buttons, with [index] of the others below it: see [ButtonPlaces]. */
    data class Slot(val index: Int) : DropTarget
    /** A round button that can't take what's dragged: dropped here, it goes back to where it was. */
    data object Nowhere : DropTarget
    data class App(val key: String) : DropTarget
    data class Group(val id: String) : DropTarget
    /**
     * A [place] in folder [id], which opened during the drag: a section, the space for a new one, or an app
     * or a folder there. Null: nowhere in particular.
     */
    data class InGroup(val id: String, val place: DropTarget?) : DropTarget
    /** A section of the main list or the open folder, by the id of the divider above it (null for the first section). */
    data class Section(val dividerId: String?) : DropTarget
    /**
     * The space between two sections (above the one with divider [beforeDividerId]), or
     * between the last app and the first folder (null): dropping here makes a new section. It goes
     * below the widgets there, or right above [aboveWidget].
     */
    data class NewSection(val beforeDividerId: String?, val aboveWidget: Int? = null) : DropTarget
    /**
     * The space above the first app: dropping here makes a new section at the top, below the widgets
     * there, or right above [aboveWidget].
     */
    data class NewFirstSection(val aboveWidget: Int? = null) : DropTarget
    /** The trash, near the top right corner: dropping here offers to hide or uninstall the app. */
    data object Trash : DropTarget
}

/**
 * Drag-and-drop state for the main list, or inside an open folder, while an app or a folder is being dragged.
 * Rows register their on-screen bounds with [dropTarget]; while an app is dragged,
 * [hovered] is the target under the finger. [level] is 0 for the main list, 1 for a folder, and 2 for a folder
 * in a folder. An app can be dropped onto another to group the two, except in the last, as folders
 * don't go any deeper. A folder can only be dropped onto those in the main list.
 */
@Stable
class DragState(private val moveThresholdPx: Float, private val level: Int = 0) {
    var dragging by mutableStateOf<AppEntry?>(null)
        private set
    /** The folder being dragged, instead of an app. */
    var folder by mutableStateOf<AppGroup?>(null)
        private set
    /** Something is held, if not dragged yet. */
    val active: Boolean get() = dragging != null || folder != null
    /** Finger position in root (screen) coordinates. */
    var pointer by mutableStateOf(Offset.Zero)
        private set
    /** True once the finger moved far enough for this to count as a drag, not a press. */
    var moved by mutableStateOf(false)
        private set
    /** The app, group or gap between sections under the finger. */
    var hovered by mutableStateOf<DropTarget?>(null)
        private set
    /**
     * The section the dragged app would land in, shown live in the list. It sticks
     * while the finger is over something that isn't a section edge (another app's middle,
     * a folder, empty space), so the list doesn't jump back and forth.
     */
    var targetSection by mutableStateOf<DropTarget.Section?>(null)
        private set

    /** What's held, as a target. */
    private val held: DropTarget? get() = dragging?.let { DropTarget.App(it.key) } ?: folder?.let { DropTarget.Group(it.id) }

    /** The round buttons, from the bottom up, and where they are: they float over the list. */
    private var buttons by mutableStateOf(emptyList<DropTarget>())
    private var buttonStack: ButtonStack? = null
    /** Where among the round buttons there's room for what's dragged, if it has been over another place than it first is. */
    private var freeSlot by mutableStateOf<Int?>(null)
    /** How the round buttons are placed right now: while something is dragged, they make way for it. */
    val buttonPlaces: ButtonPlaces get() = ButtonPlaces(buttons, held.takeIf { moved }, freeSlot)

    fun setButtons(buttons: List<DropTarget>, stack: ButtonStack) {
        this.buttons = buttons
        buttonStack = stack
    }

    /** Where an app can be without leaving the folder this is for. */
    var area = Rect.Zero

    /** The folder that opened under the finger during this drag, if any: see [enter]. */
    private var entered by mutableStateOf<EnteredFolder?>(null)
    val inFolder: Boolean get() = entered != null
    /** How many folders it's in: another can have opened in that one. */
    val depth: Int get() = entered?.let { 1 + it.drag.depth } ?: 0
    /** Another state has the gesture: this is for the folder it has entered. */
    var visiting by mutableStateOf(false)
        private set
    /** Where the finger was once this folder was back after one inside it, until it has been over this one's apps. */
    private var returnedAt: Offset? = null
    private var returnedTime = 0L
    private fun onReturned() {
        returnedAt = pointer
        returnedTime = SystemClock.uptimeMillis()
    }

    private class EnteredFolder(val id: String, val drag: DragState, val onLeave: () -> Unit) {
        /** The finger has been over the folder's apps: they may not be right under it at first. */
        var reached = false
    }

    private var start = Offset.Zero
    private var ownSection: DropTarget? = null
    private val bounds = HashMap<DropTarget, Rect>()
    private val edgeTargets = HashMap<DropTarget, DropTarget>()

    /** Starts dragging [app], which currently sits in [section] (null: not in the main list). */
    fun start(app: AppEntry, position: Offset, section: DropTarget.Section?) {
        cancel()
        dragging = app
        ownSection = section
        targetSection = section
        start = position
        pointer = position
    }

    /** The same for a folder. */
    fun start(folder: AppGroup, position: Offset) {
        cancel()
        this.folder = folder
        start = position
        pointer = position
    }

    /**
     * Whether the finger has left the folder this is for. If it has just left one inside it, this one is
     * the next stop, however fast it goes. It may not be over this one's apps either, so once this
     * one has had time to show, it has to go on for a while.
     */
    fun isOut(): Boolean {
        if (inFolder) return false
        if (returnedAt != null && SystemClock.uptimeMillis() - returnedTime < ReturnMillis) {
            returnedAt = pointer
            return false
        }
        if (area.contains(pointer)) {
            returnedAt = null
            return false
        }
        return returnedAt?.let { (pointer - it).getDistance() > moveThresholdPx * LeaveThresholds } ?: true
    }

    fun move(position: Offset) {
        pointer = position
        if (!moved && (position - start).getDistance() > moveThresholdPx) moved = true
        updateHover()
        val folder = entered ?: return
        if (hovered == DropTarget.Trash) {
            folder.drag.clearHover()
            return
        }
        folder.drag.move(position)
        if (!folder.drag.isOut()) folder.reached = folder.reached || folder.drag.area.contains(position)
        else if (folder.reached) leave()
    }

    private fun clearHover() {
        hovered = null
        entered?.drag?.clearHover()
    }

    /**
     * Carries on in folder [id], which has just opened over the list: until the finger leaves the
     * folder again, what's under it is up to [folder], the state for drags inside it. The app is in
     * [section] of it (null: it's not in this folder yet). [onLeave] is to close the folder, also
     * if the drag is canceled. [returned]: from a folder inside it.
     */
    fun enter(id: String, folder: DragState, section: DropTarget.Section?, returned: Boolean = false, onLeave: () -> Unit) {
        val app = dragging ?: return
        moved = true
        folder.start(app, pointer, section)
        folder.moved = true
        folder.visiting = true
        if (returned) folder.onReturned()
        entered = EnteredFolder(id, folder, onLeave).also { it.reached = returned }
        hovered = null
    }

    private fun leave() {
        val folder = entered ?: return
        entered = null
        folder.drag.cancel()
        folder.onLeave()
        onReturned()
    }

    /**
     * Re-checks the target under the finger, e.g. after the list auto-scrolls. Near the top
     * or bottom edge of a row that has an edge target (an app row's section), the edge target
     * wins, so dropping between apps moves the app to that section and dropping onto an app
     * groups the two.
     */
    fun updateHover() {
        // Set once, and not cleared first: that would count as a change each time the finger moves,
        // and the home screen would be composed again for each.
        val target = targetAtPointer()
        if (target is DropTarget.Section) targetSection = target
        // Over another button, they stay as they are: it would move away from under the finger.
        if (target is DropTarget.Slot) freeSlot = target.index
        else if (target == null || target !in buttons && target != DropTarget.Nowhere) freeSlot = null
        hovered = target.takeUnless { it is DropTarget.Section }
    }

    private fun targetAtPointer(): DropTarget? {
        if (!moved) return null
        // They come first, as does the trash, which isn't near them.
        val stack = buttonStack?.takeUnless { inFolder }
        if (stack != null && stack.contains(pointer, buttonPlaces)) {
            val target = buttonPlaces.targetAt(stack.bottom - pointer.y, stack.size, stack.gap)
            return if (folder != null && target is DropTarget.App) DropTarget.Nowhere else target
        }
        folder?.let { held ->
            if (level > 0) return null
            return bounds.entries.firstOrNull { (target, rect) -> target is DropTarget.Group && target.id != held.id && rect.contains(pointer) }?.key
        }
        val app = dragging ?: return null
        // Everything else is behind the folder.
        if (inFolder) return DropTarget.Trash.takeIf { bounds[it]?.contains(pointer) == true }
        val self = DropTarget.App(app.key)
        // The trash floats over the list, so it comes first.
        val (target, rect) = bounds.entries.firstOrNull { (target, rect) -> target == DropTarget.Trash && rect.contains(pointer) }
            ?: bounds.entries.firstOrNull { (_, rect) -> rect.contains(pointer) }
            ?: return null
        val edge = edgeTargets[target]
        val margin = rect.height / 4
        val nearEdge = pointer.y < rect.top + margin || pointer.y > rect.bottom - margin
        return when {
            edge != null && (level == 2 || nearEdge || target == self) -> edge
            target == self -> null
            else -> target
        }
    }

    /**
     * Ends an app drag and returns where the app was dropped (an app, folder, or its new
     * section), or null if it wasn't really dragged. Dropped in a folder it entered, the folder
     * stays open.
     */
    fun finish(): Pair<AppEntry, DropTarget?>? {
        val folder = entered
        if (folder != null && hovered == null) {
            entered = null
            val result = folder.drag.finish()?.let { (app, place) -> app to (place as? DropTarget.InGroup ?: DropTarget.InGroup(folder.id, place)) }
            cancel()
            return result
        }
        val result = dragging?.takeIf { moved }?.let { it to (hovered ?: targetSection?.takeUnless { t -> t == ownSection }) }
        cancel()
        return result
    }

    /** The same for a folder: where it was dropped, if that's on another one. */
    fun finishFolder(): Pair<AppGroup, DropTarget?>? {
        val result = folder?.takeIf { moved }?.let { it to hovered }
        cancel()
        return result
    }

    fun cancel() {
        leave()
        dragging = null
        folder = null
        visiting = false
        returnedAt = null
        ownSection = null
        targetSection = null
        moved = false
        hovered = null
        freeSlot = null
    }

    /** Where [target]'s row is on screen, if it's currently laid out. */
    fun boundsOf(target: DropTarget): Rect? = bounds[target]

    internal fun register(target: DropTarget, rect: Rect) { bounds[target] = rect }

    internal fun setEdge(target: DropTarget, edge: DropTarget?) {
        if (edge != null) edgeTargets[target] = edge else edgeTargets.remove(target)
    }

    internal fun unregister(target: DropTarget) {
        bounds.remove(target)
        edgeTargets.remove(target)
    }
}

/** How far to go on to leave a folder too, right after leaving one inside it: this many times what counts as moving. */
private const val LeaveThresholds = 6
/** How long a folder stays at least, after one inside it. */
private const val ReturnMillis = 400L

/**
 * Marks a row as a drop target, tracking its position as the list scrolls. [edge], if given,
 * is the target for the row's top and bottom quarters. [extendBelowPx] and [extendAbovePx] make
 * the target reach further down or up than the row itself, e.g. into empty space around the list.
 */
@Composable
fun Modifier.dropTarget(
    state: DragState,
    target: DropTarget,
    edge: DropTarget? = null,
    extendBelowPx: Float = 0f,
    extendAbovePx: Float = 0f,
): Modifier {
    DisposableEffect(state, target) { onDispose { state.unregister(target) } }
    DisposableEffect(state, target, edge) {
        state.setEdge(target, edge)
        onDispose { }
    }
    return onGloballyPositioned {
        if (extendBelowPx == 0f && extendAbovePx == 0f) {
            state.register(target, it.boundsInRoot())
        } else {
            // Not boundsInRoot: that's clipped, and empty (Rect.Zero) for a row with no height.
            val top = it.positionInRoot()
            state.register(
                target,
                Rect(top.x, top.y - extendAbovePx, top.x + it.size.width, top.y + it.size.height + extendBelowPx),
            )
        }
    }
}

/**
 * Long press without a drag. [onLongPress] fires as soon as the press is recognized, and [onEnd]
 * when the finger lifts or the gesture is canceled. With [minMillis], the press takes at least
 * that long.
 */
@Composable
fun Modifier.longPress(key: Any, minMillis: Long = 0, onLongPress: () -> Unit, onEnd: () -> Unit): Modifier =
    longPressDrag(key, minMillis = minMillis, onLongPress = { onLongPress() }, onDrag = {}, onRelease = onEnd, onCancel = onEnd)

/**
 * The pointer [id], once it has been down for a long press and at least [minMillis], or null if it
 * lifted or moved before that, or something else (like scrolling) used it.
 */
private suspend fun AwaitPointerEventScope.awaitLongPress(id: PointerId, minMillis: Long): PointerInputChange? {
    val longPress = awaitLongPressOrCancellation(id) ?: return null
    val remaining = minMillis - viewConfiguration.longPressTimeoutMillis
    if (remaining <= 0) return longPress
    var latest = longPress
    val ended = withTimeoutOrNull(remaining) {
        while (true) {
            // Last, after anything else that might use it.
            val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == id }
            if (change == null || !change.pressed || change.isConsumed) break
            if ((change.position - longPress.position).getDistance() > viewConfiguration.touchSlop) break
            latest = change
        }
        true
    }
    return if (ended == null) latest else null
}

/**
 * As [awaitLongPress], from [down]. A press long enough for it shows [ripples] meanwhile, where
 * the finger is.
 */
private suspend fun AwaitPointerEventScope.awaitLongPressWithRipples(
    down: PointerInputChange,
    minMillis: Long,
    ripples: PressRipples?,
    holder: CoordinatesHolder,
): PointerInputChange? {
    if (ripples == null || minMillis <= PressRippleStartMillis) return awaitLongPress(down.id, minMillis)
    ripples.start(holder.toRoot(down.position))
    try {
        return awaitLongPress(down.id, minMillis)
    } finally {
        ripples.stop()
    }
}

/**
 * Long press then (optionally) drag. [onLongPress] fires when the press is recognized and
 * [onDrag] for each move, both with root coordinates; [onRelease] or [onCancel] ends it.
 * All events after the long press are consumed, so a plain tap handler on the same row
 * (placed *before* this modifier) doesn't fire on release. A touch the system cancels ends in
 * [onCancel], not [onRelease], so it never drops anything. If not [enabled], a long press is
 * nothing special: lifting the finger is a tap like any other.
 */
@Composable
fun Modifier.longPressDrag(
    key: Any,
    minMillis: Long = 0,
    enabled: Boolean = true,
    onLongPress: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onRelease: () -> Unit,
    onCancel: () -> Unit,
): Modifier {
    val currentMinMillis by rememberUpdatedState(minMillis)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnRelease by rememberUpdatedState(onRelease)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val holder = remember { CoordinatesHolder() }
    val ripples by rememberUpdatedState(LocalPressRipples.current)

    if (!enabled) return this
    return onGloballyPositioned { holder.coordinates = it }
        .pointerInput(key) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val longPress = awaitLongPressWithRipples(down, currentMinMillis, ripples, holder) ?: return@awaitEachGesture
                longPress.consume()
                currentOnLongPress(holder.toRoot(longPress.position))
                var released = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == longPress.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            // When the system cancels the touch, Compose sends a synthetic "up"
                            // that is already consumed. Only a real lift of the finger is a drop.
                            released = !change.isConsumed
                            event.changes.forEach { it.consume() }
                            break
                        }
                        event.changes.forEach { it.consume() }
                        currentOnDrag(holder.toRoot(change.position))
                    }
                } finally {
                    if (released) currentOnRelease() else currentOnCancel()
                }
            }
        }
}

/** Where the main list's rows are on screen, so a press can tell whether it landed on one. */
class OccupiedAreas {
    private val areas = HashMap<Any, Rect>()
    internal fun set(key: Any, rect: Rect) { areas[key] = rect }
    internal fun remove(key: Any) { areas.remove(key) }
    operator fun contains(point: Offset): Boolean = at(point) != null
    /** The key of what's at [point]. */
    fun at(point: Offset): Any? = areas.entries.firstOrNull { it.value.contains(point) }?.key
}

/** Marks this row as occupied space in [areas], tracking it as the list scrolls. */
@Composable
fun Modifier.occupies(areas: OccupiedAreas, key: Any): Modifier {
    DisposableEffect(areas, key) { onDispose { areas.remove(key) } }
    return onGloballyPositioned { areas.set(key, it.boundsInRoot()) }
}

/**
 * Long press on empty space: anywhere not inside [areas]. Scrolling cancels it. As with
 * [longPress], [onLongPress] fires as soon as the press is recognized, with the position (in
 * root coordinates) where it happened, and [onEnd] when the finger lifts.
 */
@Composable
fun Modifier.longPressOnEmptySpace(
    areas: OccupiedAreas,
    minMillis: Long = 0,
    onLongPress: (Offset) -> Unit,
    onEnd: () -> Unit,
): Modifier {
    val currentMinMillis by rememberUpdatedState(minMillis)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnEnd by rememberUpdatedState(onEnd)
    val holder = remember { CoordinatesHolder() }
    val ripples by rememberUpdatedState(LocalPressRipples.current)
    return onGloballyPositioned { holder.coordinates = it }
        .pointerInput(areas) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val position = holder.toRoot(down.position)
                if (position in areas) return@awaitEachGesture
                val longPress = awaitLongPressWithRipples(down, currentMinMillis, ripples, holder) ?: return@awaitEachGesture
                currentOnLongPress(position)
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == longPress.id } ?: break
                        event.changes.forEach { it.consume() }
                        if (change.changedToUpIgnoreConsumed()) break
                    }
                } finally {
                    currentOnEnd()
                }
            }
        }
}

internal class CoordinatesHolder {
    var coordinates: LayoutCoordinates? = null
    fun toRoot(local: Offset): Offset =
        coordinates?.takeIf { it.isAttached }?.localToRoot(local) ?: local
}

internal val DragIconSize = 48.dp
internal val AutoScrollEdge = 96.dp
/** How far to scroll in each frame at most, in pixels. */
internal const val AutoScrollStep = 24f

/** How fast to scroll while something is dragged at [y]: from -1 (up, at the top edge) to 1 (down). */
internal fun edgeScrollSpeed(y: Float, edge: Float, screenHeight: Int): Float = when {
    y < edge -> -(edge - y) / edge
    y > screenHeight - edge -> (y - (screenHeight - edge)) / edge
    else -> 0f
}

/** These sections after [app] is dropped on [target], a section or the space for a new one. */
internal fun List<MainSection>.afterDrop(app: AppEntry, target: DropTarget): List<MainSection> = when (target) {
    is DropTarget.Section -> withAppIn(app, target.dividerId)
    is DropTarget.NewSection -> withNewSection(app, target.beforeDividerId, UUID.randomUUID().toString())
    is DropTarget.NewFirstSection -> withNewFirstSection(app, UUID.randomUUID().toString())
    else -> this
}
