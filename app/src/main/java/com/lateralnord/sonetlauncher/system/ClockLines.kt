package com.lateralnord.sonetlauncher.system

import com.lateralnord.sonetlauncher.data.PlacedWidget

/** What Sonet's clock shows below the time. [mediaLines] is how many of the widget's lines the media controls take, if any. */
data class ClockContent(val date: Boolean, val notifications: Boolean, val mediaLines: Int) {
    /** Whether there's a line of text. */
    val hasText: Boolean get() = date || notifications
}

/** For a clock that's [lines] tall, if there are any [notifications], and any [media] that it shows. The time gets the rest. */
fun clockContent(lines: Int, notifications: Boolean, media: Boolean): ClockContent {
    if (lines <= 1) return ClockContent(date = false, notifications = false, mediaLines = 0)
    // With room for one of them, it's the media controls.
    val both = media && notifications && lines > 2
    return ClockContent(
        date = !notifications && !media,
        notifications = notifications && (!media || both),
        mediaLines = if (!media) 0 else if (lines == 2 || lines == 3 && both) 1 else 2,
    )
}

/** How many lines tall a clock can be. A new one is as tall as it can be. */
const val MAX_CLOCK_LINES = PlacedWidget.MAX_LINES

/** How many lines tall a clock is. One from before that was saved gets about the height it had. */
val PlacedWidget.clockLines: Int
    get() = when {
        lines != null -> lines.coerceIn(1, MAX_CLOCK_LINES)
        height == null -> 2
        // There was no date below this.
        height < 86f -> 1
        height < 120f -> 2
        height < 168f -> 3
        else -> 4
    }
