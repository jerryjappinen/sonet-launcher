package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
