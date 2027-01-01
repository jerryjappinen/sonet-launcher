package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * A new user's first look at the home screen: its parts pop in one after the other, as a wave. Each
 * rises to its place as it grows, goes a little past it, and settles.
 * With [play] everything is invisible until [play] is called; otherwise there's no entrance.
 */
@Stable
class Entrance(play: Boolean) {
    var finished by mutableStateOf(!play)
        private set
    /** When each part starts, in milliseconds; null before the entrance does. */
    private var starts by mutableStateOf<Map<Any, Int>?>(null)
    private var elapsed by mutableFloatStateOf(0f)

    /** Pops in the parts with [keys], in that order. */
    suspend fun play(keys: List<Any>) {
        val times = entranceStarts(keys.size)
        starts = keys.zip(times).toMap()
        val length = times.lastOrNull()?.let { it + PopInMillis } ?: 0
        // Follows the system's animation speed: with animations off, everything is there at once.
        animate(0f, length.toFloat(), animationSpec = tween(length, easing = LinearEasing)) { value, _ -> elapsed = value }
        finished = true
    }

    /** For how long part [key] has been popping in, in milliseconds. Below 0 before that. */
    private fun timeOf(key: Any): Float {
        if (finished) return PopInMillis.toFloat()
        val starts = starts ?: return -1f
        // Not on screen when the entrance started: just there.
        return elapsed - (starts[key] ?: return PopInMillis.toFloat())
    }

    fun alphaOf(key: Any): Float = (timeOf(key) / PopInFadeMillis).coerceIn(0f, 1f)

    /** How far it is on its way to its place and size: from 0 to 1, and a little past that before it settles. */
    internal fun progressOf(key: Any): Float {
        val time = timeOf(key)
        return if (time <= 0f) 0f else if (time >= PopInMillis) 1f else PopIn.getValueFromNanos((time * 1_000_000).toLong())
    }
}

/**
 * Part [key] of the home screen, as far as the [entrance] has got. It grows from its center, so this
 * goes on just what can be seen of it.
 */
fun Modifier.entrance(entrance: Entrance, key: Any): Modifier =
    if (entrance.finished) this else graphicsLayer {
        val progress = entrance.progressOf(key)
        alpha = entrance.alphaOf(key)
        scaleX = PopInScale + (1f - PopInScale) * progress
        scaleY = scaleX
        translationY = PopInRise.toPx() * (1f - progress)
        // Not cut off at its bounds while it fades in, such as a shadow around it.
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

/**
 * When each of [count] parts starts to pop in, in milliseconds. The wave starts fast and slows down
 * evenly: each part waits a little longer than the one before. They're closer together if there are
 * many, so that it doesn't take longer than [LongestWaveMillis] to get to the last.
 */
internal fun entranceStarts(count: Int): List<Int> {
    val last = (count - 1).coerceAtLeast(1)
    val length = minOf(last * WaveGapMillis, LongestWaveMillis).toFloat()
    return List(count) {
        val along = it.toFloat() / last
        (length * along * (WaveStartPace + (1f - WaveStartPace) * along)).roundToInt()
    }
}

/** Between two parts, on average. */
private const val WaveGapMillis = 50
internal const val LongestWaveMillis = 800
/** The first gaps compared to the average: 1 would keep the same pace all the way. */
private const val WaveStartPace = 0.4f

/** By then, a part has settled in its place. */
internal const val PopInMillis = 550
private const val PopInFadeMillis = 140
private const val PopInScale = 0.8f
private val PopInRise = 28.dp
private val PopIn = TargetBasedAnimation(spring(dampingRatio = 0.6f, stiffness = 320f, visibilityThreshold = 0.001f), Float.VectorConverter, 0f, 1f)
/** [PopIn] over [PopInMillis], for what can't take a spring, such as one with a delay. */
internal val PopInEasing = Easing { PopIn.getValueFromNanos((it * PopInMillis * 1_000_000).toLong()) }
