package com.lateralnord.sonetlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp

/**
 * A padlock in lines, shut when [open] is 0. Towards 1 its shackle rises, and its right end
 * shortens and comes out of the body. [nudge] moves it all down a little, as when it's
 * pressed shut. Both may go a little past their ends, for a spring.
 */
@Composable
fun Padlock(open: Float, color: Color, size: Dp, modifier: Modifier = Modifier, nudge: Float = 0f) {
    Canvas(modifier.size(size)) {
        val unit = this.size.minDimension / Viewport
        scale(unit, unit, pivot = Offset.Zero) {
            translate(top = nudge * NudgeDepth) {
                val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val lift = open * ShackleLift
                // The right end is shorter when open, with a clear gap above the body; it grows
                // back as the padlock shuts.
                val freeEnd = (ShutFreeEnd - open * (ShutFreeEnd - OpenFreeEnd)).coerceAtLeast(0f)
                val shackle = Path().apply {
                    moveTo(16.5f, 8f - lift + freeEnd)
                    lineTo(16.5f, 8f - lift)
                    arcTo(Rect(Offset(12f, 8f - lift), 4.5f), 0f, -180f, false)
                    // The left end stays in the body.
                    lineTo(7.5f, 10.5f)
                }
                drawPath(shackle, color, style = stroke)
                drawRoundRect(color, Offset(5f, 10.5f), Size(14f, 10f), CornerRadius(2f), style = stroke)
                drawLine(color, Offset(12f, 14.5f), Offset(12f, 16.5f), strokeWidth = 2f, cap = StrokeCap.Round)
            }
        }
    }
}

private const val Viewport = 24f

/** How far the shackle rises when it's open, in the 24-unit square the icon is drawn in. */
private const val ShackleLift = 2.2f

/** How far [Padlock]'s nudge moves it down, in the same units. */
private const val NudgeDepth = 1.5f

/** How long the shackle's right end is below its curve, shut and open. */
private const val ShutFreeEnd = 2.5f
private const val OpenFreeEnd = 0f
