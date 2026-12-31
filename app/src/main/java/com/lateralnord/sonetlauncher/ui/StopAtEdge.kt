package com.lateralnord.sonetlauncher.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

/** For a row that scrolls sideways in a pager: a swipe that scrolls it to its end doesn't go on to the next page. */
@Composable
internal fun Modifier.stopAtEnd(scroll: ScrollableState): Modifier =
    // Not at the start, where the row stretches: there's no page before.
    nestedScroll(remember(scroll) { StopAtEdge(Orientation.Horizontal) { !scroll.canScrollForward } })

/** For a page that scrolls in a sheet: a swipe that scrolls it to its top doesn't go on to close the sheet. */
@Composable
internal fun Modifier.stopAtTop(scroll: ScrollableState): Modifier =
    nestedScroll(remember(scroll) { StopAtEdge(Orientation.Vertical) { !scroll.canScrollBackward } })

/**
 * Nested-scroll hook for what scrolls inside something else that moves the same way: a swipe that has scrolled
 * it ends [atEdge], rather than going on to move what it's in. One that starts there does.
 */
private class StopAtEdge(private val orientation: Orientation, private val atEdge: () -> Boolean) : NestedScrollConnection {
    private var gestureActive = false
    private var scrolled = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && !gestureActive) {
            gestureActive = true
            scrolled = false
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if ((if (orientation == Orientation.Vertical) consumed.y else consumed.x) != 0f) scrolled = true
        return when {
            !stops -> Offset.Zero
            orientation == Orientation.Vertical -> Offset(0f, available.y)
            else -> Offset(available.x, 0f)
        }
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        gestureActive = false
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = when {
        !stops -> Velocity.Zero
        orientation == Orientation.Vertical -> Velocity(0f, available.y)
        else -> Velocity(available.x, 0f)
    }

    private val stops get() = scrolled && atEdge()
}
