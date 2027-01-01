package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.geometry.Offset
import com.lateralnord.sonetlauncher.data.BUTTON_SLOTS
import kotlin.math.floor

/** Where the round buttons are on screen, in pixels: each is [size] big, with a [gap] between them, up from [bottom]. */
data class ButtonStack(val left: Float, val bottom: Float, val size: Float, val gap: Float) {
    /** With a free place, it reaches a little further up and down: the ends are easy to miss. */
    fun contains(point: Offset, places: ButtonPlaces): Boolean {
        val height = places.places.size * (size + gap) - gap
        val reach = if (places.free != null) size / 2 else 0f
        return places.places.isNotEmpty() && point.x in left..left + size && point.y in bottom - height - reach..bottom + reach
    }
}

/**
 * The places of the round [buttons], from the bottom up. While something is [dragged], one of them is for it to
 * be dropped in: the [chosen] one among the others, or else its own, or the top if it's not on a button. There's none
 * for something new if all [BUTTON_SLOTS] are taken.
 */
data class ButtonPlaces(private val buttons: List<DropTarget>, private val dragged: DropTarget?, private val chosen: Int?) {
    private val own = buttons.indexOf(dragged)
    private val others = if (own < 0) buttons else buttons - dragged!!
    /** The place for what's dragged, if there is one. */
    val free: Int? = when {
        dragged == null -> null
        own >= 0 -> chosen ?: own
        buttons.size < BUTTON_SLOTS -> chosen ?: buttons.size
        else -> null
    }?.coerceIn(0, others.size)
    /** What's in each place: null is [free]. */
    val places: List<DropTarget?> = this.free?.let { others.take(it) + null + others.drop(it) } ?: others
    /** There's a free place to show: what's dragged isn't on a button itself. */
    val showsFree: Boolean get() = free != null && own < 0

    /** Where [button] is, from the bottom (0). */
    fun placeOf(button: DropTarget): Int = places.indexOf(button.takeIf { it != dragged })

    /**
     * What's at [height] above the bottom of the lowest one: the middle half of a button is the button, to drop
     * things on. Nearer to its edges, or between two, is the place there. As the buttons move apart for it,
     * that's then also what's there.
     */
    fun targetAt(height: Float, size: Float, gap: Float): DropTarget? {
        val place = floor((height + gap / 2) / (size + gap)).toInt().coerceIn(places.indices)
        val button = places[place]
        val below = places.take(place).count { it != null }
        val within = height - place * (size + gap)
        return when {
            button == null -> DropTarget.Slot(below)
            free == null -> button.takeIf { within in 0f..size }
            within < size / 4 -> DropTarget.Slot(below)
            within > size * 3 / 4 -> DropTarget.Slot(below + 1)
            else -> button
        }
    }
}
