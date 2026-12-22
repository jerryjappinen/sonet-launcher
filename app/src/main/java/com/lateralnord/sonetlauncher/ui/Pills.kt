package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal val PillHeight = 36.dp

/** Does something: a plain pill, or in the accent color if it's [accented], for what matters most. */
@Composable
private fun PillButton(label: String, accented: Boolean = false, onClick: () -> Unit) = Pill(
    label = label,
    on = accented,
    modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
)

/**
 * A pill with its [label]: in the accent color when [on], plain otherwise. [modifier] (its tap
 * handling) goes inside the pill's shape, so the ripple is clipped to it.
 */
@Composable
private fun Pill(label: String, on: Boolean, modifier: Modifier) = Pill(on = on, modifier = modifier) { color ->
    Text(label, style = (LocalPillText.current ?: MaterialTheme.typography.labelLarge).copy(fontWeight = ButtonWeight), color = color, maxLines = 1)
}

/** Buttons' text: a little heavier than other text, but not bold. */
internal val ButtonWeight = FontWeight.Medium

/** The text of [Pill]s, if not the usual. */
internal val LocalPillText = compositionLocalOf<TextStyle?> { null }

/**
 * A pill with any [content], given the color to draw it in. [modifier] goes inside the pill's
 * shape (for tap handling, so the ripple is clipped to it). A [plain] one has no background until
 * it's [on].
 */
@Composable
private fun Pill(
    on: Boolean,
    modifier: Modifier = Modifier,
    plain: Boolean = false,
    content: @Composable (Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val off = if (plain) colors.surfaceContainerHighest.copy(alpha = 0f) else colors.surfaceContainerHighest
    val container by animateColorAsState(if (on) colors.primary else off, label = "pill")
    val contentColor by animateColorAsState(if (on) colors.onPrimary else colors.onSurfaceVariant, label = "pillLabel")
    Box(
        modifier = Modifier
            .heightIn(min = PillHeight)
            .focusItem()
            .clip(CircleShape)
            .background(container)
            .then(modifier)
            // Narrower without a background, but still as wide as a finger.
            .padding(horizontal = if (plain) 12.dp else 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        content(contentColor)
    }
}

/**
 * A popover in the sheet, called [name], just above [anchor] (the pill that opens it, within the
 * area [modifier] gives it all of), which it grows out of. [shown] and [growth] are how far it has faded in and grown, from 0
 * to 1, and [back] how far the user has swiped back, which makes it smaller. It stays open while settings in it are changed.
 */
@Composable
internal fun PillPopover(
    name: String,
    anchor: () -> Rect,
    shown: () -> Float,
    growth: () -> Float,
    back: () -> Float,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The sheet scrolls on a small screen, where the popover may start above what's in view.
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { view.bringIntoView() }
    // The middle of its pill.
    var origin by remember { mutableStateOf(TransformOrigin(0.5f, 1f)) }
    Box(
        modifier.layout { measurable, constraints ->
            val margin = SheetMargin.roundToPx()
            // Some room above and below too, if it's so tall that it covers its pill.
            val top = OptionGap.roundToPx()
            val popover = measurable.measure(
                Constraints(
                    maxWidth = (constraints.maxWidth - 2 * margin).coerceAtLeast(0),
                    maxHeight = (constraints.maxHeight - 2 * top).coerceAtLeast(0),
                ),
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                val pill = anchor()
                val rightmost = (constraints.maxWidth - margin - popover.width).coerceAtLeast(margin)
                val x = (pill.center.x - popover.width / 2f).roundToInt().coerceIn(margin, rightmost)
                val y = (pill.top - OptionGap.toPx() - popover.height).roundToInt().coerceAtLeast(top)
                popover.place(x, y)
                if (popover.width > 0 && popover.height > 0) {
                    origin = TransformOrigin((pill.center.x - x) / popover.width, (pill.center.y - y) / popover.height)
                }
            }
        },
    ) {
        ShrinkToFit(
            Modifier
                .bringIntoViewRequester(view)
                .graphicsLayer {
                    alpha = shown()
                    scaleX = (PopoverStartScale + (1f - PopoverStartScale) * growth()) * (1f - BackShrink * back())
                    scaleY = scaleX
                    transformOrigin = origin
                }
                .clip(RoundedCornerShape(PopoverCornerRadius))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                // Between its choices, a tap doesn't close it.
                .pointerInput(Unit) { detectTapGestures {} }
                .semantics { paneTitle = name; dismiss { onClose(); true } },
            // On one line each, so it stays a list of short rows.
            wraps = false,
        ) {
            Column(
                Modifier
                    .width(IntrinsicSize.Max)
                    // Only if it still doesn't fit, with very large text.
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                content = content,
            )
        }
    }
}

private val PopoverCornerRadius = 24.dp
private const val PopoverStartScale = 0.3f
/** An on/off setting in a [PillPopover], with a round checkbox before it: a tap anywhere on the row flips it. */
@Composable
internal fun MenuToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) = MenuRow(
    label = label,
    modifier = Modifier.toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Checkbox),
    start = { MenuCheckbox(checked) },
)

/** A ring, which fills up from the middle when it's on, and then gets its check mark. */
@Composable
private fun MenuCheckbox(on: Boolean) {
    val colors = MaterialTheme.colorScheme
    val filled = animateFloatAsState(if (on) 1f else 0f, Motion.Small, label = "checkboxFilled")
    Canvas(Modifier.size(MenuCheckboxSize)) {
        val fill = filled.value.coerceIn(0f, 1f)
        val line = MenuCheckboxLine.toPx()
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

private val MenuCheckboxSize = 18.dp
private val MenuCheckboxLine = 1.5.dp
/** Its ends and its corner, as shares of the checkbox. The same from right to left, as elsewhere in Android. */
private val CheckMark = listOf(Offset(0.29f, 0.52f), Offset(0.44f, 0.67f), Offset(0.72f, 0.36f))
/** How far along the mark its corner is. */
private const val CheckMarkCorner = 0.34f

@Composable
internal fun MenuButton(label: String, centered: Boolean = false, onClick: () -> Unit) =
    MenuRow(label, Modifier.clickable(role = Role.Button, onClick = onClick), centered)

/** A choice in a [PillPopover], with [start] before its [label]. */
@Composable
private fun MenuRow(label: String, modifier: Modifier, centered: Boolean = false, start: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().focusItem(RoundedCornerShape(12.dp), outset = (-3).dp).then(modifier).heightIn(min = 32.dp).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        start()
        Text(
            label,
            // As heavy as other text, such as app names, rather than a label's. Android's "Bold
            // text" makes this bold as it does them.
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = if (centered) TextAlign.Center else null,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A pill showing an ellipsis, as three dots, for more options. */
@Composable
internal fun MorePill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    SymbolPill(label, onClick, modifier) { color ->
        Row(horizontalArrangement = Arrangement.spacedBy(MoreDotGap)) {
            repeat(3) { Box(Modifier.size(MoreDotSize).background(color, CircleShape)) }
        }
    }

/** An icon in a pill: [size] may be a little wider than the room for it, as the pill's padding is around that. */
@Composable
internal fun PillIcon(icon: Int, color: Color, size: Dp = 22.dp) =
    Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.requiredSize(size))

/** A pill with a symbol instead of text, in the accent color when [on]; [label] is for screen readers. */
@Composable
internal fun SymbolPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    on: Boolean = false,
    // An on/off setting, read out as a switch, rather than a button.
    toggle: Boolean = false,
    // No background, for what's less often needed.
    plain: Boolean = false,
    symbol: @Composable (Color) -> Unit,
) {
    Box(modifier) {
        Pill(
            on = on,
            plain = plain,
            modifier = Modifier
                .then(
                    if (toggle) Modifier.toggleable(value = on, role = Role.Switch, onValueChange = { onClick() })
                    else Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
                )
                .semantics { contentDescription = label },
        ) { color ->
            Box(Modifier.width(PillSymbolWidth), contentAlignment = Alignment.Center) { symbol(color) }
        }
    }
}

/** The same for every symbol, so their pills are as wide as each other. */
private val PillSymbolWidth = 24.dp

private val MoreDotSize = 5.dp
private val MoreDotGap = 4.dp
