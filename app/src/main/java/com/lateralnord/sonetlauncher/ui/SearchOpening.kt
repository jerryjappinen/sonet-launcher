package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.Density
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * How far search has opened. A swipe up from its button takes the button along with the finger, through the
 * same animation as a tap, which goes on from there when it's let go of.
 */
@Stable
class SearchOpening(private val scope: CoroutineScope, density: Density) {
    private val growth = Animatable(0f)

    /** From 0 (a button) to 1 (open). A spring's little overshoot is cut off. */
    val progress: Float get() = growth.value.coerceIn(0f, 1f)

    /** How far the button moves as search opens, in pixels. */
    internal var distancePx = 1f

    /** It's where a swipe has taken it, or on its way back from there. */
    internal var bySwipe by mutableStateOf(false)
        private set

    private val openAtPx = with(density) { SwipeOpenDistance.toPx() }
    private val fastPx = with(density) { SwipeOpenSpeed.toPx() }
    private var pulled = 0f
    /** The swipe's, for the animation that takes over from it. */
    private var speed = 0f

    /** Opens or closes, from wherever it is. */
    suspend fun animateTo(open: Boolean) {
        val velocity = speed
        speed = 0f
        if (open) bySwipe = false
        growth.animateTo(if (open) 1f else 0f, Motion.Small, initialVelocity = velocity)
    }

    /** The finger is [distance] pixels up from where the swipe started. Returns whether that's just become far enough to open it. */
    internal fun moveTo(distance: Float): Boolean {
        val before = pulled
        bySwipe = true
        pulled = distance.coerceIn(0f, distancePx)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { growth.snapTo(pulled / distancePx) }
        return before < openAt && pulled >= openAt
    }

    /** Let go of, moving at [velocity] (down, if it's above 0). Returns whether it opens; if not, it goes back. */
    internal fun release(velocity: Float, cancel: Boolean = false): Boolean {
        val opens = !cancel && (velocity < -fastPx || (pulled >= openAt && velocity < fastPx))
        pulled = 0f
        speed = if (cancel) 0f else -velocity / distancePx
        if (!opens) scope.launch { animateTo(open = false) }
        return opens
    }

    /** Less on a small screen, where the button hardly has to move. */
    private val openAt get() = minOf(openAtPx, distancePx / 2)
}

/**
 * Opens search with a swipe up that starts on its button. The button moves along, so where the finger is comes
 * from [toRoot]. [onFarEnough] is for each time it gets far enough to open when it's let go of.
 */
internal suspend fun PointerInputScope.detectSwipeUpToSearch(
    opening: SearchOpening,
    toRoot: (Offset) -> Offset,
    onFarEnough: () -> Unit,
    onOpen: () -> Unit,
) = awaitEachGesture {
    // Before the button gets it, to take the touch from it once it's a swipe.
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    val start = toRoot(down.position)
    val velocity = VelocityTracker().apply { addPosition(down.uptimeMillis, start) }
    var swiping = false
    var ended = false
    try {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
            val at = toRoot(change.position)
            velocity.addPosition(change.uptimeMillis, at)
            val moved = at.y - start.y
            if (!swiping) {
                if (change.changedToUpIgnoreConsumed()) break
                // It may go sideways first, for as long as it likes.
                if (abs(moved) < viewConfiguration.touchSlop) continue
                if (moved > 0f) break
                swiping = true
            }
            if (change.changedToUpIgnoreConsumed()) {
                // Already consumed: Android took the touch away.
                val taken = change.isConsumed
                change.consume()
                ended = true
                if (opening.release(velocity.calculateVelocity().y, cancel = taken)) onOpen()
                break
            }
            change.consume()
            if (opening.moveTo(-moved - viewConfiguration.touchSlop)) onFarEnough()
        }
    } finally {
        if (swiping && !ended) opening.release(0f, cancel = true)
    }
}
