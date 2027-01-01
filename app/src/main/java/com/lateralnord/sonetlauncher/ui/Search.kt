package com.lateralnord.sonetlauncher.ui

import android.view.KeyCharacterMap
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppSections

/** An app search can find. */
internal class SearchHit(val app: AppEntry) {
    /** Kept, as it's looked through at every letter typed. */
    val name by lazy(LazyThreadSafetyMode.NONE) { SearchableName(app.label) }
}

/** What was [text] on a keyboard. If it's [composed], it's only the start of something: see MainActivity. */
class Typed(val text: String, val composed: Boolean) {
    /** Others, such as a space, only add to what's being searched for. */
    val opensSearch get() = text.first().isLetterOrDigit()
}

/** The text a key types. Null for others, and for shortcuts. */
fun KeyEvent.typedText(): String? {
    // The right Alt key types letters in many languages.
    val alt = isAltPressed && metaState and KeyEvent.META_ALT_RIGHT_ON == 0
    if (isCtrlPressed || isMetaPressed || alt) return null
    // Nor for an accent that waits for its letter: search doesn't need it.
    val char = unicodeChar.takeIf { it > 0 && it and KeyCharacterMap.COMBINING_ACCENT == 0 } ?: return null
    return String(Character.toChars(char)).takeUnless { it.first().isISOControl() }
}

/** Every app on the home screen and in its folders, but not hidden ones. */
internal fun searchable(sections: AppSections): List<SearchHit> =
    (sections.mainApps + sections.allGroups.flatMap { it.allApps } + sections.buttons.mapNotNull { it.app }).map(::SearchHit)

/** With this many apps or fewer, folders and sections are better than search. */
private const val FewApps = 30

/** Whether there are so few apps that it's worth saying so when search is turned on. Doesn't count hidden ones, or shortcuts. */
internal fun hasFewApps(sections: AppSections): Boolean =
    searchable(sections).map { it.app }.filterNot { it.isShortcut }.distinctBy { it.key }.size <= FewApps

/** Those that match [query], the best first. */
internal fun List<SearchHit>.matching(query: String): List<SearchHit> =
    matching(query, { it.name }, { it.app.label }).distinctBy { it.app.key }

/**
 * Search: a quiet button above the round buttons, or beside them ([buttonBottom] and [buttonEnd] from the screen's edges). It
 * moves up and grows into a field at the top, as far as [opening] says: on its own when it's tapped, or along
 * with a finger that swipes up from it. The keyboard comes up once it's [open],
 * with the apps that match below it, or a message if none do. Enter opens the first of them.
 * While an app is dragged ([trash]), the button turns over, as far as [turn], to show the trash. [shown]
 * is false while a widget is dragged. Without the [button] (a setting), search is opened by typing on a
 * keyboard, and the field just fades in at the top.
 */
@Composable
internal fun SearchLayer(
    button: Boolean,
    shown: Boolean,
    trash: Boolean,
    turn: () -> Float,
    open: Boolean,
    opening: SearchOpening,
    onOpenChange: (Boolean) -> Unit,
    query: TextFieldState,
    apps: List<SearchHit>,
    color: Color,
    // Behind the button.
    fill: Color,
    // Behind the field and the results, over what's blurred.
    scrim: Color,
    topInset: Dp,
    buttonBottom: Dp,
    buttonEnd: Dp,
    onLaunch: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Also when it's closed from elsewhere, as with Home.
    LaunchedEffect(open) { if (!open) query.clearText() }
    val typed = query.text.toString()
    val buttonAlpha by animateFloatAsState(if (shown || open) 1f else 0f, label = "searchAlpha")
    fun close() = onOpenChange(false)
    BackHandler(open) { close() }
    val hits = remember(typed, apps) { apps.matching(typed) }
    fun launch(app: AppEntry) { close(); onLaunch(app) }
    // Not from [hits], which are behind if Enter comes right after the last letter.
    fun submit() { if (open) apps.matching(query.text.toString()).firstOrNull()?.let { launch(it.app) } }
    val currentOnOpenChange by rememberUpdatedState(onOpenChange)
    val haptics = LocalHapticFeedback.current
    val buttonPlace = remember { CoordinatesHolder() }
    val gestureEdges = WindowInsets.systemGestures
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    // For the results: while it's open, nothing behind it can be selected with the keys.
    val resultsFocus = remember { FocusLayer() }
    val searchLabel = stringResource(R.string.search)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val grown = opening.progress
        // Touching beside the results closes it, without waiting for the finger to lift.
        if (open || grown > 0f) Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = grown }
                .background(scrim)
                .then(
                    if (!open) Modifier else Modifier
                        .semantics { onClick { close(); true } }
                        .pointerInput(gestureEdges, density, direction) {
                            awaitEachGesture {
                                val down = awaitFirstDown().apply { consume() }
                                val fromLeft = down.position.x
                                val fromRight = size.width - fromLeft
                                // It may be the back swipe, which would then go to what's behind search.
                                val onEdge = fromLeft < gestureEdges.getLeft(density, direction) || fromRight < gestureEdges.getRight(density, direction)
                                if (!onEdge || waitForUpOrCancellation() != null) currentOnOpenChange(false)
                            }
                        }
                ),
        )
        // Without a button, there's nothing to grow from.
        val size = if (button) grown else 1f
        val fieldAlpha = if (button) buttonAlpha else grown
        if (fieldAlpha > 0f) {
            val fieldTop = topInset + SearchTopGap
            val buttonTop = (maxHeight - buttonBottom - RoundButtonSize).coerceAtLeast(fieldTop)
            SideEffect { opening.distancePx = with(density) { (buttonTop - fieldTop).toPx() }.coerceAtLeast(1f) }
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(top = lerp(buttonTop, fieldTop, size), start = ButtonsMargin, end = lerp(buttonEnd, ButtonsMargin, size))
                    .then(if (open) Modifier.imePadding() else Modifier)
                    .graphicsLayer { alpha = fieldAlpha },
            ) {
                Column(Modifier.align(Alignment.TopEnd).width(lerp(RoundButtonSize, maxWidth, size))) {
                    Box(Modifier.fillMaxWidth().height(RoundButtonSize)) {
                        // The button's outline, only that, which becomes the field's.
                        Box(Modifier.matchParentSize().coinSide(back = false, turn).searchOutline(color, if (button) fill else Color.Transparent, size))
                        Row(
                            Modifier.matchParentSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(RoundButtonSize)
                                    .onPlaced { buttonPlace.coordinates = it }
                                    .then(
                                        if (open || trash || !button || !shown) Modifier else Modifier.pointerInput(opening) {
                                            detectSwipeUpToSearch(
                                                opening,
                                                toRoot = buttonPlace::toRoot,
                                                onFarEnough = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                                                onOpen = { currentOnOpenChange(true) },
                                            )
                                        }
                                    )
                                    .coinSide(back = false, turn),
                                contentAlignment = Alignment.Center,
                            ) {
                                val shape = LocalIconShape.current.toShape()
                                Box(
                                    Modifier
                                        .size(roundButtonLook)
                                        .then(if (button && !open) Modifier.focusItem(shape, color = color, first = false, over = ListEdge.End) else Modifier)
                                        .clip(shape)
                                        .then(if (open || trash || !button || !shown) Modifier else Modifier.clickable(role = Role.Button) { onOpenChange(true) }.semantics { contentDescription = searchLabel }),
                                )
                                SearchIcon(color.copy(alpha = 0.75f + 0.25f * size), lerp(ButtonIconSize, FieldIconSize, size))
                            }
                            if (open) SearchField(query, color, onSubmit = ::submit, Modifier.weight(1f).padding(end = 20.dp), hintStrength = size)
                            // There already while a finger pulls it open, so that it doesn't pop up when let go of.
                            else if (grown > 0f && opening.bySwipe) SearchHint(color, size, Modifier.weight(1f).padding(end = 20.dp).clearAndSetSemantics {})
                        }
                    }
                    if (open && typed.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        if (hits.isEmpty()) Text(
                            stringResource(R.string.no_apps_found),
                            // Said by screen readers as it appears.
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = NoResultsGap).semantics { liveRegion = LiveRegionMode.Polite },
                            color = color.copy(alpha = 0.55f),
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center,
                        )
                        else CompositionLocalProvider(LocalIconTint provides color, LocalFocusLayer provides resultsFocus) {
                            LazyColumn {
                                items(hits, key = { it.app.key }) { hit ->
                                    ResultRow(hit.app.label, color, onClick = { launch(hit.app) }) { AppIcon(hit.app, size = ResultIconSize) }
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
private fun SearchIcon(color: Color, size: Dp) = Image(
    painterResource(R.drawable.ic_search),
    contentDescription = null,
    modifier = Modifier.size(size),
    colorFilter = ColorFilter.tint(color),
)

/** What the field is for, while it's empty. It shows as far as [strength] (0 to 1), as the field grows. */
@Composable
private fun SearchHint(color: Color, strength: Float, modifier: Modifier = Modifier) = Text(
    stringResource(R.string.search_apps),
    modifier,
    color = color.copy(alpha = 0.55f * strength),
    fontSize = 20.sp,
    maxLines = 1,
    softWrap = false,
    // Uncovered by the field as it grows.
    overflow = if (strength < 1f) TextOverflow.Clip else TextOverflow.Ellipsis,
)

/** Takes the focus as it appears, which brings up the keyboard. */
@Composable
private fun SearchField(query: TextFieldState, color: Color, onSubmit: () -> Unit, modifier: Modifier, hintStrength: Float) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        state = query,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = TextStyle(color = color, fontSize = 20.sp),
        cursorBrush = SolidColor(color),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        onKeyboardAction = { onSubmit() },
        decorator = { field ->
            Box {
                if (query.text.isEmpty()) SearchHint(color, hintStrength)
                field()
            }
        },
        modifier = modifier
            .focusRequester(focus)
            // A hardware keyboard's Enter, which doesn't always come as the action above.
            .onPreviewKeyEvent { event ->
                val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
                val down = event.key == Key.DirectionDown
                if (event.type == KeyEventType.KeyDown) {
                    if (enter) onSubmit()
                    // To the results, instead of the end of the text.
                    if (down) focusManager.moveFocus(FocusDirection.Down)
                }
                enter || down
            },
    )
}

@Composable
private fun ResultRow(label: String, color: Color, onClick: () -> Unit, icon: @Composable () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .focusItem(RoundedCornerShape(16.dp), color = color, outset = (-1).dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        // As close together as apps in a folder.
        .padding(horizontal = 12.dp, vertical = RowVerticalPadding),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(ResultIconSize), contentAlignment = Alignment.Center) { icon() }
    Spacer(Modifier.width(16.dp))
    Text(label, Modifier.weight(1f), color = color, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private val SearchTopGap = 16.dp
private val ResultIconSize = 36.dp
/** On the button, and in the field that it grows into. */
private val ButtonIconSize = 29.dp
private val FieldIconSize = 26.dp
/** Above the message that there are no results, besides the gap above results. */
private val NoResultsGap = 72.dp
