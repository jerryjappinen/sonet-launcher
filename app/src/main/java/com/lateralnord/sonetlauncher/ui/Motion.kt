package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/**
 * Springs for what moves or changes size: they settle naturally, and carry on smoothly when they're
 * interrupted. With the values of Material's motion schemes, in which fades don't bounce: those have
 * a fixed length here.
 */
object Motion {
    /** For what takes up much of the screen, such as a folder. */
    val Large: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 380f, visibilityThreshold = 0.001f)

    /** For something small, such as a row that's pressed. */
    val Small: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f, visibilityThreshold = 0.001f)

    /** For what grows out of something much smaller, such as a menu out of its button. */
    val Grow: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 800f, visibilityThreshold = 0.001f)

    /** For what goes away while it fades out: no longer than that can be seen. */
    val Exit: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f, visibilityThreshold = 0.01f)

    /** In pixels, for a sheet, which doesn't go past where it stops. */
    val Sheet: FiniteAnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 500f, visibilityThreshold = 0.5f)
}
