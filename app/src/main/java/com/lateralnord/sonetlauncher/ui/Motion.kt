package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.CoroutineScope

/**
 * Springs for what moves or changes size: they settle naturally, and carry on smoothly when they're
 * interrupted. With the values of Material's motion schemes, in which fades don't bounce: those have
 * a fixed length here.
 */
object Motion {
    /** For what takes up much of the screen, such as a folder. */
    val Large: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 380f, visibilityThreshold = 0.001f)

    /** For what spreads out within something [Large]: slower, as it's still fading in at first. */
    val Spread: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 180f, visibilityThreshold = 0.001f)

    /** For what took up much of the screen, on its way back: a little faster than [Large]. */
    val LargeBack: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 700f, visibilityThreshold = 0.001f)

    /** For what's touched: there almost at once. */
    val Press: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 3000f, visibilityThreshold = 0.001f)

    /** For what's let go of: goes a little past its usual size, and back. */
    val Release: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.5f, stiffness = 600f, visibilityThreshold = 0.0005f)

    /** For something small that comes and goes, such as a button. */
    val Small: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f, visibilityThreshold = 0.001f)

    /** For a button that turns over: slow enough to see both sides, and a little past the end. */
    val Turn: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.65f, stiffness = 250f, visibilityThreshold = 0.001f)

    /** For what grows out of something much smaller, such as a menu out of its button. */
    val Grow: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 800f, visibilityThreshold = 0.001f)

    /** For what goes away while it fades out: no longer than that can be seen. */
    val Exit: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f, visibilityThreshold = 0.01f)

    /** In pixels, for a sheet, which doesn't go past where it stops. */
    val Sheet: FiniteAnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 500f, visibilityThreshold = 0.5f)

    /** The same, as it opens: a little faster. */
    val SheetOpen: FiniteAnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 650f, visibilityThreshold = 0.5f)
}

/**
 * Whether Android's animations are turned off, for a scope from the composition. Compose then ends each
 * animation at once by itself: this is for what would be missed, or only flash by.
 */
internal val CoroutineScope.animationsOff: Boolean get() = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
