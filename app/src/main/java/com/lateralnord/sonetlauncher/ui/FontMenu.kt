package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppFont
import com.lateralnord.sonetlauncher.data.GoogleSansLook
import com.lateralnord.sonetlauncher.ui.theme.LocalFont
import com.lateralnord.sonetlauncher.ui.theme.fontFamilyOf
import kotlin.math.roundToInt

/**
 * Opens a menu of the fonts that support the language, each name in its own font. It stays open as they're picked,
 * to compare them. Google Sans Flex can be adjusted: picking it, or tapping it again, opens its sliders next to it.
 * There's no button if there's nothing to choose.
 */
@Composable
internal fun FontButton(onPick: (AppFont) -> Unit, onLookChange: (GoogleSansLook) -> Unit) {
    val (current, look, script, systemIsGoogleSans) = LocalFont.current
    val fonts = remember(script, systemIsGoogleSans) { AppFont.offeredFor(script, systemIsGoogleSans) }
    if (fonts.size == 1) return
    var open by remember { mutableStateOf(false) }
    var adjusting by remember { mutableStateOf(false) }
    Box {
        SymbolPill(stringResource(R.string.font), onClick = { adjusting = false; open = true }) { color -> PillIcon(R.drawable.ic_font_size, color) }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = DpOffset(0.dp, MenuGap),
            shape = RoundedCornerShape(MenuCornerRadius),
            // As the menu of plain colors.
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            // In a window of its own, over the sheet.
            CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(open && !adjusting)) {
                Column(Modifier.padding(horizontal = MenuPadding).width(MenuWidth).selectableGroup()) {
                    fonts.forEach { font ->
                        val adjustable = font.hasLook(script, systemIsGoogleSans)
                        val picked = font == current
                        Box {
                            FontMenuRow(
                                Modifier
                                    .selectable(selected = picked, role = Role.RadioButton) {
                                        // The menu stays open, to try them all.
                                        adjusting = adjustable
                                        onPick(font)
                                    }
                                    // Said for a screen reader, in place of the icon.
                                    .semantics {
                                        if (picked && adjustable) {
                                            if (adjusting) collapse { adjusting = false; true } else expand { adjusting = true; true }
                                        }
                                    },
                            ) {
                                val context = LocalContext.current
                                // In its usual width, so that the menu doesn't change as that's adjusted.
                                val shownLook = look.copy(width = GoogleSansLook().width)
                                Box(Modifier.size(MenuIconSize)) {
                                    if (picked) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    // By its name where that's known, though what's picked is still the phone's own, whichever that is.
                                    stringResource(if (font == AppFont.System && adjustable) R.string.font_google_sans else font.label),
                                    Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = remember(font, shownLook, context) { fontFamilyOf(font, shownLook, context) }),
                                )
                                if (picked && adjustable) {
                                    val tint = if (adjusting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    Icon(painterResource(R.drawable.ic_adjust), contentDescription = null, Modifier.size(MenuIconSize), tint = tint)
                                }
                            }
                            if (adjustable) LookPopup(shown = picked && adjusting, title = stringResource(R.string.font), onDismiss = { adjusting = false }) {
                                val usual = remember { GoogleSansLook() }
                                LookSlider(R.string.font_roundness, look.roundness, usual.roundness, GoogleSansLook.ROUNDNESS, step = 10) { onLookChange(look.copy(roundness = it)) }
                                LookSlider(R.string.font_width, look.width, usual.width, GoogleSansLook.WIDTH, step = 5) { onLookChange(look.copy(width = it)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sliders for the font in the row this is in, just above it, where it covers the fewest of the other fonts. A tap
 * anywhere else, also on the menu, closes only this, as Back does.
 */
@Composable
private fun LookPopup(shown: Boolean, title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = shown
    if (!visible.currentState && !visible.targetState) return
    val gap = with(LocalDensity.current) { LookPopupGap.roundToPx() }
    val margin = with(LocalDensity.current) { LookPopupShadow.roundToPx() }
    Popup(
        popupPositionProvider = remember(gap, margin) { AboveRow(gap, margin) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(
            visible,
            enter = fadeIn(tween(durationMillis = 100)) + scaleIn(Motion.Grow, initialScale = 0.8f, transformOrigin = TransformOrigin(0.9f, 1f)),
            exit = fadeOut(tween(durationMillis = 75)),
        ) {
            Surface(
                Modifier.padding(LookPopupShadow).semantics { paneTitle = title },
                shape = RoundedCornerShape(MenuCornerRadius),
                // As the menu it's over, so it has an outline.
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp,
            ) {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp).width(LookPopupWidth)) { content() }
            }
        }
    }
}

/** In line with the row's end, above it, or below if there's no room. */
private class AboveRow(private val gap: Int, private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - popupContentSize.width + margin else anchorBounds.left - margin
        val above = anchorBounds.top - gap - popupContentSize.height + margin
        return IntOffset(x, if (above >= 0) above else anchorBounds.bottom + gap - margin)
    }
}

/** Changes the font right away, for each [step]. A dot on the track marks the [usual] value. */
@Composable
private fun LookSlider(label: Int, value: Int, usual: Int, range: IntRange, step: Int, onChange: (Int) -> Unit) {
    val name = stringResource(label)
    val state = rememberSliderState(value = value.toFloat(), steps = (range.last - range.first) / step - 1, trackRange = range.first.toFloat()..range.last.toFloat())
    // Without a dot for each step.
    val colors = SliderDefaults.colors(activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent)
    val dotBefore = MaterialTheme.colorScheme.onPrimary
    val dotAfter = MaterialTheme.colorScheme.primary
    Column(Modifier.padding(horizontal = RowPadding).padding(top = 8.dp)) {
        // The slider says it.
        Text(name, Modifier.clearAndSetSemantics {}, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Slider(
            state = state,
            onValueChange = { to ->
                state.value = to
                to.roundToInt().let { if (it != value) onChange(it) }
            },
            colors = colors,
            modifier = Modifier.semantics { contentDescription = name },
            track = {
                SliderDefaults.Track(
                    it,
                    Modifier.drawWithContent {
                        drawContent()
                        // The handle is there.
                        if (value == usual) return@drawWithContent
                        // As far from the track's round ends as Material's own dot is.
                        val share = (usual - range.first).toFloat() / (range.last - range.first)
                        val x = (size.width * share).coerceIn(size.height / 2, size.width - size.height / 2)
                        val center = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, size.height / 2)
                        drawCircle(if (value > usual) dotBefore else dotAfter, SliderDefaults.TrackStopIndicatorSize.toPx() / 2, center)
                    },
                    colors = colors,
                    drawStopIndicator = null,
                )
            },
        )
    }
}

/** [modifier] has what a tap does, inside the row's round corners. */
@Composable
private fun FontMenuRow(modifier: Modifier, content: @Composable RowScope.() -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .focusItem(RoundedCornerShape(RowCornerRadius), outset = 0.dp)
        .clip(RoundedCornerShape(RowCornerRadius))
        .then(modifier)
        .heightIn(min = 48.dp)
        .padding(horizontal = RowPadding, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
)

private val AppFont.label: Int
    get() = when (this) {
        AppFont.System -> R.string.font_system
        AppFont.GoogleSansFlex -> R.string.font_google_sans_flex
        AppFont.Serif -> R.string.font_serif
        AppFont.Manrope -> R.string.font_manrope
        AppFont.JetBrainsMono -> R.string.font_jetbrains_mono
    }

private val MenuGap = 8.dp
private val MenuCornerRadius = 28.dp
private val MenuPadding = 8.dp
/** Enough for the longest name between the icons, and no wider than what fits above the button, in line with its end. */
private val MenuWidth = 280.dp
private val MenuIconSize = 24.dp
private val LookPopupWidth = 272.dp
private val LookPopupGap = 4.dp
/** Around it in its window, for its shadow. */
private val LookPopupShadow = 16.dp
private val RowCornerRadius = 20.dp
private val RowPadding = 16.dp
