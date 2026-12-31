package com.lateralnord.sonetlauncher.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.text.TextDirectionHeuristics
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.system.ClockSizes
import com.lateralnord.sonetlauncher.system.MediaButton
import com.lateralnord.sonetlauncher.system.MediaButtons
import com.lateralnord.sonetlauncher.system.MediaPlayback
import com.lateralnord.sonetlauncher.system.NowPlaying
import kotlinx.coroutines.delay

/** What the home screen knows that Sonet's media controls need. */
class MediaSource(
    val playback: MediaPlayback,
    /** Without notification access, Sonet can only tell that something's playing. */
    val access: Boolean,
    /** Whether to offer to set them up then. */
    val offerSetUp: Boolean,
    val onAskForAccess: () -> Unit,
    /** The app with a package name, for its icon and name. */
    val findApp: (String) -> AppEntry?,
)

/** What Sonet's clock has below the time while something plays or is paused in any app. Null: nothing. */
sealed interface MediaShown {
    class Playing(val now: NowPlaying) : MediaShown
    /** Something is, but it takes notification access to tell what. */
    data object SetUp : MediaShown
}

/** Follows what's playing for as long as it's here. */
@Composable
fun rememberMediaShown(source: MediaSource): MediaShown? {
    val playback = source.playback
    DisposableEffect(playback, source.access) {
        if (source.access) playback.start()
        onDispose { if (source.access) playback.stop() }
    }
    val now by playback.nowPlaying.collectAsState()
    val unknown = rememberAnythingPlaying(!source.access && source.offerSetUp)
    return now?.let { MediaShown.Playing(it) } ?: if (unknown) MediaShown.SetUp else null
}

/** Whether any app plays music, a video or the like, which Android tells every app. */
@Composable
private fun rememberAnythingPlaying(enabled: Boolean): Boolean {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(context, enabled) {
        val audio = if (enabled) context.getSystemService(AudioManager::class.java) else null
        fun update(all: List<AudioPlaybackConfiguration>) { playing = all.any { it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA } }
        val callback = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) = update(configs)
        }
        audio?.registerAudioPlaybackCallback(callback, null)
        update(audio?.activePlaybackConfigurations.orEmpty())
        onDispose { audio?.unregisterAudioPlaybackCallback(callback) }
    }
    return playing
}

/**
 * What's playing in any app, and its buttons, as Sonet's clock has them below the time: in one of its [lines] or two. No
 * background: they have the colors of the app names around them.
 */
@Composable
fun MediaControls(shown: MediaShown?, lines: Int, source: MediaSource, style: RowStyle) {
    if (lines == 0) return
    when (shown) {
        null -> {}
        is MediaShown.Playing -> {
            val now = shown.now
            val app = source.findApp(now.packageName)
            MediaLayout(
                // Some apps only say that they're playing.
                title = now.title ?: app?.name ?: stringResource(R.string.media_widget),
                subtitle = now.artist ?: app?.name?.takeIf { now.title != null },
                cover = { MediaCover(now, app, style) },
                lines = lines,
                style = style,
                onOpen = now.onOpen,
                now = now,
            )
        }
        MediaShown.SetUp -> MediaLayout(
            title = stringResource(R.string.media_widget),
            subtitle = stringResource(R.string.media_set_up),
            cover = { CoverNote(style) },
            lines = lines,
            style = style,
            onOpen = source.onAskForAccess,
        )
    }
}

/** For the list of widgets. */
@Composable
fun MediaControlsPreview(style: RowStyle) =
    MediaLayout(stringResource(R.string.media_widget), subtitle = null, cover = { CoverNote(style) }, lines = 2, style = style, onOpen = null)

/** All of it. [now] is null if it's not known what's playing: then the buttons are only there to show what it's for. */
@Composable
private fun MediaLayout(
    title: String,
    subtitle: String?,
    cover: @Composable () -> Unit,
    lines: Int,
    style: RowStyle,
    onOpen: (() -> Unit)?,
    now: NowPlaying? = null,
) {
    val centered = LocalAppListStyle.current == AppListStyle.Centered
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WideWidth
        // Less space around the text, for more of it.
        val narrow = maxWidth < NarrowWidth
        val gap = if (narrow) NarrowGap else CoverGap
        val oneLine = lines == 1
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().weight(1f).padding(start = SidePadding, end = if (oneLine) SidePadding - ButtonInset else if (narrow) 0.dp else SidePadding),
                horizontalArrangement = Arrangement.spacedBy(gap, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val press = rememberPress(PressStage.Touched.scale)
                Row(
                    Modifier
                        .weight(1f, fill = oneLine && !centered)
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
                    if (!oneLine) Box(Modifier.size(CoverSize), contentAlignment = Alignment.Center) { cover() }
                    val text = buildAnnotatedString {
                        append(title)
                        if (subtitle != null) withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(" · $subtitle") }
                    }
                    MediaText(text, style)
                }
                if (oneLine && now != null) Row {
                    PlayPauseButton(now, style)
                    if (wide && now.buttons.after != null) MediaIconButton(now.buttons.after, now, style)
                }
            }
            // As on a player: these are the same way around in every language.
            if (!oneLine) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        // Not in the list of widgets.
                        .alpha(if (now == null && onOpen != null) OffAlpha else 1f)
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

/** What there would be. */
private val NoButtons = MediaButtons<MediaButton>(MediaButton.Previous, MediaButton.Next, emptyList())

/**
 * On one line. If it's too long, it scrolls to its end and back a few times, for each song and each time the home screen is
 * back: not forever, which would take battery. It fades out towards what can't be seen.
 */
@Composable
private fun MediaText(text: AnnotatedString, style: RowStyle) {
    val scroll = remember(text) { ScrollState(0) }
    val density = LocalDensity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(scroll, scroll.maxValue, lifecycle) {
        // Not known until it's laid out.
        if (scroll.maxValue !in 1..<Int.MAX_VALUE || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        val millis = with(density) { scroll.maxValue.toDp().value / SCROLL_DP_PER_SECOND * 1000 }.toInt()
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            scroll.scrollTo(0)
            repeat(SCROLL_TIMES) {
                delay(SCROLL_PAUSE_MILLIS)
                scroll.animateScrollTo(scroll.maxValue, tween(millis, easing = LinearEasing))
                delay(SCROLL_PAUSE_MILLIS)
                scroll.animateScrollTo(0, tween(millis, easing = LinearEasing))
            }
        }
    }
    // From the start of the text, which can be in another direction than the language.
    val heuristic = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextDirectionHeuristics.FIRSTSTRONG_RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
    val direction = if (heuristic.isRtl(text, 0, text.length)) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) { Text(
        text,
        color = style.text,
        maxLines = 1,
        softWrap = false,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = TitleSize, lineHeight = TitleSize * ClockSizes.MEDIA_LINE_HEIGHT, fontWeight = FontWeight.Medium, letterSpacing = 0.sp, shadow = style.textShadow,
        ),
        modifier = Modifier
            .graphicsLayer { compositingStrategy = if (scroll.maxValue in 1..<Int.MAX_VALUE) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
            .drawWithContent {
                drawContent()
                val max = scroll.maxValue
                if (max !in 1..<Int.MAX_VALUE) return@drawWithContent
                val fade = FadeWidth.toPx().coerceAtMost(size.width / 2)
                // Less of a fade the less there is beyond it.
                fun edge(hidden: Int, from: Float, to: Float) {
                    val gone = (hidden / fade).coerceAtMost(1f)
                    if (gone > 0f) drawRect(
                        Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 1f - gone), Color.Black), from, to),
                        Offset(minOf(from, to), 0f), Size(fade, size.height), blendMode = BlendMode.DstIn,
                    )
                }
                val (left, right) = if (layoutDirection == LayoutDirection.Rtl) max - scroll.value to scroll.value else scroll.value to max - scroll.value
                edge(left, 0f, fade)
                edge(right, size.width, size.width - fade)
            }
            .horizontalScroll(scroll, enabled = false),
    ) }
}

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

/** Only a picture without an [onClick]. */
@Composable
private fun MediaIcon(icon: Painter, label: String, style: RowStyle, size: Dp = IconSizeInButton, onClick: (() -> Unit)?) {
    val press = rememberPress(ButtonPressedScale)
    val button = if (onClick == null) Modifier.clearAndSetSemantics {} else Modifier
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

private val TitleSize = ClockSizes.MEDIA_TEXT.sp
private val FadeWidth = 24.dp
private const val SCROLL_DP_PER_SECOND = 30f
private const val SCROLL_PAUSE_MILLIS = 2_000L
private const val SCROLL_TIMES = 3

/** As far in as the app names' icons, and the clock. */
private val SidePadding = 20.dp
private val CoverSize = 40.dp
private val CoverCorner = 10.dp
private val CoverIconSize = 36.dp
private val CoverGap = 14.dp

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

/** What can't be used at the moment. */
private const val OffAlpha = 0.38f
