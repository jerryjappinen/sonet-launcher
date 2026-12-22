package com.lateralnord.sonetlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppSections

/** An app search can find, with the name of the folder it's in, if any. */
internal data class SearchHit(val app: AppEntry, val folder: String?)

/** Every app on the home screen and in its folders, but not hidden ones. */
internal fun searchable(sections: AppSections): List<SearchHit> =
    sections.mainApps.map { SearchHit(it, null) } +
        sections.groups.flatMap { group -> group.apps.map { SearchHit(it, group.group.name) } } +
        sections.buttons.map { SearchHit(it, null) }

/** Those whose name has [query] in it: first where the name starts with it, then a word, then anywhere. */
internal fun List<SearchHit>.matching(query: String): List<SearchHit> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    fun rank(name: String) = when {
        name.startsWith(q, ignoreCase = true) -> 0
        name.split(' ', '-', '.').any { it.startsWith(q, ignoreCase = true) } -> 1
        name.contains(q, ignoreCase = true) -> 2
        else -> null
    }
    return mapNotNull { hit -> rank(hit.app.label)?.let { hit to it } }
        .sortedWith(compareBy({ it.second }, { it.first.app.label.lowercase() }))
        .map { it.first }
        .distinctBy { it.app.key }
}

/**
 * Search: a quiet button above the round buttons ([buttonBottom] from the bottom of the screen). It
 * moves up and grows into a field at the top as the keyboard comes up, as far as [growth] (0 to 1),
 * with the apps that match below it, or a message if none do. Enter opens the first of them.
 * While an app is dragged ([trash]), the button turns over, as far as [turn], to show the trash. [shown]
 * is false while a widget is dragged, and the button isn't there at all with search off.
 */
@Composable
internal fun SearchLayer(
    shown: Boolean,
    trash: Boolean,
    turn: () -> Float,
    open: Boolean,
    growth: () -> Float,
    onOpenChange: (Boolean) -> Unit,
    apps: List<SearchHit>,
    color: Color,
    // Behind the field and the results, over what's blurred.
    scrim: Color,
    topInset: Dp,
    buttonBottom: Dp,
    onLaunch: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    // Also when it's closed from elsewhere, as with Home.
    LaunchedEffect(open) { if (!open) query = "" }
    val buttonAlpha by animateFloatAsState(if (shown || open) 1f else 0f, label = "searchAlpha")
    fun close() = onOpenChange(false)
    BackHandler(open) { close() }
    val hits = remember(query, apps) { apps.matching(query) }
    fun launch(app: AppEntry) { close(); onLaunch(app) }
    // Not from [hits], which are behind if Enter comes right after the last letter.
    fun submit() { if (open) apps.matching(query).firstOrNull()?.let { launch(it.app) } }
    val noRipple = remember { MutableInteractionSource() }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val grown = growth()
        // A tap beside the results closes it.
        if (open || grown > 0f) Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = grown }
                .background(scrim)
                .then(if (open) Modifier.clickable(noRipple, indication = null) { close() } else Modifier),
        )
        if (buttonAlpha > 0f) {
            val fieldTop = topInset + SearchTopGap
            val buttonTop = (maxHeight - buttonBottom - RoundButtonSize).coerceAtLeast(fieldTop)
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(top = lerp(buttonTop, fieldTop, grown), start = ButtonsMargin, end = ButtonsMargin)
                    .then(if (open) Modifier.imePadding() else Modifier)
                    .graphicsLayer { alpha = buttonAlpha },
            ) {
                Column(Modifier.align(Alignment.TopEnd).width(lerp(RoundButtonSize, maxWidth, grown))) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(RoundButtonSize)
                            .background(color.copy(alpha = 0.14f * grown), CircleShape)
                            .border(1.dp, color.copy(alpha = 0.35f * grown), CircleShape),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(RoundButtonSize).coinSide(back = false, turn), contentAlignment = Alignment.Center) {
                            // As big as the round buttons and in their shape, but only an outline, as
                            // where they can be dropped. It gives way to the field's own.
                            val shape = LocalIconShape.current.toShape()
                            Box(
                                Modifier
                                    .size(roundButtonLook)
                                    .clip(shape)
                                    .border(1.5.dp, color.copy(alpha = 0.7f * (1f - grown)), shape)
                                    .then(if (open || trash) Modifier else Modifier.clickable(role = Role.Button) { onOpenChange(true) }.semantics { contentDescription = "Search" }),
                            )
                            SearchIcon(color.copy(alpha = 0.75f + 0.25f * grown))
                        }
                        if (open) SearchField(query, { query = it }, color, onSubmit = ::submit, Modifier.weight(1f).padding(end = 20.dp))
                    }
                    if (open && query.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        if (hits.isEmpty()) Text(
                            "No apps found",
                            // In line with the text in the field. Said by screen readers as it appears.
                            Modifier.padding(start = RoundButtonSize, end = 20.dp, top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                            color = color.copy(alpha = 0.55f),
                            fontSize = 20.sp,
                        )
                        else CompositionLocalProvider(LocalIconTint provides color) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(ResultGap)) {
                                items(hits, key = { it.app.key }) { hit ->
                                    ResultRow(hit.app.label, hit.folder, color, onClick = { launch(hit.app) }) { AppIcon(hit.app, size = ResultIconSize) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchIcon(color: Color) = Image(
    painterResource(R.drawable.ic_search),
    contentDescription = null,
    modifier = Modifier.size(26.dp),
    colorFilter = ColorFilter.tint(color),
)

/** Takes the focus as it appears, which brings up the keyboard. */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, color: Color, onSubmit: () -> Unit, modifier: Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = color, fontSize = 20.sp),
        cursorBrush = SolidColor(color),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onSubmit() }),
        decorationBox = { field ->
            Box {
                if (query.isEmpty()) Text(
                    "Search apps",
                    color = color.copy(alpha = 0.55f),
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                field()
            }
        },
        modifier = modifier
            .focusRequester(focus)
            // A hardware keyboard's Enter, which doesn't always come as the action above.
            .onPreviewKeyEvent { event ->
                val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
                if (enter && event.type == KeyEventType.KeyDown) onSubmit()
                enter
            },
    )
}

@Composable
private fun ResultRow(label: String, detail: String?, color: Color, onClick: () -> Unit, icon: @Composable () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(ResultIconSize), contentAlignment = Alignment.Center) { icon() }
    Spacer(Modifier.width(16.dp))
    Text(label, Modifier.weight(1f, fill = false), color = color, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (detail != null) {
        Spacer(Modifier.width(10.dp))
        Text(detail, color = color.copy(alpha = 0.55f), fontSize = 15.sp, maxLines = 1)
    }
}

private val SearchTopGap = 16.dp
private val ResultIconSize = 36.dp
private val ResultGap = 4.dp
