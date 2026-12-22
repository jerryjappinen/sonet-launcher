package com.lateralnord.sonetlauncher.ui

import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import com.lateralnord.sonetlauncher.ui.theme.popupContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val OverlayAlpha = 0.5f
/** How much smaller the sheet gets as the user swipes back: the same as Material's sheets. */
private val BackShrinkX = 48.dp
private val BackShrinkY = 24.dp

/** Where the sheet can come to rest. */
private enum class SheetStop { Hidden, Peek, Expanded }

/** What a [PeekingSheet]'s content can do with the sheet. */
interface PeekingSheetScope {
    /** Marks where the sheet first opens to: just below this, with [space] under it. */
    fun Modifier.peekUpTo(space: Dp = 0.dp): Modifier

    /** Whether the sheet is (or is about to be) fully open, rather than part way. */
    val expanded: Boolean

    /**
     * Whether the sheet has come to rest since it opened, or so nearly that it looks it: a good time for
     * heavier work.
     */
    val settled: Boolean

    /** Opens the sheet fully. */
    fun expand()

    /** Slides the sheet away, then does [then] (which should stop showing the sheet). */
    fun closeThen(then: () -> Unit)
}

/**
 * A bottom sheet over the screen, in the same window, that first opens only part of the way,
 * to just below what the content marks with [PeekingSheetScope.peekUpTo]. The content can show
 * less while it's part way open: see [PeekingSheetScope.expanded]. Dragging it up opens it
 * fully, as tall as its content (scrolling if that doesn't fit). It can't be left anywhere
 * in between: it always settles at the nearest stop. Once fully open, dragging it down closes
 * it, without stopping part way again.
 *
 * With [startExpanded] it opens fully straight away instead, or as soon as that becomes true.
 *
 * Swiping back makes it a little smaller before it closes (see [rememberBackGesture]).
 *
 * There's no dimming behind it, unless [overlay] is above 0 (up to 1 for all of it). A tap above
 * it, Back, or dragging it down closes it, and then [onDismiss] is called. With [onTapAbove], a
 * tap above it does that instead.
 *
 * [onOpenness] follows how far it's open: from 0 (hidden) to 1 (where it first opens to, or
 * further), also while it's dragged. [onHeight] follows how much of the screen it covers, in
 * pixels from the bottom, and [onOpenHeight] how much it covers where it first opens to. While it
 * slides to a stop by itself, the first two are already where it's going, and [onSettling] is
 * true: what follows it can spring there in its own way.
 *
 * The content stops above the navigation bar, and the sheet's color carries on behind it. With
 * [behindNavigationBar], the content goes on behind it too, and keeps what must stay clear of it
 * out of the way itself.
 *
 * [away] slides it out of view but keeps it there, for a drag that started in it and goes on behind
 * it: without the sheet, the drag would end.
 */
@Composable
fun PeekingSheet(
    onDismiss: () -> Unit,
    shape: Shape,
    startExpanded: Boolean = false,
    away: Boolean = false,
    overlay: () -> Float = { 0f },
    onTapAbove: (() -> Unit)? = null,
    onOpenness: (Float) -> Unit = {},
    onHeight: (Float) -> Unit = {},
    onOpenHeight: (Float) -> Unit = {},
    onSettling: (Boolean) -> Unit = {},
    behindNavigationBar: Boolean = false,
    // While [held], the sheet won't close: a swipe down, back or a tap above it only nudges it, and
    // calls [onHeld]. Home still closes it.
    held: Boolean = false,
    onHeld: () -> Unit = {},
    content: @Composable PeekingSheetScope.() -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val state = remember { AnchoredDraggableState(SheetStop.Hidden) }
    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(state, animationSpec = Motion.Sheet)
    val scrollState = rememberScrollState()

    var sheetHeight by remember { mutableIntStateOf(0) }
    // From the sheet's top to where it first opens to.
    var peekHeight by remember { mutableFloatStateOf(Float.NaN) }
    // Once fully open, the sheet doesn't stop part way again.
    var expandedOnce by rememberSaveable { mutableStateOf(startExpanded) }
    LaunchedEffect(startExpanded) { if (startExpanded) expandedOnce = true }
    // Android starts the home screen over when the theme changes, as it does with the wallpaper:
    // a sheet that was open is then back where it was straight away.
    var wasOpen by rememberSaveable { mutableStateOf(false) }
    val reopening = remember { wasOpen }
    var shown by remember { mutableStateOf(false) }
    // What to do once the sheet has slid away: [onDismiss], or what [closeThen] was given.
    var afterClose by remember { mutableStateOf<(() -> Unit)?>(null) }
    var done by remember { mutableStateOf(false) }

    fun finish() {
        if (done) return
        done = true
        (afterClose ?: onDismiss)()
    }

    fun close(then: () -> Unit) {
        afterClose = then
        scope.launch {
            state.animateTo(SheetStop.Hidden, Motion.Sheet)
            // Closed before it came to rest open: it never left Hidden, as far as the state knows.
            if (!shown) finish()
        }
    }

    // Opened, fully opened, or closed: when the sheet comes to rest.
    LaunchedEffect(state) {
        snapshotFlow { state.settledValue }.collect { stop ->
            when (stop) {
                SheetStop.Hidden -> if (shown) finish()
                SheetStop.Peek -> { shown = true; wasOpen = true; afterClose = null }
                SheetStop.Expanded -> { shown = true; wasOpen = true; afterClose = null; expandedOnce = true }
            }
        }
    }

    // It slows down so gently that it looks still well before it is.
    var arrived by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        val near = with(density) { ArrivedDistance.toPx() }
        snapshotFlow {
            state.targetValue != SheetStop.Hidden && abs(state.offset - state.anchors.positionOf(state.targetValue)) < near
        }.first { it }
        arrived = true
    }

    // Closed too, if it's dragged back down while it's still sliding up.
    LaunchedEffect(state) {
        fun isDown() = state.offset >= state.anchors.positionOf(SheetStop.Hidden)
        snapshotFlow { !state.offset.isNaN() && !isDown() }.first { it }
        snapshotFlow { isDown() && !state.isAnimationRunning }.first { it }
        finish()
    }

    // Where it is, or while it slides to a stop by itself, where it's going.
    fun reportedOffset(): Float {
        if (state.isAnimationRunning) {
            val target = state.anchors.positionOf(state.targetValue)
            if (!target.isNaN()) return target
        }
        return state.offset
    }
    val currentOnSettling by rememberUpdatedState(onSettling)
    LaunchedEffect(state) {
        snapshotFlow { state.isAnimationRunning }.collect { currentOnSettling(it) }
    }
    val currentOnOpenness by rememberUpdatedState(onOpenness)
    LaunchedEffect(state) {
        snapshotFlow {
            val hiddenAt = state.anchors.positionOf(SheetStop.Hidden)
            val openAt = state.anchors.positionOf(if (state.anchors.hasPositionFor(SheetStop.Peek)) SheetStop.Peek else SheetStop.Expanded)
            val openness = (hiddenAt - reportedOffset()) / (hiddenAt - openAt)
            // Not a number before the sheet is laid out.
            if (openness.isNaN()) 0f else openness.coerceIn(0f, 1f)
        }.collect { currentOnOpenness(it) }
    }
    val currentOnHeight by rememberUpdatedState(onHeight)
    LaunchedEffect(state) {
        snapshotFlow {
            val height = state.anchors.positionOf(SheetStop.Hidden) - reportedOffset()
            if (height.isNaN()) 0f else height.coerceAtLeast(0f)
        }.collect { currentOnHeight(it) }
    }
    val currentOnOpenHeight by rememberUpdatedState(onOpenHeight)
    LaunchedEffect(state) {
        snapshotFlow {
            val openAt = state.anchors.positionOf(if (state.anchors.hasPositionFor(SheetStop.Peek)) SheetStop.Peek else SheetStop.Expanded)
            val height = state.anchors.positionOf(SheetStop.Hidden) - openAt
            if (height.isNaN()) 0f else height.coerceAtLeast(0f)
        }.collect { currentOnOpenHeight(it) }
    }
    DisposableEffect(Unit) { onDispose { currentOnOpenness(0f); currentOnHeight(0f); currentOnSettling(false) } }

    // How far a held sheet is pulled down, or nudged. Never up, where the screen behind would show
    // below it, though the spring goes past 0 on its way back.
    val pull = remember { Animatable(0f) }
    val currentOnHeld by rememberUpdatedState(onHeld)
    val maxPull = with(density) { HeldMaxPull.toPx() }
    fun release() {
        scope.launch { pull.animateTo(0f, HeldSpring) }
        currentOnHeld()
    }
    fun nudge() {
        scope.launch {
            pull.animateTo(with(density) { HeldNudge.toPx() }, tween(HeldNudgeMillis, easing = FastOutSlowInEasing))
            pull.animateTo(0f, HeldSpring)
        }
        currentOnHeld()
    }
    fun pullBy(delta: Float) {
        // Ever harder, the further it goes.
        val resisted = delta * HeldResistance * (1f - pull.value / maxPull)
        scope.launch { pull.snapTo((pull.value + resisted).coerceIn(0f, maxPull)) }
    }
    val heldScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                pullBy(available.y)
                return available
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull.value > 0f) release()
                return Velocity.Zero
            }
        }
    }

    val back = rememberBackGesture(enabled = !held) { close(onDismiss) }
    // Registered after, so it comes first.
    rememberBackGesture(enabled = held) { nudge() }
    // Caught by a finger while it was closing: it's as wide as before again.
    LaunchedEffect(state) {
        snapshotFlow { state.targetValue != SheetStop.Hidden }.collect { open -> if (open) back.release() }
    }

    val awayBy by animateFloatAsState(if (away) 1f else 0f, Motion.Large, label = "away")
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { translationY = size.height * awayBy.coerceAtLeast(0f) }) {
        val fullHeight = constraints.maxHeight.toFloat()
        val navigationBarHeight = WindowInsets.navigationBars.getBottom(density).toFloat()
        // Never taller than the screen below the status bar.
        val maxSheetHeight = with(density) { (fullHeight - WindowInsets.statusBars.getTop(density)).toDp() }

        // The stops, wherever the sheet and its content are now.
        LaunchedEffect(fullHeight, sheetHeight, peekHeight, navigationBarHeight, expandedOnce) {
            if (sheetHeight == 0 || (peekHeight.isNaN() && !expandedOnce)) return@LaunchedEffect
            val expandedAt = fullHeight - sheetHeight
            // The navigation bar covers the bottom of the sheet: show that much more.
            val peekAt = fullHeight - peekHeight - navigationBarHeight
            val anchors = DraggableAnchors {
                SheetStop.Hidden at fullHeight
                // Only if it's lower down than fully open.
                if (!expandedOnce && peekAt > expandedAt) SheetStop.Peek at peekAt
                SheetStop.Expanded at expandedAt
            }
            val target = state.targetValue.takeIf { anchors.hasPositionFor(it) } ?: SheetStop.Expanded
            state.updateAnchors(anchors, target)
            // Then the first time, slide up from the bottom.
            if (!shown && afterClose == null && state.settledValue == SheetStop.Hidden) {
                val first = if (anchors.hasPositionFor(SheetStop.Peek)) SheetStop.Peek else SheetStop.Expanded
                if (reopening) state.snapTo(first) else state.animateTo(first, Motion.SheetOpen)
            }
            // If the stops change while the sheet is settling after a swipe (as they do once it's
            // fully open), the state counts as animating forever, and the sheet then takes every tap
            // on its content for a drag. Snapping to where it already is ends that.
            if (target != SheetStop.Hidden && state.isAnimationRunning) {
                snapshotFlow { abs(state.offset - anchors.positionOf(target)) < 0.5f }.first { it }
                if (state.isAnimationRunning) state.snapTo(target)
            }
        }

        // Above the screen, so the home screen behind can't be used: a tap closes the sheet.
        val currentOnTapAbove by rememberUpdatedState(onTapAbove)
        val overlayColor = MaterialTheme.colorScheme.scrim
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val shade = overlay()
                    if (shade == 0f || state.offset.isNaN() || sheetHeight == 0) return@drawBehind
                    // Goes away with the sheet.
                    val open = ((fullHeight - state.offset) / sheetHeight).coerceIn(0f, 1f)
                    drawRect(overlayColor, alpha = OverlayAlpha * shade * open)
                }
                .pointerInput(held) {
                    detectTapGestures { currentOnTapAbove?.invoke() ?: if (held) nudge() else close(onDismiss) }
                },
        )

        var sheetCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var peekCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var peekSpace by remember { mutableFloatStateOf(0f) }
        // Measured with the content scrolled to the top, as it is when the sheet opens.
        fun measurePeek() {
            val sheet = sheetCoords ?: return
            val marked = peekCoords ?: return
            if (scrollState.value != 0 || expandedOnce || !sheet.isAttached || !marked.isAttached) return
            peekHeight = sheet.localPositionOf(marked, Offset.Zero).y + marked.size.height + peekSpace
        }

        val sheetScope = remember(this) {
            object : PeekingSheetScope {
                override fun Modifier.peekUpTo(space: Dp): Modifier = onGloballyPositioned {
                    peekCoords = it
                    peekSpace = with(density) { space.toPx() }
                    measurePeek()
                }
                override val expanded: Boolean
                    get() = expandedOnce || state.targetValue == SheetStop.Expanded
                override val settled: Boolean get() = shown || arrived
                override fun expand() {
                    scope.launch { state.animateTo(SheetStop.Expanded, Motion.Sheet) }
                }
                override fun closeThen(then: () -> Unit) = close(then)
            }
        }

        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.popupContainer,
            modifier = Modifier
                // Never further up than fully open: below it, the screen behind would show.
                .offset { IntOffset(0, (if (state.offset.isNaN()) fullHeight else state.offset.coerceAtLeast(fullHeight - sheetHeight) + pull.value.coerceAtLeast(0f)).roundToInt()) }
                // Swiping back makes it smaller, towards the bottom of the screen.
                .graphicsLayer {
                    val progress = back.progress
                    if (progress == 0f || size.width == 0f || size.height == 0f || state.offset.isNaN()) return@graphicsLayer
                    scaleX = 1f - BackShrinkX.toPx() * progress / size.width
                    scaleY = 1f - BackShrinkY.toPx() * progress / size.height
                    transformOrigin = TransformOrigin(0.5f, (fullHeight - state.offset) / size.height)
                }
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .onSizeChanged { sheetHeight = it.height }
                .onGloballyPositioned { sheetCoords = it; measurePeek() }
                .nestedScroll(if (held) heldScroll else remember(state, flingBehavior) { SheetScrollConnection(state, flingBehavior) })
                .anchoredDraggable(state, Orientation.Vertical, enabled = !held, flingBehavior = flingBehavior)
                .draggable(
                    rememberDraggableState { pullBy(it) },
                    Orientation.Vertical,
                    enabled = held,
                    onDragStopped = { release() },
                )
                .semantics {
                    if (state.currentValue == SheetStop.Peek) {
                        expand { sheetScope.expand(); true }
                    }
                    dismiss { if (held) nudge() else close(onDismiss); true }
                },
        ) {
            Column(Modifier.verticalScroll(scrollState)) {
                sheetScope.content()
                // Behind the navigation bar, the sheet's color carries on.
                if (!behindNavigationBar) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

/**
 * Drags on the sheet's content move the sheet first, as far as it goes, and only then scroll
 * the content (when it doesn't fit); a fling settles the sheet at a stop.
 */
private class SheetScrollConnection(
    private val state: AnchoredDraggableState<SheetStop>,
    private val flingBehavior: TargetedFlingBehavior,
) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // Upwards: open the sheet further before scrolling its content.
        val delta = available.y
        return if (delta < 0 && source == NestedScrollSource.UserInput) Offset(0f, state.dispatchRawDelta(delta)) else Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // Downwards, once the content is at its top: move the sheet down.
        val delta = available.y
        return if (source == NestedScrollSource.UserInput && delta != 0f) Offset(0f, state.dispatchRawDelta(delta)) else Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val velocity = available.y
        // Not fully open yet: an upward fling opens the sheet, not the content.
        return if (velocity < 0 && state.requireOffset() > state.anchors.minPosition()) {
            fling(velocity)
            available
        } else Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        fling(available.y)
        return available
    }

    /** Settles the sheet at a stop, as a fling of the sheet itself would. */
    private suspend fun fling(velocity: Float) {
        state.anchoredDrag {
            val scrollScope = object : ScrollScope {
                override fun scrollBy(pixels: Float): Float {
                    val before = state.requireOffset()
                    dragTo(before + pixels)
                    return state.requireOffset() - before
                }
            }
            with(flingBehavior) { scrollScope.performFling(velocity) }
        }
    }
}

/** How far from where it stops the sheet looks as if it had: skipping a frame there can't be seen. */
private val ArrivedDistance = 3.dp

/** A held sheet: how far it's nudged, at most how far it can be pulled, and how hard that is. */
private val HeldNudge = 14.dp
private val HeldMaxPull = 48.dp
private const val HeldResistance = 0.5f
private const val HeldNudgeMillis = 90
private val HeldSpring = spring<Float>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
