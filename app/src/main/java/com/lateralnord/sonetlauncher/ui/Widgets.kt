package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import android.appwidget.AppWidgetManager
import com.lateralnord.sonetlauncher.ui.theme.systemPaletteKey
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import android.os.Process
import android.util.SizeF
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.ContentScale
import android.content.Context
import android.os.Build
import android.widget.RemoteViews
import android.view.View
import android.appwidget.AppWidgetHostView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.ui.theme.LocalFont
import com.lateralnord.sonetlauncher.ui.theme.typefaceOf
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.key
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.ceil
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.viewinterop.AndroidView
import android.view.ViewGroup
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.MainSection
import com.lateralnord.sonetlauncher.data.OwnWidget
import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.WidgetSlot
import com.lateralnord.sonetlauncher.data.besideWidget
import com.lateralnord.sonetlauncher.data.widgetRows
import com.lateralnord.sonetlauncher.data.withoutWidget
import com.lateralnord.sonetlauncher.system.ClockLook
import com.lateralnord.sonetlauncher.system.ClockSizes
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lateralnord.sonetlauncher.system.ClockText
import com.lateralnord.sonetlauncher.system.ClockWidget
import com.lateralnord.sonetlauncher.system.MAX_CLOCK_LINES
import com.lateralnord.sonetlauncher.system.clockContent
import com.lateralnord.sonetlauncher.system.clockLines
import com.lateralnord.sonetlauncher.system.NotificationDots
import com.lateralnord.sonetlauncher.system.WidgetHost
import com.lateralnord.sonetlauncher.system.WidgetView
import kotlin.math.hypot

// Widgets are a little wider than the app names, and set apart from the rows around them.
private val WidgetHorizontalPadding = 20.dp
val WidgetVerticalPadding = 16.dp
// Home screen cell sizes, by Android's widget sizing guide for phones in portrait: n cells
// take n * cell - 16dp.
private val CellHeight = 118.dp
private val CellWidth = 100.dp
private val CellInset = 16.dp

/** How many cells a widget needs to be at least [size]. */
private fun cellsFor(size: Dp, cell: Dp): Int = ceil((size + CellInset) / cell).toInt().coerceAtLeast(1)

/** The size of [cells] cells together. */
private fun cellsSize(cells: Int, cell: Dp): Dp = cell * cells - CellInset
private val MinWidgetHeight = 56.dp
private const val PressedScale = 0.97f

/**
 * The places widgets can sit, top to bottom, for the list as shown: above the first app,
 * above each divider, above the folders if there are any, and at the end.
 */
fun widgetSlots(main: List<MainSection>, hasFolders: Boolean): List<String> =
    widgetSlots(main.map { it.dividerId }, hasFolders)

@JvmName("widgetSlotsOfDividers")
private fun widgetSlots(dividerIds: List<String?>, hasFolders: Boolean): List<String> =
    listOf(WidgetSlot.TOP) +
        dividerIds.drop(1).mapNotNull { it?.let(WidgetSlot::beforeDivider) } +
        listOfNotNull(WidgetSlot.FOLDERS.takeIf { hasFolders }) +
        WidgetSlot.BOTTOM

/** Where [widget] is shown: its slot, or the end of the list if that slot is gone (e.g. its divider was removed). */
fun effectiveSlot(widget: PlacedWidget, slots: List<String>): String =
    if (widget.slot in slots) widget.slot else WidgetSlot.BOTTOM

/**
 * Where a widget goes that's added from a press on empty space at [y] (root coordinates): above
 * the first app or below the last one if the press was there, otherwise the nearest gap between
 * sections, or end of the list, that's on screen. [bounds] are the positions of the list's items
 * under their [WidgetBoundsKeys].
 */
fun emptySpaceSlot(y: Float, slots: List<String>, bounds: Map<String, Rect>): String {
    val start = bounds[WidgetBoundsKeys.START_GAP]?.top
    val end = bounds[WidgetBoundsKeys.CONTENT_END]?.top
    // With the end of the apps scrolled out of view, the list's end tells which side it's on.
    val below = if (end != null) y >= end else bounds[WidgetBoundsKeys.LIST_END] != null
    if (below) return WidgetSlot.BOTTOM
    if (start != null && y <= start) return WidgetSlot.TOP
    val places = slots.mapNotNull { slot ->
        val at = when (slot) {
            WidgetSlot.TOP -> start
            WidgetSlot.BOTTOM -> end
            else -> bounds[WidgetBoundsKeys.slotEnd(slot)]?.center?.y
        }
        at?.let { slot to it }
    }
    return places.minByOrNull { (_, at) -> abs(at - y) }?.first ?: WidgetSlot.TOP
}

/** The widgets shown in [slot], in order. */
fun List<PlacedWidget>.inSlot(slot: String, slots: List<String>): List<PlacedWidget> =
    filter { effectiveSlot(it, slots) == slot }

/**
 * Where a dragged widget would land: at [index] among the other widgets in [slot], in a row of its own, or
 * [beside] one of them.
 */
data class WidgetDrop(val slot: String, val index: Int, val beside: Beside? = null)

/**
 * The place to drop widget [draggedId] nearest to [y] (root coordinates), and the y where
 * that place is: before one of the widgets in a slot, or after the last one. [bounds] are the
 * list items on screen (see [WidgetBoundsKeys]); places scrolled out of view are skipped.
 */
fun nearestWidgetDrop(
    widgets: List<PlacedWidget>,
    draggedId: Int,
    slots: List<String>,
    bounds: Map<String, Rect>,
    y: Float,
): Pair<WidgetDrop, Float>? {
    var best: Pair<WidgetDrop, Float>? = null
    fun consider(drop: WidgetDrop, at: Float?) {
        if (at == null) return
        if (best == null || abs(at - y) < abs(best!!.second - y)) best = drop to at
    }
    for (slot in slots) {
        val inSlot = widgets.inSlot(slot, slots)
        val others = inSlot.withoutWidget(draggedId)
        // Not between two that are side by side.
        val starts = others.widgetRows().mapTo(HashSet()) { it.first().id }
        // The end of a place: where the next part of the list starts.
        val end = bounds[WidgetBoundsKeys.slotEnd(slot)]?.top
        others.forEachIndexed { k, other -> if (other.id in starts) consider(WidgetDrop(slot, k), bounds[WidgetBoundsKeys.widget(other.id)]?.top) }
        consider(WidgetDrop(slot, others.size), end)
        // Where the dragged widget is now counts as a place too: dropping there changes nothing.
        val own = inSlot.indexOfFirst { it.id == draggedId }
        // Beside another, that's its own place: see [sideDrop].
        if (own >= 0 && inSlot.besideWidget(draggedId) == null) consider(WidgetDrop(slot, own), bounds[WidgetBoundsKeys.widget(draggedId)]?.top)
    }
    return best
}

/** The place right below the row of widget [id], and its y, as for [nearestWidgetDrop]. */
fun widgetDropBelow(widgets: List<PlacedWidget>, draggedId: Int, id: Int, slots: List<String>, bounds: Map<String, Rect>): Pair<WidgetDrop, Float>? {
    val slot = effectiveSlot(widgets.find { it.id == id } ?: return null, slots)
    val inSlot = widgets.inSlot(slot, slots)
    val index = inSlot.withoutWidget(draggedId).indexOfFirst { it.id == id } + 1
    val next = inSlot.getOrNull(inSlot.indexOfFirst { it.id == id } + 1)
    val y = bounds[next?.let { WidgetBoundsKeys.widget(it.id) } ?: WidgetBoundsKeys.slotEnd(slot)]?.top ?: return null
    return WidgetDrop(slot, index) to y
}

/** [widgets] with widget [draggedId] moved to [drop]. */
fun applyWidgetDrop(widgets: List<PlacedWidget>, draggedId: Int, drop: WidgetDrop, slots: List<String>): List<PlacedWidget> {
    val dragged = widgets.firstOrNull { it.id == draggedId }?.copy(slot = drop.slot, split = null) ?: return widgets
    val rest = widgets.withoutWidget(draggedId).map {
        // Settle widgets shown at the end because their divider is gone, so they stay put.
        if (effectiveSlot(it, slots) != it.slot) it.copy(slot = WidgetSlot.BOTTOM) else it
    }
    val others = rest.inSlot(drop.slot, slots)
    // It may be gone, or no longer alone, if adding the new one took a while.
    drop.beside?.takeIf { beside -> others.any { it.id == beside.widgetId } && others.besideWidget(beside.widgetId) == null }?.let { beside ->
        return rest.flatMap {
            when {
                it.id != beside.widgetId -> listOf(it)
                beside.after -> listOf(it, dragged.copy(slot = it.slot, split = beside.split))
                else -> listOf(dragged.copy(slot = it.slot), it.copy(split = beside.split))
            }
        }
    }
    val at = others.widgetRows().map { it.first() }.find { others.indexOf(it) >= drop.index }?.let(rest::indexOf)
        ?: others.lastOrNull()?.let { rest.indexOf(it) + 1 }
        ?: rest.size
    return rest.toMutableList().apply { add(at, dragged) }
}

/** The id of a widget that's being dragged in from the [WidgetShelf], before it gets one. */
const val NEW_WIDGET = AppWidgetManager.INVALID_APPWIDGET_ID

/** [widgets] with the new widget [id] at [drop]. */
fun withNewWidget(widgets: List<PlacedWidget>, id: Int, drop: WidgetDrop, slots: List<String>): List<PlacedWidget> =
    applyWidgetDrop(widgets + PlacedWidget(id, drop.slot), id, drop, slots)

/**
 * [widgets] after the app with [appKey] was dropped on [target], which changed the sections from [old]
 * to [new]: they stay where they were among the apps, with a new section right where [target] says.
 * The sections are given as their dividers' ids and apps' keys.
 */
fun widgetsAfterDrop(
    widgets: List<PlacedWidget>,
    old: List<SectionKeys>,
    new: List<SectionKeys>,
    appKey: String,
    target: DropTarget,
    hasFolders: Boolean,
): List<PlacedWidget> {
    val slots = widgetSlots(old.map { it.dividerId }, hasFolders)
    // The list down to the folders as it was: widgets and sections, in the order shown.
    val added = SectionKeys(null, listOf(appKey))
    val list = ArrayList<Any>()
    slots.filter { it != WidgetSlot.BOTTOM }.forEachIndexed { index, slot ->
        list.addAll(widgets.inSlot(slot, slots))
        old.getOrNull(index)?.let(list::add)
    }
    fun above(widgetId: Int?) = list.indexOfFirst { it is PlacedWidget && it.id == widgetId }.takeIf { it >= 0 }
    fun above(section: SectionKeys?) = list.indexOfFirst { it === section }.takeIf { it >= 0 }
    when (target) {
        is DropTarget.NewSection -> {
            val below = target.beforeDividerId?.let { id -> old.firstOrNull { it.dividerId == id } }
            list.add(above(target.aboveWidget) ?: above(below) ?: list.size, added)
        }
        is DropTarget.NewFirstSection -> list.add(above(target.aboveWidget) ?: above(old.firstOrNull()) ?: 0, added)
        else -> Unit
    }
    // A section left empty is gone.
    val sections = list.filterIsInstance<SectionKeys>().filter { section ->
        section === added || section.apps.any { it != appKey } ||
            (target is DropTarget.Section && target.dividerId == section.dividerId)
    }
    // Nothing to go by: the drop didn't do what it says.
    if (sections.size != new.size) return widgets
    var passed = 0
    val placed = list.mapNotNull { item ->
        if (item is PlacedWidget) {
            val slot = when (passed) {
                0 -> WidgetSlot.TOP
                new.size -> if (hasFolders) WidgetSlot.FOLDERS else WidgetSlot.BOTTOM
                else -> new[passed].dividerId?.let(WidgetSlot::beforeDivider) ?: item.slot
            }
            item.copy(slot = slot)
        } else {
            if (sections.any { it === item }) passed++
            null
        }
    }
    val after = placed + widgets.filter { w -> placed.none { it.id == w.id } }
    return if (after.toSet() == widgets.toSet()) widgets else after
}

/** A section by its divider's id and its apps' keys. */
class SectionKeys(val dividerId: String?, val apps: List<String>)

fun List<MainSection>.keys(): List<SectionKeys> = map { section -> SectionKeys(section.dividerId, section.apps.map { it.key }) }

/** Keys for the list items whose positions widget dragging needs. */
object WidgetBoundsKeys {
    const val START_GAP = "start-gap"
    /** The space between the apps and the folders. */
    const val FOLDERS_GAP = "folders-gap"
    const val LIST_END = "list-end"
    /** Just below the last app or folder, above any widgets at the bottom. */
    const val CONTENT_END = "content-end"
    /** Its row, as wide as the list. */
    fun widget(id: Int) = "widget:$id"
    /** Only the widget. */
    fun frame(id: Int) = "frame:$id"
    fun divider(id: String) = "divider:$id"

    /** The item right after [slot]'s widgets. */
    fun slotEnd(slot: String): String = when (slot) {
        WidgetSlot.TOP -> START_GAP
        WidgetSlot.FOLDERS -> FOLDERS_GAP
        WidgetSlot.BOTTOM -> LIST_END
        else -> divider(slot.removePrefix(WidgetSlot.beforeDivider("")))
    }
}

/**
 * Records this item's position (unclipped, in root coordinates) in [bounds] under [key], for
 * as long as it's on screen.
 */
@Composable
fun Modifier.tracked(bounds: MutableMap<String, Rect>, key: String, onPlaced: (Rect) -> Unit = {}): Modifier {
    DisposableEffect(bounds, key) { onDispose { bounds.remove(key) } }
    return onGloballyPositioned {
        val p = it.positionInRoot()
        val rect = Rect(p.x, p.y, p.x + it.size.width, p.y + it.size.height)
        bounds[key] = rect
        onPlaced(rect)
    }
}

/** The room there is for widgets in a list [listWidth] wide. */
fun widgetRoom(listWidth: Dp): Dp = listWidth - WidgetHorizontalPadding * 2

/**
 * The views of the widgets, kept while they're on the home screen: moved to another row, a widget goes on
 * as it was, rather than start over.
 */
class WidgetViews {
    private class Kept(val key: Any, val view: WidgetView)
    private val views = HashMap<Int, Kept>()

    /** That of widget [id], or a new one if [key] has changed. */
    fun get(id: Int, key: Any, make: () -> WidgetView): WidgetView =
        (views[id]?.takeIf { it.key == key } ?: Kept(key, make()).also { views[id] = it }).view

    fun keepOnly(ids: Set<Int>) { views.keys.retainAll(ids) }
}

/**
 * How two widgets side by side share their row: resizing one resizes the other. [start] is how wide the
 * first one is while that goes on.
 */
@Stable
class PairResize(scope: CoroutineScope) {
    var start by mutableStateOf<Dp?>(null)
        private set
    /** Where the finger has taken it, which it may have snapped away from. */
    private var pulled: Dp? = null
    private val motion = SnapMotion(scope)
    val active: Boolean get() = start != null || motion.offset != 0.dp
    val offset: Dp get() = motion.offset

    fun drag(by: Dp, from: Dp, points: List<Dp>, range: ClosedRange<Dp>) {
        val before = start ?: from
        val wasOn = pulled?.let { it != before } ?: (before in points)
        val to = (pulled ?: from) + by
        val now = to.coerceIn(range)
        val snapped = snapped(now, points, range)
        if (wasOn != (snapped != now)) motion.jump(before, snapped)
        pulled = now
        start = snapped
    }

    /** Let go of: goes to the nearest point, which it returns, unless it wasn't moved. */
    fun end(points: List<Dp>, range: ClosedRange<Dp>): Dp? {
        pulled = null
        val before = start ?: return null
        val to = snapped(before, points, range, within = Dp.Infinity)
        motion.jump(before, to)
        start = to
        return to
    }

    /** It has been saved. */
    fun clear() { start = null }
}

/** One of two widgets side by side: how [width] it is, and what dragging the handle between them does, [dx] towards the end of the row. */
class PairedWidget(val width: Dp, val first: Boolean, val resizing: Boolean, val onDrag: (dx: Dp) -> Unit, val onEnd: () -> Unit)

/**
 * A row of the list with a widget, or two side by side if [split] is set: the part of the room for the
 * first one. [onSplit] saves another. [content] shows each in the room it's given.
 */
@Composable
fun WidgetRow(
    infos: List<AppWidgetProviderInfo>,
    split: Float?,
    onSplit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    // The space below it, if it's not the same as above.
    bottomPadding: Dp = WidgetVerticalPadding,
    content: @Composable (index: Int, available: Dp, pair: PairedWidget?) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val resize = remember { PairResize(scope) }
    LaunchedEffect(split) { resize.clear() }
    val centered = LocalAppListStyle.current == AppListStyle.Centered
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(start = WidgetHorizontalPadding, end = WidgetHorizontalPadding, top = WidgetVerticalPadding, bottom = bottomPadding),
    ) {
        val available = maxWidth
        val pair = if (infos.size == 2 && split != null) {
            val (first, second) = infos.map { widgetWidths(it, available, density) }
            val room = available - WidgetPairGap
            val range = firstWidthRange(first, second, available)
            val points = pairSnapWidths(range, available)
            val start = resize.start ?: pairWidths(split, first, second, available).first
            val onDrag = { dx: Dp -> resize.drag(dx, start, points, range) }
            val onEnd = {
                val to = resize.end(points, range)
                // Back where it was: there's nothing to save, which would end this.
                if (to != null) if (to / room == split) resize.clear() else onSplit(to / room)
            }
            val shown = start + resize.offset
            listOf(shown, pairWidths(shown / room, first, second, available).second).mapIndexed { i, width ->
                PairedWidget(width, first = i == 0, resize.active, onDrag, onEnd)
            }
        } else null
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(WidgetPairGap, if (centered) Alignment.CenterHorizontally else Alignment.Start),
        ) {
            infos.indices.forEach { i -> content(i, available, pair?.get(i)) }
        }
    }
}

/**
 * A widget in a [WidgetRow]: full width unless the user made it narrower, in which case it sits
 * on the left or in the middle, like the app names (Launcher preferences). A long press is
 * reported to [onLongPress], with the text of Sonet's clock it's on, if any (which starts [resizing]); the widget itself handles every other
 * touch. While [resizing], a frame shows around it, with an X in the top right corner that
 * removes it ([onRemove]) and handles where the widget can change size: dragging the top or
 * bottom handle changes its height, a side handle its width, and letting go saves the size
 * ([onResize], in dp; null means the default: full width, or the widget's own height; and Sonet's own in lines). It snaps to those
 * on the way. Its width always ends up at one of a few: see [widgetSnapWidths]. In a [pair], the
 * only handle at the side is the one between the two.
 */
@Composable
fun HomeWidget(
    widget: PlacedWidget,
    info: AppWidgetProviderInfo,
    host: WidgetHost,
    views: WidgetViews,
    // The room there is in its row.
    available: Dp,
    // Set if it's beside another.
    pair: PairedWidget?,
    // Null: it can't be moved or resized.
    onLongPress: ((x: Float, y: Float, on: ClockText?) -> Unit)?,
    onLongPressMove: (x: Float, y: Float) -> Unit,
    onLongPressEnd: (canceled: Boolean) -> Unit,
    pressed: Boolean,
    // While dragged: how far to draw the widget from its place, following the finger.
    dragOffset: () -> Offset,
    resizing: Boolean,
    onRemove: () -> Unit,
    // That of the app names. Its colors are the frame's, and those of Sonet's own widgets.
    style: RowStyle,
    media: MediaSource,
    onResize: (PlacedWidget) -> Unit,
    onFrameBounds: (Rect) -> Unit,
    // How far the round buttons reach in from the end of the row: 0 without any.
    buttonsReach: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val frameColor = style.text
    val own = host.ownWidget(info)
    val isClock = own != null
    // The view stays while these change.
    val currentStyle by rememberUpdatedState(style)
    val currentMedia by rememberUpdatedState(media)
    // Made again for new theme colors, which a widget only reads when its view is made.
    // So is Sonet's own for a light or dark wallpaper, which its text goes by, as this color does.
    val onLight = isClock && frameColor.luminance() < 0.5f
    val palette = systemPaletteKey()
    val view = remember(widget.id, context, palette, onLight) {
        views.get(widget.id, listOf(context, palette, onLight)) {
            host.onLightBackground = onLight
            host.createView(context, widget, info).apply {
                setPadding(0, 0, 0, 0)
            }
        }
    }
    val notifications by NotificationDots.count.collectAsState()
    if (isClock) LaunchedEffect(view, notifications) { view.updateAppWidget(ClockWidget.homeViews(context)) }
    view.onLongPress = onLongPress?.let { report -> { x, y -> report(x, y, if (isClock) ClockWidget.textAt(view, x, y) else null) } }
    view.onLongPressMove = onLongPressMove
    view.onLongPressEnd = onLongPressEnd

    val centered = LocalAppListStyle.current == AppListStyle.Centered
    // As wide as there's room for, at most.
    val widths = widgetWidths(info, available, density).let { it.min..it.max }
    var dragWidth by remember(widget.id) { mutableStateOf<Dp?>(null) }
    val width = pair?.width ?: (dragWidth ?: widget.width?.dp ?: available).coerceIn(widths.start, widths.endInclusive)
    // Sonet's own is as tall as a number of lines, which depend on the font size.
    // Beside another, only the first is in line with the app names.
    val indent = if (pair?.first == false) 0.dp else ownWidgetIndent(LocalAppListStyle.current)
    val clockSizes = if (isClock) rememberClockSizes(style, indent) else null
    val snapHeights = clockSizes?.heights?.map { with(density) { it.toDp() } }
    val heights = snapHeights?.let { it.first()..it.last() } ?: widgetHeightRange(info)
    // The size while a handle is being dragged; saved, and cleared, once the new size is stored.
    var dragHeight by remember(widget.id) { mutableStateOf<Dp?>(null) }
    LaunchedEffect(widget.height, widget.width, widget.lines) { dragHeight = null; dragWidth = null }
    // Where the finger has taken it, which it may have snapped away from.
    var pulledHeight by remember(widget.id) { mutableStateOf<Dp?>(null) }
    var pulledWidth by remember(widget.id) { mutableStateOf<Dp?>(null) }
    val snapScope = rememberCoroutineScope()
    val heightMotion = remember(widget.id) { SnapMotion(snapScope) }
    val widthMotion = remember(widget.id) { SnapMotion(snapScope) }
    val defaultHeight = defaultWidgetHeight(info)
    val savedHeight = snapHeights?.get(widget.clockLines - 1) ?: widget.height?.dp
    val height = (dragHeight ?: savedHeight ?: defaultHeight).coerceIn(heights.start, heights.endInclusive)
    val resizingNow = dragHeight != null || dragWidth != null || heightMotion.offset != 0.dp || widthMotion.offset != 0.dp || pair?.resizing == true

    // Tell the widget how much room it has, so it can pick a layout to suit; not on every
    // step of a resize, only once it settles.
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(view, size, resizingNow) {
        if (size == IntSize.Zero || resizingNow || isClock) return@LaunchedEffect
        val w = with(density) { size.width.toDp().value }
        val h = with(density) { size.height.toDp().value }
        view.updateAppWidgetSize(Bundle(), listOf(SizeF(w, h)))
    }

    val scale by animateFloatAsState(if (pressed) PressedScale else 1f, if (pressed) Motion.Press else Motion.Release, label = "widgetPressScale")
    val corner = dimensionResource(android.R.dimen.system_app_widget_background_radius)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    run {
        // Also as wide as it can be, if that's not all the way.
        val snapWidths = widgetSnapWidths(available, buttonsReach - WidgetHorizontalPadding, centered) + widths.endInclusive
        val shownWidth = (width + widthMotion.offset).coerceIn(0.dp, available)
        var shownHeight = (height + heightMotion.offset).coerceAtLeast(0.dp)
        if (clockSizes != null) {
            val heightPx = with(density) { shownHeight.toPx() }
            val mediaShown = if (own == OwnWidget.ClockMedia) rememberMediaShown(media) else null
            val content = clockContent(clockSizes.lines(heightPx), notifications > 0, mediaShown != null)
            // No taller than what's in it, but for when it's resized.
            val unused by animateFloatAsState(
                if (resizing) 0f else clockSizes.unused(with(density) { shownWidth.toPx() }, heightPx, content, centered), Motion.Large, label = "unusedHeight",
            )
            shownHeight = with(density) { (heightPx - unused).coerceIn(0f, heightPx).toDp() }
            // The time makes room for them, and grows back.
            val mediaHeight by animateFloatAsState(content.mediaLines * clockSizes.row, Motion.Large, label = "mediaHeight")
            val textHeight by animateFloatAsState(if (content.hasText) clockSizes.textHeight else 0f, Motion.Large, label = "textHeight")
            if (own == OwnWidget.ClockMedia) {
                val currentShown by rememberUpdatedState(mediaShown)
                val currentLines by rememberUpdatedState(content.mediaLines)
                val currentIndent by rememberUpdatedState(indent)
                val appear by animateFloatAsState(if (content.mediaLines > 0) 1f else 0f, Motion.Large, label = "mediaAppears")
                val controls = remember(view) {
                    ComposeView(context).apply {
                        setContent {
                            Box(Modifier.padding(start = currentIndent).graphicsLayer { alpha = appear.coerceIn(0f, 1f) }) { MediaControls(currentShown, currentLines, currentMedia, currentStyle) }
                        }
                    }
                }
                view.setMedia(controls, (content.mediaLines * clockSizes.row).roundToInt())
                // They come in from below, as the time makes room.
                controls.translationY = (content.mediaLines * clockSizes.row - mediaHeight).coerceAtLeast(0f)
            }
            view.clockLook = ClockLook(
                clockSizes, with(density) { shownWidth.toPx() }, with(density) { shownHeight.toPx() }, centered, content, mediaHeight.coerceAtLeast(0f), textHeight.coerceAtLeast(0f), style.accent.toArgb(),
            )
        }
        Box(
            modifier
                .width(shownWidth)
                .onGloballyPositioned { onFrameBounds(it.boundsInRoot()) }
                // The resize frame, just outside the widget's edge. Below its handles and button.
                .drawBehind {
                    if (resizing) {
                        val inset = FrameInset.toPx()
                        drawRoundRect(
                            color = frameColor,
                            topLeft = Offset(-inset, -inset),
                            size = Size(size.width + 2 * inset, size.height + 2 * inset),
                            cornerRadius = CornerRadius((corner + FrameInset).toPx()),
                            style = Stroke(FrameWidth.toPx()),
                        )
                    }
                }
        ) {
            val focusLayer = LocalFocusLayer.current
            // A new view needs a new place.
            key(view) {
                AndroidView(
                    factory = { view.also { (it.parent as? android.view.ViewGroup)?.removeView(it) } },
                    // Out of reach behind a folder or the preferences.
                    update = { it.descendantFocusability = if (focusLayer.onTop) ViewGroup.FOCUS_BEFORE_DESCENDANTS else ViewGroup.FOCUS_BLOCK_DESCENDANTS },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(shownHeight)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            val dragged = dragOffset()
                            translationX = dragged.x
                            translationY = dragged.y
                        }
                        // Rounded like widgets on other home screens; the system says how round.
                        .clip(RoundedCornerShape(corner))
                        .onSizeChanged { size = it },
                )
            }
            if (resizing) {
                // Lambdas, not local functions: references to a local function count as equal even
                // when it has captured new values, so the handles would keep calling the first one.
                val heightPoints = snapHeights ?: listOf(defaultHeight)
                val dragVertically = { dy: Dp ->
                    val pulled = ((pulledHeight ?: height) + dy).coerceIn(heights.start, heights.endInclusive)
                    val before = dragHeight ?: height
                    val wasOn = pulledHeight?.let { it != before } ?: (before in heightPoints)
                    val to = snapped(pulled, heightPoints, heights)
                    if (wasOn != (to != pulled)) heightMotion.jump(before, to)
                    pulledHeight = pulled
                    dragHeight = to
                }
                // Away from the widget's start. Centered, it grows on both sides, so the handle keeps up with the finger.
                val dragHorizontally = { dx: Dp ->
                    val towardsEnd = if (rtl) -dx else dx
                    val grow = if (centered) towardsEnd * 2 else towardsEnd
                    val pulled = ((pulledWidth ?: width) + grow).coerceIn(widths.start, widths.endInclusive)
                    val before = dragWidth ?: width
                    val wasOn = pulledWidth?.let { it != before } ?: (before in snapWidths)
                    // Both edges move when it's centered: the same distance for the finger.
                    val to = snapped(pulled, snapWidths, widths, WidgetSnapDistance * (if (centered) 2 else 1))
                    if (wasOn != (to != pulled)) widthMotion.jump(before, to)
                    pulledWidth = pulled
                    dragWidth = to
                }
                val end = {
                    if (dragHeight != null || dragWidth != null) {
                        // Let go of anywhere, its width goes to the nearest point. Its height can be any, but for Sonet's own.
                        val w = dragWidth?.let { snapped(it, snapWidths, widths, within = Dp.Infinity) } ?: width
                        if (dragWidth != null) {
                            widthMotion.jump(width, w)
                            dragWidth = w
                        }
                        val h = dragHeight?.let { if (snapHeights == null) it else snapped(it, snapHeights, heights, within = Dp.Infinity) }
                        if (h != null && h != dragHeight) {
                            heightMotion.jump(height, h)
                            dragHeight = h
                        }
                        // Within a hair of the full width counts as full width, so it keeps filling the row.
                        val newWidth = if (dragWidth == null) widget.width else if (w >= widths.endInclusive - 1.dp) null else w.value
                        val resized = when {
                            h == null -> widget
                            snapHeights != null -> widget.copy(height = null, lines = snapHeights.indexOf(h) + 1)
                            else -> widget.copy(height = h.value.takeIf { h != defaultHeight })
                        }.copy(width = newWidth)
                        // Back where it was: there's nothing to store, which would end this.
                        if (resized == widget) { dragWidth = null; dragHeight = null } else onResize(resized)
                    }
                    pulledWidth = null
                    pulledHeight = null
                }
                val edge = HandleTouchSize / 2 + FrameInset
                if (canResizeVertically(info)) {
                    ResizeHandle(frameColor, Modifier.align(Alignment.TopCenter).offset(y = -edge), onDrag = { _, dy -> dragVertically(-dy) }, onEnd = end)
                    ResizeHandle(frameColor, Modifier.align(Alignment.BottomCenter).offset(y = edge), onDrag = { _, dy -> dragVertically(dy) }, onEnd = end)
                }
                if (pair != null) {
                    ResizeHandle(
                        frameColor,
                        Modifier.align(if (pair.first) Alignment.CenterEnd else Alignment.CenterStart).offset(x = if (pair.first) edge else -edge),
                        onDrag = { dx, _ -> pair.onDrag(if (rtl) -dx else dx) },
                        onEnd = pair.onEnd,
                    )
                } else if (canResizeHorizontally(info)) {
                    // Not centered, the widget's start stays put, so only its end has a handle.
                    if (centered) {
                        ResizeHandle(frameColor, Modifier.align(Alignment.CenterStart).offset(x = -edge), onDrag = { dx, _ -> dragHorizontally(-dx) }, onEnd = end)
                    }
                    ResizeHandle(frameColor, Modifier.align(Alignment.CenterEnd).offset(x = edge), onDrag = { dx, _ -> dragHorizontally(dx) }, onEnd = end)
                }
                // At the frame's top corner, as far outside of it at the top as at the side.
                RemoveButton(
                    color = frameColor,
                    onClick = onRemove,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = edge - RemoveButtonInset, y = RemoveButtonInset - edge),
                )
            }
        }
    }
}

/** Those of Sonet's clock, for app names in this [style], with what's in it [indent] further in than usual. */
@Composable
private fun rememberClockSizes(style: RowStyle, indent: Dp = 0.dp): ClockSizes {
    val context = LocalContext.current
    val line = with(LocalDensity.current) { rowTitleStyle(style).fontSize.toPx() }
    // It may be changed in Android's settings meanwhile.
    var is24Hour by remember { mutableStateOf(DateFormat.is24HourFormat(context)) }
    LifecycleResumeEffect(context) {
        is24Hour = DateFormat.is24HourFormat(context)
        onPauseOrDispose {}
    }
    val indentPx = with(LocalDensity.current) { indent.toPx() }
    val (font, look) = LocalFont.current
    return remember(context, LocalConfiguration.current, font, look, line, is24Hour, indentPx) { ClockSizes(context, typefaceOf(font, look, context), line, is24Hour, indentPx) }
}

private val FrameInset = 6.dp
private val FrameWidth = 2.dp
private val HandleTouchSize = 48.dp
private val HandleSize = 16.dp
private val RemoveButtonSize = 28.dp
/** How far in the remove button is from the frame's corner, both ways: right at it, it would touch the edge of the screen. */
private val RemoveButtonInset = 4.dp

/** A round X button on the resize frame: removes the widget. */
@Composable
private fun RemoveButton(color: Color, onClick: () -> Unit, modifier: Modifier) {
    // Black on a light circle, white on a dark one: as strong as can be, in no color of its own.
    val cross = if (color.luminance() > 0.5f) Color.Black else Color.White
    val removeLabel = stringResource(R.string.remove_widget)
    Box(
        modifier
            .size(HandleTouchSize)
            .systemGestureExclusion()
            .focusItem(color = color, outset = (-10).dp, first = false)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = removeLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(RemoveButtonSize)) {
            drawCircle(color)
            val arm = size.minDimension * 0.18f
            val stroke = 2.dp.toPx()
            drawLine(cross, center + Offset(-arm, -arm), center + Offset(arm, arm), stroke, StrokeCap.Round)
            drawLine(cross, center + Offset(-arm, arm), center + Offset(arm, -arm), stroke, StrokeCap.Round)
        }
    }
}

/**
 * A round handle on the resize frame. Reports how far the finger moved, in dp, measured on
 * the screen: the handle itself moves as the widget changes size, so its own coordinates won't do.
 */
@Composable
private fun ResizeHandle(color: Color, modifier: Modifier, onDrag: (dx: Dp, dy: Dp) -> Unit, onEnd: () -> Unit) {
    val density = LocalDensity.current
    // Asked where it is with each touch: told of it after each change, it could be a step behind the finger.
    var place by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // The gesture below outlives recompositions: always call the latest handlers.
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnEnd by rememberUpdatedState(onEnd)
    Box(
        modifier
            .size(HandleTouchSize)
            // Side handles sit near the screen edge: keep the system's back swipe from taking them.
            .systemGestureExclusion()
            .onPlaced { place = it }
            .pointerInput(Unit) {
                fun onScreen(position: Offset) = place?.takeIf { it.isAttached }?.localToRoot(position)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    var last = onScreen(down.position) ?: return@awaitEachGesture
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val now = onScreen(change.position) ?: break
                        with(density) { currentOnDrag((now.x - last.x).toDp(), (now.y - last.y).toDp()) }
                        last = now
                        change.consume()
                    }
                    currentOnEnd()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(HandleSize)
                .background(color, CircleShape)
        )
    }
}

/** Whether the widget lets itself be made narrower or wider. */
fun canResizeHorizontally(info: AppWidgetProviderInfo): Boolean =
    info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0

/** How narrow and how wide the widget may be made: as the widget declares it, within [available]. */
fun widgetWidths(info: AppWidgetProviderInfo, available: Dp, density: Density): WidgetWidths {
    val max = if (info.maxResizeWidth > 0) with(density) { info.maxResizeWidth.toDp() }.coerceAtMost(available) else available
    // Not coerceIn: a widget can declare limits that contradict each other (or the screen), and
    // that must not crash the home screen. The maximum wins.
    val min = with(density) { (if (info.minResizeWidth > 0 && canResizeHorizontally(info)) info.minResizeWidth else info.minWidth).toDp() }
        .coerceAtLeast(MinWidgetHeight)
        .coerceAtMost(max)
    return WidgetWidths(min, max, preferred = with(density) { info.minWidth.toDp() }.coerceIn(min, max))
}

/** Whether the widget lets itself be made taller or shorter. */
fun canResizeVertically(info: AppWidgetProviderInfo): Boolean =
    info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0

/**
 * The widget's default height: as many launcher rows as it takes. Widgets are designed for
 * launcher cells, and laid out any shorter their content gets cut off.
 */
@Composable
private fun defaultWidgetHeight(info: AppWidgetProviderInfo): Dp {
    val density = LocalDensity.current
    val minimum = with(density) { info.minHeight.toDp() }
    val rows = if (info.targetCellHeight > 0) info.targetCellHeight else cellsFor(minimum, CellHeight)
    // One-row widgets (search bars and the like) are made to fit their minimum height.
    val fromCells = if (rows > 1) cellsSize(rows, CellHeight) else 0.dp
    return maxOf(minimum, fromCells, MinWidgetHeight)
}

/** How short and how tall the widget may be made, as the widget declares it (within reason). */
@Composable
private fun widgetHeightRange(info: AppWidgetProviderInfo): ClosedRange<Dp> {
    val density = LocalDensity.current
    // Within Sonet's own limits even if the widget asks for more, so the range is never empty.
    val min = with(density) { (if (info.minResizeHeight > 0) info.minResizeHeight else info.minHeight).toDp() }
        .coerceIn(MinWidgetHeight, MaxWidgetHeight)
    val declaredMax = if (info.maxResizeHeight > 0) with(density) { info.maxResizeHeight.toDp() } else MaxWidgetHeight
    val max = declaredMax.coerceIn(min, MaxWidgetHeight)
    return min..max
}

private val MaxWidgetHeight = 640.dp

private class WidgetChoice(val info: AppWidgetProviderInfo, val label: String, val appName: String, val own: OwnWidget?) {
    /** Kept once loaded, so scrolling back to the widget shows it at once. */
    var preview: WidgetPreview? by mutableStateOf(null)
    /** It only fades in the first time. */
    var shownBefore = false
}

/** Every widget there is to pick, Sonet's own first and the rest grouped by app. Asks the system a lot: not for the main thread. */
private fun loadWidgetChoices(context: Context, host: WidgetHost): List<WidgetChoice> {
    val pm = context.packageManager
    return host.availableWidgets().map { (info, app) ->
        val appName = app?.let { pm.getApplicationLabel(it).toString() } ?: info.provider.packageName
        WidgetChoice(info = info, label = info.loadLabel(pm), appName = appName, own = host.ownWidget(info))
    }.sortedWith(compareBy<WidgetChoice> { it.own?.ordinal ?: OwnWidget.entries.size }.thenBy(String.CASE_INSENSITIVE_ORDER, WidgetChoice::appName).thenBy(String.CASE_INSENSITIVE_ORDER, WidgetChoice::label))
}

/** What the picker shows for a widget, best first. */
private sealed interface WidgetPreview {
    /** A live layout of the widget, as the app generated it (Android 15+) or designed it. */
    class Layout(val views: RemoteViews) : WidgetPreview
    /** The layout the widget designed for its preview, set as the initial layout in [info]. */
    class InitialLayout(val info: AppWidgetProviderInfo) : WidgetPreview
    /** A picture of the widget. */
    class Picture(val image: ImageBitmap) : WidgetPreview
    /** No preview at all: the app's icon stands in. */
    class Icon(val image: ImageBitmap?) : WidgetPreview
}

/** Can take long, when the system is busy: not for the main thread. */
private fun loadWidgetPreview(context: Context, host: WidgetHost, info: AppWidgetProviderInfo): WidgetPreview {
    if (host.ownWidget(info) != null) return WidgetPreview.Layout(ClockWidget.homeViews(context))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM &&
        info.generatedPreviewCategories and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0
    ) {
        runCatching {
            host.manager.getWidgetPreview(info.provider, info.profile, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
        }.getOrNull()?.let { return WidgetPreview.Layout(it) }
    }
    if (info.previewLayout != 0) {
        // [RemoteViews] can only be made here for personal apps. For others, the widget's view
        // can still show the layout, as the one it starts with.
        if (info.profile != Process.myUserHandle()) {
            return WidgetPreview.InitialLayout(info.clone().apply { initialLayout = info.previewLayout })
        }
        return WidgetPreview.Layout(RemoteViews(info.provider.packageName, info.previewLayout))
    }
    val dpi = context.resources.displayMetrics.densityDpi
    runCatching { info.loadPreviewImage(context, dpi)?.toBitmap()?.asImageBitmap() }.getOrNull()
        ?.let { return WidgetPreview.Picture(it) }
    return WidgetPreview.Icon(runCatching { info.loadIcon(context, dpi)?.toBitmap()?.asImageBitmap() }.getOrNull())
}

/** Holding a widget in the [WidgetShelf] and dragging it out. Positions are in root coordinates. */
interface ShelfDrag {
    /** [picture] makes a picture of the widget as it looks in the shelf. */
    fun onStart(info: AppWidgetProviderInfo, at: Offset, picture: suspend () -> ImageBitmap)
    fun onMove(to: Offset)
    fun onEnd(canceled: Boolean)
}

/**
 * Every widget on the phone, grouped by app, shown as a preview of the widget itself, to pick
 * one to add: two columns that scroll up and down, filling a page of the preferences sheet, or
 * three or four when the sheet is wide (tablets, landscape).
 * [contentPadding] lets them scroll to the page's edges while starting in line with the rest.
 * Until [showWidgets], only their backgrounds are there, which appear in a ripple from the top
 * left, while the previews load. On the rare phone without any widgets, it isn't shown at all: see
 * [WidgetHost.hasWidgets].
 */
@Composable
fun WidgetShelf(
    host: WidgetHost,
    onPick: (AppWidgetProviderInfo) -> Unit,
    drag: ShelfDrag?,
    contentPadding: PaddingValues,
    showWidgets: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Null until loaded, in the background: empty cells stand in meanwhile.
    val loaded by produceState<List<WidgetChoice>?>(null) {
        value = withContext(Dispatchers.IO) { loadWidgetChoices(context, host) }
    }
    // Only as the sheet opens: not on the way back from what opens over the preferences, or after
    // Android starts the home screen over.
    var appeared by rememberSaveable { mutableStateOf(showWidgets) }
    val sinceOpening = remember { Animatable(if (appeared) CellsAppearMillis.toFloat() else 0f) }
    LaunchedEffect(Unit) {
        sinceOpening.animateTo(CellsAppearMillis.toFloat(), tween(CellsAppearMillis, easing = LinearEasing))
        appeared = true
    }
    val rippleProgress = { sinceOpening.value / CellsAppearMillis }
    // To the far corner of what can be seen of the grid, which is as wide as the screen.
    val window = LocalWindowInfo.current.containerSize
    val reach = hypot(window.width.toFloat(), window.height.toFloat())
    val cellColor = MaterialTheme.colorScheme.surfaceContainerHighest
    var cellWidth by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(modifier) {
        val columns = when {
            maxWidth >= FourColumnsWidth -> 4
            maxWidth >= ThreeColumnsWidth -> 3
            else -> 2
        }
        val scroll = rememberLazyGridState()
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = scroll,
            modifier = Modifier.fillMaxSize().stopAtTop(scroll),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(WidgetShelfGap),
            horizontalArrangement = Arrangement.spacedBy(WidgetShelfGap),
        ) {
            // By position, so a cell that's already there stays as its widget appears in it.
            items(loaded?.size ?: PlaceholderCells) { index ->
                val choice = loaded?.getOrNull(index)
                LaunchedEffect(choice) {
                    if (choice != null && choice.preview == null) {
                        choice.preview = withContext(Dispatchers.IO) { loadWidgetPreview(context, host, choice.info) }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(ShelfCellHeight)
                        .onSizeChanged { cellWidth = it.width.toFloat() }
                        .clip(shelfCellShape(index, columns))
                        .drawBehind { drawCell(index, columns, cellWidth, cellColor, reach, rippleProgress()) }
                ) {
                    if (choice != null && showWidgets) key(choice) { WidgetPreviewItem(choice, drag, cellAlpha = { cellAlpha(index, columns, cellWidth, reach, rippleProgress()) }) { onPick(choice.info) } }
                }
            }
        }
    }
}

/** The cell at [index]'s shape, in a grid of [columns]: the first row's outer corners follow the sheet's. */
private fun shelfCellShape(index: Int, columns: Int): RoundedCornerShape {
    val firstRow = index < columns
    val outer = { yes: Boolean -> if (firstRow && yes) ShelfOuterCornerRadius else ShelfCellCornerRadius }
    return RoundedCornerShape(
        topStart = outer(index % columns == 0),
        topEnd = outer(index % columns == columns - 1),
        bottomEnd = ShelfCellCornerRadius,
        bottomStart = ShelfCellCornerRadius,
    )
}

/** Where the cell at [index], [width] pixels wide, is in a grid of [columns], in pixels. It's filled row by row. */
private fun Density.cellOffset(index: Int, columns: Int, width: Float) = Offset(
    (index % columns) * (width + WidgetShelfGap.toPx()),
    (index / columns) * (ShelfCellHeight + WidgetShelfGap).toPx(),
)

/**
 * Draws the background of the cell at [index] as far as the ripple has come: a circle with a soft
 * edge that grows from the grid's top left corner until it covers everything within [reach], as
 * [progress] goes from 0 to 1.
 */
private fun DrawScope.drawCell(index: Int, columns: Int, width: Float, color: Color, reach: Float, progress: Float) {
    if (progress >= 1f) return drawRect(color)
    val edge = RippleEdge.toPx()
    val radius = (reach + edge) * progress
    if (radius <= 0f) return
    val solid = ((radius - edge) / radius).coerceAtLeast(0f)
    drawRect(Brush.radialGradient(solid to color, 1f to color.copy(alpha = 0f), center = -cellOffset(index, columns, width), radius = radius))
}

/** How visible the ripple makes the middle of the cell at [index]: see [drawCell]. */
private fun Density.cellAlpha(index: Int, columns: Int, width: Float, reach: Float, progress: Float): Float {
    if (progress >= 1f) return 1f
    val edge = RippleEdge.toPx()
    val middle = cellOffset(index, columns, width) + Offset(width / 2, ShelfCellHeight.toPx() / 2)
    return (((reach + edge) * progress - middle.getDistance()) / edge).coerceIn(0f, 1f)
}

/**
 * One widget in the shelf: its preview, centered in its cell. Previews are laid out at the
 * size the widget will have when added, then scaled down to fit the cell, so they look like
 * the real thing in miniature. The cell is blank (but can be picked) until the preview has
 * loaded, in the background; then it fades in, but not ahead of its cell ([cellAlpha]).
 */
@Composable
private fun WidgetPreviewItem(choice: WidgetChoice, drag: ShelfDrag?, cellAlpha: Density.() -> Float, onClick: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val info = choice.info
    val shown = remember(choice) { Animatable(if (choice.shownBefore) 1f else 0f) }
    LaunchedEffect(choice, choice.preview != null) {
        if (choice.preview == null) return@LaunchedEffect
        choice.shownBefore = true
        shown.animateTo(1f)
    }
    val corner = dimensionResource(android.R.dimen.system_app_widget_background_radius)
    val isClock = choice.own != null
    val anyColor = MaterialTheme.colorScheme.onSurface
    val clockSizes = if (isClock) rememberClockSizes(RowStyle(anyColor, anyColor, anyColor, MainListTitleSize)) else null
    val onLight = MaterialTheme.colorScheme.surfaceContainerHighest.luminance() > 0.5f
    // Widgets on the home screen get the screen's width, less its side margins, at most.
    val screenWidth = LocalWindowInfo.current.containerDpSize.width - WidgetHorizontalPadding * 2
    // What's drawn, for a picture of it that follows the finger.
    val drawn = rememberGraphicsLayer()
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .focusItem(RoundedCornerShape(ShelfCellCornerRadius - 4.dp), outset = (-4).dp)
            .clickable(onClick = onClick)
            .longPressDrag(
                key = choice,
                enabled = drag != null,
                onLongPress = { drag?.onStart(info, it) { drawn.toImageBitmap() } },
                onDrag = { drag?.onMove(it) },
                onRelease = { drag?.onEnd(canceled = false) },
                onCancel = { drag?.onEnd(canceled = true) },
            )
            // Read out as the widget's name, not as whatever the preview happens to show.
            .clearAndSetSemantics { contentDescription = choice.label; role = Role.Button }
            .graphicsLayer { alpha = shown.value * cellAlpha() }
            .padding(ShelfCellPadding)
            .drawWithContent {
                drawn.record { this@drawWithContent.drawContent() }
                drawLayer(drawn)
            },
        contentAlignment = Alignment.Center,
    ) {
        val preview = choice.preview ?: return@BoxWithConstraints
        // As wide as it asks to be, by default; never wider than the home screen.
        val minimumWidth = with(density) { info.minWidth.toDp() }
        val columns = if (info.targetCellWidth > 0) info.targetCellWidth else cellsFor(minimumWidth, CellWidth)
        val wanted = maxOf(minimumWidth, cellsSize(columns, CellWidth))
        val homeWidth = if (wanted > 0.dp) wanted.coerceAtMost(screenWidth) else screenWidth
        val centered = LocalAppListStyle.current == AppListStyle.Centered
        val clockWidth = with(density) { homeWidth.toPx() }
        val clockHeight = clockSizes?.heights?.last() ?: 0f
        val height = when {
            isClock -> with(density) { clockHeight.toDp() }
            else -> defaultWidgetHeight(info)
        }
        val showsMedia = choice.own == OwnWidget.ClockMedia
        val mediaHeight = if (showsMedia && clockSizes != null) clockSizes.row * 2 else 0f
        // The widget, made once, and how big its content wants to be at that size: some draw
        // at a fixed size larger than what launchers give them, and would be cut off.
        val hostView = remember(choice, systemPaletteKey(), centered, clockSizes) {
            if (preview !is WidgetPreview.Layout && preview !is WidgetPreview.InitialLayout) null else {
                AppWidgetHostView(context).apply {
                    setPadding(0, 0, 0, 0)
                    if (isClock) setOnLightBackground(onLight)
                    setAppWidget(View.NO_ID, (preview as? WidgetPreview.InitialLayout)?.info ?: info)
                    // Its size, as on the home screen, so a layout made for several sizes shows
                    // the one that fits.
                    updateAppWidgetSize(Bundle(), listOf(SizeF(homeWidth.value, height.value)))
                    updateAppWidget((preview as? WidgetPreview.Layout)?.views)
                    if (clockSizes != null) ClockWidget.applyLook(this, ClockLook(clockSizes, clockWidth, clockHeight, centered, clockContent(MAX_CLOCK_LINES, notifications = false, media = showsMedia), mediaHeight, preview = true))
                    // Only a picture: the sheet takes every touch.
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                }
            }
        }
        val natural = remember(hostView) {
            hostView?.let {
                val unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                runCatching { it.measure(unspecified, unspecified) }
                with(density) { DpSize(it.measuredWidth.toDp(), it.measuredHeight.toDp()) }
            }
        }
        // Laid out at least as big as its content wants, then scaled down. Within reason: some
        // content wants to be far wider than any screen (a line of text that would wrap or be
        // cut short), and then the home screen's width will do. Lists want to be as tall as all
        // their items, and are cut off on the home screen anyway: never taller than wide.
        val naturalWidth = natural?.width?.takeIf { it <= screenWidth * 1.5f }
        val width = maxOf(homeWidth, naturalWidth ?: 0.dp)
        val layoutHeight = maxOf(height, natural?.height?.coerceAtMost(width) ?: 0.dp)
        // Shrunk to fit the cell, never enlarged.
        val scale = minOf(1f, maxWidth / width, maxHeight / layoutHeight)
        when (preview) {
            is WidgetPreview.Layout, is WidgetPreview.InitialLayout -> Box(Modifier.size(width * scale, layoutHeight * scale), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        // Laid out full size, then drawn smaller.
                        .requiredSize(width, layoutHeight)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(corner))
                ) {
                    key(hostView) { AndroidView(factory = { hostView!!.also { it.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS } }, modifier = Modifier.fillMaxSize()) }
                    if (showsMedia) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(with(density) { mediaHeight.toDp() })) {
                        MediaControlsPreview(RowStyle(text = anyColor, accent = anyColor, dot = anyColor, titleSize = MainListTitleSize))
                    }
                }
                // Above the widget's own views, so a tap picks the widget instead of reaching them.
                Box(Modifier.matchParentSize().pointerInput(Unit) {})
            }
            is WidgetPreview.Picture -> Image(
                preview.image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.widthIn(max = minOf(width, maxWidth)).heightIn(max = maxHeight),
            )
            is WidgetPreview.Icon -> Box(Modifier.size(width * scale, height * scale), contentAlignment = Alignment.Center) {
                preview.image?.let { Image(it, contentDescription = null, modifier = Modifier.size(48.dp)) }
            }
        }
    }
}

/** From how wide the shelf has three columns rather than two: wider than any phone held upright. */
private val ThreeColumnsWidth = 600.dp
/** And four from here: a tablet on its side. Each is still a little wider than on a phone. */
private val FourColumnsWidth = 840.dp
/** How soft the edge of the circle is in which the cells appear. */
private val RippleEdge = 220.dp
/** Until about when the widgets start to appear, so that it all looks like one animation. */
private const val CellsAppearMillis = 620

/** One widget's cell in the shelf, as wide as a half, third or quarter of it (its preview is scaled to fit inside). */
private val ShelfCellHeight = 140.dp
/** Between the widgets in the shelf, and between them and the sheet's top and sides. */
internal val WidgetShelfGap = 12.dp
/** Each cell's corners, but those in the sheet's top corners. */
private val ShelfCellCornerRadius = 16.dp
/** In the sheet's top corners: following their curve, that much further in. */
private val ShelfOuterCornerRadius = SheetCornerRadius - WidgetShelfGap
private val ShelfCellPadding = 10.dp
/** More than fit on a screen at once, for while the widgets are loading. */
private const val PlaceholderCells = 24
