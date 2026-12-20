package com.lateralnord.sonetlauncher.data

import androidx.compose.ui.graphics.ImageBitmap

/** Something an app offers to do right from the home screen, such as "New message": Android calls it a shortcut. */
data class QuickAction(
    val id: String,
    val label: String,
    /** Null if the app gave none, or it couldn't be drawn. */
    val icon: ImageBitmap?,
    /** Whether [icon] is in color, such as a contact's photo, and not a glyph to tint like the text. */
    val inColor: Boolean,
)

/** At most how many of an app's actions show, as in other launchers: apps are told to expect that. */
internal const val MAX_QUICK_ACTIONS = 4

/** How many of those are kept for actions that change, such as recent chats, if an app has many of both. */
private const val CHANGING_ACTIONS = 2

/** The longer label says more ("Start stopwatch", not just "Start"), but apps may make it too long. */
internal fun quickActionLabel(short: CharSequence?, long: CharSequence?): String? {
    val labels = listOf(long, short).mapNotNull { label -> label?.toString()?.trim()?.ifEmpty { null } }
    return labels.firstOrNull { it.length <= LONG_LABEL } ?: labels.lastOrNull()
}

/** How long Android tells apps that it can be. */
private const val LONG_LABEL = 25

/** The actions to show, the most important first: those an app always has ([fixed]), then those that change. */
internal fun <T> chooseQuickActions(fixed: List<T>, changing: List<T>): List<T> {
    val kept = maxOf(MAX_QUICK_ACTIONS - fixed.size, CHANGING_ACTIONS)
    val last = changing.take(kept)
    return fixed.take(MAX_QUICK_ACTIONS - last.size) + last
}
