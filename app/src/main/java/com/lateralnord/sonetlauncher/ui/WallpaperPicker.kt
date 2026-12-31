package com.lateralnord.sonetlauncher.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import android.graphics.ImageDecoder
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.Wallpaper
import com.lateralnord.sonetlauncher.data.WallpaperColor
import com.lateralnord.sonetlauncher.data.WallpaperPicture
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sonet's own wallpapers, in a row across the sheet, which scrolls sideways: first a tile that opens a menu
 * of plain colors, then the pictures, and at the end a button with a plus for Android's own wallpapers
 * ([onMore]). The [current] wallpaper has a ring around it, and the row starts scrolled to it. When they all
 * fit, they're in the middle.
 */
@Composable
internal fun WallpaperRow(current: Wallpaper?, onPick: (Wallpaper) -> Unit, onMore: () -> Unit) {
    // After the colors, which it starts at too when it's none of these.
    val index = WallpaperPicture.entries.indexOf(current as? WallpaperPicture) + 1
    val scroll = rememberScrollState(centeredScroll(index, WallpaperSize.width))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .nestedScroll(remember(scroll) { StopAtEnd(scroll) })
                .horizontalScroll(scroll)
                // At least as wide as the sheet, so that on a wide one, with nothing to scroll, the
                // pictures are in the middle.
                .widthIn(min = maxWidth)
                .selectableGroup()
                // Room above for the ring, which the scrolling would cut off.
                .padding(start = WallpaperMargin, end = WallpaperMargin, top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(WallpaperGap, Alignment.CenterHorizontally),
        ) {
            WallpaperColorsButton(current as? WallpaperColor, onPick)
            WallpaperPicture.entries.forEach { WallpaperButton(it, selected = it == current, onClick = { onPick(it) }) }
            MoreWallpapersButton(onMore)
        }
    }
}

/**
 * Nested-scroll hook for a row that scrolls sideways, in a pager: a swipe that has scrolled the row ends
 * at the row's end, rather than going on to the page after. One that starts there does change the page.
 */
private class StopAtEnd(private val scroll: ScrollState) : NestedScrollConnection {
    private var gestureActive = false
    private var scrolled = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && !gestureActive) {
            gestureActive = true
            scrolled = false
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed.x != 0f) scrolled = true
        return if (stops) Offset(available.x, 0f) else Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        gestureActive = false
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        if (stops) Velocity(available.x, 0f) else Velocity.Zero

    /** Not at the start, where the row stretches: there's no page before. */
    private val stops get() = scrolled && !scroll.canScrollForward
}

/**
 * Opens a menu of plain colors ([WallpaperColorMenu]). As big as a picture, and looks like one: of the
 * [current] color, with the ring, or else of hills in all of them.
 */
@Composable
private fun WallpaperColorsButton(current: WallpaperColor?, onPick: (WallpaperColor) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = stringResource(R.string.solid_colors)
    val currentLabel = current?.let { stringResource(it.label) }
    Box {
        Box(
            Modifier
                .size(WallpaperSize)
                .popWhenChosen(current != null, WallpaperPicturePop)
                .focusItem(RoundedCornerShape(WallpaperCornerRadius + FocusRingOutset))
                .currentRing(current != null, WallpaperCornerRadius)
                .clip(RoundedCornerShape(WallpaperCornerRadius))
                .drawWithCache {
                    val hills = if (current == null) colorHills(size) else emptyList()
                    onDrawBehind {
                        if (current != null) return@onDrawBehind drawRect(Color(current.color))
                        drawRect(Color(WallpaperColor.entries.first().color), size = size.copy(height = size.height / 4))
                        hills.forEach { (hill, color) -> drawPath(hill, color) }
                    }
                }
                .border(1.dp, wallpaperOutline(), RoundedCornerShape(WallpaperCornerRadius))
                .clickable(role = Role.DropdownList) { open = true }
                .semantics {
                    contentDescription = label
                    currentLabel?.let { stateDescription = it }
                },
        )
        WallpaperColorMenu(open, current, onPick, onClose = { open = false })
    }
}

/**
 * Every plain color but the first, which is behind them, as hills one in front of the other: each a wave that
 * swings the other way than the one behind it.
 */
private fun colorHills(size: Size): List<Pair<Path, Color>> {
    val colors = WallpaperColor.entries
    val rise = size.height / colors.size
    return colors.drop(1).mapIndexed { i, wallpaper ->
        val y = rise * (i + 1)
        val swing = if (i % 2 == 0) rise else -rise
        val hill = Path().apply {
            moveTo(0f, y + swing * 0.5f)
            cubicTo(size.width / 3, y - swing * 0.9f, size.width * 2 / 3, y + swing * 1.2f, size.width, y - swing * 0.5f)
            // Not all the way down: at the tile's round corners, the light ones would show through the dark ones.
            val bottom = minOf(y + rise * 3, size.height)
            lineTo(size.width, bottom)
            lineTo(0f, bottom)
            close()
        }
        hill to Color(wallpaper.color)
    }
}

/**
 * Plain colors, as circles on three lines, from light to dark. The middle one has one more, so the circles
 * of one line sit between those of the next. The [current] one has a ring around it. Picking one closes it.
 */
@Composable
private fun WallpaperColorMenu(open: Boolean, current: WallpaperColor?, onPick: (WallpaperColor) -> Unit, onClose: () -> Unit) {
    // Each outline is its own color, lighter on a dark menu and darker on a light one, so it
    // stands out from the menu without a color of its own.
    val towards = if (isSystemInDarkTheme()) Color.White else Color.Black
    // Smaller only if the longest line wouldn't fit on the screen.
    val most = ColorLines.maxOf { it.size }
    val room = LocalWindowInfo.current.containerDpSize.width - (ColorMenuMargin + ColorMenuPadding) * 2
    val size = minOf(WallpaperColorSize, (room - WallpaperGap * (most - 1)) / most)
    DropdownMenu(
        expanded = open,
        onDismissRequest = onClose,
        // Clear of the tile's ring.
        offset = DpOffset(0.dp, WallpaperGap),
        shape = RoundedCornerShape(ColorMenuCornerRadius),
        // Apart from the sheet, which it's over.
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        // In a window of its own, over the sheet.
        CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(open)) {
            Column(
                // The menu has some room of its own above and below.
                Modifier.padding(horizontal = ColorMenuPadding, vertical = 8.dp).selectableGroup(),
                // As close to the circles on the other lines, diagonally, as to those beside them: like a honeycomb.
                verticalArrangement = Arrangement.spacedBy((size + WallpaperGap) * HoneycombRise - size),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ColorLines.forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(WallpaperGap)) {
                        line.forEach { wallpaper ->
                            val label = stringResource(wallpaper.label)
                            val fill = Color(wallpaper.color)
                            Box(
                                Modifier
                                    .size(size)
                                    .focusItem()
                                    .currentRing(wallpaper == current, cornerRadius = size / 2)
                                    .clip(CircleShape)
                                    .background(fill)
                                    // Some are close to the menu's own color.
                                    .border(1.dp, lerp(fill, towards, ColorOutlineShift), CircleShape)
                                    .selectable(selected = wallpaper == current, role = Role.RadioButton) {
                                        onPick(wallpaper)
                                        onClose()
                                    }
                                    .semantics { contentDescription = label },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 5, 6 and 5 of them. */
private val ColorLines = WallpaperColor.entries.let { colors ->
    val short = colors.size / 3
    listOf(colors.take(short), colors.drop(short).dropLast(short), colors.takeLast(short))
}

/** How far apart two lines of circles are, for a honeycomb, for each of their width: √3 / 2. */
private const val HoneycombRise = 0.866f

/** For Android's own wallpapers: as big as a picture, with a plus in the middle. */
@Composable
private fun MoreWallpapersButton(onClick: () -> Unit) {
    val label = stringResource(R.string.more_wallpapers)
    val plus = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .size(WallpaperSize)
            .focusItem(RoundedCornerShape(WallpaperCornerRadius + FocusRingOutset))
            .clip(RoundedCornerShape(WallpaperCornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .drawBehind {
                val arm = PlusSize.toPx() / 2
                val stroke = PlusStroke.toPx()
                drawLine(plus, center.copy(x = center.x - arm), center.copy(x = center.x + arm), stroke, StrokeCap.Round)
                drawLine(plus, center.copy(y = center.y - arm), center.copy(y = center.y + arm), stroke, StrokeCap.Round)
            },
    )
}

private val PlusSize = 22.dp

/** How far each color's outline is from it, towards white or black. */
private const val ColorOutlineShift = 0.15f
private val PlusStroke = 2.dp

@Composable
private fun WallpaperButton(wallpaper: WallpaperPicture, selected: Boolean, onClick: () -> Unit) {
    val label = stringResource(wallpaper.label)
    val resources = LocalResources.current
    val (width, height) = with(LocalDensity.current) { WallpaperSize.width.roundToPx() to WallpaperSize.height.roundToPx() }
    // Read at about the size it's shown: in full, all of them would take a lot of memory. Big
    // enough to cover the tile, which then crops it.
    val picture by produceState<ImageBitmap?>(null, wallpaper, width, height) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resources, wallpaper.image)) { decoder, info, _ ->
                    val scale = maxOf(width.toFloat() / info.size.width, height.toFloat() / info.size.height)
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt(),
                        (info.size.height * scale).roundToInt(),
                    )
                }.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        Modifier
            .size(WallpaperSize)
            .popWhenChosen(selected, WallpaperPicturePop)
            .focusItem(RoundedCornerShape(WallpaperCornerRadius + FocusRingOutset))
            .currentRing(selected, WallpaperCornerRadius)
            .clip(RoundedCornerShape(WallpaperCornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, wallpaperOutline(), RoundedCornerShape(WallpaperCornerRadius))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        picture?.let { Image(it, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/**
 * As around the colors: a wallpaper's own edge, a little lighter on a dark sheet and darker on a light one.
 * Drawn over it, so it's that much of white or black on whatever is there.
 */
@Composable
private fun wallpaperOutline() = (if (isSystemInDarkTheme()) Color.White else Color.Black).copy(alpha = ColorOutlineShift)

/** Makes this, with its ring, [pop] times as big for a moment when it becomes the [current] one. */
@Composable
private fun Modifier.popWhenChosen(current: Boolean, pop: Float): Modifier {
    val scale = rememberPop(current, pop)
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

/** Not so much that its ring reaches what's beside it. */
private const val WallpaperPicturePop = 1.08f

/**
 * A ring just outside what this is on, with a gap in between so it stands out from any color. It
 * appears when it becomes the [current] one. Goes before any clip.
 */
@Composable
private fun Modifier.currentRing(current: Boolean, cornerRadius: Dp): Modifier {
    val color = MaterialTheme.colorScheme.primary
    val shown by animateFloatAsState(if (current) 1f else 0f, label = "currentRing")
    return drawBehind {
        if (shown == 0f) return@drawBehind
        val out = (RingGap + RingWidth / 2).toPx()
        drawRoundRect(
            color,
            topLeft = Offset(-out, -out),
            size = Size(size.width + 2 * out, size.height + 2 * out),
            cornerRadius = CornerRadius(cornerRadius.toPx() + out),
            style = Stroke(RingWidth.toPx()),
            alpha = shown,
        )
    }
}

// Together less than half of WallpaperGap, so rings never touch what's beside them.
private val RingGap = 1.5.dp
private val RingWidth = 2.dp

private val WallpaperCornerRadius = 10.dp
/** Narrower for its height than the pictures, more like a phone's screen: they're cropped at the sides. */
private val WallpaperSize = DpSize(66.dp, 100.dp)
private val WallpaperGap = 8.dp
private val WallpaperMargin = 23.dp
private val WallpaperColorSize = 44.dp
private val ColorMenuCornerRadius = 28.dp
private val ColorMenuPadding = 16.dp
/** At least this far from the sides of the screen. */
private val ColorMenuMargin = 8.dp

/**
 * Where a row of wallpapers [width] wide each starts scrolled to, so that the one at [index] is in
 * its middle, or as near to it as the row can scroll. At the start when there's no such one.
 */
@Composable
private fun centeredScroll(index: Int, width: Dp): Int = with(LocalDensity.current) {
    if (index < 0) return 0
    val center = WallpaperMargin + (width + WallpaperGap) * index + width / 2
    // The rows are as wide as the sheet, and so the screen.
    (center.toPx() - LocalWindowInfo.current.containerSize.width / 2f).roundToInt().coerceAtLeast(0)
}

internal val WallpaperPicture.label: Int
    get() = when (this) {
        WallpaperPicture.Blue -> R.string.wallpaper_blue
        WallpaperPicture.Teal -> R.string.wallpaper_teal
        WallpaperPicture.Amber -> R.string.wallpaper_amber
        WallpaperPicture.Plum -> R.string.wallpaper_plum
        WallpaperPicture.Green -> R.string.wallpaper_green
        WallpaperPicture.Ice -> R.string.wallpaper_ice
        WallpaperPicture.Violet -> R.string.wallpaper_violet
        WallpaperPicture.Peach -> R.string.wallpaper_peach
    }

internal val WallpaperColor.label: Int
    get() = when (this) {
        WallpaperColor.Black -> R.string.color_black
        WallpaperColor.Graphite -> R.string.color_graphite
        WallpaperColor.Navy -> R.string.color_navy
        WallpaperColor.Forest -> R.string.color_forest
        WallpaperColor.Aubergine -> R.string.color_aubergine
        WallpaperColor.Burgundy -> R.string.color_burgundy
        WallpaperColor.Terracotta -> R.string.color_terracotta
        WallpaperColor.Sand -> R.string.color_sand
        WallpaperColor.Apricot -> R.string.wallpaper_peach
        WallpaperColor.Mint -> R.string.color_mint
        WallpaperColor.Petrol -> R.string.wallpaper_teal
        WallpaperColor.Blush -> R.string.color_blush
        WallpaperColor.Sage -> R.string.color_sage
        WallpaperColor.Sky -> R.string.color_sky
        WallpaperColor.Lavender -> R.string.color_lavender
        WallpaperColor.White -> R.string.color_white
    }
