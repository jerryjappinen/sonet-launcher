package com.lateralnord.sonetlauncher.ui

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

/** For a page that scrolls in a sheet: a swipe that scrolls it to its top doesn't go on to close the sheet. */
@Composable
internal fun Modifier.stopAtTop(scroll: ScrollableState): Modifier = nestedScroll(remember(scroll) { StopAtTop(scroll) })

/** A swipe that has scrolled ends at the top. One that starts there moves the sheet. */
private class StopAtTop(private val scroll: ScrollableState) : NestedScrollConnection {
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
        if (consumed.y != 0f) scrolled = true
        return if (stops) Offset(0f, available.y) else Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        gestureActive = false
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        if (stops) Velocity(0f, available.y) else Velocity.Zero

    private val stops get() = scrolled && !scroll.canScrollBackward
}
