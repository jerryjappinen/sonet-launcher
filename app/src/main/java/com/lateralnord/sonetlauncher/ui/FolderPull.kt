package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * How far the user has swiped down on the open folder, to close it. It doesn't move down: the swipe
 * goes through the same animation as when it's closed by a tap, which goes on from there.
 */
@Stable
class FolderPull(private val scope: CoroutineScope, private val distancePx: Float) {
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

    internal fun follow(offset: Float) {
        job?.cancel()
        this.offset = offset.coerceAtLeast(0f)
    }

    /** Back to its place: it isn't closing after all. */
    internal fun release(velocity: Float) {
        job?.cancel()
        job = scope.launch {
            animate(offset, 0f, velocity, spring(stiffness = Spring.StiffnessMediumLow)) { value, _ -> offset = value.coerceAtLeast(0f) }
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

/** How far down a folder closes when it's let go of, and how fast, per second, is enough from anywhere. */
private val CloseDistance = 48.dp
private val CloseSpeed = 400.dp

private const val CloseMillis = FolderCloseFadeInDelayMillis + FolderCloseFadeInMillis

private const val GlideFriction = 4f
