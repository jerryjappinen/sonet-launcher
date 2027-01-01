package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.ui.theme.popupContainer

/** Something in Sonet that someone else made. [notes] say what's in it, and whose it is. */
private class Licensed(val name: String, val notes: List<String>, val licenseName: String, val license: List<AnnotatedString>)

/**
 * The open-source libraries and the fonts in Sonet, over the launcher preferences and as tall as the screen. Each
 * expands to its copyright and the whole license; its name stays at the top meanwhile, to collapse it from
 * anywhere. Closing it goes back to [AboutPanel].
 */
@Composable
fun LicensesSheet(onDismiss: () -> Unit) {
    val everything = licensed()
    // By name, as more may come with an update.
    var open by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val list = rememberLazyListState()
    val title = stringResource(R.string.licenses)
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    PeekingSheet(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
        startExpanded = true,
        overlay = { 1f },
        behindNavigationBar = true,
    ) {
        CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(true)) {
            Column(
                Modifier.height(LocalWindowInfo.current.containerDpSize.height - statusBar).fillMaxWidth().semantics { paneTitle = title },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = TextMargin, end = CloseButtonMargin, top = CloseButtonMargin, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        Modifier.weight(1f).semantics { heading() },
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    SheetCloseButton(closing(onDismiss))
                }
                LazyColumn(
                    Modifier.weight(1f).widthIn(max = MaxWidth).fillMaxWidth().stopAtTop(list),
                    state = list,
                    contentPadding = PaddingValues(bottom = navigationBar + 24.dp),
                ) {
                    // Where each name is in the list, with what's open above it.
                    var at = 0
                    everything.forEach { one ->
                        val isOpen = one.name in open
                        val nameAt = at
                        stickyHeader(key = one.name) {
                            LicensedName(one, isOpen) {
                                // Stuck at the top, what's below it goes, so that stays where it is.
                                if (isOpen && list.firstVisibleItemIndex > nameAt) list.requestScrollToItem(nameAt)
                                open = if (isOpen) open - one.name else open + one.name
                            }
                        }
                        at++
                        if (isOpen) {
                            items(one.notes) { LicenseText(AnnotatedString(it), MaterialTheme.typography.bodyLarge, Modifier.animateItem()) }
                            items(one.license) { LicenseText(it, MaterialTheme.typography.bodyMedium, Modifier.animateItem()) }
                            at += one.notes.size + one.license.size
                        }
                    }
                }
            }
        }
    }
}

/** Slides the sheet away first. */
private fun PeekingSheetScope.closing(then: () -> Unit): () -> Unit = { closeThen(then) }

@Composable
private fun licensed(): List<Licensed> {
    val resources = LocalResources.current
    val libraries = stringArrayResource(R.array.licensed_libraries)
    val fonts = stringArrayResource(R.array.licensed_fonts)
    val apache = stringResource(R.string.apache_license)
    val openFont = stringResource(R.string.open_font_license)
    return remember(resources, libraries.toList(), fonts.toList()) {
        fun all(items: Array<String>, licenseName: String, file: Int): List<Licensed> {
            val license = reflow(resources.openRawResource(file).bufferedReader().use { it.readText() }).map(::withBoldHeading)
            return items.map { item -> item.lines().let { Licensed(it.first(), it.drop(1), licenseName, license) } }
        }
        all(libraries, apache, R.raw.apache_license_2_0) + all(fonts, openFont, R.raw.ofl_1_1)
    }
}

@Composable
private fun LicensedName(licensed: Licensed, open: Boolean, onToggle: () -> Unit) {
    val turned by animateFloatAsState(if (open) 180f else 0f, Motion.Small, label = "arrow")
    // The text goes by behind it.
    Box(Modifier.background(MaterialTheme.colorScheme.popupContainer)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = RowMargin)
                .focusItem(RoundedCornerShape(RowCorner), outset = 0.dp)
                .clip(RoundedCornerShape(RowCorner))
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { if (open) collapse { onToggle(); true } else expand { onToggle(); true } }
                .padding(horizontal = TextMargin - RowMargin, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(licensed.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Text(licensed.licenseName, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = turned },
            )
        }
    }
}

/** In English in every language: left to right also where the rest isn't. */
@Composable
private fun LicenseText(text: AnnotatedString, style: TextStyle, modifier: Modifier) = Text(
    text,
    modifier.fillMaxWidth().padding(horizontal = TextMargin, vertical = 6.dp),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = style.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
)

/** The paragraphs of a [text] with lines of a fixed length, each as one line, to wrap to the screen. */
internal fun reflow(text: String): List<String> =
    text.trim().split(Regex("\\n\\s*\\n")).map { paragraph -> paragraph.lines().joinToString(" ") { it.trim() } }

private fun withBoldHeading(paragraph: String): AnnotatedString = buildAnnotatedString {
    append(paragraph)
    addStyle(SpanStyle(fontWeight = FontWeight.Bold), 0, headingLength(paragraph))
}

/** How much of a license's [paragraph] is a heading: all of a short one in capitals, or a number and what it's about. */
internal fun headingLength(paragraph: String): Int = when {
    paragraph.length < 80 && Regex("[A-Z]{3,}[A-Z ,&]*(\\b.*[vV]ersion .*)?").matches(paragraph) -> paragraph.length
    else -> Regex("\\d+\\. [A-Z][A-Za-z ,]*\\.").matchAt(paragraph, 0)?.value?.length ?: 0
}

private val TextMargin = 28.dp
private val RowMargin = 12.dp
private val RowCorner = 20.dp
/** For lines that aren't too long to read. */
private val MaxWidth = 640.dp
