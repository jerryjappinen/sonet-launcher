package com.lateralnord.sonetlauncher.ui

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppGroup
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.AppSections
import com.lateralnord.sonetlauncher.data.GroupSection
import com.lateralnord.sonetlauncher.data.MainSection
import com.lateralnord.sonetlauncher.data.cleanFolderName
import com.lateralnord.sonetlauncher.data.withAppIn
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// How long a folder shows its new name while that's being saved.
private val SavedNameTime = 2.seconds
// Side margin of what's in an open folder, within its column.
private val FolderRowPadding = 16.dp
// How far past a folder popup's edge an app must be dragged to leave the folder.
private val DragOutMargin = 24.dp
private val DragOutMarginAtButtons = 8.dp
/**
 * How far below an open folder's last app another can be dropped to start a new last section.
 * Further down, it leaves the folder.
 */
private val FolderEndDropZone = 72.dp
private const val FolderBackShrink = 0.04f
/** How big a folder is when it starts to grow out of its row, and when it's gone again. */
private const val FolderStartScale = 0.8f
private const val FolderEndScale = 0.88f
/** How much closer together its apps are then. */
private const val FolderSqueeze = 0.1f

/**
 * Shows the open group (or the hidden apps) as a popup; closes itself if the folder disappears
 * (e.g. emptied). An app dragged out of it goes to [onDropOut] with its group (null: hidden).
 * Dragged inside it, an app moves between the folder's sections, or starts a new one, as in the
 * main list. Dropped onto another app, the two become a folder inside this one, unless this one is inside
 * another already. Folders in the folder come after its apps, and can be dragged out of it.
 */
@Composable
internal fun FolderPopupHost(
    sections: AppSections,
    openFolder: String?,
    anchorY: Float?,
    // How far the user has swiped back to close it, from 0 to 1.
    back: () -> Float,
    // How far the user has swiped down to close it. Null for a folder that's behind another.
    pull: FolderPull?,
    // Whether swiping down closes it.
    closeOnSwipe: Boolean,
    // Whether it's inside another: a little further in from the side than that one.
    isNested: Boolean,
    // Whether a folder inside it is open over it, how far this one has faded and blurred behind that, as the
    // home screen does behind this one, and how far it has shrunk, from 0 to 1.
    covered: Boolean,
    cover: () -> Float,
    coverShrink: () -> Float,
    // Whether its name flies back to its row as it closes. Not if that's out of view.
    nameFlies: Boolean,
    // A new folder, to be named as soon as it opens; [onNaming] once it is.
    nameFolder: String?,
    onNaming: () -> Unit,
    style: RowStyle,
    onClose: () -> Unit,
    onRename: (AppGroup, name: String) -> Unit,
    onSaveSections: (AppGroup, List<MainSection>) -> Unit,
    locked: Boolean,
    onLongPressEmptySpace: () -> Unit,
    onLongPressEnd: () -> Unit,
    onOpenApp: (AppEntry) -> Unit,
    // For the folders in it, which a swipe can open too, if [closeOnSwipe].
    onOpenFolder: (id: String) -> Unit,
    folderOpening: FolderOpening?,
    // Whether a swipe up from anywhere else opens the last of them, once this one is scrolled to its end.
    lastFolderSwipe: Boolean,
    onFolderDropOut: (AppGroup, DropTarget?) -> Unit,
    // The app being held in the folder, until it leaves the panel: from then on it's [drag]'s. Also
    // one that [drag] brought in, when the folder opened under it: then [drag] has the gesture.
    inside: DragState,
    // The folder's sections right after such an app was dropped in it, until they're saved.
    droppedSections: List<MainSection>?,
    // An app is held, where it is: shows its quick actions, if they're on.
    onHold: (AppEntry, LandingPlace) -> Unit,
    drag: DragState,
    // An app was dragged out, and the finger is now there: starts dragging it in [drag]. And the system ended that.
    onDragOut: (app: AppEntry, pressedAt: Offset, at: Offset) -> Unit,
    onDragCanceled: () -> Unit,
    // Dropped on another app or a folder in this one, or in a folder that opened over it.
    onDropInFolder: (app: AppEntry, from: Offset, target: DropTarget.InGroup) -> Unit,
    onDropOut: (app: AppEntry, groupId: String?, target: DropTarget?) -> Unit,
    // Screen-reader actions for an app in the folder (see folderAppActions).
    appActions: (AppEntry) -> List<CustomAccessibilityAction>,
    /** With the Menu key: see [onMenuKey]. */
    onAppMenuKey: (AppEntry) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    // The folder shown: the open one, or, while it animates away, the one just closed.
    var shownFolder by remember { mutableStateOf(openFolder) }
    if (openFolder != null) shownFolder = openFolder
    val isHidden = shownFolder == HIDDEN_APPS
    val group = shownFolder?.takeUnless { isHidden }?.let(sections::group)
    val apps = if (isHidden) sections.hidden else group?.apps.orEmpty()
    val nested = group?.nested.orEmpty()
    val isEmpty = apps.isEmpty() && nested.isEmpty()

    LaunchedEffect(openFolder, isEmpty) {
        if (openFolder != null && isEmpty) onClose()
    }
    val folderId = shownFolder ?: return
    val landing = LocalLanding.current
    val quickMenu = LocalQuickMenu.current
    if (isEmpty) return

    val occupied = remember(folderId) { OccupiedAreas() }
    var panel by remember { mutableStateOf(Rect.Zero) }
    // Where the held app was pressed, and whether it has been dragged out of the panel.
    var pressedAt by remember { mutableStateOf(Offset.Zero) }
    var draggedOut by remember(folderId) { mutableStateOf(false) }
    val heldApp = inside.dragging
    val heldFolder = inside.folder
    val draggingInside = inside.active && inside.moved
    // Just dropped: shown until the saved sections come back, as in the main list.
    val savedSections = if (isHidden) listOf(MainSection(null, apps)) else group!!.sections
    var settling by remember(folderId) { mutableStateOf<List<MainSection>?>(null) }
    LaunchedEffect(savedSections) { settling = null }
    val insideTarget = inside.targetSection
    val shownSections = settling ?: droppedSections
        ?: if (heldApp != null && draggingInside && insideTarget != null) savedSections.withAppIn(heldApp, insideTarget.dividerId)
        else savedSections
    fun onDropInside(app: AppEntry, target: DropTarget?) {
        val folder = group?.group ?: return
        val next = savedSections.afterDrop(app, target ?: return)
        if (next == savedSections) return
        settling = next
        onSaveSections(folder, next)
    }
    // A tick for each new target, and each time the apps rearrange.
    LaunchedEffect(inside.hovered, inside.targetSection) {
        if (inside.moved) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    // Within reach of the round button it opened from. Stays there as it closes, wherever it is by then.
    val atButtons = remember(folderId, openFolder != null) { sections.isAtButtons(folderId) } && LocalAppListStyle.current != AppListStyle.Centered
    val direction = sideOf(atButtons)
    val outMargin = with(density) { DragOutMargin.toPx() }
    // The buttons are right beside it.
    val outMarginAtButtons = with(density) { DragOutMarginAtButtons.toPx() }
    val endZone = with(density) { FolderEndDropZone.toPx() }
    SideEffect {
        inside.area = panel.inflate(outMargin).let { area -> if (group == null) area else area.copy(bottom = panel.bottom + endZone) }
            .let { area ->
                when {
                    !atButtons -> area
                    direction == LayoutDirection.Rtl -> area.copy(right = panel.right + outMarginAtButtons)
                    else -> area.copy(left = panel.left - outMarginAtButtons)
                }
            }
    }

    // Renaming the folder, in place of its title: what's typed so far, if it's being renamed.
    var nameInput by remember(folderId) {
        // All selected, so typing replaces the temporary name.
        val temporary = group?.group?.name?.takeIf { folderId == nameFolder }
        mutableStateOf(temporary?.let { TextFieldState(it, TextRange(0, it.length)) })
    }
    LaunchedEffect(folderId, nameFolder) { if (folderId == nameFolder) onNaming() }
    var titleArea by remember { mutableStateOf(Rect.Zero) }
    // The new name, until the folder has it, so the old one doesn't flash by. If it never gets
    // it, the old one comes back.
    var savedName by remember(folderId, group?.group?.name) { mutableStateOf<String?>(null) }
    LaunchedEffect(savedName) {
        if (savedName == null) return@LaunchedEffect
        delay(SavedNameTime)
        savedName = null
    }
    val keyboard = LocalSoftwareKeyboardController.current
    /** Saves the name and puts the title back. Not with an empty name: then false. */
    fun saveName(): Boolean {
        val name = nameInput?.text?.toString()?.let(::cleanFolderName) ?: return true
        if (name.isEmpty()) return false
        nameInput = null
        val renamed = group?.group ?: return true
        if (name != renamed.name) {
            runCatching { onRename(renamed, name) }
                .onSuccess { savedName = name }
                .onFailure { Log.w("FolderPopup", "Could not rename a folder", it) }
        }
        return true
    }
    // An empty name has to be filled in first.
    fun finishRenaming() { if (!saveName()) keyboard?.show() }
    // A lambda, as for currentUpdateWidgetDrop: otherwise it stays with the folder opened first.
    val currentFinishRenaming by rememberUpdatedState { finishRenaming() }
    val renaming = nameInput != null
    BackHandler(enabled = renaming) { finishRenaming() }
    // Putting the keyboard away ends it too.
    val keyboardShown = WindowInsets.isImeVisible
    var keyboardWasShown by remember(renaming) { mutableStateOf(false) }
    LaunchedEffect(renaming, keyboardShown) {
        if (renaming && keyboardWasShown && !keyboardShown) finishRenaming()
        keyboardWasShown = keyboardShown
    }
    // The folder was closed by going home: keeps the new name, if there is one.
    LaunchedEffect(openFolder) { if (openFolder == null && !saveName()) nameInput = null }
    val title = if (isHidden) stringResource(R.string.hidden_apps) else savedName ?: group!!.group.name
    // The folder's name moves from its row to the top of the folder, and back. Not while it's a text
    // field, or if the folder is already out of view because an app was dragged out of it.
    val currentPull by rememberUpdatedState(pull)
    val flight = remember(landing) { landing?.let { TitleFlight(it) { currentPull?.progress ?: 0f } } }
    LaunchedEffect(flight, folderId, openFolder != null) {
        if (renaming || draggedOut || (openFolder == null && !nameFlies)) flight?.stop()
        // With a swipe, it's held from the start instead, right below.
        else if (openFolder == null || currentPull?.opening != true) flight?.fly(folderId, open = openFolder != null)
    }
    // A swipe down moves it too, and it flies on from there if that closes the folder.
    LaunchedEffect(flight, folderId, openFolder != null) {
        if (openFolder != null) snapshotFlow { (currentPull?.progress ?: 0f) > 0f }.collect { if (it) flight?.hold(folderId, opening = currentPull?.opening == true) else flight?.letGo() }
    }
    DisposableEffect(flight) { onDispose { flight?.stop() } }
    // Grows out of the folder's row as the home screen shrinks away behind it, and the reverse on
    // closing.
    val screenHeight = LocalWindowInfo.current.containerSize.height.toFloat()
    val screenWidth = LocalWindowInfo.current.containerSize.width.toFloat()
    val originX = remember(landing, folderId, anchorY) {
        landing?.run { boundsOf(LandingPlace.Folder(folderId)) ?: boundsOf(LandingPlace.OnButton(folderId)) }?.takeIf { screenWidth > 0f }?.let { (it.center.x / screenWidth).coerceIn(0f, 1f) } ?: 0.5f
    }
    val origin = TransformOrigin(originX, if (anchorY != null && screenHeight > 0f) (anchorY / screenHeight).coerceIn(0f, 1f) else 0.5f)
    // Not there at first, so that the first folder is animated too: this is only composed once one opens.
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = openFolder != null
    AnimatedVisibility(
        visibleState = visibility,
        // Starts on its way out with a swipe back.
        modifier = Modifier.graphicsLayer {
            val progress = back()
            scaleX = (1f - FolderBackShrink * progress) * (1f - HomeListShrink * coverShrink())
            scaleY = scaleX
            val covering = cover()
            alpha = (1f - FolderBackShare * progress) * (1f - (1f - HomeTraceAlpha) * covering)
            val blur = HomeBlur.toPx() * covering
            renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
            transformOrigin = origin
        }.then(if (covered) Modifier.clearAndSetSemantics {} else Modifier),
        // In only once the home screen has (almost) gone; away at once on closing.
        // With a swipe, as far as that has gone: see [FolderPull].
        enter = if (pull?.opening == true) EnterTransition.None else fadeIn(tween(FolderFadeInMillis, delayMillis = FolderFadeInDelayMillis)) +
            scaleIn(Motion.Large, initialScale = FolderStartScale, transformOrigin = origin),
        exit = fadeOut(tween(FolderCloseFadeOutMillis)) +
            scaleOut(Motion.Exit, targetScale = FolderEndScale, transformOrigin = origin),
    ) {
    DisposableEffect(Unit) { onDispose { draggedOut = false } }
    // Its apps spread out as it opens, and gather again as it closes. With a swipe, that's up to [pull].
    val gathered = transition.animateFloat(
        transitionSpec = {
            when {
                targetState != EnterExitState.Visible -> Motion.Exit
                pull?.opening == true -> snap()
                else -> Motion.Spread
            }
        },
        label = "folderGathered",
    ) { if (it == EnterExitState.Visible) 0f else 1f }
    val listState = rememberLazyListState()
    // As in the main list: near the top or bottom of the screen, a folder that's too long scrolls.
    LaunchedEffect(draggingInside) {
        val edge = with(density) { AutoScrollEdge.toPx() }
        while (isActive && inside.moved) {
            // A folder that opened over it scrolls by itself.
            val speed = if (inside.inFolder) 0f else edgeScrollSpeed(inside.pointer.y, edge, screenHeight.roundToInt())
            if (speed != 0f && listState.scrollBy(speed * AutoScrollStep) != 0f) inside.updateHover()
            withFrameNanos { }
        }
    }
    val contents = remember(folderId) { ListContents() }
    val currentOnOpenFolder by rememberUpdatedState(onOpenFolder)
    val currentLastFolder by rememberUpdatedState(nested.lastOrNull()?.group?.id?.takeIf { lastFolderSwipe })
    CompositionLocalProvider(LocalListContents provides contents, LocalLayoutDirection provides direction) {
    FolderPopup(
        title = title,
        anchorY = anchorY,
        sections = shownSections,
        folders = nested,
        listState = listState,
        inset = (if (isNested && LocalAppListStyle.current != AppListStyle.Centered) NestedFolderInset else 0.dp) + if (atButtons) ButtonsInset else 0.dp,
        atSide = atButtons,
        onDismiss = onClose,
        pull = pull,
        closeOrigin = origin,
        gathered = { maxOf(gathered.value, pull?.folderGone ?: 0f) },
        canPull = closeOnSwipe && openFolder != null && !renaming && !inside.active && !covered,
        hidden = draggedOut,
        atTop = renaming,
        onBounds = { panel = it },
        modifier = if (openFolder == null) {
            // On its way out: a quick tap isn't meant for what was here.
            Modifier.pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
            }
        } else if (renaming) {
            // Touching anything but the title only ends renaming.
            Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (titleArea.contains(down.position)) return@awaitEachGesture
                    down.consume()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    currentFinishRenaming()
                }
            }
        } else {
            Modifier.longPressOnEmptySpace(
                occupied,
                minMillis = sheetPressMillis(locked),
                onLongPress = { onLongPressEmptySpace() },
                onEnd = onLongPressEnd,
            ).then(
                if (folderOpening != null && closeOnSwipe && nested.isNotEmpty()) Modifier.pointerInput(folderOpening, occupied) {
                    detectSwipeUpFromFolder(
                        folderOpening,
                        folderAt = { at ->
                            (occupied.at(at) as? String)?.takeIf { it.startsWith(NESTED_KEY_PREFIX) }?.removePrefix(NESTED_KEY_PREFIX)
                                ?: currentLastFolder?.takeIf { !listState.canScrollForward }
                        },
                        onOpen = { currentOnOpenFolder(it) },
                    )
                } else Modifier
            )
        },
        header = {
            FolderTitle(
                title = title,
                style = style,
                horizontalPadding = FolderRowPadding,
                // With the cursor at the end. Not while the launcher is locked.
                onClick = group?.takeUnless { locked }?.let { { nameInput = TextFieldState(savedName ?: it.group.name) } },
                input = nameInput,
                onDone = { currentFinishRenaming() },
                place = LandingPlace.FolderTitle(folderId),
                modifier = Modifier.occupies(occupied, "title").onGloballyPositioned { titleArea = it.boundsInRoot() },
            )
        },
        startGap = {
            if (group != null) StartGapRow(
                active = inside.hovered == DropTarget.NewFirstSection(),
                // Right above the first app: the title is there too.
                lineOffset = 2.dp,
                linePadding = FolderRowPadding,
                modifier = Modifier.dropTarget(
                    inside,
                    DropTarget.NewFirstSection(),
                    extendAbovePx = with(density) { EndDropZone.toPx() },
                ),
            )
        },
        divider = { section, index ->
            val target = DropTarget.NewSection(section.dividerId)
            val label = stringResource(R.string.a11y_section, index + 1)
            DividerRow(
                active = inside.hovered == target,
                linePadding = FolderRowPadding,
                modifier = Modifier
                    .semantics { heading(); contentDescription = label }
                    .animateItem()
                    .dropTarget(inside, target),
            )
        },
        endGap = {
            // Folders are set apart from the apps, as in the main list.
            if (nested.isNotEmpty()) {
                if (shownSections.isNotEmpty()) GapRow(
                    height = FoldersGap,
                    active = inside.hovered == DropTarget.NewSection(null),
                    linePadding = FolderRowPadding,
                    modifier = Modifier.dropTarget(inside, DropTarget.NewSection(null)),
                )
            } else if (group != null) EndGapRow(
                active = inside.hovered == DropTarget.NewSection(null),
                lineOffset = FoldersGap / 2,
                linePadding = FolderRowPadding,
                modifier = Modifier.dropTarget(
                    inside,
                    DropTarget.NewSection(null),
                    extendBelowPx = with(density) { FolderEndDropZone.toPx() },
                ),
            )
        },
        folderRow = { section ->
            val folder = section.group
            val isHeld = heldFolder?.id == folder.id
            val pinnable = LocalPinnableContainer.current
            DisposableEffect(isHeld || draggedOut) {
                val handle = if (isHeld || draggedOut) pinnable?.pin() else null
                onDispose { handle?.release() }
            }
            FolderRow(
                section = section,
                style = style,
                onOpen = { onOpenFolder(folder.id) },
                // Hold, then drag clearly out of this folder, for the main list or another folder there.
                gestures = if (renaming) Modifier else Modifier.longPressDrag(
                    key = folder.id,
                    enabled = !locked,
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        pressedAt = it
                        landing?.cancel()
                        inside.start(folder, it)
                    },
                    onDrag = {
                        if (!draggedOut) {
                            inside.move(it)
                            if (inside.moved && inside.isOut()) {
                                inside.cancel()
                                draggedOut = true
                                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                drag.start(folder, pressedAt)
                            }
                        }
                        if (draggedOut) drag.move(it)
                    },
                    onRelease = {
                        if (!draggedOut) {
                            // Only held, it's a tap that took long.
                            if (inside.finishFolder() == null) onOpenFolder(folder.id)
                            else landing?.landOn(folder, inside.pointer, LandingPlace.Folder(folder.id))
                        } else {
                            val dropped = drag.finishFolder()
                            onClose()
                            dropped?.let { (dropped, target) -> onFolderDropOut(dropped, target) }
                        }
                    },
                    onCancel = {
                        if (inside.moved) landing?.landOn(folder, inside.pointer, LandingPlace.Folder(folder.id))
                        inside.cancel()
                        if (draggedOut) drag.cancel()
                        draggedOut = false
                    },
                ),
                highlighted = inside.hovered == DropTarget.Group(folder.id),
                pressed = isHeld && !inside.moved,
                dimmed = isHeld && inside.moved,
                horizontalPadding = FolderRowPadding,
                modifier = Modifier.dropTarget(inside, DropTarget.Group(folder.id)),
                contentModifier = Modifier.occupies(occupied, NESTED_KEY_PREFIX + folder.id),
            )
        },
    ) { app, section ->
        val isHeld = heldApp?.key == app.key
        val sectionTarget = DropTarget.Section(section.dividerId)
        // As in the main list: the held row stays composed even if it scrolls off the screen.
        val pinnable = LocalPinnableContainer.current
        DisposableEffect(isHeld || draggedOut) {
            val handle = if (isHeld || draggedOut) pinnable?.pin() else null
            onDispose { handle?.release() }
        }
        CompositionLocalProvider(
            // Hidden apps stay out of the way: no dots.
            LocalDottedApps provides if (isHidden) emptySet() else LocalDottedApps.current,
        ) {
            ListRow(
                title = app.name,
                stateDescription = appState(app),
                dot = hasDot(app),
                trailing = { AppMark(app, style) },
                style = style,
                onClick = { onOpenApp(app) },
                // Hold, then drag to another section, or clearly out of the panel (or onto the trash, which may be over
                // it) to take the app out of the folder. The panel then fades away and the drag carries on in the main list,
                // dropping just as a main-list app would. A hidden app is unhidden by the drop.
                gestures = if (renaming) Modifier else {
                    Modifier.longPressDrag(
                        key = app.key,
                        enabled = !locked,
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            pressedAt = it
                            landing?.cancel()
                            inside.start(app, it, sectionTarget.takeIf { group != null })
                            onHold(app, LandingPlace.InFolder(folderId, app.key))
                        },
                        onDrag = {
                            if (!draggedOut) {
                                inside.move(it)
                                if (inside.moved) quickMenu?.close(dragged = true)
                                val overTrash = inside.moved && drag.boundsOf(DropTarget.Trash)?.contains(it) == true
                                if (overTrash || inside.isOut()) {
                                    inside.cancel()
                                    draggedOut = true
                                    haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                    onDragOut(app, pressedAt, it)
                                }
                            }
                            if (draggedOut) drag.move(it)
                        },
                        onRelease = {
                            if (!draggedOut) {
                                inside.finish()?.let { (dropped, target) ->
                                    val into = when (target) {
                                        is DropTarget.InGroup -> target
                                        is DropTarget.App, is DropTarget.Group -> DropTarget.InGroup(folderId, target)
                                        else -> null
                                    }
                                    if (into != null) return@let onDropInFolder(dropped, inside.pointer, into)
                                    landing?.landOn(dropped, inside.pointer, LandingPlace.InFolder(folderId, dropped.key))
                                    onDropInside(dropped, target)
                                }
                            } else {
                                // Stays [draggedOut], so unseen, until it has closed.
                                val dropped = drag.finish()
                                // On the trash, it's back right away: the app is still in it, and so are the others after that.
                                if (dropped?.second == DropTarget.Trash) {
                                    onDragCanceled()
                                    draggedOut = false
                                } else onClose()
                                dropped?.let { (dropped, target) -> onDropOut(dropped, group?.group?.id, target) }
                            }
                        },
                        onCancel = {
                            if (draggingInside && !draggedOut) landing?.landOn(app, inside.pointer, LandingPlace.InFolder(folderId, app.key))
                            inside.cancel()
                            quickMenu?.close()
                            if (draggedOut) {
                                drag.cancel()
                                onDragCanceled()
                            }
                            draggedOut = false
                        },
                    )
                },
                leading = { AppIcon(app) },
                landingPlace = LandingPlace.InFolder(folderId, app.key),
                onClickLabel = stringResource(R.string.a11y_open),
                accessibilityActions = appActions(app),
                onMenuKey = { onAppMenuKey(app) },
                highlighted = inside.hovered == DropTarget.App(app.key),
                // Like the main list: shrinks and fades a little while held, fades more once dragged.
                pressed = isHeld && !inside.moved,
                dimmed = isHeld && inside.moved,
                horizontalPadding = FolderRowPadding,
                modifier = if (group == null) Modifier else {
                    Modifier.dropTarget(inside, DropTarget.App(app.key), edge = sectionTarget)
                },
                contentModifier = Modifier.occupies(occupied, app.key),
            )
        }
    }
    }

    }

    if (flight != null) FlyingTitle(flight, title, style.forFolder(LocalAppListStyle.current), cover)
}

/**
 * The direction to lay out a folder's apps in: mirrored if it's [atButtons], so that they're on the side
 * those are on. In the centered list style, they're in the middle either way.
 */
@Composable
internal fun sideOf(atButtons: Boolean): LayoutDirection {
    val own = LocalLayoutDirection.current
    if (!atButtons || LocalAppListStyle.current == AppListStyle.Centered) return own
    return if (own == LayoutDirection.Ltr) LayoutDirection.Rtl else LayoutDirection.Ltr
}

/** Before a folder's id, for its row inside another folder. */
private const val NESTED_KEY_PREFIX = "folder:"

/**
 * A group (or the hidden apps) opened over the home screen. Not a panel: the apps sit straight
 * on the wallpaper, in a column narrower than the home screen's list. The home screen's own
 * content fades away behind it (see LauncherScreen). [row] draws each app, and [header] what's
 * above them. Between its [sections] is [divider], and [startGap] and [endGap] (which take no space)
 * are above the first app and below the last. After those are the [folders] in it, drawn by [folderRow].
 *
 * The apps appear around [anchorY] (where the folder's row was on screen; mid-screen if null),
 * moved up or down as needed to stay on screen. A list too long for the screen fills its whole
 * height instead, scrolled to the top so the first app shows. Once open, its top stays where it
 * is if it gets taller or shorter, as long as it fits.
 *
 * Drawn inside the home screen's own window rather than as a dialog, so an app dragged out of
 * it can carry on into the main list in the same gesture. Screen readers still treat it as a
 * pane of its own ([title]), and the home screen behind it is hidden from them while it's open.
 * [atTop] moves it to the top of the screen instead, clear of the keyboard.
 * [hidden] fades it out (while such a drag is under way) but keeps it composed, since the row
 * being dragged owns the gesture. [onBounds] reports where the apps are on screen: a tap
 * anywhere else closes it, as does swiping down ([pull]) with the apps at the top, while it
 * [canPull]: it shrinks towards [closeOrigin] on the screen. The apps are closer together, towards
 * there, the more they're [gathered] (0 to 1), as it opens and closes. They're [inset] further from the
 * side they start from, and the whole column is at that side of a wide screen if it's [atSide]. [modifier] is for all of the screen.
 */
@Composable
fun FolderPopup(
    title: String,
    anchorY: Float?,
    sections: List<MainSection>,
    folders: List<GroupSection>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    pull: FolderPull? = null,
    closeOrigin: TransformOrigin = TransformOrigin.Center,
    gathered: () -> Float = { 0f },
    canPull: Boolean = true,
    hidden: Boolean = false,
    atTop: Boolean = false,
    inset: Dp = 0.dp,
    atSide: Boolean = false,
    onBounds: (Rect) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    header: @Composable () -> Unit,
    startGap: @Composable () -> Unit,
    divider: @Composable LazyItemScope.(MainSection, sectionIndex: Int) -> Unit,
    endGap: @Composable () -> Unit,
    folderRow: @Composable LazyItemScope.(GroupSection) -> Unit,
    row: @Composable LazyItemScope.(AppEntry, MainSection) -> Unit,
) {
    // Where each row on screen is, and the area they cover together.
    val rowBounds = remember { mutableStateMapOf<String, Rect>() }
    val rowsArea by remember {
        derivedStateOf {
            val rects = rowBounds.values.filter { !it.isEmpty }
            if (rects.isEmpty()) Rect.Zero
            else Rect(rects.minOf { it.left }, rects.minOf { it.top }, rects.maxOf { it.right }, rects.maxOf { it.bottom })
        }
    }
    LaunchedEffect(rowsArea) { onBounds(rowsArea) }
    val visible by animateFloatAsState(if (hidden) 0f else 1f, tween(durationMillis = 150), label = "folder")
    val toTop by animateFloatAsState(if (atTop) 1f else 0f, Motion.Large, label = "folderToTop")
    val place = remember(anchorY) { FolderPlace() }
    // Where the list is on the screen.
    var listTop by remember { mutableIntStateOf(0) }
    /** How far to move the app with [key] towards [closeOrigin]: the further away it is, the more. */
    fun gatherBy(key: Any): Float {
        val amount = gathered() * FolderSqueeze
        if (amount == 0f) return 0f
        val list = listState.layoutInfo
        val item = list.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        val center = listTop + list.beforeContentPadding + item.offset + item.size / 2f
        return (closeOrigin.pivotFractionY * place.space - center) * amount
    }
    LaunchedEffect(atTop) { if (atTop) listState.animateScrollToItem(0) }
    val statusBar = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val haptics = LocalHapticFeedback.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val screenWidth = LocalWindowInfo.current.containerSize.width.toFloat()
    val currentCanPull by rememberUpdatedState(canPull)
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val direction = LocalLayoutDirection.current
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = visible }
            // The rows take their own taps; anywhere else closes it.
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .pointerInput(pull, listState) {
                if (pull != null) detectFolderPull(
                    pull,
                    canPull = { currentCanPull && !listState.canScrollBackward },
                    onFarEnough = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                    onClose = { currentOnDismiss() },
                )
            }
            .then(modifier)
            .semantics { paneTitle = title },
        contentAlignment = if (atSide) Alignment.CenterStart else Alignment.Center,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .behindQuickMenu(inFolder = true, shrink = FolderBackShrink)
                .graphicsLayer {
                    val gone = pull?.folderGone ?: 0f
                    if (gone == 0f) return@graphicsLayer
                    scaleX = 1f - (1f - FolderEndScale) * gone
                    scaleY = scaleX
                    alpha = 1f - gone
                    // This is in the middle of the screen, or at its side, and may be narrower.
                    val left = (screenWidth - size.width) * when {
                        !atSide -> 0.5f
                        direction == LayoutDirection.Rtl -> 1f
                        else -> 0f
                    }
                    val x = (closeOrigin.pivotFractionX * screenWidth - left) / size.width
                    transformOrigin = TransformOrigin(x, closeOrigin.pivotFractionY)
                }
                // As tall as its apps (up to the whole screen), placed around the anchor.
                .layout { measurable, constraints ->
                    val list = measurable.measure(constraints.copy(minHeight = 0))
                    val space = constraints.maxHeight
                    // Without the gap below, which is in the list's padding.
                    val apps = list.height - FolderBottomGap.roundToPx()
                    // Less room below for a list that's almost as tall as the screen.
                    val lowest = (space - list.height).coerceAtLeast(0)
                    val y = when {
                        list.height >= space -> 0
                        place.space == space -> place.top.coerceAtMost(lowest)
                        anchorY == null -> (space - apps) / 2
                        else -> (anchorY - apps / 2f).roundToInt().coerceIn(0, lowest)
                    }
                    if (place.space != space) {
                        place.space = space
                        place.top = y
                    }
                    layout(list.width, space) { 
                        listTop = (y * (1 - toTop)).roundToInt()
                        list.place(0, listTop)
                    }
                }
                .padding(horizontal = FolderSideMargin)
                .widthIn(max = FolderMaxWidth)
                .fillMaxWidth(),
            // Room for the system bars: a short list never goes under them, and a long one
            // scrolls under them but starts and ends clear of them. Below, also room to drag an
            // app out past the place for a new section, as there is below a short one.
            contentPadding = PaddingValues(start = inset, top = statusBar + 24.dp, bottom = navigationBar + 24.dp + FolderBottomGap),
        ) {
            item(key = HEADER_KEY) {
                // Over the apps, for the shadow behind the name.
                Box(Modifier.zIndex(1f).onGloballyPositioned { rowBounds[HEADER_KEY] = it.boundsInRoot() }) { header() }
                DisposableEffect(Unit) { onDispose { rowBounds.remove(HEADER_KEY) } }
            }
            item(key = START_GAP_KEY) { startGap() }
            sections.forEachIndexed { index, section ->
                if (index > 0) item(key = DIVIDER_KEY_PREFIX + section.dividerId) { divider(section, index) }
                items(section.apps, key = { it.key }) { app ->
                    Box(Modifier.animateItem().onGloballyPositioned { rowBounds[app.key] = it.boundsInRoot() }) {
                        Box(Modifier.graphicsLayer { translationY = gatherBy(app.key) }) { row(app, section) }
                    }
                    DisposableEffect(app.key) { onDispose { rowBounds.remove(app.key) } }
                }
            }
            item(key = END_GAP_KEY) { endGap() }
            items(folders, key = { NESTED_KEY_PREFIX + it.group.id }) { folder ->
                val key = NESTED_KEY_PREFIX + folder.group.id
                Box(Modifier.animateItem().onGloballyPositioned { rowBounds[key] = it.boundsInRoot() }) {
                    Box(Modifier.graphicsLayer { translationY = gatherBy(key) }) { folderRow(folder) }
                }
                DisposableEffect(key) { onDispose { rowBounds.remove(key) } }
            }
        }
    }
}

/** Where an open folder was first placed on a screen with this much [space]. */
private class FolderPlace {
    var space = -1
    var top = 0
}

/** Not apps' keys (component names). */
private const val HEADER_KEY = "header"
private const val START_GAP_KEY = "start-gap"
private const val END_GAP_KEY = "end-gap"
private const val DIVIDER_KEY_PREFIX = "divider:"

/** An open folder's column is this much in from each side, and no wider than [FolderMaxWidth]. */
private val FolderSideMargin = 40.dp
private val FolderMaxWidth = 440.dp
/** How much further in one inside another is: about as much as that one is from the home screen's list. */
private val NestedFolderInset = 16.dp
/** How much further in one is that opens from a round button: its apps are beside the buttons, and clear of the trash above those. */
private val ButtonsInset = ButtonsMargin + RoundButtonSize + 12.dp - FolderSideMargin - FolderRowPadding
/**
 * How far an open folder's last app stays from the bottom of the screen, on top of the room for the
 * navigation bar, for dragging an app out below [FolderEndDropZone]. At the end of a long folder too.
 */
private val FolderBottomGap = FolderEndDropZone
