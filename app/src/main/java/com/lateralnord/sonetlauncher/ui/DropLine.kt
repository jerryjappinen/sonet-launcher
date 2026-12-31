package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

// The wave of Android's media player, in the notification shade.
private val WaveLength = 20.dp
private val WaveAmplitude = 1.5.dp
private val LineWidth = 2.dp
/** How long the wave takes to move by its own length: 8dp a second. */
private const val WaveMillis = 2500
/** How long a line that appears takes to go from straight to wavy. */
private const val WaveInMillis = 400

/** How long a line takes to fade in or out: hardly noticeable, but softer than a jump. */
const val LineFadeMillis = 100

/** How tall a [DropLine] is, with its waves. */
val DropLineHeight = LineWidth + WaveAmplitude * 2

/** Where something dragged will land: a wavy line that keeps moving, and starts out straight. */
@Composable
fun DropLine(color: Color, modifier: Modifier = Modifier, vertical: Boolean = false) {
    // Stands still, but wavy, if animations are turned off on the phone.
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(WaveMillis, easing = LinearEasing)),
        label = "phase",
    )
    val waviness = remember { Animatable(0f) }
    LaunchedEffect(Unit) { waviness.animateTo(1f, tween(WaveInMillis)) }
    val path = remember { Path() }
    Canvas(if (vertical) modifier.fillMaxHeight().width(DropLineHeight) else modifier.fillMaxWidth().height(DropLineHeight)) {
        val stroke = LineWidth.toPx()
        val amplitude = WaveAmplitude.toPx() * waviness.value
        val length = WaveLength.toPx()
        val step = 1.dp.toPx()
        // The round ends stay within the line's width.
        val end = (if (vertical) size.height else size.width) - stroke / 2
        // Along the line and across it.
        fun y(x: Float) = (if (vertical) center.x else center.y) + amplitude * sin(2 * PI.toFloat() * (x / length - phase))
        path.rewind()
        var x = stroke / 2
        if (vertical) path.moveTo(y(x), x) else path.moveTo(x, y(x))
        while (x < end) {
            x = (x + step).coerceAtMost(end)
            if (vertical) path.lineTo(y(x), x) else path.lineTo(x, y(x))
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
