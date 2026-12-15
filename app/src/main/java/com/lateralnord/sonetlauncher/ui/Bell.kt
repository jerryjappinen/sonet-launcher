package com.lateralnord.sonetlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * A bell in outline, for notifications, with a stroke across it as far as [off] (from 0, none, to
 * 1, all the way), and a gap cut around the stroke so it stands apart from the bell.
 */
@Composable
fun Bell(off: Float, color: Color, size: Dp, modifier: Modifier = Modifier) {
    // Drawn on a layer of its own, so the gap only cuts the bell, not what's behind it.
    Canvas(modifier.size(size).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val unit = this.size.minDimension / BellViewport
        scale(unit, unit, pivot = Offset.Zero) {
            val stroke = Stroke(width = BellStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val body = Path().apply {
                moveTo(6.5f, 16.5f)
                lineTo(6.5f, 11f)
                arcTo(Rect(Offset(12f, 11f), 5.5f), 180f, 180f, false)
                lineTo(17.5f, 16.5f)
            }
            drawPath(body, color, style = stroke)
            // The rim, the clapper below it and the knob on top.
            drawLine(color, Offset(4.5f, 16.5f), Offset(19.5f, 16.5f), BellStroke, StrokeCap.Round)
            drawArc(color, 0f, 180f, false, Offset(10f, 17.5f), androidx.compose.ui.geometry.Size(4f, 4f), style = stroke)
            drawLine(color, Offset(12f, 3.5f), Offset(12f, 5.5f), BellStroke, StrokeCap.Round)

            if (off > 0f) {
                val start = Offset(4f, 4f)
                val end = start + (Offset(20f, 20f) - start) * off.coerceIn(0f, 1f)
                drawLine(Color.Black, start, end, BellStroke + 2 * SlashGap, StrokeCap.Round, blendMode = BlendMode.Clear)
                drawLine(color, start, end, BellStroke, StrokeCap.Round)
            }
        }
    }
}

private const val BellViewport = 24f
private const val BellStroke = 2f
/** On each side of the stroke across it. */
private const val SlashGap = 1.5f
