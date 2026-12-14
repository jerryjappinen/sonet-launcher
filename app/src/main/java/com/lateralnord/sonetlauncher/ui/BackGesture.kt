package com.lateralnord.sonetlauncher.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** How far the user has swiped back over something, which follows the finger before it closes. */
@Stable
class BackGesture(private val scope: CoroutineScope) {
    private val animated = Animatable(0f)

    /** From 0 (no swipe) to 1. Read it while drawing, as it changes on every frame of a swipe. */
    val progress: Float get() = animated.value

    internal suspend fun follow(progress: Float) {
        animated.snapTo(BackEasing.transform(progress.coerceIn(0f, 1f)))
    }

    /** Back to how it was: it isn't closing after all. */
    fun release() {
        scope.launch { animated.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
    }
}

/**
 * Calls [onBack] for Back, by a swipe or the button, while [enabled]. What's closing stays as far
 * as the swipe took it, so that it goes on from there, until this is enabled again.
 */
@Composable
fun rememberBackGesture(enabled: Boolean = true, onBack: () -> Unit): BackGesture {
    val scope = rememberCoroutineScope()
    val gesture = remember(scope) { BackGesture(scope) }
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(gesture, enabled) { if (enabled) gesture.follow(0f) }
    PredictiveBackHandler(enabled) { events ->
        try {
            events.collect { gesture.follow(it.progress) }
        } catch (e: CancellationException) {
            gesture.release()
            throw e
        }
        currentOnBack()
    }
    return gesture
}

/** Moves the most at the start of a swipe, so it's seen at once, as in Android's own apps. */
private val BackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
