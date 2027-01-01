package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppFont
import com.lateralnord.sonetlauncher.data.GoogleSansLook
import com.lateralnord.sonetlauncher.ui.theme.LocalFont
import com.lateralnord.sonetlauncher.ui.theme.fontFamilyOf
import kotlin.math.roundToInt

/**
 * Opens a menu of the fonts that support the language, each name in its own font, and sliders for Google Sans Flex while
 * that's the one. There's no button if there's nothing to choose.
 */
@Composable
internal fun FontButton(onPick: (AppFont) -> Unit, onLookChange: (GoogleSansLook) -> Unit) {
    val (current, look, script, systemIsGoogleSans) = LocalFont.current
    val fonts = remember(script, systemIsGoogleSans) { AppFont.offeredFor(script, systemIsGoogleSans) }
    if (fonts.size == 1) return
    var open by remember { mutableStateOf(false) }
    Box {
        SymbolPill(stringResource(R.string.font), onClick = { open = true }) { color -> PillIcon(R.drawable.ic_font_size, color) }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = DpOffset(0.dp, MenuGap),
            shape = RoundedCornerShape(MenuCornerRadius),
            // As the menu of plain colors.
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            // In a window of its own, over the sheet.
            CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(open)) {
                // As wide whatever the font looks like, so the sliders stay under the finger.
                Column(Modifier.padding(horizontal = MenuPadding).width(MenuWidth)) {
                    Column(Modifier.selectableGroup()) {
                        fonts.forEach { font ->
                            FontMenuRow(
                                Modifier.selectable(selected = font == current, role = Role.RadioButton) {
                                    // Stays open for the sliders, which then come in.
                                    if (font == current || !font.hasLook(script, systemIsGoogleSans)) open = false
                                    onPick(font)
                                },
                            ) {
                                val context = LocalContext.current
                                Text(
                                    // By its name where that's known, though what's picked is still the phone's own, whichever that is.
                                    stringResource(if (font == AppFont.System && font.hasLook(script, systemIsGoogleSans)) R.string.font_google_sans else font.label),
                                    Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = remember(font, look, context) { fontFamilyOf(font, look, context) }),
                                )
                                if (font == current) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    AnimatedVisibility(current.hasLook(script, systemIsGoogleSans)) {
                        val usual = remember { GoogleSansLook() }
                        Column {
                            HorizontalDivider(Modifier.padding(horizontal = RowPadding, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            LookSlider(R.string.font_roundness, look.roundness, usual.roundness, GoogleSansLook.ROUNDNESS, step = 10) { onLookChange(look.copy(roundness = it)) }
                            LookSlider(R.string.font_width, look.width, usual.width, GoogleSansLook.WIDTH, step = 5) { onLookChange(look.copy(width = it)) }
                        }
                    }
                }
            }
        }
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
    horizontalArrangement = Arrangement.spacedBy(16.dp),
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
/** Enough for the longest name at its widest, and no wider than what fits above the button, in line with its end. */
private val MenuWidth = 280.dp
private val RowCornerRadius = 20.dp
private val RowPadding = 16.dp
