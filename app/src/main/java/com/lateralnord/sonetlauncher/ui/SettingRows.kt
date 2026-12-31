package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * A page of [SettingToggle]s, one below another. They scroll if there isn't room for all of them. On a wide
 * sheet, they're in a column in the middle.
 */
@Composable
internal fun SettingsList(contentPadding: PaddingValues, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    Column(modifier.stopAtTop(scroll).verticalScroll(scroll).padding(contentPadding), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.widthIn(max = SettingsMaxWidth).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SettingGroupSpacing),
            content = content,
        )
    }
}

/** [SettingToggle]s that belong together, on a background of their own, as far from the sheet's edges as the widgets are. */
@Composable
internal fun SettingGroup(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .padding(horizontal = WidgetShelfGap)
        .fillMaxWidth()
        .clip(RoundedCornerShape(SettingGroupCorner))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .padding(SettingGap),
    content = content,
)

private val SettingGroupSpacing = 6.dp
private val SettingGroupCorner = 24.dp

/** About as wide as a phone. */
private val SettingsMaxWidth = 420.dp

/**
 * An on/off setting, with a round checkbox before it: a tap anywhere on the row flips it. What's in the row shrinks while
 * it's pressed, and pops back, as an app does in the list.
 */
@Composable
internal fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    var touch by remember { mutableStateOf(PressStage.None) }
    // Holding it does nothing: it's still a tap.
    val press = if (touch == PressStage.Held) PressStage.Touched else touch
    val scale by animateFloatAsState(press.scale, if (press == PressStage.None) Motion.Release else Motion.Press, label = "settingScale")
    Box(
        Modifier
            .fillMaxWidth()
            .focusItem(SettingShape, outset = 0.dp)
            .clip(SettingShape)
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Checkbox)
            .pressStage { touch = it }
            .heightIn(min = SettingHeight)
            .padding(horizontal = SettingsMargin - SettingGap),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Only as wide as what's in it, which shrinks towards its own middle.
        Row(
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingCheckbox(checked)
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

private val CheckboxSize = 20.dp
private val SettingHeight = 40.dp

/** Before the checkboxes, from the edge of their group. From the sheet's edge, a little more than the sheet's margin, as its corners are very round. */
private val SettingsMargin = 32.dp - WidgetShelfGap

/**
 * Around the rows in a group. The first and last checkbox are as far from its edge above and below as at the side:
 * half of that is this gap, and half is in the row, which is highlighted when it's pressed.
 */
private val SettingGap = SettingsMargin - (SettingHeight - CheckboxSize) / 2

/** Its corners follow the group's. */
private val SettingShape = RoundedCornerShape(SettingGroupCorner - SettingGap)

/** A ring, which fills up from the middle when it's on, and then gets its check mark. It pops as it's turned on. */
@Composable
private fun SettingCheckbox(on: Boolean) {
    val colors = MaterialTheme.colorScheme
    val filled = animateFloatAsState(if (on) 1f else 0f, Motion.Small, label = "checkboxFilled")
    val pop = rememberPop(on, CheckboxPop)
    Canvas(Modifier.size(CheckboxSize).graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
        val fill = filled.value.coerceIn(0f, 1f)
        val line = CheckboxLine.toPx()
        val radius = size.minDimension / 2
        if (fill < 1f) drawCircle(colors.outline, radius - line / 2, style = Stroke(line))
        if (fill > 0f) drawCircle(colors.primary, radius * fill)
        // Drawn from its short end, in the second half.
        val drawn = (fill * 2 - 1).coerceAtLeast(0f)
        if (drawn > 0f) {
            val (from, corner, to) = CheckMark.map { Offset(it.x * size.width, it.y * size.height) }
            val path = Path().apply {
                moveTo(from.x, from.y)
                val first = lerp(from, corner, (drawn / CheckMarkCorner).coerceAtMost(1f))
                lineTo(first.x, first.y)
                val second = lerp(corner, to, ((drawn - CheckMarkCorner) / (1 - CheckMarkCorner)).coerceAtLeast(0f))
                if (drawn > CheckMarkCorner) lineTo(second.x, second.y)
            }
            drawPath(path, colors.onPrimary, style = Stroke(line * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private val CheckboxLine = 1.5.dp
/** How much bigger it gets for a moment. */
private const val CheckboxPop = 1.3f
/** Its ends and its corner, as shares of the checkbox. The same from right to left, as elsewhere in Android. */
private val CheckMark = listOf(Offset(0.29f, 0.52f), Offset(0.44f, 0.67f), Offset(0.72f, 0.36f))
/** How far along the mark its corner is. */
private const val CheckMarkCorner = 0.34f
