package com.lateralnord.sonetlauncher.ui

import android.content.Context
import android.graphics.drawable.Icon
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.system.MediaButton
import com.lateralnord.sonetlauncher.system.MediaButtons
import com.lateralnord.sonetlauncher.system.MediaPlayback
import com.lateralnord.sonetlauncher.system.NowPlaying
import com.lateralnord.sonetlauncher.system.openPackage
import kotlinx.coroutines.delay

/** What the home screen knows that Sonet's media controls need. */
class MediaSource(
    val playback: MediaPlayback,
    /** Without notification access, there's nothing to see. */
    val access: Boolean,
    val onAskForAccess: () -> Unit,
    /** The app with a package name, for its icon and name. */
    val findApp: (String) -> AppEntry?,
)

/**
 * Sonet's own widget that shows what's playing in any app, and controls it. No background: it has the colors of the
 * app names around it. It has more the taller it is: see [mediaHeights]. Not
 * playing anything, it opens the app that did last.
 */
@Composable
fun MediaControls(source: MediaSource, style: RowStyle) {
    val context = LocalContext.current
    val playback = source.playback
    DisposableEffect(playback, source.access) {
        if (source.access) playback.start()
        onDispose { if (source.access) playback.stop() }
    }
    val playing by playback.nowPlaying.collectAsState()
    val lastPlayer by playback.lastPlayer.collectAsState()
    val now = playing
    val lastApp = lastPlayer?.let(source.findApp)
    if (now != null) {
        val app = source.findApp(now.packageName)
        MediaLayout(
            // Some apps only say that they're playing.
            title = now.title ?: app?.name ?: stringResource(R.string.media_widget),
            subtitle = now.artist ?: app?.name?.takeIf { now.title != null },
            cover = { MediaCover(now, app, style) },
            style = style,
            onOpen = now.onOpen,
            now = now,
        )
    } else {
        MediaLayout(
            title = stringResource(if (source.access) R.string.media_nothing_playing else R.string.media_widget),
            subtitle = when {
                !source.access -> stringResource(R.string.media_set_up)
                lastApp != null -> stringResource(R.string.media_open_app, lastApp.name)
                else -> null
            },
            cover = { if (source.access && lastApp != null) CoverIcon(lastApp) else CoverNote(style) },
            style = style,
            onOpen = when {
                !source.access -> source.onAskForAccess
                lastApp != null -> { { openPackage(context, lastApp.component.packageName) } }
                else -> null
            },
        )
    }
}

/** For the list of widgets. */
@Composable
fun MediaControlsPreview(style: RowStyle) =
    MediaLayout(stringResource(R.string.media_nothing_playing), subtitle = null, cover = { CoverNote(style) }, style = style, onOpen = null)

/**
 * The heights it can have: only what's playing, with a button or two; all the buttons in a row of their own; and the position
 * too. In all of them it's the same at the top. Taller with a larger font size, so they're saved as [MediaHeights].
 */
internal fun mediaHeights(density: Density): List<Dp> {
    val small = headerHeight(density)
    return listOf(small, small + ButtonsHeight, small + ButtonsHeight + positionHeight(density))
}

/** The [mediaHeights] as they're saved, whatever the font size. */
internal val MediaHeights = listOf(56f, 112f, 160f)

/** The one it has until it's resized. */
internal const val DefaultMediaHeight = 1

private fun headerHeight(density: Density) = maxOf(CoverSize + 8.dp, with(density) { (TitleSize.toDp() + SubtitleSize.toDp()) * LineHeight } + 8.dp)

private fun positionHeight(density: Density) = PositionTouchHeight + with(density) { TimeSize.toDp() * LineHeight }

/** All of it. [now] is null if nothing is playing: then the buttons are only there to show what it's for. */
@Composable
private fun MediaLayout(
    title: String,
    subtitle: String?,
    cover: @Composable () -> Unit,
    style: RowStyle,
    onOpen: (() -> Unit)?,
    now: NowPlaying? = null,
) {
    val density = LocalDensity.current
    val centered = LocalAppListStyle.current == AppListStyle.Centered
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val heights = mediaHeights(density)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // While it's being resized, more comes as soon as there's room for it.
        val size = heights.indexOfLast { it <= maxHeight + 1.dp }.coerceAtLeast(0)
        val wide = maxWidth >= WideWidth
        // Less space around the text, for more of it.
        val narrow = maxWidth < NarrowWidth
        val gap = if (narrow) NarrowGap else CoverGap
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(heights[0]).padding(start = SidePadding, end = if (size == 0) SidePadding - ButtonInset else if (narrow) 0.dp else SidePadding),
                horizontalArrangement = Arrangement.spacedBy(gap, if (centered && size > 0) Alignment.CenterHorizontally else Alignment.Start),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val press = rememberPress(PressStage.Touched.scale)
                Row(
                    Modifier
                        .weight(1f, fill = size == 0)
                        .focusItem(RoundedCornerShape(CoverCorner), color = style.text, first = false)
                        .then(
                            if (onOpen == null) Modifier
                            else Modifier.pressable(press, onOpen)
                        )
                        .semantics(mergeDescendants = true) {}
                        .shrunkBy(press),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // No room for it beside a button.
                    if (!narrow || size > 0) Box(Modifier.size(if (narrow) CoverIconSize else CoverSize), contentAlignment = Alignment.Center) { cover() }
                    Column(Modifier.weight(1f, fill = false)) {
                        MediaText(title, style, TitleSize, FontWeight.Medium)
                        if (subtitle != null) MediaText(subtitle, style, SubtitleSize)
                    }
                }
                if (size == 0) Row {
                    PlayPauseButton(now, style)
                    if (wide) MediaIconButton((now?.buttons ?: NoButtons).after, now, style)
                }
            }
            AnimatedVisibility(size == 2, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Box(Modifier.fillMaxWidth().height(positionHeight(density)).padding(horizontal = SidePadding)) {
                    Position(now, style)
                }
            }
            AnimatedVisibility(size > 0, enter = fadeIn(), exit = fadeOut()) {
                // As on a player: these are the same way around in every language.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(ButtonsHeight)
                            .padding(horizontal = SidePadding - ButtonInset),
                        horizontalArrangement = Arrangement.spacedBy(
                            if (wide) ButtonGap else 0.dp,
                            if (centered) Alignment.CenterHorizontally else if (rtl) Alignment.End else Alignment.Start,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val buttons = now?.buttons ?: NoButtons
                        val more = if (wide) buttons.more else emptyList()
                        MediaIconButton(buttons.before, now, style)
                        PlayPauseButton(now, style)
                        MediaIconButton(buttons.after, now, style)
                        more.forEach { MediaIconButton(it, now, style) }
                    }
                }
            }
        }
    }
}

/** What there would be. */
private val NoButtons = MediaButtons<MediaButton>(MediaButton.Previous, MediaButton.Next, emptyList())

@Composable
private fun MediaText(text: String, style: RowStyle, size: TextUnit, weight: FontWeight = FontWeight.Normal) = Text(
    text,
    color = style.text,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    style = mediaTextStyle(style, size).copy(fontWeight = weight),
)

@Composable
private fun mediaTextStyle(style: RowStyle, size: TextUnit): TextStyle =
    MaterialTheme.typography.bodyLarge.copy(fontSize = size, lineHeight = size * LineHeight, letterSpacing = 0.sp, shadow = style.textShadow)

/** The cover of what's playing, or else the app's icon. */
@Composable
private fun MediaCover(now: NowPlaying, app: AppEntry?, style: RowStyle) {
    val art = remember(now.art) { now.art?.asImageBitmap() }
    when {
        art != null -> Image(art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(CoverCorner)))
        app != null -> CoverIcon(app)
        else -> CoverNote(style)
    }
}

@Composable
private fun CoverIcon(app: AppEntry) = AppIcon(app, CoverIconSize)

@Composable
private fun CoverNote(style: RowStyle) =
    Image(painterResource(R.drawable.ic_media_note), contentDescription = null, colorFilter = ColorFilter.tint(style.text), modifier = Modifier.size(CoverIconSize * 0.8f))

@Composable
private fun PlayPauseButton(now: NowPlaying?, style: RowStyle) = MediaIcon(
    painterResource(if (now?.playing == true) R.drawable.ic_media_pause else R.drawable.ic_media_play),
    stringResource(if (now?.playing == true) R.string.media_pause else R.string.media_play),
    style,
    size = PlayIconSize,
    onClick = now?.onPlayPause,
)

/** Leaves its place empty if there's no [button]. */
@Composable
private fun MediaIconButton(button: MediaButton?, now: NowPlaying?, style: RowStyle) {
    val context = LocalContext.current
    val onClick = now?.let { { it.onButton(button!!) } }
    when (button) {
        null -> Box(Modifier.size(ButtonSize))
        MediaButton.Previous -> MediaIcon(painterResource(R.drawable.ic_media_previous), stringResource(R.string.media_previous), style, onClick = onClick)
        MediaButton.Next -> MediaIcon(painterResource(R.drawable.ic_media_next), stringResource(R.string.media_next), style, onClick = onClick)
        is MediaButton.Own -> {
            val size = with(LocalDensity.current) { IconSizeInButton.roundToPx() }
            val icon = remember(button.packageName, button.icon, size) { button.loadIcon(context, size) }
            if (icon == null) Box(Modifier.size(ButtonSize)) else MediaIcon(icon, button.name, style, onClick = onClick)
        }
    }
}

private fun MediaButton.Own.loadIcon(context: Context, size: Int): Painter? = runCatching {
    Icon.createWithResource(packageName, icon).loadDrawable(context)?.let { BitmapPainter(it.toBitmap(size, size).asImageBitmap()) }
}.getOrNull()

/** Faint without an [onClick]. */
@Composable
private fun MediaIcon(icon: Painter, label: String, style: RowStyle, size: Dp = IconSizeInButton, onClick: (() -> Unit)?) {
    val press = rememberPress(ButtonPressedScale)
    val button = if (onClick == null) Modifier.alpha(OffAlpha).clearAndSetSemantics {} else Modifier
        .focusItem(color = style.text, outset = (-4).dp, first = false)
        .pressable(press, onClick)
        .semantics { contentDescription = label }
    Box(Modifier.size(ButtonSize).then(button), contentAlignment = Alignment.Center) {
        Image(icon, contentDescription = null, colorFilter = ColorFilter.tint(style.text), modifier = Modifier.size(size).shrunkBy(press))
    }
}

/** How something is pressed: [scale] is its size, which goes down to [pressedScale] and pops back. */
private class Press(val pressedScale: Float) {
    var pressed by mutableStateOf(false)
    val scale = Animatable(1f)
}

@Composable
private fun rememberPress(pressedScale: Float): Press {
    val press = remember(pressedScale) { Press(pressedScale) }
    LaunchedEffect(press, press.pressed) {
        press.scale.animateTo(if (press.pressed) press.pressedScale else 1f, if (press.pressed) Motion.Press else Motion.Release)
    }
    return press
}

/** A tap does [onClick]. It shows by its size alone, as a ripple can't be seen on the wallpaper. */
@Composable
private fun Modifier.pressable(press: Press, onClick: () -> Unit): Modifier =
    clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
        // Holding it is still a tap, unless the widget is then moved.
        .pressStage { press.pressed = it != PressStage.None }

private fun Modifier.shrunkBy(press: Press): Modifier = graphicsLayer { scaleX = press.scale.value; scaleY = scaleX }

/** Icons are small, so they shrink more than other things do, for it to be seen. */
private const val ButtonPressedScale = 0.75f

/** How far it is, on a bar that can be dragged or tapped if the app lets it, and in numbers below it. */
@Composable
private fun Position(now: NowPlaying?, style: RowStyle) {
    var position by remember { mutableLongStateOf(0L) }
    // Where the finger is, from 0 to 1. Kept until the app has gone there, or doesn't.
    var dragged by remember { mutableStateOf<Float?>(null) }
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(held) {
        if (held) return@LaunchedEffect
        delay(SeekMillis)
        dragged = null
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(now, lifecycle) {
        if (!held) dragged = null
        position = now?.position() ?: 0
        if (now?.playing != true) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                position = now.position()
                delay(PositionMillis)
            }
        }
    }
    val duration = now?.duration ?: 0
    val seek = now?.onSeek?.takeIf { duration > 0 }
    val currentSeek by rememberUpdatedState(seek)
    val currentDuration by rememberUpdatedState(duration)
    val reached = dragged ?: if (duration > 0) position.toFloat() / duration else 0f
    val shownPosition = dragged?.let { (it * duration).toLong() } ?: position
    val label = stringResource(R.string.media_position)
    val time = DateUtils.formatElapsedTime(shownPosition / 1000)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.alpha(if (duration > 0) 1f else OffAlpha)) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(PositionTouchHeight)
                    .then(
                        if (duration <= 0) Modifier.clearAndSetSemantics {} else Modifier.semantics {
                            contentDescription = label
                            stateDescription = time
                            progressBarRangeInfo = ProgressBarRangeInfo(reached.coerceIn(0f, 1f), 0f..1f)
                            if (seek != null) setProgress { seek((it.coerceIn(0f, 1f) * duration).toLong()); true }
                        }
                    )
                    .then(
                        if (seek == null) Modifier else Modifier
                            .pointerInput(Unit) {
                                detectTapGestures { currentSeek?.invoke((it.x / size.width * currentDuration).toLong()) }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { held = true; dragged = (it.x / size.width).coerceIn(0f, 1f) },
                                    onDragCancel = { held = false; dragged = null },
                                    onDragEnd = { held = false; dragged?.let { currentSeek?.invoke((it * currentDuration).toLong()) } },
                                ) { change, _ ->
                                    change.consume()
                                    dragged = (change.position.x / size.width).coerceIn(0f, 1f)
                                }
                            }
                    )
            ) {
                val y = size.height / 2
                val width = BarWidth.toPx()
                val from = width / 2
                val to = from + (size.width - width) * reached.coerceIn(0f, 1f)
                drawLine(style.text.copy(alpha = style.text.alpha * BarAlpha), Offset(from, y), Offset(size.width - from, y), width, StrokeCap.Round)
                if (duration > 0) {
                    drawLine(style.text, Offset(from, y), Offset(to, y), width, StrokeCap.Round)
                    if (seek != null) drawCircle(style.text, ThumbSize.toPx() / 2, Offset(to, y))
                }
            }
            // Screen readers have it from the bar.
            if (duration > 0) Row(Modifier.fillMaxWidth().offset(y = -TimeRise).clearAndSetSemantics {}, horizontalArrangement = Arrangement.SpaceBetween) {
                MediaText(time, style, TimeSize)
                MediaText(DateUtils.formatElapsedTime(duration / 1000), style, TimeSize)
            }
        }
    }
}

private val TitleSize = 18.sp
private val SubtitleSize = 14.sp
private val TimeSize = 12.sp
private const val LineHeight = 1.3f

/** As far in as the app names' icons, and the clock. */
private val SidePadding = 20.dp
private val CoverSize = 48.dp
private val CoverCorner = 10.dp
private val CoverIconSize = 40.dp
private val CoverGap = 14.dp

private val ButtonsHeight = 56.dp
private val ButtonSize = 48.dp
private val ButtonGap = 8.dp
private val IconSizeInButton = 28.dp
private val PlayIconSize = 36.dp
/** Between a button's edge and its icon. */
private val ButtonInset = 10.dp
/** From here, there's room for more buttons. */
private val WideWidth = 280.dp
/** Below this, there's little for the text. */
private val NarrowWidth = 200.dp
private val NarrowGap = 8.dp

private val PositionTouchHeight = 32.dp
/** The numbers go up this far below the bar, which has room around it for a finger. */
private val TimeRise = 6.dp
private val BarWidth = 4.dp
private val ThumbSize = 12.dp
private const val BarAlpha = 0.3f
/** What can't be used at the moment. */
private const val OffAlpha = 0.38f
private const val PositionMillis = 500L
/** At most how long an app takes to go to another position. */
private const val SeekMillis = 1_000L
