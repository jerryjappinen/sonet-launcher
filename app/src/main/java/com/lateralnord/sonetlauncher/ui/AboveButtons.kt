package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.data.BUTTON_SLOTS

/** How far up from the bottom of the screen, and how far in from the round buttons: 0 when it's in line with them. */
data class AboveButtonsPlace(val bottom: Dp, val fromButtons: Dp)

/**
 * The place of search and the trash: above the round buttons, within reach, or as high up as there's room for
 * ([highest]). On a screen too low for that, such as a phone on its side, they're beside the lowest one instead.
 * There's always room for one more button, which shows while an app is dragged. A button and the gap after it take [step].
 */
fun placeAboveButtons(buttons: Int, step: Dp, buttonsBottom: Dp, highest: Dp): AboveButtonsPlace {
    val clear = buttonsBottom + step * (buttons + 1).coerceAtMost(BUTTON_SLOTS)
    if (highest < clear) return AboveButtonsPlace(buttonsBottom, fromButtons = step)
    return AboveButtonsPlace((buttonsBottom + step * buttons + AboveButtonsGap).coerceAtMost(highest), fromButtons = 0.dp)
}

/** Between the round buttons and search or the trash above them, besides the gap between those: a free slot fits in it. */
private val AboveButtonsGap = 136.dp
