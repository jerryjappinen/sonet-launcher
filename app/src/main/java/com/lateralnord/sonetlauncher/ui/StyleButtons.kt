package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.IconShape

internal val AppListStyle.icon: Int
    get() = when (this) {
        AppListStyle.LeftWithIcons -> R.drawable.ic_list_left_with_icons
        AppListStyle.LeftWithColoredIcons -> R.drawable.ic_list_left_with_colored_icons
        AppListStyle.Left -> R.drawable.ic_list_left
        AppListStyle.Centered -> R.drawable.ic_list_centered
    }

/**
 * One choice of several, as a round button with an icon (and [label] for screen readers): filled in
 * the accent color when [selected] (like a [PillToggle] that's on), plain otherwise. With
 * [iconShape], the icon is drawn instead: two app icons of that shape in color, each with a line.
 */
@Composable
internal fun StyleButton(
    icon: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconShape: IconShape? = null,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHighest, label = "styleButton")
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, label = "styleButtonIcon")
    Box(
        modifier
            .size(StyleButtonSize)
            .focusItem()
            .clip(CircleShape)
            .background(container)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val pop = rememberPop(selected, StyleIconPop)
        val popping = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }
        if (iconShape != null) {
            // In the accent color, unless the button is: then in the button's own icon color.
            val shapes by animateColorAsState(if (selected) colors.onPrimary else colors.primary, label = "styleButtonShapes")
            ColoredIconsIcon(iconShape, shapes = shapes, lines = content, modifier = popping)
        } else {
            Icon(painterResource(icon), contentDescription = null, tint = content, modifier = popping)
        }
    }
}

/**
 * As [R.drawable.ic_list_left_with_colored_icons], with the icons in [shape] and a little bigger,
 * so the shape shows.
 */
@Composable
private fun ColoredIconsIcon(shape: IconShape, shapes: Color, lines: Color, modifier: Modifier = Modifier) {
    val outline = shape.toShape()
    Box(modifier.size(24.dp)) {
        // Each row's middle, as in the drawable.
        listOf(6.5.dp, 17.5.dp).forEach { middle ->
            Box(
                Modifier
                    .offset(x = 5.dp - ColoredIconSize / 2, y = middle - ColoredIconSize / 2)
                    .size(ColoredIconSize)
                    .background(shapes, outline),
            )
            Box(
                Modifier
                    .offset(x = 11.5.dp, y = middle - 1.5.dp)
                    .size(width = 12.dp, height = 3.dp)
                    .background(lines, CircleShape),
            )
        }
    }
}

/** A little more than the drawable's 8, as the shapes other than a circle look smaller. */
private val ColoredIconSize = 9.dp

/**
 * How big something is, normally 1: [pop] times as big for a moment once it's [chosen]. Not when it's
 * already chosen as it first shows, as when the sheet opens.
 */
@Composable
internal fun rememberPop(chosen: Boolean, pop: Float): State<Float> {
    val scale = remember { Animatable(1f) }
    var wasChosen by remember { mutableStateOf(chosen) }
    LaunchedEffect(chosen) {
        if (chosen && !wasChosen) {
            scale.animateTo(pop, tween(PopMillis, easing = FastOutSlowInEasing))
            scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
        wasChosen = chosen
    }
    return scale.asState()
}

internal val StyleButtonSize = 52.dp

/** How much bigger the chosen shape in [IconShapeButton], or a [StyleButton]'s icon, gets for a moment, and how quickly. */
private const val ShapePop = 1.45f
private const val StyleIconPop = 1.25f
private const val PopMillis = 110

/**
 * The shape of colored icons and the round buttons: all of them, small, in a square, with the
 * [current] one in the accent color. A tap goes on to the next.
 */
@Composable
internal fun IconShapeButton(current: IconShape, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.icon_shape)
    val state = stringResource(current.label)
    Column(
        Modifier
            .size(StyleButtonSize)
            .focusItem(RoundedCornerShape(21.dp))
            // Less round than the buttons beside it, which leaves more room in the corners.
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; stateDescription = state },
        verticalArrangement = Arrangement.spacedBy(ShapeSampleGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconShape.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(ShapeSampleGap)) {
                pair.forEach { shape ->
                    val color by animateColorAsState(
                        if (shape == current) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.4f),
                        label = "shapeSample",
                    )
                    val pop = rememberPop(shape == current, ShapePop)
                    Box(
                        Modifier
                            .size(ShapeSampleSize)
                            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                            .background(color, shape.toShape()),
                    )
                }
            }
        }
    }
}

private val ShapeSampleSize = 14.dp
private val ShapeSampleGap = 5.dp

internal val IconShape.label: Int
    get() = when (this) {
        IconShape.Circle -> R.string.icon_shape_circle
        IconShape.Square -> R.string.icon_shape_square
        IconShape.FourSided -> R.string.icon_shape_four_sided
        IconShape.SevenSided -> R.string.icon_shape_seven_sided
    }

internal val AppListStyle.label: Int
    get() = when (this) {
        AppListStyle.LeftWithIcons -> R.string.app_list_style_left_with_icons
        AppListStyle.LeftWithColoredIcons -> R.string.colored_icons
        AppListStyle.Left -> R.string.app_list_style_left
        AppListStyle.Centered -> R.string.app_list_style_centered
    }
