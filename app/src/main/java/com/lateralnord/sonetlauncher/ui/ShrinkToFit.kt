package com.lateralnord.sonetlauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density

/**
 * [content] (one element) at its usual size if there's room for it, and else smaller, text and all:
 * for when Android's font or display size is set so large that it wouldn't fit. Never smaller than
 * [MinFit], so what's taller than that has to scroll. Unless it [wraps], its text has to fit on one line too.
 */
@Composable
internal fun ShrinkToFit(modifier: Modifier = Modifier, wraps: Boolean = true, content: @Composable () -> Unit) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val usual = subcompose(FitSlot.Usual, content).single()
        val fit = largestFit { scale ->
            val width = (constraints.maxWidth / scale).toInt()
            (wraps || usual.maxIntrinsicWidth(Constraints.Infinity) <= width) &&
                usual.maxIntrinsicHeight(width) * scale <= constraints.maxHeight
        }
        val shown = if (fit == 1f) usual else subcompose(FitSlot.Smaller) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density * fit, density.fontScale), content)
        }.single()
        val placeable = shown.measure(loose)
        val width = maxOf(placeable.width, constraints.minWidth)
        val height = maxOf(placeable.height, constraints.minHeight)
        layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
    }
}

private enum class FitSlot { Usual, Smaller }

/** The largest scale that [fits], in small steps from 1 down to [MinFit], which is used if nothing does. */
internal inline fun largestFit(fits: (Float) -> Boolean): Float {
    var percent = 100
    while (percent > MinFit * 100 && !fits(percent / 100f)) percent -= FitStep
    return percent / 100f
}

internal const val MinFit = 0.7f
/** In percent. */
internal const val FitStep = 2
