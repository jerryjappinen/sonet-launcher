package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * How far the user has swiped down on the open folder, to close it. It doesn't move down: the swipe
 * goes through the same animation as when it's closed by a tap, which goes on from there. A swipe up
 * that opens it goes through that backwards (see [SwipeToOpenFolder]).
 */
@Stable
class FolderPull(private val scope: CoroutineScope, internal val distancePx: Float) {
    /** In pixels. Read it while drawing, as it changes on every frame of a swipe. */
    internal var offset by mutableFloatStateOf(0f)
        private set

    /** From 0 (open) to 1 (closed). */
    val progress: Float get() = (offset / distancePx).coerceIn(0f, 1f)

    /** How much of the folder has gone, from 0 to 1. As on closing, it goes before the home screen is back. */
    val folderGone: Float get() = (progress * CloseMillis / FolderCloseFadeOutMillis).coerceAtMost(1f)

    /** How much of the home screen is back, from 0 to 1. */
    val homeBack: Float get() = ((progress * CloseMillis - FolderCloseFadeInDelayMillis) / FolderCloseFadeInMillis).coerceIn(0f, 1f)

    private var job: Job? = null

    /** It's being opened by a swipe: it's where that has taken it at once, with no animation of its own. */
    var opening by mutableStateOf(false)
        private set

    /** Where the finger is, [pulled] in pixels from closed, as it opens. */
    internal fun openTo(pulled: Float) {
        opening = true
        follow(distancePx - pulled)
    }

    /** A folder has opened: fully, unless that's up to a swipe. */
    internal fun onOpened() {
        if (!opening) follow(0f)
    }

    internal fun onClosed() {
        opening = false
    }

    internal fun follow(offset: Float) {
        job?.cancel()
        this.offset = offset.coerceAtLeast(0f)
    }

    /** To where it is when it's open. */
    internal fun release(velocity: Float) {
        job?.cancel()
        job = scope.launch {
            animate(offset, 0f, velocity, spring(stiffness = Spring.StiffnessMediumLow)) { value, _ -> offset = value.coerceAtLeast(0f) }
            opening = false
        }
    }

    /** Glides on a little as it closes, rather than stopping dead. */
    internal fun letGo(velocity: Float) {
        job?.cancel()
        job = scope.launch {
            AnimationState(offset, velocity.coerceAtLeast(0f)).animateDecay(exponentialDecay(GlideFriction)) { offset = value }
        }
    }
}

/**
 * Pulls down an open folder with a swipe that starts while it [canPull] (its apps are at the top), and
 * closes it ([onClose]) if it's let go of far enough down, or while it's moving down fast.
 * [onFarEnough] is for each time it gets that far. The folder shrinks, so this has to be on something
 * around it that doesn't. A finger that's held still first is for dragging an app, or for the
 * launcher preferences.
 */
internal suspend fun PointerInputScope.detectFolderPull(
    pull: FolderPull,
    canPull: () -> Boolean,
    onFarEnough: () -> Unit,
    onClose: () -> Unit,
) = awaitEachGesture {
    // Before the apps and the list get it, to take the touch from them once it's a pull.
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    if (!canPull()) return@awaitEachGesture
    val closeAt = CloseDistance.toPx()
    val velocity = VelocityTracker().apply { addPointerInputChange(down) }
    var pulling = false
    var ended = false
    try {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
            velocity.addPointerInputChange(change)
            val moved = change.position - down.position
            if (!pulling) {
                if (change.changedToUpIgnoreConsumed()) break
                if (change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) break
                if (moved.getDistance() < viewConfiguration.touchSlop) continue
                // Scrolling, or sideways.
                if (moved.y <= abs(moved.x) || !canPull()) break
                pulling = true
            }
            if (change.changedToUpIgnoreConsumed()) {
                val speed = velocity.calculateVelocity().y
                // Already consumed: Android took the touch away.
                val closes = !change.isConsumed && canPull() &&
                    (speed > CloseSpeed.toPx() || (pull.offset >= closeAt && speed > -CloseSpeed.toPx()))
                change.consume()
                ended = true
                if (closes) {
                    pull.letGo(speed)
                    onClose()
                } else pull.release(speed)
                break
            }
            change.consume()
            val before = pull.offset
            pull.follow(moved.y - viewConfiguration.touchSlop)
            if (before < closeAt && pull.offset >= closeAt) onFarEnough()
        }
    } finally {
        if (pulling && !ended) pull.release(0f)
    }
}

/**
 * Nested-scroll hook for the home screen's list: a swipe up that starts at its bottom opens a folder
 * ([onOpen], which returns false if there isn't one), following the finger. Let go of too early, or
 * while moving back down, it closes again ([onCancel]). [onFarEnough] is for each time it gets far
 * enough, and [isOpen] for whether the folder is still there. As for [SwipePastEnd], scrolling to
 * the bottom and continuing doesn't count.
 */
internal class SwipeToOpenFolder(
    private val listState: LazyListState,
    private val pull: FolderPull,
    density: Density,
    private val onOpen: () -> Boolean,
    private val isOpen: () -> Boolean,
    private val onFarEnough: () -> Unit,
    private val onCancel: () -> Unit,
) : NestedScrollConnection {
    private val openAt = with(density) { CloseDistance.toPx() }
    private val fast = with(density) { CloseSpeed.toPx() }
    private var gestureActive = false
    private var startedAtEnd = false
    private var opening = false
    private var pulled = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (!gestureActive) {
            gestureActive = true
            startedAtEnd = !listState.canScrollForward
            opening = false
        }
        if (!opening) return Offset.Zero
        // Both ways, before the list can scroll.
        moveBy(-available.y)
        return Offset(0f, available.y)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || !startedAtEnd || opening) return Offset.Zero
        if (available.y < 0f) {
            pulled = 0f
            opening = onOpen()
            if (opening) moveBy(-available.y)
            // Consume it so the list doesn't show the stretch overscroll effect.
            return Offset(0f, available.y)
        }
        if (consumed.y > 0f) startedAtEnd = false // user scrolled into the list instead
        return Offset.Zero
    }

    private fun moveBy(distance: Float) {
        val before = pulled
        pulled = (pulled + distance).coerceIn(0f, pull.distancePx)
        // It may have been closed meanwhile, by going home.
        if (!isOpen()) return
        pull.openTo(pulled)
        if (before < openAt && pulled >= openAt) onFarEnough()
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        gestureActive = false
        if (!opening) return Velocity.Zero
        opening = false
        if (!isOpen()) return available
        val up = -available.y
        if (up > fast || (pulled >= openAt && up > -fast)) {
            pull.release(available.y)
        } else {
            pull.letGo(available.y)
            onCancel()
        }
        return available
    }
}

/** How far a swipe has to go to close or open a folder when it's let go of, and how fast, per second, is enough from anywhere. */
private val CloseDistance = 48.dp
private val CloseSpeed = 400.dp

private const val CloseMillis = FolderCloseFadeInDelayMillis + FolderCloseFadeInMillis

private const val GlideFriction = 4f
