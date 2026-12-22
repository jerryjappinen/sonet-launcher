package com.lateralnord.sonetlauncher.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph

/**
 * The outline of the search button, in the round buttons' shape and size, which turns into the field's as
 * it grows ([grown], from 0 to 1): the ends get round, while what's between them gets longer. The button's
 * solid [fill] turns into the field's faint one. This has to be as wide as the field is by then.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Modifier.searchOutline(color: Color, fill: Color, grown: Float): Modifier {
    val shape = LocalIconShape.current
    val look = roundButtonLook
    val morph = remember(shape) { Morph(shape.polygon, MaterialShapes.Circle) }
    val path = remember { Path() }
    return drawBehind {
        val line = lerp(ButtonLine.toPx(), FieldLine.toPx(), grown)
        // A button may look smaller than the room it takes. The line is all inside.
        val inset = (size.height - look.toPx()) / 2 * (1f - grown) + line / 2
        val height = size.height - 2 * inset
        val longer = size.width - size.height
        path.rewind()
        // Round well before it's long: a long flower would look odd.
        morph.asCubics((grown / RoundAt).coerceAtMost(1f)).forEachIndexed { index, curve ->
            for (step in 0 until CurveSteps) {
                val t = step / CurveSteps.toFloat()
                val x = bezier(t, curve.anchor0X, curve.control0X, curve.control1X, curve.anchor1X)
                val y = bezier(t, curve.anchor0Y, curve.control0Y, curve.control1Y, curve.anchor1Y)
                // The right half moves to the right: the lines between the halves become the long sides.
                val left = inset + x * height + if (x > 0.5f) longer else 0f
                val top = inset + y * height
                if (index == 0 && step == 0) path.moveTo(left, top) else path.lineTo(left, top)
            }
        }
        path.close()
        drawPath(path, fill.copy(alpha = fill.alpha * (1f - grown).coerceIn(0f, 1f)))
        drawPath(path, color.copy(alpha = FieldFillAlpha * grown))
        drawPath(path, color.copy(alpha = lerp(ButtonLineAlpha, FieldLineAlpha, grown)), style = Stroke(line))
    }
}

private fun bezier(t: Float, from: Float, control0: Float, control1: Float, to: Float): Float {
    val u = 1f - t
    return u * u * u * from + 3 * u * u * t * control0 + 3 * u * t * t * control1 + t * t * t * to
}

/** How far it has grown when its ends are round. */
private const val RoundAt = 0.4f
/** Into how many straight lines each curve is drawn: enough to look smooth at this size. */
private const val CurveSteps = 16

// The button's are those of the places to drop an app: see EmptySlot.
private val ButtonLine = 1.5.dp
private const val ButtonLineAlpha = 0.7f
private val FieldLine = 1.dp
private const val FieldLineAlpha = 0.35f
private const val FieldFillAlpha = 0.14f
