package com.lateralnord.sonetlauncher.ui

import android.os.SystemClock
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Nested-scroll hook for a list: a drag down that *starts* while the list is already at the top
 * (or, [upward], a drag up that starts at the bottom) runs [onTrigger] as soon as it has
 * travelled [thresholdPx], while the finger is still down, without waiting for the swipe to end.
 * The home screen opens the notification shade with it, or the last folder, and an open folder
 * closes. [onThresholdReached] runs first (for haptics).
 * Scrolling to the end and continuing does not count, so a fast scroll there doesn't trigger it
 * by accident.
 */
class SwipePastEnd(
    private val listState: LazyListState,
    private val thresholdPx: Float,
    private val onThresholdReached: () -> Unit,
    private val onTrigger: () -> Unit,
    private val upward: Boolean = false,
) : NestedScrollConnection {
    private var gestureActive = false
    private var startedAtEnd = false
    private var pulled = 0f
    private var firedAt = 0L

    /** Positive when going past the end: down for the top, up for the bottom. */
    private fun outward(y: Float) = if (upward) -y else y

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        // What the swipe opens or closes takes over the touch, so the list may never see this
        // gesture end. Treat input arriving well after it fired as a new gesture.
        if (firedAt != 0L && SystemClock.uptimeMillis() - firedAt > NEW_GESTURE_AFTER_MS) reset()
        if (!gestureActive) {
            gestureActive = true
            startedAtEnd = if (upward) !listState.canScrollForward else !listState.canScrollBackward
            pulled = 0f
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || !startedAtEnd) return Offset.Zero
        if (outward(available.y) > 0f) {
            pulled += outward(available.y)
            if (firedAt == 0L && pulled >= thresholdPx) {
                firedAt = SystemClock.uptimeMillis()
                onThresholdReached()
                onTrigger()
            }
            // Consume it so the list doesn't show the stretch overscroll effect.
            return Offset(0f, available.y)
        }
        if (outward(consumed.y) < 0f) startedAtEnd = false // user scrolled into the list instead
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        reset()
        return Velocity.Zero
    }

    private fun reset() {
        gestureActive = false
        firedAt = 0L
    }

    private companion object {
        const val NEW_GESTURE_AFTER_MS = 500L
    }
}
