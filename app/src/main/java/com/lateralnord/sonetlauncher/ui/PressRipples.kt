package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Ripples from where a finger holds a press that takes a long time, such as the one that opens the
 * launcher preferences while they're locked: so it's clear something is happening. The first comes
 * [PressRippleStartMillis] after the finger goes down, then one every second, until the press ends.
 * With Android's animations turned off, ripples would be over at once: a ring stays there instead.
 */
@Stable
class PressRipples internal constructor(private val scope: CoroutineScope) {
    internal class Ripple(val at: Offset) {
        val progress = Animatable(0f)
    }

    internal val ripples = mutableStateListOf<Ripple>()
    /** Where the ring that doesn't move is, if there's one. */
    internal var ring by mutableStateOf<Offset?>(null)
        private set
    private var job: Job? = null

    /** The finger went down at [at], in root coordinates. */
    fun start(at: Offset) {
        stop()
        job = scope.launch {
            delay(PressRippleStartMillis)
            if (scope.animationsOff) {
                ring = at
                return@launch
            }
            while (true) {
                val ripple = Ripple(at)
                ripples += ripple
                // Not a child of this job: a ripple that has started finishes, even once the press ends.
                scope.launch {
                    try {
                        ripple.progress.animateTo(1f, tween(PressRippleMillis, easing = LinearOutSlowInEasing))
                    } finally {
                        ripples -= ripple
                    }
                }
                delay(PressRippleEveryMillis)
            }
        }
    }

    /** The press ended: it was long enough, or the finger lifted or moved. */
    fun stop() {
        job?.cancel()
        job = null
        ring = null
    }
}

/** Where long presses that take a long time show their ripples; none if not provided. */
val LocalPressRipples = staticCompositionLocalOf<PressRipples?> { null }

@Composable
fun rememberPressRipples(): PressRipples {
    val scope = rememberCoroutineScope()
    return remember(scope) { PressRipples(scope) }
}

/** Draws [ripples] in [color], over whatever is below. Touches go through it. */
@Composable
fun PressRippleLayer(ripples: PressRipples, color: Color, modifier: Modifier = Modifier) {
    if (ripples.ripples.isEmpty() && ripples.ring == null) return
    Canvas(modifier) {
        fun circle(at: Offset, radius: Float, strength: Float) {
            drawCircle(color.copy(alpha = PressRippleFillAlpha * strength), radius, at)
            drawCircle(color.copy(alpha = PressRippleRingAlpha * strength), radius, at, style = Stroke(width = PressRippleRing.toPx()))
        }
        ripples.ring?.let { circle(it, PressRingRadius.toPx(), strength = 1f) }
        val from = PressRippleFrom.toPx()
        val to = PressRippleTo.toPx()
        for (ripple in ripples.ripples) {
            val progress = ripple.progress.value
            circle(ripple.at, lerp(from, to, progress), strength = 1f - progress)
        }
    }
}

/** How long a press must be before it shows ripples. */
const val PressRippleStartMillis = 2_000L
private const val PressRippleEveryMillis = 1_000L
private const val PressRippleMillis = 900
private val PressRippleFrom = 16.dp
private val PressRippleTo = 112.dp
/** Of the ring that stays: big enough to be seen around a finger. */
private val PressRingRadius = 56.dp
private val PressRippleRing = 2.dp
private const val PressRippleRingAlpha = 0.7f
private const val PressRippleFillAlpha = 0.15f
