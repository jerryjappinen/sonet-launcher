package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.GroupSection
import com.lateralnord.sonetlauncher.data.AppRepository
import com.lateralnord.sonetlauncher.data.IconShape
import com.lateralnord.sonetlauncher.ui.theme.systemPaletteKey
import kotlin.math.PI
import kotlin.math.sin

/**
 * An app's round button over the wallpaper: the chosen icon shape, filled in [buttonColors] (Quick
 * Settings' colors, flipped on light wallpapers) around the app's icon (in its own colors, with "Color
 * icons"). See [RoundButton] for the rest.
 */
@Composable
internal fun AppButton(
    app: AppEntry,
    buttonColors: RoundButtonColors,
    dotColor: Color,
    glow: Color,
    highlighted: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
    gestures: Modifier,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    onMenuKey: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    // With "Color icons" the app's whole icon, background and all, is the button: smaller,
    // centered in the button's place so the slots still line up. Otherwise, its glyph sits on
    // a filled button. Both are in the chosen shape.
    val colored = app.coloredIcon?.takeIf { LocalColoredIcons.current || app.isShortcut }
    RoundButton(
        size = if (colored != null) ColoredButtonSize else RoundButtonSize,
        filled = colored == null,
        // Not marked as a work or paused app to see, but screen readers say so.
        state = appState(app),
        dot = hasDot(app),
        onClickLabel = stringResource(R.string.a11y_open),
        buttonColors, dotColor, glow, highlighted, dimmed, modifier, gestures, accessibilityActions, onMenuKey, onClick,
    ) {
        Image(
            bitmap = colored ?: app.icon,
            contentDescription = app.name,
            modifier = Modifier.landingPlace(LandingPlace.OnButton(app.key)).size(if (colored != null) ColoredButtonSize else RoundButtonIconSize),
            colorFilter = if (colored != null) null else ColorFilter.tint(buttonColors.content),
        )
    }
}

/**
 * A folder's round button: as large as an app's, with the icons of the first few apps in it. With "Color
 * icons", there's nothing behind them, as there isn't behind an app's.
 */
@Composable
internal fun FolderButton(
    section: GroupSection,
    buttonColors: RoundButtonColors,
    dotColor: Color,
    glow: Color,
    highlighted: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
    gestures: Modifier,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    onClick: () -> Unit,
) {
    val apps = section.allApps
    val dot = apps.any { hasDot(it) }
    val size = roundButtonLook
    val colored = LocalColoredIcons.current
    RoundButton(
        size = size,
        filled = !colored,
        state = folderState(apps.size, dot),
        dot = dot,
        onClickLabel = stringResource(R.string.a11y_open_folder),
        buttonColors, dotColor, glow, highlighted, dimmed, modifier, gestures, accessibilityActions, onMenuKey = null, onClick,
        whole = !colored,
    ) {
        // In the order they're in the folder.
        val shown = (section.sections.flatMap { it.apps } + section.nested.flatMap { it.allApps }).take(FolderButtonIcons)
        val iconSize = size * (if (colored) SmallColoredIconShare else SmallIconShare)
        val gap = size * SmallIconGapShare
        CompositionLocalProvider(LocalIconTint provides buttonColors.content) {
            Column(
                Modifier.landingPlace(LandingPlace.OnButton(section.group.id)).semantics { contentDescription = section.group.name },
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                shown.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) { row.forEach { key(it.key) { AppIcon(it, iconSize) } } }
                }
            }
        }
    }
}

/**
 * What the round buttons have in common. With "Shadow" on, a soft [glow] of the overlay's tint sits behind it (clear when the
 * setting is off). [gestures] (a long press to drag it) go after the tap, so a drag doesn't
 * also open it. [highlighted] while an app is held over it; [dimmed] while it's the
 * one being dragged. If it's not [whole] but made of separate icons, it shrinks as it's touched, as in the list,
 * rather than light up. [accessibilityActions] are for screen readers, standing in for dragging the button.
 */
@Composable
private fun RoundButton(
    size: Dp,
    filled: Boolean,
    state: String?,
    dot: Boolean,
    onClickLabel: String,
    buttonColors: RoundButtonColors,
    dotColor: Color,
    glow: Color,
    highlighted: Boolean,
    dimmed: Boolean,
    modifier: Modifier,
    gestures: Modifier,
    accessibilityActions: List<CustomAccessibilityAction>,
    onMenuKey: (() -> Unit)?,
    onClick: () -> Unit,
    whole: Boolean = true,
    content: @Composable () -> Unit,
) {
    var touch by remember { mutableStateOf(PressStage.None) }
    val pressScale by animateFloatAsState(touch.scale, if (touch == PressStage.None) Motion.Release else Motion.Press, label = "buttonPress")
    val scale by animateFloatAsState(if (highlighted) SlotHoverScale else 1f, label = "buttonScale")
    val alpha by animateFloatAsState(if (dimmed) 0.4f else 1f, label = "buttonAlpha")
    val fill = buttonColors.fill
    val shape = LocalIconShape.current
    val outline = if (whole) shape.toShape() else SmallIconsShape
    Box(
        // [modifier] first, so a scale in it (see homeContent) shrinks the button and its glow
        // together, towards the button's own center.
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
            .size(RoundButtonSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .wallpaperGlow(glow, size * 0.85f)
                .size(size)
                .onMenuKey(onMenuKey)
                .focusItem(outline, color = fill, first = false, over = ListEdge.End)
                .then(if (whole) Modifier.clip(outline) else Modifier)
                .then(if (filled) Modifier.background(fill) else Modifier)
                .then(
                    if (whole) Modifier.clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
                    else Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
                )
                .semantics {
                    if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
                    state?.let { stateDescription = it }
                }
                .then(gestures)
                .then(if (whole) Modifier else Modifier.pressStage { touch = it }.graphicsLayer { scaleX = pressScale; scaleY = pressScale }),
            contentAlignment = Alignment.Center,
        ) { content() }
        // A notification dot on the button's edge, at the top end, with a rim
        // in the icon's color so it stands out from the button and the wallpaper alike.
        val dotGrowth by dotGrowth(dot)
        Canvas(Modifier.size(size)) {
            // A spring can go a little past nothing.
            if (dotGrowth <= 0f) return@Canvas
            val out = this.size.width / 2 * shape.diagonalEdge
            val at = center + Offset(if (layoutDirection == LayoutDirection.Ltr) out else -out, -out)
            drawCircle(buttonColors.content, (ButtonDotRadius + ButtonDotRim).toPx() * dotGrowth, at)
            drawCircle(dotColor, ButtonDotRadius.toPx() * dotGrowth, at)
        }
    }
}

/** A round button's fill, and the color of what's on it. */
internal data class RoundButtonColors(val fill: Color, val content: Color)

/**
 * The round buttons' colors, going with the list's text: light or dark like it, and with
 * [highContrast] (the "High contrast" preference) filled in the very same color.
 */
@Composable
internal fun roundButtonColors(contrast: WallpaperContrast, highContrast: Boolean): RoundButtonColors {
    val dark = colorResource(android.R.color.system_accent1_900)
    val light = colorResource(android.R.color.system_accent1_100)
    val (fill, content) = if (contrast.darkText) dark to light else light to dark
    return RoundButtonColors(if (highContrast) contrast.strongestText else fill, content)
}

/** Behind search and the trash: Material You's darkest color, or its lightest on light wallpapers. */
@Composable
internal fun quietButtonFill(contrast: WallpaperContrast): Color {
    val context = LocalContext.current
    return remember(context, systemPaletteKey(), contrast.darkText) {
        (if (contrast.darkText) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)).surfaceContainerLowest
    }
}

/**
 * A place to drop an app, in the round buttons' shape, shown while one is dragged ([visible]): a
 * free slot for such a button, or the trash. An outline in the list's text color, filled in faintly while the app is
 * over it ([highlighted]), with [content] inside, over [fill]. Takes up as much room as a round button, whatever its [size].
 */
@Composable
internal fun EmptySlot(
    visible: Boolean,
    highlighted: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = RoundButtonSize,
    fill: Color = Color.Transparent,
    content: @Composable () -> Unit = {},
) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "slotAlpha")
    val scale by animateFloatAsState(if (highlighted) SlotHoverScale else 1f, label = "slotScale")
    val shape = LocalIconShape.current.toShape()
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }
            .size(RoundButtonSize)
            .wrapContentSize()
            .size(size)
            .clip(shape)
            .background(if (highlighted) color.copy(alpha = 0.25f).compositeOver(fill) else fill)
            .border(1.5.dp, color.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * One side of a button that turns over, like a coin, as far as [turn] (0 to 1): the [back] shows from
 * halfway on. It's a little bigger on the way. (A spring can go a little past the end.)
 */
internal fun Modifier.coinSide(back: Boolean, turn: () -> Float): Modifier = graphicsLayer {
    val turned = turn()
    if (back != turned >= 0.5f) alpha = 0f
    rotationY = 180f * (if (back) turned - 1f else turned)
    cameraDistance = CoinCameraDistance
    val lift = 1f + CoinLift * sin(PI.toFloat() * turned.coerceIn(0f, 1f))
    scaleX = lift
    scaleY = lift
}

private const val CoinLift = 0.25f
private const val CoinCameraDistance = 12f

/** How big the round buttons look: a little smaller with "Color icons". */
internal val roundButtonLook: Dp
    @Composable get() = if (LocalColoredIcons.current) ColoredButtonSize else RoundButtonSize

/** A trash can, whose lid lifts on the left while it's [open]. In proportion to how big the round buttons [look][roundButtonLook]. */
@Composable
internal fun TrashIcon(open: Boolean, color: Color) {
    val size = TrashIconSize * (roundButtonLook / RoundButtonSize)
    val lid by animateFloatAsState(if (open) 1f else 0f, if (open) Motion.Release else Motion.Small, label = "trashLid")
    val tint = ColorFilter.tint(color)
    Box {
        Image(painterResource(R.drawable.ic_trash_can), contentDescription = null, Modifier.size(size), colorFilter = tint)
        Image(
            painterResource(R.drawable.ic_trash_lid),
            contentDescription = null,
            Modifier.size(size).graphicsLayer {
                rotationZ = TrashLidAngle * lid
                transformOrigin = TrashLidHinge
            },
            colorFilter = tint,
        )
    }
}

private const val TrashLidAngle = 18f
/** The right end of the lid in ic_trash_lid. */
private val TrashLidHinge = TransformOrigin(20f / 24f, 6f / 24f)

// How much a slot grows while a dragged app is over it.
private const val SlotHoverScale = 1.12f
private val RoundButtonIconSize = 36.dp
/** How many apps show on a folder's button, and how big, as shares of the button's size. */
private const val FolderButtonIcons = 4
private const val SmallIconShare = 0.3f
/** With nothing behind them, they fill it. */
private const val SmallColoredIconShare = 0.47f
private val SmallIconsShape = RoundedCornerShape(16.dp)
private const val SmallIconGapShare = 0.06f
/** About as big as the search button's icon, which it takes turns with. */
private val TrashIconSize = 30.dp
// A colored icon on its own, as a button (still a comfortable touch target).
internal val ColoredButtonSize = AppRepository.COLORED_ICON_SIZE_DP.dp

private val ButtonDotRadius = 5.5.dp
private val ButtonDotRim = 1.5.dp
/** How far along each axis the shape's edge is at 45 degrees, as a share of half its size. */
private val IconShape.diagonalEdge: Float
    get() = when (this) {
        IconShape.Circle -> 0.707f
        IconShape.Square -> 0.772f
        IconShape.FourSided -> 0.85f
        IconShape.SevenSided -> 0.7f
    }

// A little larger than a standard 56dp floating button.
internal val RoundButtonSize = 60.dp
