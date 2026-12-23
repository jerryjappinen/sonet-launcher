package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

/** How near a snap point a finger has to be for the widget to go there already, before it's let go of. */
val WidgetSnapDistance = 16.dp

/** Between a widget and the round buttons beside it, at the width that just clears them. */
private val ButtonsClearance = 12.dp

/**
 * The widths a widget can be resized to, with [available] at most: all of it, a half, a
 * quarter, and what leaves the round buttons clear. Those reach [buttonsReach] in from the end of the
 * room there is, if at all. A [centered] widget has to leave as much on the other side.
 */
fun widgetSnapWidths(available: Dp, buttonsReach: Dp, centered: Boolean): List<Dp> {
    val clear = available - (buttonsReach + ButtonsClearance) * (if (centered) 2 else 1)
    return listOf(available, available / 2, available / 4) + listOfNotNull(clear.takeIf { buttonsReach > 0.dp && it > 0.dp })
}

/** The nearest of [points] that's [within] reach of [size] and allowed by [range], or else [size] itself. */
fun snapped(size: Dp, points: List<Dp>, range: ClosedRange<Dp>, within: Dp = WidgetSnapDistance): Dp =
    points.filter { it in range && abs((it - size).value) <= within.value }.minByOrNull { abs((it - size).value) } ?: size

/**
 * Lets an edge spring onto a snap point and off it again, instead of jumping there: [offset] is how
 * far it still is from where it should be. Away from the points, it's right at the finger.
 */
@Stable
class SnapMotion(private val scope: CoroutineScope) {
    private val away = Animatable(0f)
    val offset: Dp get() = away.value.dp

    /** The edge is going from [from] to [to], as it got onto a point or off one. */
    fun jump(from: Dp, to: Dp) {
        val start = away.value + (from - to).value
        // At once, so that it isn't drawn at [to] first.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            away.snapTo(start)
            away.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
        }
    }
}
