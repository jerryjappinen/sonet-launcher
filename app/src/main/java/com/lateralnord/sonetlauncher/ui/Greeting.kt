package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.lateralnord.sonetlauncher.R
import kotlin.time.Duration.Companion.milliseconds

/**
 * Welcomes a new user after the tutorial, in large [color] text in the top corner, where the tutorial was: [place] is
 * the space around it. The home screen is blurred behind it, over a [scrim]. A tap anywhere ends it early ([onDismiss]).
 */
@Composable
internal fun Greeting(visible: Boolean, color: Color, scrim: Color, centered: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, place: Modifier = Modifier) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    AnimatedVisibility(visible, modifier, enter = fadeIn(tween(GreetingFadeMillis)), exit = fadeOut(tween(GreetingFadeMillis))) {
        WallpaperScrim(scrim, centered, Modifier.fillMaxSize(), fadeY = FolderScrimFadeY)
        BoxWithConstraints(
            Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }.then(place).padding(start = GreetingMargin),
            contentAlignment = Alignment.TopEnd,
        ) {
            val text = stringResource(R.string.welcome_greeting)
            val style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.02).em,
                lineHeight = 1.1.em,
                textAlign = TextAlign.End,
                lineBreak = LineBreak.Heading,
            )
            // Large whatever the font size, and smaller only if its longest word wouldn't fit on a line.
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val size = remember(text, style, constraints.maxWidth, density) {
                with(density) {
                    val largest = GreetingSize.toSp()
                    val widest = text.split(' ').maxOf { measurer.measure(it, style.copy(fontSize = largest), softWrap = false).size.width }
                    largest * (constraints.maxWidth / widest.toFloat()).coerceAtMost(1f)
                }
            }
            // Grows out of the corner.
            val corner = TransformOrigin(if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else 0f, 0f)
            Box(Modifier.animateEnterExit(enter = scaleIn(Motion.Spread, initialScale = GreetingStartScale, transformOrigin = corner))) {
                Text(
                    text,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = color,
                    style = style.copy(fontSize = size),
                )
            }
        }
    }
}

/** How long the greeting stays, with its fade-in: 2 seconds after that. */
internal val GreetingTime = 2_500.milliseconds
internal const val GreetingFadeMillis = 500
private const val GreetingStartScale = 0.85f
private val GreetingSize = 60.dp
private val GreetingMargin = 24.dp
