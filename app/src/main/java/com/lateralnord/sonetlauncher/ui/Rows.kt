package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.graphics.shapes.Cubic
import androidx.graphics.shapes.Feature
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.ProfileKind
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import com.lateralnord.sonetlauncher.data.IconShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppGroup
import com.lateralnord.sonetlauncher.data.Draggable
import com.lateralnord.sonetlauncher.data.GroupSection
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.AppRepository
import com.lateralnord.sonetlauncher.system.DottedApp
import com.lateralnord.sonetlauncher.system.dotKey
import kotlin.time.Duration.Companion.milliseconds
import android.view.View
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextDirection

val IconSize = AppRepository.ICON_SIZE_DP.dp
val RowHorizontalPadding = 32.dp

/**
 * The app list style from Launcher preferences, for every list row: the main list and folder
 * popups. Only "Left with icons" shows icons; "Left" gets wider side margins, "Centered" centres
 * the names. The floating buttons don't use it.
 */
val LocalAppListStyle = compositionLocalOf { AppListStyle.LeftWithIcons }

val AppListStyle.showsIcons: Boolean get() = hasIcons

/** Extra side margin for the "Left" style, which has no icons. */
private val LeftStyleExtraMargin = 12.dp

/**
 * The base side margin of the home screen's list, for [sideMargin]. Left-aligned lists are a
 * little closer to the center, more so without icons, which would take up some of that space.
 */
internal fun homeListPadding(style: AppListStyle): Dp = RowHorizontalPadding + when (style) {
    AppListStyle.LeftWithIcons, AppListStyle.LeftWithColoredIcons -> 8.dp
    AppListStyle.Left -> 16.dp
    AppListStyle.Centered -> 0.dp
}

/** Side margin of list content (rows and section lines) for [style]. */
internal fun sideMargin(base: Dp, style: AppListStyle): Dp =
    if (style == AppListStyle.Left) base + LeftStyleExtraMargin else base

/**
 * How much further in app names are on the home screen without icons than with them. Sonet's own widgets line up with the
 * icons, so what's in them starts this much further in without.
 */
internal fun ownWidgetIndent(style: AppListStyle): Dp {
    fun margin(style: AppListStyle) = sideMargin(homeListPadding(style), style)
    return if (style == AppListStyle.Left) margin(style) - margin(AppListStyle.LeftWithIcons) else 0.dp
}

/**
 * App names are larger than Material's bodyLarge (16sp) so they read comfortably at a glance.
 * In sp, so the OS font-size setting still scales them.
 */
internal val MainListTitleSize = 24.sp

/**
 * Row title text. Without icons ("Left" and "Centered"), names are a little larger, since
 * they carry the row on their own. Sizes are in sp, so the system font size still applies.
 */
@Composable
internal fun rowTitleStyle(style: RowStyle): TextStyle {
    val scaled = if (LocalAppListStyle.current.showsIcons || !style.largerWithoutIcon) style.titleSize else style.titleSize * NoIconTitleScale
    return MaterialTheme.typography.bodyLarge.copy(fontSize = scaled, lineHeight = scaled * 1.3f, textDirection = languageDirection().forText())
}

/** The direction of Sonet's language, also in a folder that's mirrored to be at the round buttons: see [sideOf]. */
@Composable
internal fun languageDirection(): LayoutDirection =
    if (LocalConfiguration.current.layoutDirection == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr

/** For names to read the same wherever they are: otherwise, a mirrored "Maps (2)" has its end at the start. */
internal fun LayoutDirection.forText(): TextDirection = if (this == LayoutDirection.Rtl) TextDirection.Rtl else TextDirection.Ltr

/** How much larger row titles are in the list styles without icons. */
private const val NoIconTitleScale = 1.15f

/**
 * Text colors and size for a row: on the wallpaper (the main list) they come from
 * [WallpaperContrast], in popups from the theme.
 */
@Immutable
data class RowStyle(
    val text: Color,
    /** Text buttons. */
    val accent: Color,
    /** Notification dots. */
    val dot: Color,
    val titleSize: TextUnit,
    /** Whether the title is larger than [titleSize] in the list styles without icons. */
    val largerWithoutIcon: Boolean = true,
    /** Behind titles on the wallpaper, with "Shadow" on; otherwise none. */
    val textShadow: Shadow? = null,
    /** Behind the name of an open folder: see [titleGlow]. */
    val titleGlow: Color = Color.Transparent,
)

/**
 * The main list's style. [textShadow] adds a soft shadow behind the titles, and [highContrast] is
 * the "High contrast" preference.
 */
fun WallpaperContrast.rowStyle(highContrast: Boolean = false, textShadow: Shadow? = null) =
    RowStyle(if (highContrast) strongestText else text, accent, dot, MainListTitleSize, textShadow = textShadow, titleGlow = folderScrim.copy(alpha = TitleGlowAlpha))

/**
 * For the folders in the main list. Without icons, only their size tells them from apps: they're
 * as small as the title of an open folder.
 */
fun RowStyle.forFolder(listStyle: AppListStyle): RowStyle =
    if (listStyle.showsIcons) this else copy(titleSize = FolderTitleSize, largerWithoutIcon = false)

private const val TouchedScale = 0.95f
private const val TouchedAlpha = 0.85f
internal const val HeldScale = 0.92f
internal const val HeldAlpha = 0.7f
/** How long a quick tap's press is kept. */
private const val PressMillis = 120
private const val PressFadeMillis = 60
private const val ReleaseFadeMillis = 200
private const val TouchDelayMillis = 30L

/** How a row is being pressed: each shrinks and fades it a little more than the one before. */
internal enum class PressStage(val scale: Float, val alpha: Float) {
    None(1f, 1f),
    Touched(TouchedScale, TouchedAlpha),
    /** Long-pressed, not (yet) dragged. */
    Held(HeldScale, HeldAlpha),
}

/**
 * Reports how this row is being pressed. Not through an interaction source: in a list, that
 * reports a touch so late that a tap is over by then. Scrolling ends the press, and the short
 * wait before it keeps a flick from showing one. A quick tap's press is kept just long enough to
 * be seen. Goes after a row's other gestures, which consume the touch.
 */
@Composable
internal fun Modifier.pressStage(onChange: (PressStage) -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val currentOnChange by rememberUpdatedState(onChange)
    return pointerInput(Unit) {
        var ending: Job? = null
        awaitEachGesture {
            // Already consumed when it only ends something, such as renaming a folder.
            awaitFirstDown()
            ending?.cancel()
            currentOnChange(PressStage.None)
            var tapped = false
            /** Whether the press ended within [millis]. */
            suspend fun AwaitPointerEventScope.endsWithin(millis: Long): Boolean =
                withTimeoutOrNull(millis) { tapped = waitForUpOrCancellation() != null; true } ?: false
            try {
                if (endsWithin(TouchDelayMillis)) {
                    if (tapped) currentOnChange(PressStage.Touched)
                } else {
                    currentOnChange(PressStage.Touched)
                    if (!endsWithin(viewConfiguration.longPressTimeoutMillis - TouchDelayMillis)) {
                        currentOnChange(PressStage.Held)
                        waitForUpOrCancellation()
                    }
                }
            } finally {
                if (tapped) {
                    ending = scope.launch {
                        delay(PressMillis.milliseconds)
                        currentOnChange(PressStage.None)
                    }
                } else {
                    currentOnChange(PressStage.None)
                }
            }
        }
    }
}

internal const val HighlightAlpha = 0.14f
/** A row whose app is being dragged. */
private const val DimmedAlpha = 0.35f
/** Room to touch after a row's title. */
internal val RowEndPadding = 24.dp
/** And before its icon: less, as an icon fills the row's round end better than text does. */
private val IconStartPadding = 16.dp
val RowVerticalPadding = 8.dp
/** How far a row can be touched on either side of its highlight, if there's room. */
private val RowTouchMargin = 8.dp
/** Folders are closer together than apps. */
val FolderRowVerticalPadding = 6.dp
private val MinRowHeight = 40.dp
/** How far icons' shapes are inside their edges: text in line with icons starts here. */
internal val IconInset = 3.dp

/**
 * One line in a list: [leading] icon if there is one, [title]. Only those can be touched, with some room around
 * them; the rest of the line is empty space. [contentModifier] is for the part that can be
 * touched, and [modifier] for the whole line. [pressed] is for a row that [gestures]
 * holds on to: taps and presses show by themselves. [gestures] goes *after* the
 * click handler so a long press can stop the tap from firing.
 *
 * For screen readers and other assistive tech, which can't use the custom gestures:
 * [accessibilityActions] stand in for dragging, and
 * [onClickLabel] and [stateDescription] describe the row. None of them shows on screen.
 */
@Composable
fun ListRow(
    title: String,
    style: RowStyle,
    onClick: () -> Unit,
    /** Shown in the list styles with icons. Null for just the title, in line with the icons. */
    leading: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    gestures: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    /** For just what can be seen, the icon and the name, with no space around them. */
    visibleModifier: Modifier = Modifier,
    highlighted: Boolean = false,
    dimmed: Boolean = false,
    pressed: Boolean = false,
    horizontalPadding: Dp = homeListPadding(LocalAppListStyle.current),
    verticalPadding: Dp = RowVerticalPadding,
    onClickLabel: String? = null,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    /** See [onMenuKey]. */
    onMenuKey: (() -> Unit)? = null,
    stateDescription: String? = null,
    /** Where an app lands that's dropped here: on the icon, or the title if there's no icon. */
    landingPlace: LandingPlace? = null,
    /** A notification dot at the title's top right. */
    dot: Boolean = false,
    /** Right after the title, e.g. an [AppMark]. */
    trailing: @Composable () -> Unit = {},
) {
    // Touched or held: shrinks and fades a little rather than lighting up.
    var touch by remember { mutableStateOf(PressStage.None) }
    var focused by remember { mutableStateOf(false) }
    val press = when {
        pressed -> PressStage.Held
        // Holding it does nothing: it's still a tap.
        LocalLocked.current && touch == PressStage.Held -> PressStage.Touched
        else -> touch
    }
    val pressScale by animateFloatAsState(press.scale, if (press == PressStage.None) Motion.Release else Motion.Press, label = "pressScale")
    val pressAlpha by animateFloatAsState(
        if (dimmed) DimmedAlpha else press.alpha,
        tween(if (press == PressStage.None) ReleaseFadeMillis else PressFadeMillis),
        label = "pressAlpha",
    )
    // Drop-target highlight: a faint wash of the row's own text color, so it suits both dark
    // and light text and both the wallpaper and popups.
    val highlight = if (highlighted) style.text.copy(alpha = HighlightAlpha) else Color.Transparent
    val listStyle = LocalAppListStyle.current
    val centered = listStyle == AppListStyle.Centered
    // The icon or title stays at the list's margin, however much of the space before it is the row's.
    val margin = sideMargin(horizontalPadding, listStyle) + if (listStyle.showsIcons && leading == null) IconInset else 0.dp
    val startPadding = when {
        centered -> RowEndPadding
        listStyle.showsIcons && leading != null -> minOf(IconStartPadding, margin - 8.dp)
        // The same on both sides of a title on its own.
        else -> minOf(RowEndPadding, margin)
    }
    // Less in an open folder, where rows start closer to the edge.
    val startTouchMargin = if (centered) RowTouchMargin else minOf(RowTouchMargin, margin - startPadding)
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = if (centered) 0.dp else margin - startPadding - startTouchMargin),
        contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart,
    ) {
        Row(
            modifier = contentModifier
                .onMenuKey(onMenuKey)
                .focusItem(shape = null, inMainList = true) { focused = it }
                // No ripple: it would stay lit for as long as a row is held. The row shrinks and
                // fades instead.
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = onClickLabel,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics {
                    if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
                    stateDescription?.let { this.stateDescription = it }
                }
                .then(gestures)
                .pressStage { touch = it }
                // Easy to hit even with a small title.
                .heightIn(min = MinRowHeight)
                .padding(start = startTouchMargin, end = RowTouchMargin)
                // Not clipped: what's in it rises from below as it pops in (see [entrance]).
                .background(highlight, CircleShape)
                .then(if (focused) Modifier.border(FocusRingWidth, style.text, CircleShape) else Modifier)
                .padding(start = startPadding, end = RowEndPadding)
                .padding(vertical = verticalPadding)
                .listContent()
                .then(visibleModifier)
                .quickMenuPlace(landingPlace.takeIf { it is LandingPlace.InList || it is LandingPlace.InFolder })
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    alpha = pressAlpha
                },
            horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowContents(title, style, leading, landingPlace, dot, trailing)
        }
    }
}

/** What can be seen of a [ListRow]: see there. */
@Composable
internal fun RowScope.RowContents(
    title: String,
    style: RowStyle,
    leading: (@Composable () -> Unit)?,
    landingPlace: LandingPlace? = null,
    dot: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val listStyle = LocalAppListStyle.current
    val showsIcon = listStyle.showsIcons && leading != null
    if (showsIcon) {
        Box(Modifier.landingPlace(landingPlace)) {
            CompositionLocalProvider(LocalIconTint provides style.text) { leading() }
        }
        Spacer(Modifier.width(RowIconGap))
    }
    Text(
        text = title,
        style = rowTitleStyle(style).copy(
            shadow = style.textShadow,
            textMotion = if (landingPlace is LandingPlace.Folder) FolderNameMotion else null,
        ),
        textAlign = if (listStyle == AppListStyle.Centered) TextAlign.Center else TextAlign.Start,
        color = style.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(1f, fill = false)
            .landingPlace(landingPlace.takeIf { !showsIcon })
            .titleDot(dot, style),
    )
    trailing()
}

/** Between a row's icon and its title. */
internal val RowIconGap = 16.dp

/** Slightly taller than the gap before the folders, so sections read as clearly separate. */
val DividerHeight = 36.dp

/** With nothing on its other side, a [DropLine] is as far from an app as between two sections. */
val DropLineEdge = DividerHeight / 2 + RowVerticalPadding

/**
 * Blank space of [height] between parts of the list. While an app is dragged over it
 * ([active]), a line shows where its new section would start.
 */
@Composable
fun GapRow(height: Dp, active: Boolean, modifier: Modifier = Modifier, linePadding: Dp? = null) {
    Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        SectionLine(active, linePadding)
    }
}

/**
 * Takes no space at the end of the list; while an app is dragged into the empty space below
 * the last app ([active]), shows a line there where its new section would start.
 */
@Composable
fun EndGapRow(active: Boolean, lineOffset: Dp, modifier: Modifier = Modifier, linePadding: Dp? = null) {
    Box(modifier.fillMaxWidth().height(0.dp)) {
        Box(
            Modifier.fillMaxWidth().requiredHeight(lineOffset * 2).offset(y = lineOffset),
            contentAlignment = Alignment.Center,
        ) { SectionLine(active, linePadding) }
    }
}

/**
 * Takes no space at the start of the list; while an app is dragged into the space above the
 * first app ([active]), shows a line there where its new section would start.
 */
@Composable
fun StartGapRow(active: Boolean, lineOffset: Dp, modifier: Modifier = Modifier, linePadding: Dp? = null) {
    Box(modifier.fillMaxWidth().height(0.dp)) {
        Box(
            Modifier.fillMaxWidth().requiredHeight(lineOffset * 2).offset(y = -lineOffset),
            contentAlignment = Alignment.Center,
        ) { SectionLine(active, linePadding) }
    }
}

/**
 * In the middle of the empty space it's in, whatever is above and below it. Fades in when it's
 * [active], and out where it last was. [padding]: how far in the
 * rows around it are, if they're not the main list's.
 */
@Composable
private fun SectionLine(active: Boolean, padding: Dp? = null) {
    val shown = animateFloatAsState(if (active) 1f else 0f, tween(LineFadeMillis), label = "line")
    val fading by remember { derivedStateOf { shown.value > 0f } }
    if (!active && !fading) return
    val color = LocalSectionLineColor.current.takeOrElse { MaterialTheme.colorScheme.primary }
    val side = sideMargin(padding ?: homeListPadding(LocalAppListStyle.current), LocalAppListStyle.current)
    val contents = LocalListContents.current
    var center by remember { mutableStateOf<Float?>(null) }
    val middle = remember { floatArrayOf(Float.NaN) }
    Box(
        Modifier
            .padding(horizontal = side)
            .onGloballyPositioned { center = it.positionInRoot().y + it.size.height / 2f }
    ) {
        DropLine(
            color,
            Modifier.graphicsLayer {
                val at = center
                // Not shown until it's known where it goes.
                alpha = if (at != null) shown.value else 0f
                if (at != null && contents != null) {
                    if (active || middle[0].isNaN()) middle[0] = contents.middleAround(at, DropLineEdge.toPx())
                    translationY = middle[0] - at
                }
            },
        )
    }
}

/**
 * The empty space between sections of the main list or a folder ([gestures]: in the main list, a
 * long press opens the home screen's sheet). It's blank unless [active] (an app held over it to start a section here);
 * then an accent line shows where it will go.
 */
@Composable
fun DividerRow(
    active: Boolean,
    modifier: Modifier = Modifier,
    gestures: Modifier = Modifier,
    linePadding: Dp? = null,
    height: Dp = DividerHeight,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(gestures),
        contentAlignment = Alignment.Center,
    ) {
        SectionLine(active, linePadding)
    }
}

/**
 * After an app's name: a small briefcase on a work app, or a pause sign on any app that can't be
 * opened for now. Nothing on other apps.
 */
@Composable
fun AppMark(app: AppEntry, style: RowStyle) {
    val icon = when {
        app.paused -> R.drawable.ic_mark_paused
        app.profile.kind == ProfileKind.Work -> R.drawable.ic_mark_work
        else -> return
    }
    // Grows with the name, with the system's font size.
    val size = with(LocalDensity.current) { (style.titleSize * AppMarkScale).toDp() }
    Image(
        painter = painterResource(icon),
        contentDescription = null, // see appState
        modifier = Modifier.padding(start = TitleMarkGap).size(size),
        colorFilter = ColorFilter.tint(style.text),
    )
}

/** Apps with a notification dot; empty with "Notifications per app" off. */
val LocalDottedApps = compositionLocalOf<Set<DottedApp>> { emptySet() }

@Composable
// Dots go by app, so a shortcut would show its app's: it has none of its own.
fun hasDot(app: AppEntry): Boolean = !app.isShortcut && app.dotKey in LocalDottedApps.current

/** How far a notification dot has grown: 0 (none) to 1. */
@Composable
fun dotGrowth(shown: Boolean): State<Float> = animateFloatAsState(if (shown) 1f else 0f, Motion.Large, label = "dot")

/**
 * A notification dot, if [shown], just past the top end of a row's title. Drawn outside the title's
 * own space, so the title (centered or not) stays where it is.
 */
@Composable
private fun Modifier.titleDot(shown: Boolean, style: RowStyle): Modifier {
    val growth = dotGrowth(shown)
    val fontSize = rowTitleStyle(style).fontSize
    val diameter = titleDotSize(style)
    return drawBehind {
        if (growth.value <= 0f) return@drawBehind
        val radius = diameter.toPx() / 2
        // Up against where an AppMark would start, so the two never overlap.
        val past = TitleMarkGap.toPx() - radius
        val x = if (layoutDirection == LayoutDirection.Ltr) size.width + past else -past
        // About level with the top of the capitals.
        drawCircle(style.dot, radius * growth.value, Offset(x, fontSize.toPx() * TitleDotTop))
    }
}

/** How big the dot next to a row's title is: it grows with the title, within the gap it fits in. */
@Composable
private fun titleDotSize(style: RowStyle): Dp {
    val fontSize = rowTitleStyle(style).fontSize
    return with(LocalDensity.current) { (fontSize * TitleDotScale).toDp() }.coerceAtMost(TitleMarkGap)
}

/** How big the dot is, and how far down the title its middle is, next to the font size. */
private const val TitleDotScale = 0.28f
private const val TitleDotTop = 0.3f

/** Space between a title and its [AppMark]; a notification dot fits in it. */
private val TitleMarkGap = 8.dp

/** How big the mark is, next to the name's font size. */
private const val AppMarkScale = 0.8f

/** What sets [app] apart from an ordinary one, for screen readers; null if nothing does. */
@Composable
fun appState(app: AppEntry): String? = listOfNotNull(
    when (app.profile.kind) {
        ProfileKind.Personal -> null
        ProfileKind.Clone -> stringResource(R.string.a11y_cloned_app)
        ProfileKind.Work -> stringResource(R.string.a11y_work_app)
    },
    if (app.paused) stringResource(R.string.a11y_paused_app) else null,
    if (hasDot(app)) stringResource(R.string.a11y_has_notifications) else null,
).joinToString().ifEmpty { null }

@Composable
fun AppIcon(app: AppEntry, size: Dp = IconSize) {
    // With "Color icons", the whole icon, in the chosen shape. A shortcut's icon always is, for now.
    val colored = app.coloredIcon?.takeIf { LocalColoredIcons.current || app.isShortcut }
    if (colored != null) {
        Image(bitmap = colored, contentDescription = null, modifier = Modifier.size(size).clip(LocalIconShape.current.toShape()))
        return
    }
    // Otherwise icons are one-color glyphs that take the color of the text next to them.
    val tint = LocalIconTint.current.takeOrElse { MaterialTheme.colorScheme.onSurface }
    Image(
        bitmap = app.icon,
        contentDescription = null,
        modifier = Modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/**
 * For what's placed by where it is on the screen, such as under a finger: those positions are from
 * the left edge, also right to left, where it would otherwise start out at the right edge. Fills the
 * screen, but doesn't take touches.
 */
internal fun Modifier.fromTopLeft(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
}

/** What screen readers say of a folder with so many [apps], besides its name. */
@Composable
internal fun folderState(apps: Int, dot: Boolean): String = listOfNotNull(
    pluralStringResource(R.plurals.a11y_folder_state, apps, apps),
    if (dot) stringResource(R.string.a11y_has_notifications) else null,
).joinToString()

/** A folder's row, in the main list or in another folder. */
@Composable
fun FolderRow(
    section: GroupSection,
    style: RowStyle,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    gestures: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    visibleModifier: Modifier = Modifier,
    highlighted: Boolean = false,
    pressed: Boolean = false,
    dimmed: Boolean = false,
    horizontalPadding: Dp = homeListPadding(LocalAppListStyle.current),
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
) {
    val apps = section.allApps
    val dot = apps.any { hasDot(it) }
    ListRow(
        title = section.group.name,
        dot = dot,
        style = style.forFolder(LocalAppListStyle.current),
        onClick = onOpen,
        gestures = gestures,
        // Only apps have icons.
        leading = null,
        landingPlace = LandingPlace.Folder(section.group.id),
        horizontalPadding = horizontalPadding,
        verticalPadding = FolderRowVerticalPadding,
        onClickLabel = stringResource(R.string.a11y_open_folder),
        accessibilityActions = accessibilityActions,
        stateDescription = folderState(apps.size, dot),
        highlighted = highlighted,
        pressed = pressed,
        dimmed = dimmed,
        modifier = modifier,
        contentModifier = contentModifier,
        visibleModifier = visibleModifier,
    )
}

/**
 * What follows the finger while an app or a folder is dragged: its icon, or its name if it has none, as in
 * the list styles without icons. Centered on the finger, just above it so the finger doesn't cover it.
 * [pointer] is read at layout time, so moving the finger doesn't recompose.
 */
@Composable
fun DragGhost(app: Draggable, pointer: () -> Offset, style: RowStyle, iconSize: Dp) {
    val lift = with(LocalDensity.current) { (iconSize / 4).roundToPx() }
    Box(
        Modifier.fromTopLeft().layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            layout(0, 0) {
                val at = pointer()
                placeable.place(
                    ghostLeft(at.x, placeable.width, constraints.maxWidth).roundToInt(),
                    (at.y - placeable.height - lift).roundToInt(),
                )
            }
        }
    ) { Dragged(app, style, iconSize) }
}

/** Centered on the finger at [x], but not off the side of the screen, as a long name would be over the round buttons. */
private fun ghostLeft(x: Float, width: Int, screen: Int): Float = (x - width / 2f).coerceIn(0f, (screen - width).coerceAtLeast(0).toFloat())

/**
 * What [DragGhost] showed, on its way to its place after the app is dropped: from exactly where it
 * was when the finger let go.
 */
@Composable
fun LandingGhost(landing: Landing, style: RowStyle, iconSize: Dp) {
    val app = landing.app ?: return
    val lift = with(LocalDensity.current) { (iconSize / 4).roundToPx() }
    Box(
        Modifier
            .fromTopLeft()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val size = Size(placeable.width.toFloat(), placeable.height.toFloat())
                val left = ghostLeft(landing.from.x, placeable.width, constraints.maxWidth)
                val start = Rect(Offset(left, landing.from.y - size.height - lift), size)
                layout(0, 0) {
                    placeable.placeWithLayer(0, 0) {
                        val frame = landing.frame(start)
                        translationX = frame.topLeft.x
                        translationY = frame.topLeft.y
                        scaleX = frame.scale
                        scaleY = frame.scale
                        alpha = frame.alpha
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            }
    ) { Dragged(app, style, iconSize) }
}

/** An app while it's dragged: its icon, or its name in the list styles without icons. Or a folder: its name. */
@Composable
private fun Dragged(app: Draggable, style: RowStyle, iconSize: Dp) = when (app) {
    is AppEntry -> DraggedApp(app, style, iconSize)
    is AppGroup -> style.forFolder(LocalAppListStyle.current).let { folderStyle ->
        Text(
            text = app.name,
            style = rowTitleStyle(folderStyle).copy(shadow = folderStyle.textShadow),
            color = folderStyle.text,
            maxLines = 1,
        )
    }
}

@Composable
private fun DraggedApp(app: AppEntry, style: RowStyle, iconSize: Dp) {
    if (LocalAppListStyle.current.showsIcons) {
        CompositionLocalProvider(LocalIconTint provides style.text) { AppIcon(app, iconSize) }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = app.name,
                style = rowTitleStyle(style).copy(shadow = style.textShadow),
                color = style.text,
                maxLines = 1,
            )
            AppMark(app, style)
        }
    }
}

/**
 * Color of the line that shows where a dragged app or section will land; the main list sets
 * it to its text color, so it follows the wallpaper rather than the system dark mode.
 */
val LocalSectionLineColor = compositionLocalOf { Color.Unspecified }

/** Whether the launcher is locked, so that rows can't be held to move them. */
val LocalLocked = compositionLocalOf { false }

/** The shape of colored app icons and the round buttons. */
val LocalIconShape = compositionLocalOf { IconShape.Circle }

/** This shape to clip to or draw: Material's own, as in the Pixel launcher's settings, but for the squircle. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconShape.toShape(): Shape = when (this) {
    IconShape.Circle -> CircleShape
    else -> polygon.toShape()
}

/** What it's made of, to turn it into another shape. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val IconShape.polygon: RoundedPolygon
    get() = when (this) {
        IconShape.Circle -> MaterialShapes.Circle
        IconShape.Square -> Squircle
        IconShape.FourSided -> MaterialShapes.Cookie4Sided
        IconShape.SevenSided -> MaterialShapes.Cookie7Sided
    }

/**
 * The shape of icons on Samsung's phones (One UI 9), measured from a screenshot: a single curve for each
 * quarter, from the middle of one side to the middle of the next, so that no side is quite straight.
 */
private val Squircle: RoundedPolygon by lazy {
    val sides = listOf(Offset(1f, 0f), Offset(0f, 1f), Offset(-1f, 0f), Offset(0f, -1f))
    fun Offset.inBox() = Offset(0.5f + x / 2, 0.5f + y / 2)
    RoundedPolygon(
        features = sides.indices.map { i ->
            val side = sides[i]
            val next = sides[(i + 1) % sides.size]
            val (from, to) = side.inBox() to next.inBox()
            val control0 = (side + next * SquirclePull).inBox()
            val control1 = (next + side * SquirclePull).inBox()
            Feature.buildConvexCorner(listOf(Cubic(from.x, from.y, control0.x, control0.y, control1.x, control1.y, to.x, to.y)))
        },
        centerX = 0.5f,
        centerY = 0.5f,
    )
}

/** How far towards the corner each curve is pulled: 0.55 would make a circle, and 1 nearly a square. */
private const val SquirclePull = 0.725f

/** Whether app icons show in their own colors ("Color icons", with "Left with icons"). */
val LocalColoredIcons = compositionLocalOf { false }

/** Color for monochrome app icons; rows set it to their text color. */
val LocalIconTint = compositionLocalOf { Color.Unspecified }
