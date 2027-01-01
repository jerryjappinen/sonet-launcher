package com.lateralnord.sonetlauncher.ui

// How the home screen moves out of the way of an open folder and of the launcher preferences' sheet.

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

// Opening or closing a folder, what's on screen fades out first ([FolderFadeOutMillis]), and
// what replaces it starts fading in partway through ([FolderFadeInDelayMillis]), overlapping
// only the end of the fade-out, so the two barely show on top of each other.
internal const val FolderFadeOutMillis = 140
internal const val FolderFadeInDelayMillis = 80
internal const val FolderFadeInMillis = 200
// Closing is a little faster: the user is done with the folder.
internal const val FolderCloseFadeOutMillis = 100
internal const val FolderCloseFadeInDelayMillis = 55
internal const val FolderCloseFadeInMillis = 150
/** How far to swipe down on an open folder to go through all of its closing. */
internal val FolderPullDistance = 240.dp
/** How much of the way from a folder to the home screen a swipe back goes, before it's closed. */
internal const val FolderBackShare = 0.4f
/**
 * A part of the home screen (its list, or one round button) while a folder is open over it
 * ([folderShown]): scaled down towards its own center by up to [shrink], as far as [shrunk] (0 to 1),
 * blurred and faded by [fade] (0 to 1) to a faint trace of itself, and hidden from screen readers.
 */
internal fun Modifier.homeContent(folderShown: Boolean, fade: Float, shrunk: () -> Float, shrink: Float = HomeButtonShrink): Modifier = this
    .graphicsLayer {
        val scale = 1f - shrink * shrunk()
        scaleX = scale
        scaleY = scale
        alpha = 1f - (1f - HomeTraceAlpha) * fade
        // Decal: the blur fades out past the edges rather than smearing them.
        val blur = HomeBlur.toPx() * fade
        renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
    }
    .then(if (folderShown) Modifier.clearAndSetSemantics { } else Modifier)

/** What's behind search, blurred and faded by [fade] (0 to 1) as [homeContent] is, and hidden from screen readers while it's [open]. */
internal fun Modifier.behindSearch(open: Boolean, fade: () -> Float): Modifier = this
    .fadedBehind(fade)
    .then(if (open) Modifier.clearAndSetSemantics { } else Modifier)

/** Blurred and faded by [fade] (0 to 1), as [homeContent] is, behind something that's open over it. */
internal fun Modifier.fadedBehind(fade: () -> Float): Modifier = graphicsLayer {
    val faded = fade()
    alpha = 1f - (1f - HomeTraceAlpha) * faded
    val blur = HomeBlur.toPx() * faded
    renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
}

/** How much smaller the home screen's list gets, and a round button. */
internal const val HomeListShrink = 0.04f
internal const val HomeButtonShrink = 0.08f

/** How much of the home screen still shows behind an open folder, and how blurred it is. */
internal const val HomeTraceAlpha = 0.5f
internal val HomeBlur = 20.dp

/** How much smaller the list gets while the launcher preferences are open. */
internal const val SheetListShrink = 0.06f
/** Between the sheet and the list, or the round buttons, above it. */
internal val SheetListGap = 16.dp

/**
 * How far up to move something out of the sheet's way, [liftAt] a height it covers. Until the
 * sheet is where it first opens to, [openHeight], it moves evenly with [progress] (0 to 1) towards
 * where it'll be then, so that it starts and ends with the list's shrink. Beyond that, as the sheet
 * is pulled further up, it also moves as far as the sheet's top does.
 */
internal inline fun sheetLift(cover: Float, openHeight: Float, progress: Float, liftAt: (Float) -> Float): Float {
    if (openHeight <= 0f || progress <= 0f) return 0f
    val atOpen = liftAt(openHeight)
    // What the sheet covers beyond where [progress] has it: nothing, while it's opening, also as
    // the list's spring goes a little past the end and back.
    val beyond = (cover - openHeight * progress).coerceAtLeast(0f)
    val further = if (beyond > 0f) liftAt(openHeight + beyond) - atOpen else 0f
    return atOpen * progress + further
}

/**
 * How the list and the round buttons follow the sheet, the same for all of them to keep them in
 * step. While the sheet is [settling], they spring to where it's going, about as fast as it does:
 * [opening], a little past it and back; closing, not, so the list doesn't get bigger than it
 * usually is. While it's dragged, they follow it closely.
 */
internal fun sheetFollowSpring(opening: Boolean, settling: Boolean) = spring(
    dampingRatio = if (settling && opening) SheetFollowBounce else Spring.DampingRatioNoBouncy,
    stiffness = when {
        !settling -> Spring.StiffnessMedium
        opening -> SheetFollowOpenStiffness
        else -> SheetFollowStiffness
    },
    // Fine enough for the list's lift, which follows the openness across much of the screen.
    visibilityThreshold = 0.0005f,
)

internal const val SheetFollowBounce = 0.75f
/** As the sheet's own (see [Motion.Sheet] and [Motion.SheetOpen]). */
internal const val SheetFollowStiffness = 500f
internal const val SheetFollowOpenStiffness = 650f

/**
 * How far up to move the list, scaled by [scale] towards its top, for it to end at [top]: only
 * as far as its first item can go without leaving its usual place at the top of the screen. A list
 * that fills the screen doesn't move.
 */
internal fun LazyListLayoutInfo.liftAbove(top: Float, scale: Float): Float {
    val first = visibleItemsInfo.firstOrNull()?.takeIf { it.index == 0 } ?: return 0f
    val last = visibleItemsInfo.last()
    /** Where an item's [offset] is on the screen. */
    fun onScreen(offset: Int) = (offset + beforeContentPadding) * scale
    val room = onScreen(first.offset) - beforeContentPadding
    return (onScreen(last.offset + last.size) - top).coerceAtMost(room).coerceAtLeast(0f)
}
