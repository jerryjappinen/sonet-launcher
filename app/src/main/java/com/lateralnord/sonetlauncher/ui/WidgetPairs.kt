package com.lateralnord.sonetlauncher.ui

// Two widgets side by side: what fits, how they share the room, and where a dragged one goes beside another.

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.besideWidget

/** Between two widgets side by side. Room for the frame of one, and its handle on the other's side. */
val WidgetPairGap = 12.dp

/** How wide a widget can be, and how wide its app would have it at least, if there's room ([preferred]). */
data class WidgetWidths(val min: Dp, val max: Dp, val preferred: Dp = min)

/** Whether two widgets fit side by side in [available], at their narrowest. */
fun fitSideBySide(first: WidgetWidths, second: WidgetWidths, available: Dp): Boolean =
    first.min + second.min + WidgetPairGap <= available

/** How wide each of the two is, with [split] of what's [available] for the first. They have to fit. */
fun pairWidths(split: Float, first: WidgetWidths, second: WidgetWidths, available: Dp): Pair<Dp, Dp> {
    val room = available - WidgetPairGap
    val start = (room * split).coerceIn(firstWidthRange(first, second, available))
    // One that can't be that wide leaves some of it empty.
    return start to (room - start).coerceIn(second.min, second.max.coerceAtLeast(second.min))
}

/** How narrow and how wide the first of two can be, for the second to fit too. */
fun firstWidthRange(first: WidgetWidths, second: WidgetWidths, available: Dp): ClosedRange<Dp> {
    val most = available - WidgetPairGap - second.min
    return first.min..first.max.coerceAtMost(most).coerceAtLeast(first.min)
}

/** Where the first of two ends up when they're resized: a third, a half or two thirds, or as far as either goes. */
fun pairSnapWidths(range: ClosedRange<Dp>, available: Dp): List<Dp> {
    val room = available - WidgetPairGap
    return listOf(room / 3, room / 2, room * 2 / 3, range.start, range.endInclusive).filter { it in range }
}

/**
 * How two widgets share a row when [added] is dropped beside [existing], which is [width] wide (null: all the
 * way), as the part of the room for [existing]. All the way, it makes room for half. If not, it stays as
 * it is, or gets as much narrower as [added] needs. Null if they don't fit.
 */
fun shareFor(existing: WidgetWidths, width: Dp?, added: WidgetWidths, available: Dp): Float? {
    if (!fitSideBySide(existing, added, available)) return null
    val room = available - WidgetPairGap
    val wanted = if (width == null || width >= room) room / 2 else minOf(width, room - minOf(added.preferred, room / 2).coerceAtLeast(added.min))
    return wanted.coerceIn(firstWidthRange(existing, added, available)) / room
}

/**
 * Next to widget [widgetId]: [after] it, towards the end of the row, or before it. [split] is the part of
 * the room for the first of the two.
 */
data class Beside(val widgetId: Int, val after: Boolean, val split: Float)

/** What a finger at the side of a widget means. */
sealed interface SideDrop {
    /** Goes there. */
    data class Fits(val beside: Beside) : SideDrop
    /** They're too wide: it goes below widget [widgetId] instead. */
    data class Below(val widgetId: Int) : SideDrop
}

/**
 * Whether widget [draggedId], held at [x] and [y], would go beside another: over the outer third of one that has
 * a row to itself, or the empty space next to it, but not near its top or bottom, which is for above and
 * below. [frames] is where a widget is on screen, and [share] is [shareFor] a widget and the dragged one. Null: not beside any.
 */
fun sideDrop(
    widgets: List<PlacedWidget>,
    draggedId: Int,
    frames: (id: Int) -> Rect?,
    x: Float,
    y: Float,
    edge: Float,
    rtl: Boolean,
    share: (PlacedWidget) -> Float?,
): SideDrop? {
    val partner = widgets.besideWidget(draggedId)
    val target = widgets.find { other ->
        if (other.id == draggedId) return@find false
        val beside = widgets.besideWidget(other.id)
        if (beside != null && beside.id != draggedId) return@find false
        val frame = frames(other.id) ?: return@find false
        val inset = minOf(edge, frame.height / 5)
        y > frame.top + inset && y < frame.bottom - inset
    } ?: return null
    val frame = frames(target.id) ?: return null
    val right = when {
        x < frame.left + frame.width / 3 -> false
        x > frame.right - frame.width / 3 -> true
        else -> return null
    }
    val after = right != rtl
    val part = share(target) ?: return SideDrop.Below(target.id)
    if (partner?.id == target.id) {
        // They already share it: the same way as now, or the other way around.
        val split = (widgets.find { it.id == draggedId }?.split ?: partner.split) ?: return null
        val wasAfter = partner.split == null
        return SideDrop.Fits(Beside(target.id, after, if (after == wasAfter) split else 1 - split))
    }
    return SideDrop.Fits(Beside(target.id, after, if (after) part else 1 - part))
}
