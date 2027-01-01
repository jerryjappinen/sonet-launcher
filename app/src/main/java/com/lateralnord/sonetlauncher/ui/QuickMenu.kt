package com.lateralnord.sonetlauncher.ui

// What an app offers to do ("Quick actions"), above it while it's held and after that. Also what
// can be done with an app that was dropped on the trash, above that.

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppListStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** One of the things to pick in a [QuickMenu]. */
class MenuItem(
    val label: String,
    val icon: ImageBitmap? = null,
    /** Whether [icon] is in color, or else tinted like the text. */
    val inColor: Boolean = false,
    /** Sonet's own, in place of [icon]. */
    @param:DrawableRes val iconId: Int? = null,
    val onPick: () -> Unit,
)

/**
 * What a [QuickMenu] opens for in place of an app: a [text] that's in a widget, at [bounds]. Its [picture], at [pictureAt],
 * is drawn over the rest meanwhile, and the text itself isn't [show]n.
 */
class HeldText(
    val text: String,
    val bounds: Rect,
    val picture: ImageBitmap,
    val pictureAt: Offset,
    val show: (Boolean) -> Unit,
    val onOpen: () -> Unit,
)

/**
 * The menu with an app's quick actions, which [load] finds. While it's open, the app stays as it is, and
 * the rest of what it's in (the home screen, or a folder) makes way, as it does for a folder.
 * It opens for the trash too: see [openOnTrash].
 */
@Stable
class QuickMenu(private val scope: CoroutineScope, private val load: suspend (AppEntry) -> List<MenuItem>) {
    internal class Shown(val app: AppEntry?, val place: LandingPlace, val bounds: Rect, val actions: List<MenuItem>, val held: HeldText? = null, val inFolder: Boolean = place is LandingPlace.InFolder)

    /** What's on the screen, also as it goes away. */
    internal var shown by mutableStateOf<Shown?>(null)
        private set
    var isOpen by mutableStateOf(false)
        private set
    /** Whether the app is drawn by the menu, over the blurred list, and not in its own place there. */
    private var hasApp by mutableStateOf(false)
    /** From 0 (closed) to 1 (open): how much the rest has faded and shrunk, and the menu has spread out. */
    internal val fade = Animatable(0f)
    internal val shrink = Animatable(0f)
    internal val spread = Animatable(0f)
    private val places = HashMap<LandingPlace, LayoutCoordinates>()
    private var job: Job? = null

    /** Opens for [app], which is at [place], if it has any actions. If not, [onNone]. */
    fun open(app: AppEntry, place: LandingPlace, onNone: () -> Unit = {}) =
        open(find = { load(app) }, onNone) { actions -> boundsOf(place)?.let { Shown(app, place, it, actions) } }

    /** Opens for [held] with what [find] finds, if anything. */
    fun openForText(held: HeldText, onNone: () -> Unit, find: suspend () -> List<MenuItem>) =
        open(find, onNone) { Shown(app = null, LandingPlace.OnClock, held.bounds, it, held) }

    private fun open(find: suspend () -> List<MenuItem>, onNone: () -> Unit, show: (List<MenuItem>) -> Shown?) {
        job?.cancel()
        job = scope.launch {
            val actions = find()
            if (actions.isEmpty()) return@launch onNone()
            shown = show(actions) ?: return@launch
            isOpen = true
            hasApp = true
            spreadOut()
        }
    }

    /** Opens above the trash, which is at [bounds], with what to do with [app] that was just dropped there. */
    fun openOnTrash(app: AppEntry, bounds: Rect, actions: List<MenuItem>, inFolder: Boolean) {
        job?.cancel()
        // At once, so that the trash doesn't start to go away first.
        shown = Shown(app, LandingPlace.Trash, bounds, actions, inFolder = inFolder)
        isOpen = true
        hasApp = false
        job = scope.launch { spreadOut() }
    }

    private suspend fun spreadOut() {
        spread.snapTo(0f)
        coroutineScope {
            launch { fade.animateTo(1f, tween(FolderFadeOutMillis)) }
            launch { shrink.animateTo(1f, Motion.Large) }
            launch { spread.animateTo(1f, Motion.Large) }
        }
    }

    /** Closes, or doesn't open after all. If the app is [dragged] away, its own place in the list shows at once. */
    fun close(dragged: Boolean = false) {
        if (dragged) hasApp = false
        // Already closing, or never open.
        if (!isOpen && shown != null) return
        job?.cancel()
        if (shown == null) return
        isOpen = false
        job = scope.launch {
            coroutineScope {
                launch { fade.animateTo(0f, tween(FolderCloseFadeInMillis)) }
                launch { shrink.animateTo(0f, Motion.LargeBack) }
            }
            shown = null
            hasApp = false
        }
    }

    /** Whether the app at [place] is drawn by the menu. */
    internal fun draws(place: LandingPlace) = hasApp && shown?.place == place
    internal val drawsApp get() = hasApp
    val isOnTrash get() = isOpen && shown?.place == LandingPlace.Trash
    /** Whether it's over an open folder, or else the home screen. Null if it isn't there. */
    internal val inFolder get() = shown?.inFolder

    private fun boundsOf(place: LandingPlace): Rect? = places[place]?.takeIf { it.isAttached }
        ?.let { it.findRootCoordinates().localBoundingBoxOf(it, clipBounds = false) }

    internal fun register(place: LandingPlace, coordinates: LayoutCoordinates) { places[place] = coordinates }
    internal fun unregister(place: LandingPlace) { places.remove(place) }
}

val LocalQuickMenu = staticCompositionLocalOf<QuickMenu?> { null }

/** Where an app is, that a [QuickMenu] can open for. Goes on just what can be seen of it. */
@Composable
internal fun Modifier.quickMenuPlace(place: LandingPlace?): Modifier {
    val menu = LocalQuickMenu.current
    if (menu == null || place == null) return this
    DisposableEffect(menu, place) { onDispose { menu.unregister(place) } }
    return onPlaced { menu.register(place, it) }.graphicsLayer { alpha = if (menu.draws(place)) 0f else 1f }
}

/**
 * A part of the home screen, or a folder's apps ([inFolder]), which makes way for a [QuickMenu] that's open
 * over it as the home screen does for a folder: see [homeContent].
 */
@Composable
internal fun Modifier.behindQuickMenu(inFolder: Boolean, shrink: Float): Modifier {
    val menu = LocalQuickMenu.current ?: return this
    return graphicsLayer {
        if (menu.inFolder != inFolder) return@graphicsLayer
        val fade = menu.fade.value
        scaleX = 1f - shrink * menu.shrink.value
        scaleY = scaleX
        alpha = 1f - (1f - HomeTraceAlpha) * fade
        val blur = HomeBlur.toPx() * fade
        renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
    }.then(if (menu.isOpen && menu.inFolder == inFolder) Modifier.clearAndSetSemantics { } else Modifier)
}

/**
 * The [menu], over everything else: the app it's for, right where it is, and its actions above it, the first
 * one nearest. They're below it if there's no room above, up to [topInset] from the top of the screen.
 * They look like the apps in the list ([style]), as small as a folder's title. An app on a round
 * button is drawn by [button], and its actions' icons are in line with it. So they are with the trash,
 * which isn't drawn here. Tapping an action does it, the app [onOpenApp], and anything else closes the menu.
 */
@Composable
internal fun QuickMenuLayer(
    menu: QuickMenu,
    style: RowStyle,
    topInset: Dp,
    button: @Composable (AppEntry) -> Unit,
    onOpenApp: (AppEntry) -> Unit,
) {
    val shown = menu.shown ?: return
    val onTrash = shown.place == LandingPlace.Trash
    val title = shown.held?.text ?: shown.app?.name?.takeIf { onTrash } ?: stringResource(R.string.a11y_quick_actions)
    val onButton = onTrash || shown.place is LandingPlace.OnButton
    BackHandler(enabled = menu.isOpen) { menu.close() }
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (!menu.isOpen) Modifier else Modifier
                    .semantics { paneTitle = title }
                    .pointerInput(menu) {
                        awaitEachGesture {
                            // Not on an action or the app, which take their own touches.
                            awaitFirstDown().consume()
                            menu.close()
                        }
                    }
            ),
    ) {
        val bounds = shown.bounds
        val held = shown.held
        if (held != null && menu.drawsApp) DisposableEffect(held) {
            held.show(false)
            onDispose { held.show(true) }
        }
        val drawnAt = held?.pictureAt ?: bounds.topLeft
        if (menu.drawsApp) Box(
            Modifier
                .fromTopLeft()
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints(maxWidth = held?.picture?.width ?: (bounds.width.roundToInt() + 1)))
                    layout(0, 0) { placeable.place(drawnAt.x.roundToInt(), drawnAt.y.roundToInt()) }
                }
                // It was held: from that to its usual size.
                .graphicsLayer {
                    val lifted = menu.spread.value
                    scaleX = HeldScale + (1f - HeldScale) * lifted
                    scaleY = scaleX
                    alpha = (HeldAlpha + (1f - HeldAlpha) * lifted).coerceAtMost(1f)
                    // A notification dot is partly outside, and would be cut off.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
        ) {
            val app = shown.app
            if (held != null) Image(
                held.picture,
                contentDescription = held.text,
                modifier = Modifier
                    .focusItem(color = style.text, first = false)
                    .clickable(interactionSource = null, indication = null, enabled = menu.isOpen, role = Role.Button) { menu.close(); held.onOpen() },
            )
            else if (app == null) Unit
            else if (onButton) button(app)
            else Row(
                Modifier.focusItem(color = style.text, outset = 8.dp, first = false).clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = menu.isOpen,
                    onClickLabel = stringResource(R.string.a11y_open),
                    role = Role.Button,
                ) { onOpenApp(app) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowContents(
                    title = app.name,
                    style = style,
                    leading = { AppIcon(app) },
                    dot = hasDot(app),
                    trailing = { AppMark(app, style) },
                )
            }
        }

        val listStyle = LocalAppListStyle.current
        val centered = listStyle == AppListStyle.Centered && !onButton
        val direction = LocalLayoutDirection.current
        // Whether the actions are above the app: known once they're laid out.
        val place = remember(shown) { object { var above = true } }
        Layout(
            modifier = Modifier.fromTopLeft(),
            content = {
                shown.actions.forEachIndexed { index, action ->
                    ActionRow(
                        action = action,
                        style = style,
                        showIcon = onButton || listStyle.showsIcons,
                        iconLast = onButton,
                        enabled = menu.isOpen,
                        onClick = { menu.close(); action.onPick() },
                        // They spread out from the app.
                        modifier = Modifier.graphicsLayer {
                            alpha = menu.fade.value
                            val gathered = ActionGather.toPx() * (index + 1) * (1f - menu.spread.value)
                            translationY = if (place.above) gathered else -gathered
                        },
                    )
                }
            },
        ) { measurables, constraints ->
            val padding = ActionPadding.roundToPx()
            val margin = ActionScreenMargin.roundToPx()
            val ltr = direction == LayoutDirection.Ltr
            // The side the icons, or the names without them, are lined up on.
            val iconSide = if (onButton) IconSize.roundToPx() / 2 else 0
            val fromLeft = if (onButton) !ltr else ltr
            val edge = when {
                onButton -> bounds.center.x.roundToInt() + if (fromLeft) -iconSide else iconSide
                fromLeft -> bounds.left.roundToInt()
                else -> bounds.right.roundToInt()
            }
            val room = when {
                centered -> constraints.maxWidth - 2 * margin
                fromLeft -> constraints.maxWidth - margin - edge + padding
                else -> edge + padding - margin
            }.coerceAtLeast(0)
            val rows = measurables.map { it.measure(Constraints(maxWidth = room)) }
            val height = rows.sumOf { it.height }
            val gap = ActionsGap.roundToPx()
            val above = bounds.top - gap - height >= topInset.toPx()
            place.above = above
            layout(constraints.maxWidth, constraints.maxHeight) {
                var y = if (above) bounds.top.roundToInt() - gap else bounds.bottom.roundToInt() + gap
                rows.forEach { row ->
                    // Not those there's no room for, as on a phone on its side. The first ones matter most.
                    if (!above && y + row.height > constraints.maxHeight) return@forEach
                    if (above) y -= row.height
                    val x = when {
                        centered -> bounds.center.x.roundToInt() - row.width / 2
                        fromLeft -> edge - padding
                        else -> edge + padding - row.width
                    }
                    row.place(x, y)
                    if (!above) y += row.height
                }
            }
        }
    }
}

/** One of an app's actions, which looks like an app in the list. On a round button, its icon comes last. */
@Composable
private fun ActionRow(
    action: MenuItem,
    style: RowStyle,
    showIcon: Boolean,
    iconLast: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    var touch by remember { mutableStateOf(PressStage.None) }
    val scale by animateFloatAsState(touch.scale, if (touch == PressStage.None) Motion.Release else Motion.Press, label = "actionScale")
    val small = style.copy(titleSize = FolderTitleSize, largerWithoutIcon = false)
    val icon = @Composable {
        // As wide as the apps' icons, so that they're all in line, but smaller, like the text.
        Box(Modifier.size(IconSize), contentAlignment = Alignment.Center) {
            action.iconId?.let {
                Image(painterResource(it), contentDescription = null, Modifier.size(ActionIconSize), colorFilter = ColorFilter.tint(style.text))
            }
            action.icon?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.size(ActionIconSize).then(if (action.inColor) Modifier.clip(LocalIconShape.current.toShape()) else Modifier),
                    colorFilter = if (action.inColor) null else ColorFilter.tint(style.text),
                )
            }
        }
    }
    Row(
        modifier
            .focusItem(color = style.text, outset = (-2).dp)
            .clickable(interactionSource = null, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .pressStage { touch = it }
            .heightIn(min = ActionHeight)
            .padding(horizontal = ActionPadding)
            .graphicsLayer { scaleX = scale; scaleY = scale },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon && !iconLast) {
            icon()
            Spacer(Modifier.width(RowIconGap))
        }
        Text(
            text = action.label,
            style = rowTitleStyle(small).copy(shadow = style.textShadow),
            color = style.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (showIcon && iconLast) {
            Spacer(Modifier.width(ActionIconLastGap))
            icon()
        }
    }
}

/** Easy to hit, and a little closer together than apps. */
private val ActionHeight = 48.dp
private val ActionIconSize = 26.dp
/** Before an icon that comes last. Smaller than [RowIconGap], as there's no app's name to line up with. */
private val ActionIconLastGap = 6.dp
/** Room to touch on either side of an action. */
private val ActionPadding = 16.dp
/** Between the app and the action next to it. */
private val ActionsGap = 8.dp
private val ActionScreenMargin = 16.dp
/** How much closer to the app each action starts than the one before it. */
private val ActionGather = 10.dp
