package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import kotlinx.coroutines.delay

/**
 * A short [message] (a string resource; null for none) at the top of the screen, which goes away
 * by itself: [onTimeout] is when to stop showing it. Android's own toasts are always at the bottom, where the sheet is. Touches go through
 * it, and screen readers read it out, or what [spokenInstead] has for it.
 */
@Composable
internal fun TopToast(message: Int?, onTimeout: () -> Unit) {
    // Still the last one while it goes away.
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    val currentOnTimeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        delay(ToastTime)
        currentOnTimeout()
    }
    // In the same place whether or not the status bar shows, and always below a camera at the top.
    val top = WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)
    Box(Modifier.fillMaxSize().windowInsetsPadding(top).padding(top = ToastTopGap), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
        ) {
            val spoken = shown?.let(::spokenInstead)?.let { stringResource(it) }
            Text(
                shown?.let { stringResource(it) }.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        if (spoken != null) contentDescription = spoken
                    },
            )
        }
    }
}

/** Locking is only for touch, which isn't what its messages say. */
private fun spokenInstead(message: Int): Int? = when (message) {
    R.string.locked -> R.string.a11y_locked
    R.string.unlocked -> R.string.a11y_unlocked
    else -> null
}

private val ToastTopGap = 12.dp
private const val ToastTime = 2_500L
