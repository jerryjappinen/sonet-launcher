package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.layout.onGloballyPositioned
import com.lateralnord.sonetlauncher.data.cleanFolderName
import com.lateralnord.sonetlauncher.data.AppRepository
import com.lateralnord.sonetlauncher.data.BUTTON_SLOTS
import com.lateralnord.sonetlauncher.data.IconShape
import com.lateralnord.sonetlauncher.data.Wallpaper
import androidx.compose.runtime.key
import androidx.compose.ui.text.TextRange
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.text.input.TextFieldState
import android.util.Log
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.border
import androidx.compose.ui.layout.boundsInRoot
import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shadow
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.fillMaxWidth
import kotlin.math.abs
import androidx.compose.ui.zIndex
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppGroup
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.AppSections
import com.lateralnord.sonetlauncher.data.MainSection
import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.WelcomeStep
import com.lateralnord.sonetlauncher.data.WidgetSlot
import com.lateralnord.sonetlauncher.data.withNewFirstSection
import com.lateralnord.sonetlauncher.system.DottedApp
import com.lateralnord.sonetlauncher.system.NotificationDots
import com.lateralnord.sonetlauncher.system.WidgetHost
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.lazy.LazyListScope
import com.lateralnord.sonetlauncher.data.withNewSection
import java.util.UUID
import com.lateralnord.sonetlauncher.data.withAppIn
import com.lateralnord.sonetlauncher.system.appVersion
import com.lateralnord.sonetlauncher.system.expandNotificationShade
import com.lateralnord.sonetlauncher.system.launchApp
import com.lateralnord.sonetlauncher.system.openAppInfo
import com.lateralnord.sonetlauncher.system.openOwnAppInfo
import com.lateralnord.sonetlauncher.system.openFontSizeSettings
import com.lateralnord.sonetlauncher.system.openAuthorSite
import com.lateralnord.sonetlauncher.system.openGitHub
import com.lateralnord.sonetlauncher.system.openNotificationAccessSettings
import com.lateralnord.sonetlauncher.system.openPrivacyPolicy
import com.lateralnord.sonetlauncher.system.openWallpaperSettings
import com.lateralnord.sonetlauncher.system.uninstallApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// Space below the list when it ends with a widget, or with the welcome, which is drawn in it.
// Otherwise there's less: see listBottom.
private val TallListBottom = 104.dp
private const val ListBottomMillis = 500
private val DragIconSize = 48.dp
private val AutoScrollEdge = 96.dp
/** How far to scroll in each frame at most, in pixels. */
private const val AutoScrollStep = 24f

/** How fast to scroll while something is dragged at [y]: from -1 (up, at the top edge) to 1 (down). */
private fun edgeScrollSpeed(y: Float, edge: Float, screenHeight: Int): Float = when {
    y < edge -> -(edge - y) / edge
    y > screenHeight - edge -> (y - (screenHeight - edge)) / edge
    else -> 0f
}

/** These sections after [app] is dropped on [target], a section or the space for a new one. */
private fun List<MainSection>.afterDrop(app: AppEntry, target: DropTarget): List<MainSection> = when (target) {
    is DropTarget.Section -> withAppIn(app, target.dividerId)
    is DropTarget.NewSection -> withNewSection(app, target.beforeDividerId, UUID.randomUUID().toString())
    is DropTarget.NewFirstSection -> withNewFirstSection(app, UUID.randomUUID().toString())
    else -> this
}
// The round buttons' free slots show while a dragged app is this near them. (Never while a
// folder is open: an app dragged in a folder only becomes a drag once it leaves the folder,
// which then fades away.)
private val SlotRevealDistance = 200.dp
// How far below the status bar the trash is.
private val TrashTopGap = 16.dp
// How long a folder shows its new name while that's being saved.
private val SavedNameTime = 2.seconds
// Side margin of what's in an open folder, within its column.
private val FolderRowPadding = 16.dp
// How long an app is held over a folder before it opens.
private val FolderOpenDelay = 800.milliseconds
// How far past a folder popup's edge an app must be dragged to leave the folder.
private val DragOutMargin = 24.dp
private val FoldersGap = 26.dp
// Between the last folder and a widget below it, besides the space around every widget.
private val FoldersWidgetGap = 12.dp
// How far above the first app, or below the last one when there are no folders, a drop still
// starts a new section.
private val EndDropZone = 80.dp
// How far over a widget, from its top or bottom, an app still goes in the gap next to it.
private val WidgetEdgeDropZone = 20.dp
/**
 * How far below an open folder's last app another can be dropped to start a new last section.
 * Further down, it leaves the folder.
 */
private val FolderEndDropZone = 72.dp
// The least space kept above the first app (below the status bar). Small, so a list that
// fits on the screen doesn't become scrollable just because of padding; a short list sits at
// the bottom anyway, so this only shows when the list fills the screen.
private val ListTopGap = 32.dp
// On wide screens (tablets, landscape, foldables) the list stays this wide, centered.
private val MaxListWidth = 600.dp
// How soft the shadow behind the list's titles is, with "Shadow" on.
private val TextShadowBlur = 6.dp
// Between the round buttons and the edges of the screen: the same at the side and the bottom.
private val ButtonsMargin = 24.dp
// And above the system's navigation buttons, on phones that use them instead of gestures.
private val NavButtonsGap = 16.dp

// Opening or closing a folder, what's on screen fades out first ([FolderFadeOutMillis]), and
// what replaces it starts fading in partway through ([FolderFadeInDelayMillis]), overlapping
// only the end of the fade-out, so the two barely show on top of each other.
private const val FolderFadeOutMillis = 140
private const val FolderFadeInDelayMillis = 80
private const val FolderFadeInMillis = 200
/** How much of the way from a folder to the home screen a swipe back goes, before it's closed. */
private const val FolderBackShare = 0.4f
private const val FolderBackShrink = 0.04f
/** How big a folder is when it starts to grow out of its row, and when it's gone again. */
private const val FolderStartScale = 0.8f
private const val FolderEndScale = 0.88f

/**
 * A part of the home screen (its list, or one round button) while a folder is open over it
 * ([folderShown]): scaled down towards its own center by up to [shrink], as far as [shrunk] (0 to 1),
 * blurred and faded by [fade] (0 to 1) to a faint trace of itself, and hidden from screen readers.
 */
private fun Modifier.homeContent(folderShown: Boolean, fade: Float, shrunk: () -> Float, shrink: Float = 0.08f): Modifier = this
    .graphicsLayer {
        val scale = 1f - shrink * shrunk()
        scaleX = scale
        scaleY = scale
        alpha = 1f - (1f - HomeTraceAlpha) * fade
        // Decal: the blur fades out past the edges rather than smearing them.
        val blur = HomeBlur.toPx() * fade
        renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
    }
    .then(if (folderShown) Modifier.clearAndSetSemantics { } else Modifier)

/** How much of the home screen still shows behind an open folder, and how blurred it is. */
private const val HomeTraceAlpha = 0.5f
private val HomeBlur = 20.dp

/** How much smaller the list gets while the launcher preferences are open. */
private const val SheetListShrink = 0.06f
/** Between the sheet and the list, or the round buttons, above it. */
private val SheetListGap = 16.dp

/**
 * How far up to move the list, scaled by [scale] around its center, for it to end at [top]: only
 * as far as its first item can go without leaving its usual place at the top of the screen. A list
 * that fills the screen doesn't move.
 */
private fun LazyListLayoutInfo.liftAbove(top: Float, scale: Float): Float {
    val first = visibleItemsInfo.firstOrNull()?.takeIf { it.index == 0 } ?: return 0f
    val last = visibleItemsInfo.last()
    val center = viewportSize.height / 2f
    /** Where an item's [offset] is on the screen. */
    fun onScreen(offset: Int) = center + (offset + beforeContentPadding - center) * scale
    val room = onScreen(first.offset) - beforeContentPadding
    return (onScreen(last.offset + last.size) - top).coerceAtMost(room).coerceAtLeast(0f)
}

/** The list item with the welcome message. */
private const val WELCOME_KEY = "welcome"
/** List items that are part of the entrance, by the start of their keys. */
private val EntranceRowPrefixes = listOf("app:", "group:", "widget:")
/** How long the app list must stay the same before the entrance starts. */
private val EntranceSettleTime = 300.milliseconds

/** `openFolder` value for the list of hidden apps; group ids are UUIDs, so it can't clash. */
private const val HIDDEN_APPS = "hidden-apps"

/** Everything the home screen can change. Implemented by the ViewModel. */
interface LauncherActions {
    /** Returns the new group's id. */
    fun createGroup(name: String, apps: List<AppEntry>): String
    /** To the folder's last section, or to its place in [sections], the folder's sections with it. */
    fun addToGroup(groupId: String, app: AppEntry, sections: List<MainSection>? = null)
    fun removeFromGroup(app: AppEntry)
    fun renameGroup(groupId: String, name: String)
    fun setHidden(app: AppEntry, hidden: Boolean)
    /** Saves the main list's sections as given, e.g. after dragging an app. */
    fun saveSections(main: List<MainSection>)
    /** The same for the sections of a folder. */
    fun saveFolderSections(groupId: String, sections: List<MainSection>)
    fun setAppListStyle(style: AppListStyle)
    fun setStrongOverlay(strong: Boolean)
    fun setSwipeDown(on: Boolean)
    fun setHighContrastText(on: Boolean)
    fun setLocked(on: Boolean)
    fun setHideStatusBar(hide: Boolean)
    fun setIconShape(shape: IconShape)
    /** For both the home and the lock screen. */
    fun setWallpaper(wallpaper: Wallpaper)
    /** Notification dots on or off; on does nothing until the user gives notification access. */
    fun setNotificationDots(on: Boolean)
    /** Puts [app] on the round button in [slot] (0 is the bottom); see withAppInSlot. */
    fun placeInSlot(app: AppEntry, slot: Int)
    /** Takes [app] off its round button, back to where it was in the list. */
    fun removeFromSlots(app: AppEntry)
    /** The new user's entrance has played; next is the welcome message. */
    fun finishEntrance()
    /** The user dismissed the welcome message. */
    fun dismissWelcome()
    /** Saves the widgets as given, e.g. after one moved. */
    fun saveWidgets(widgets: List<PlacedWidget>)
    fun removeWidget(id: Int)
}

@OptIn(FlowPreview::class)
@Composable
fun LauncherScreen(
    sections: AppSections,
    // Chosen in Launcher preferences: whether rows show icons and how they're aligned.
    appListStyle: AppListStyle,
    // Chosen in Launcher preferences: a stronger tint over the wallpaper.
    strongOverlay: Boolean,
    // Chosen in Launcher preferences: swiping down anywhere opens the notification shade. From the
    // top of the screen it always does.
    swipeDown: Boolean,
    // Chosen in Launcher preferences: even lighter (or darker) text and one-color icons in the list.
    highContrastText: Boolean,
    // Which of Sonet's own wallpapers is in use, if any.
    currentWallpaper: Wallpaper?,
    // Chosen in Launcher preferences: a long press only opens them after
    // [LockedPressMillis], and apps and widgets stay where they are.
    locked: Boolean,
    // Chosen in Launcher preferences: no status bar on the home screen (the activity hides it).
    hideStatusBar: Boolean,
    // Chosen in Launcher preferences: app icons in their own colors ("Left with icons" only).
    coloredIcons: Boolean,
    // Chosen in Launcher preferences: the shape of those icons, and of the round buttons.
    iconShape: IconShape,
    // Chosen in Launcher preferences: a dot on apps with notifications, and those apps.
    notificationDots: Boolean,
    dottedApps: Set<DottedApp>,
    // Whether there's anything in the notification shade.
    shadeHasNotifications: Boolean,
    // Whether the battery is low, as far as Android is concerned.
    batteryLow: Boolean,
    widgets: List<PlacedWidget>,
    widgetHost: WidgetHost,
    // Binds and places a widget picked in the home screen's sheet; the activity runs that flow.
    onAddWidget: (info: AppWidgetProviderInfo, slot: String, index: Int?) -> Unit,
    homePressed: Flow<Unit>,
    // For new users: the home screen's entrance, then a message at the end of the list.
    welcomeStep: WelcomeStep,
    // Whether the apps are loaded and in their places, so the entrance can start.
    setUp: Boolean,
    // Opened from Android's settings: show the preferences, then call [onPreferencesOpened].
    preferencesRequested: Boolean,
    onPreferencesOpened: () -> Unit,
    // Whether Sonet is the default home app; if not, the preferences have a button that asks for it.
    defaultHome: Boolean,
    onAskForDefaultHome: () -> Unit,
    actions: LauncherActions,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    // One of Sonet's wallpapers, picked to try it out: drawn behind the home screen in place of the
    // real one until it's set, or until the wallpaper picker closes.
    var previewWallpaper by remember { mutableStateOf<Wallpaper?>(null) }
    // Set, until Android has it: so the old one doesn't come back for a moment.
    var settingWallpaper by remember { mutableStateOf<Wallpaper?>(null) }
    LaunchedEffect(settingWallpaper) {
        if (settingWallpaper == null) return@LaunchedEffect
        awaitWallpaperChange(context, timeoutMillis = WallpaperSetMillis)
        settingWallpaper = null
    }
    val wallpaperPreview = rememberWallpaperPreview(previewWallpaper ?: settingWallpaper)
    val contrast = rememberWallpaperContrast(previewDarkText = wallpaperPreview?.darkText)
    // The accent colors stay the old wallpaper's until a new one is set, so while one is only shown,
    // the home screen is as with "High contrast" (the setting itself stays as it is).
    val highContrast = highContrastText || wallpaperPreview != null
    // With "Shadow" on, a soft shadow (no offset, just blur) behind the list's titles.
    val wallpaperStyle = contrast.rowStyle(
        highContrast = highContrast,
        textShadow = if (strongOverlay) Shadow(contrast.textShadow, blurRadius = with(density) { TextShadowBlur.toPx() }) else null,
    )
    val buttonColors = roundButtonColors(contrast, highContrast = highContrast)
    val drag = remember { DragState(moveThresholdPx = with(density) { 16.dp.toPx() }) }
    val currentSections by rememberUpdatedState(sections)
    val currentOnAddWidget by rememberUpdatedState(onAddWidget)

    // Id of the group open as a popup, or HIDDEN_APPS for the hidden apps list.
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }
    // Where on screen (y, in pixels) the open folder's row was when it was opened: the folder's
    // apps appear around there. Null (the hidden apps, opened from a menu): mid-screen.
    var folderAnchorY by rememberSaveable { mutableStateOf<Float?>(null) }
    // There are two places for a folder, taking turns: an app dragged out of the folder in one can be
    // held over another folder, which then opens in the other place. The first one has to stay
    // (unseen) until the finger lifts, or the drag would end. [openFolder] is in this one.
    var folderPlace by rememberSaveable { mutableIntStateOf(0) }
    // The folder in the other place, and its [folderAnchorY].
    var folderBehind by remember { mutableStateOf<String?>(null) }
    var folderBehindAnchorY by remember { mutableStateOf<Float?>(null) }
    // Dragging inside the folder in each place.
    val folderDrags = remember { List(2) { DragState(moveThresholdPx = with(density) { 16.dp.toPx() }, canGroup = false) } }
    // An app just dropped in a folder that wasn't in it before: the folder and its new sections,
    // until they're saved.
    var settlingFolder by remember { mutableStateOf<Pair<String, List<MainSection>>?>(null) }
    LaunchedEffect(settlingFolder, sections) {
        val (id, next) = settlingFolder ?: return@LaunchedEffect
        val saved = sections.group(id)?.apps?.mapTo(HashSet()) { it.key }
        if (saved == null || next.all { section -> section.apps.all { it.key in saved } }) settlingFolder = null
    }
    // The app just dropped on the trash, while its dialog is open.
    var trashedApp by remember { mutableStateOf<AppEntry?>(null) }
    // Explaining why notification dots need access to notifications.
    var askingNotificationAccess by rememberSaveable { mutableStateOf(false) }
    var licensesOpen by rememberSaveable { mutableStateOf(false) }
    // A dropped app on its way to its place, where it lands with a tick.
    val landing = remember(scope, haptics, density) {
        Landing(scope, with(density) { NudgeVelocity.toPx() }) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }
    }
    // An app is being dragged inside the open folder; outside it, [drag] takes over.
    var draggingInFolder by remember { mutableStateOf(false) }
    // The folder just made by dropping an app on another, until it's open and being named.
    var newFolder by remember { mutableStateOf<String?>(null) }
    val newFolderName = stringResource(R.string.new_folder)
    var screenHeight by remember { mutableIntStateOf(0) }
    var screenWidth by remember { mutableIntStateOf(0) }
    // The home screen's sheet (widgets and preferences), from a long press on empty space or a
    // divider; open while this is set: where a widget picked in it goes (a WidgetSlot).
    var sheetWidgetSlot by rememberSaveable { mutableStateOf<String?>(null) }
    // How far that sheet is open (0 to 1): the list shrinks a little with it. Smoothed, for when
    // the sheet goes away at once.
    var sheetOpenness by remember { mutableFloatStateOf(0f) }
    // Not animateFloatAsState: reading sheetOpenness here would recompose the whole home screen on
    // every frame of the sheet's slide.
    val sheetShrink = remember { Animatable(0f) }
    // A widget held in that sheet, and then dragged to its place in the list. The sheet is out of the
    // way meanwhile: for the list, it's as if it's closed.
    var newWidget by remember { mutableStateOf<NewWidgetDrag?>(null) }
    LaunchedEffect(sheetShrink) {
        snapshotFlow { if (newWidget?.moved == true) 0f else sheetOpenness }.collect { openness ->
            this@LaunchedEffect.launch { sheetShrink.animateTo(openness, spring(stiffness = Spring.StiffnessMedium)) }
        }
    }
    // How much of the screen the sheet covers, in pixels: the list and the round buttons move up
    // to stay in view above it. Smoothed in the same way.
    var sheetHeight by remember { mutableFloatStateOf(0f) }
    val sheetCover = remember { Animatable(0f) }
    LaunchedEffect(sheetCover) {
        snapshotFlow { if (newWidget?.moved == true) 0f else sheetHeight }.collect { height ->
            this@LaunchedEffect.launch { sheetCover.animateTo(height, spring(stiffness = Spring.StiffnessMedium)) }
        }
    }
    // How long a press that opens the sheet takes, if longer than usual.
    val sheetPressMillis = sheetPressMillis(locked)
    // A message at the top of the screen (a string resource), while there is one.
    var toast by remember { mutableStateOf<Int?>(null) }
    // Whether the sheet opens on the preferences, rather than the widgets.
    var sheetStartsWithOptions by rememberSaveable { mutableStateOf(false) }
    // Changes to open the sheet afresh if it's already open.
    var sheetOpenings by rememberSaveable { mutableIntStateOf(0) }
    // The widget showing its resize frame, if any, and where that frame is on screen.
    var resizingWidget by remember { mutableStateOf<Int?>(null) }
    // Where each widget is on screen, for telling touches on its resize frame from touches elsewhere.
    val widgetFrames = remember { HashMap<Int, Rect>() }
    // Dragging a widget to another place: which one, where the finger is, and where it would land.
    var widgetDragId by remember { mutableStateOf<Int?>(null) }
    var widgetDragMoved by remember { mutableStateOf(false) }
    var widgetDragStartY by remember { mutableFloatStateOf(0f) }
    var widgetPointerY by remember { mutableFloatStateOf(0f) }
    // Where on the widget the finger is (from its top), and where the widget's place is now.
    var widgetGrabOffset by remember { mutableFloatStateOf(0f) }
    var draggedWidgetTop by remember { mutableFloatStateOf(0f) }
    var widgetDrop by remember { mutableStateOf<Pair<WidgetDrop, Float>?>(null) }
    // Positions of the list items that widget drops are measured against.
    val itemBounds = remember { HashMap<String, Rect>() }
    val listContents = remember { ListContents() }
    val occupied = remember { OccupiedAreas() }
    // Where the round buttons (and, while dragging, their free slots) are on screen.
    var buttonsArea by remember { mutableStateOf(Rect.Zero) }
    // Just dropped: shown until the saved sections come back, so the list doesn't flicker.
    var settling by remember { mutableStateOf<List<MainSection>?>(null) }
    LaunchedEffect(sections.main) { settling = null }

    // The main list as shown: while dragging, previews where things would land.
    val draggedApp = drag.dragging
    val mainSections = settling ?: run {
        val target = drag.targetSection
        when {
            draggedApp != null && drag.moved && target != null -> sections.main.withAppIn(draggedApp, target.dividerId)
            else -> sections.main
        }
    }
    // Where widgets can sit in the list as shown, and the widgets whose app is still there.
    val widgetSlots = widgetSlots(mainSections, hasFolders = sections.groups.isNotEmpty())
    // Not before the apps are loaded: alone in the list, a widget would sit at the bottom, then
    // slide up as the apps appear below it.
    // While an app is dragged, as they'd be if it was dropped: its section may be gone.
    val previewed = drag.targetSection?.takeIf { settling == null && mainSections != sections.main }
    val placedWidgets = if (draggedApp == null || previewed == null) widgets else {
        widgetsAfterDrop(widgets, sections.main.keys(), mainSections.keys(), draggedApp.key, previewed, sections.groups.isNotEmpty())
    }
    val shownWidgets = if (!sections.loaded) emptyList() else placedWidgets.mapNotNull { w -> widgetHost.info(w.id)?.let { w to it } }
    // A widget just added goes at the very top: scroll there so it's in view. (Otherwise the
    // list keeps the rows that were showing in place, and the new widget lands above them.)
    var knownWidgets by remember { mutableStateOf<Set<Int>>(widgets.mapTo(HashSet()) { it.id }) }
    LaunchedEffect(widgets) {
        // A new widget at the top or bottom of the list: show it. Added above a divider, it
        // lands where the divider was, already in view.
        val added = widgets.filter { it.id !in knownWidgets }.map { it.slot }
        knownWidgets = widgets.mapTo(HashSet()) { it.id }
        when {
            WidgetSlot.TOP in added -> listState.animateScrollToItem(0)
            WidgetSlot.BOTTOM in added -> listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1)
        }
    }

    val openShadeOnSwipe = remember(listState) {
        SwipeDownToOpenShade(
            listState = listState,
            thresholdPx = with(density) { 48.dp.toPx() },
            onThresholdReached = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
            onTrigger = { expandNotificationShade(context) },
        )
    }

    fun resetToTop() {
        // First, as it may bring back the folder the app came from.
        drag.cancel()
        openFolder = null
        folderBehind = null
        trashedApp = null
        askingNotificationAccess = false
        licensesOpen = false
        newFolder = null
        sheetWidgetSlot = null
        resizingWidget = null
        newWidget = null
        widgetDragId = null
        widgetDragMoved = false
        widgetDrop = null
        scope.launch { listState.animateScrollToItem(0) }
    }

    fun commitSections(next: List<MainSection>) {
        if (next == sections.main) return
        settling = next
        actions.saveSections(next)
    }

    /** Puts [app] in a section of the main list, or in a new one right where the line showed it. */
    fun dropInSections(app: AppEntry, target: DropTarget) {
        val next = sections.main.afterDrop(app, target)
        commitSections(next)
        val moved = widgetsAfterDrop(widgets, sections.main.keys(), next.keys(), app.key, target, sections.groups.isNotEmpty())
        if (moved != widgets) actions.saveWidgets(moved)
    }

    /** Puts [app] and the app it was dropped [onto] in a folder, which then opens to be named. */
    fun createFolder(app: AppEntry, onto: AppEntry) {
        folderAnchorY = drag.boundsOf(DropTarget.App(onto.key))?.center?.y
        newFolder = actions.createGroup(newFolderName, listOf(app, onto))
    }
    // Once the folder is there: an open folder without apps closes.
    val newFolderReady = newFolder?.let(sections::group) != null
    LaunchedEffect(newFolder, newFolderReady) { if (newFolderReady) openFolder = newFolder }

    /** Puts [app] in a folder that opened while it was dragged, and is still open. */
    fun dropInFolder(app: AppEntry, target: DropTarget.InGroup) {
        val saved = sections.group(target.id)?.sections ?: return
        val next = target.place?.let { saved.afterDrop(app, it) }?.takeIf { it != saved }
        if (next != null) settlingFolder = target.id to next
        actions.addToGroup(target.id, app, next)
    }

    /**
     * [app], let go of at [from], flies to where it goes when it's dropped on [target]. On nothing in
     * particular, that's [otherwise].
     */
    fun land(app: AppEntry, from: Offset, target: DropTarget?, otherwise: LandingPlace = LandingPlace.InList(app.key)) {
        when (target) {
            is DropTarget.Slot -> landing.landOn(app, from, LandingPlace.OnButton(app.key))
            is DropTarget.App -> landing.landIn(app, from, landing.boundsOf(LandingPlace.InList(target.key)))
            is DropTarget.Group -> landing.landIn(app, from, LandingPlace.Folder(target.id))
            is DropTarget.InGroup -> landing.landOn(app, from, LandingPlace.InFolder(target.id, app.key))
            is DropTarget.Section, is DropTarget.NewSection, is DropTarget.NewFirstSection ->
                landing.landOn(app, from, LandingPlace.InList(app.key))
            DropTarget.Trash -> landing.landIn(app, from, drag.boundsOf(DropTarget.Trash))
            null -> landing.landOn(app, from, otherwise)
        }
    }

    /** The system ended the drag: the app goes back to [place]. */
    fun cancelDrag(place: LandingPlace) {
        drag.dragging?.takeIf { drag.moved }?.let { landing.landOn(it, drag.pointer, place) }
        drag.cancel()
    }

    fun onDrop(app: AppEntry, target: DropTarget?) {
        when (target) {
            is DropTarget.Slot -> actions.placeInSlot(app, target.index)
            is DropTarget.App -> sections.mainApps.firstOrNull { it.key == target.key }
                ?.let { createFolder(app, it) }
            is DropTarget.Group -> actions.addToGroup(target.id, app)
            is DropTarget.InGroup -> dropInFolder(app, target)
            is DropTarget.Section, is DropTarget.NewSection, is DropTarget.NewFirstSection ->
                dropInSections(app, target)
            DropTarget.Trash -> trashedApp = app
            null -> Unit
        }
    }

    /**
     * An app dragged out of folder [groupId] and dropped: the same as dropping a main-list
     * app, except that it leaves the folder. Dropped on nothing in particular, it just
     * leaves the folder. The new sections are saved before the app leaves the folder, so it
     * appears straight in its new place. On a round button's slot, it keeps its folder, to
     * return to when it leaves the button. [groupId] null: from the hidden apps, where leaving
     * means it's unhidden, or not from a folder at all (see onDropFromButton).
     */
    fun onDropFromFolder(app: AppEntry, groupId: String?, target: DropTarget?) {
        fun leave() {
            if (sections.hidden.any { it.key == app.key }) actions.setHidden(app, false) else actions.removeFromGroup(app)
        }
        when (target) {
            is DropTarget.Slot -> actions.placeInSlot(app, target.index)
            is DropTarget.App -> sections.mainApps.firstOrNull { it.key == target.key }
                ?.let { createFolder(app, it) }
            is DropTarget.Group -> if (target.id != groupId) actions.addToGroup(target.id, app)
            is DropTarget.InGroup -> dropInFolder(app, target)
            is DropTarget.Section, is DropTarget.NewSection, is DropTarget.NewFirstSection -> {
                dropInSections(app, target)
                leave()
            }
            // It stays in the folder unless the dialog then takes it out.
            DropTarget.Trash -> trashedApp = app
            null -> leave()
        }
    }

    /**
     * An app dragged off its round button and dropped: onto a slot, it moves there (swapping
     * with the app there). Anywhere else it leaves the buttons: dropped on nothing in
     * particular, back to where it was before (its folder, if that still exists); on a place
     * in the list or a folder, there, as if dragged out of a folder.
     */
    fun onDropFromButton(app: AppEntry, target: DropTarget?) {
        when (target) {
            is DropTarget.Slot -> actions.placeInSlot(app, target.index)
            // It stays on its button unless the dialog then takes it off.
            DropTarget.Trash -> trashedApp = app
            null -> actions.removeFromSlots(app)
            else -> {
                actions.removeFromSlots(app)
                onDropFromFolder(app, groupId = null, target)
            }
        }
    }

    /** Hides [app], wherever it is, or brings it back if it's hidden. */
    fun toggleHidden(app: AppEntry) {
        val hide = sections.hidden.none { it.key == app.key }
        // An app on a round button shows there even if it's hidden.
        if (hide && sections.buttons.any { it.key == app.key }) actions.removeFromSlots(app)
        actions.setHidden(app, hide)
    }

    // Screen-reader actions: what a sighted user does by dragging, for people who can't. They
    // go through the same drop handling, so they behave just like the drags. None shows on
    // screen; screen readers list them in their actions menu.
    val announcer = LocalView.current
    val resources = LocalResources.current
    /** Says [text] through the screen reader, confirming an action taken with it. */
    fun announce(text: String) = announcer.announceForAccessibility(text)
    fun a11yAction(label: String, run: () -> Unit) = CustomAccessibilityAction(label) { run(); true }
    /** Opens the home screen's sheet; a widget picked in it goes to [widgetSlot]. */
    fun sheetAction(widgetSlot: String = WidgetSlot.BOTTOM) =
        a11yAction(resources.getString(R.string.a11y_widgets_and_settings)) { sheetWidgetSlot = widgetSlot }
    /**
     * Putting [app] on a round button: on the next free one, or, when all are taken, in place of
     * one of them. [place] puts it in a slot (as a drop there would).
     */
    fun buttonActions(app: AppEntry, place: (slot: Int) -> Unit): List<CustomAccessibilityAction> {
        val buttons = sections.buttons
        if (buttons.any { it.key == app.key }) return emptyList()
        fun placeAt(slot: Int) {
            place(slot)
            announce(resources.getString(R.string.a11y_added_to_buttons, app.name))
        }
        return if (buttons.size < BUTTON_SLOTS) {
            listOf(a11yAction(resources.getString(R.string.a11y_add_to_buttons)) { placeAt(buttons.size) })
        } else {
            buttons.mapIndexed { slot, other ->
                a11yAction(resources.getString(R.string.a11y_replace_button, other.name)) { placeAt(slot) }
            }
        }
    }
    /** What dropping [app] on the trash offers. */
    fun trashActions(app: AppEntry) = listOf(
        a11yAction(resources.getString(if (sections.hidden.any { it.key == app.key }) R.string.unhide_app else R.string.hide_app)) {
            toggleHidden(app)
        },
        if (app.canUninstall) a11yAction(resources.getString(R.string.uninstall)) { uninstallApp(context, app) }
        else a11yAction(resources.getString(R.string.app_info)) { openAppInfo(context, app) },
    )
    /** Moving [app] from section [sectionIndex] of [all] to another; [drop] does it (as a drop there would). */
    fun sectionActions(app: AppEntry, sectionIndex: Int, all: List<MainSection>, drop: (DropTarget) -> Unit) = buildList {
        val alone = all[sectionIndex].apps.size == 1
        val last = all.lastIndex
        fun move(label: Int, target: DropTarget) = add(a11yAction(resources.getString(label)) {
            drop(target)
            announce(resources.getString(R.string.a11y_moved, app.name))
        })
        if (sectionIndex > 0) move(R.string.a11y_move_to_previous_section, DropTarget.Section(all[sectionIndex - 1].dividerId))
        if (sectionIndex < last) move(R.string.a11y_move_to_next_section, DropTarget.Section(all[sectionIndex + 1].dividerId))
        if (!(sectionIndex == 0 && alone)) move(R.string.a11y_move_to_new_first_section, DropTarget.NewFirstSection())
        if (!(sectionIndex == last && alone)) move(R.string.a11y_move_to_new_last_section, DropTarget.NewSection(null))
    }
    /** For an app in the main list's section [sectionIndex] of [mainSections]. */
    fun mainAppActions(app: AppEntry, sectionIndex: Int, mainSections: List<MainSection>) = buildList {
        addAll(sectionActions(app, sectionIndex, mainSections) { onDrop(app, it) })
        sections.groups.forEach { section ->
            val group = section.group
            add(a11yAction(resources.getString(R.string.a11y_add_to_folder, group.name)) {
                onDrop(app, DropTarget.Group(group.id))
                announce(resources.getString(R.string.a11y_added_to_folder, app.name, group.name))
            })
        }
        addAll(buttonActions(app) { onDrop(app, DropTarget.Slot(it)) })
        addAll(trashActions(app))
        add(sheetAction())
    }
    /** For an app in the open folder [groupId] (null: the hidden apps). */
    fun folderAppActions(app: AppEntry, groupId: String?) = buildList {
        if (groupId != null) {
            val folder = sections.group(groupId)?.sections.orEmpty()
            val index = folder.indexOfFirst { section -> section.apps.any { it.key == app.key } }
            if (index >= 0) {
                addAll(sectionActions(app, index, folder) { actions.saveFolderSections(groupId, folder.afterDrop(app, it)) })
            }
            add(a11yAction(resources.getString(R.string.a11y_remove_from_folder)) {
                onDropFromFolder(app, groupId, null)
                announce(resources.getString(R.string.a11y_removed_from_folder, app.name))
            })
        }
        addAll(buttonActions(app) { onDropFromFolder(app, groupId, DropTarget.Slot(it)) })
        addAll(trashActions(app))
    }
    /** For the round button in [slot] (0 is the bottom), showing [app]. */
    fun roundButtonActions(app: AppEntry, slot: Int) = buildList {
        add(a11yAction(resources.getString(R.string.a11y_remove_from_buttons)) {
            actions.removeFromSlots(app)
            announce(resources.getString(R.string.a11y_removed_from_buttons, app.name))
        })
        fun moveTo(label: Int, to: Int) = add(a11yAction(resources.getString(label)) {
            actions.placeInSlot(app, to)
            announce(resources.getString(R.string.a11y_moved, app.name))
        })
        if (slot < sections.buttons.lastIndex) moveTo(R.string.a11y_move_button_up, slot + 1)
        if (slot > 0) moveTo(R.string.a11y_move_button_down, slot - 1)
        addAll(trashActions(app))
    }

    // Home while already home, or Back: close everything and return to the top.
    LaunchedEffect(homePressed) { homePressed.collect { resetToTop() } }
    BackHandler { resetToTop() }
    // An open folder already starts to make way for the home screen during a swipe.
    val folderBack = rememberBackGesture(enabled = openFolder != null) { resetToTop() }
    LaunchedEffect(preferencesRequested) {
        if (!preferencesRequested) return@LaunchedEffect
        resetToTop()
        sheetOpenings++
        sheetStartsWithOptions = true
        sheetWidgetSlot = WidgetSlot.BOTTOM
        onPreferencesOpened()
    }
    LaunchedEffect(sheetWidgetSlot) {
        if (sheetWidgetSlot != null) return@LaunchedEffect
        sheetStartsWithOptions = false
        // Only tried out, and not set.
        previewWallpaper = null
    }

    val entrance = remember { Entrance(play = welcomeStep == WelcomeStep.Entrance) }
    val entranceReady by rememberUpdatedState(setUp to sections)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(entrance) {
        if (entrance.finished) return@LaunchedEffect
        // Once the first-run setup has moved apps into their folders and sections, and it shows.
        snapshotFlow { entranceReady }.debounce(EntranceSettleTime).first { (ready, _) -> ready }
        lifecycle.withResumed {}
        val rows = listState.layoutInfo.visibleItemsInfo.map { it.key }.filter { key ->
            key == WELCOME_KEY || EntranceRowPrefixes.any { (key as? String)?.startsWith(it) == true }
        }
        val buttons = entranceReady.second.buttons.asReversed().map { "button:" + it.key }
        entrance.play(rows + buttons)
        actions.finishEntrance()
    }

    // The welcome message: there until dismissed, and then the greeting for a little while. After
    // that, while Sonet isn't the home app, a button to make it that.
    val welcomed = remember { welcomeStep != WelcomeStep.Done }
    var welcomeStage by remember { mutableStateOf(if (welcomed) WelcomeText.Hint else WelcomeText.None) }
    LaunchedEffect(welcomeStage) {
        if (welcomeStage != WelcomeText.Greeting) return@LaunchedEffect
        delay(GreetingTime)
        welcomeStage = WelcomeText.None
    }
    val welcomeText = if (welcomeStage == WelcomeText.None && !defaultHome) WelcomeText.SetAsHome else welcomeStage
    // Once there's been something there, the list glides down when it goes.
    val welcomeShown = remember { welcomed || !defaultHome }

    // A tick each time the dragged app moves over a new target.
    LaunchedEffect(drag) {
        snapshotFlow { drag.hovered }.collect {
            if (it != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
    // ...and each time the list rearranges under a drag.
    LaunchedEffect(drag.targetSection) {
        if (drag.moved) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    // Held over a folder for long enough, the app can be put in its place there: the folder opens.
    LaunchedEffect(drag) {
        snapshotFlow { drag.hovered }.collectLatest { target ->
            if (target !is DropTarget.Group) return@collectLatest
            delay(FolderOpenDelay)
            val app = drag.dragging ?: return@collectLatest
            val folder = currentSections.group(target.id) ?: return@collectLatest
            folderBehind = openFolder
            folderBehindAnchorY = folderAnchorY
            folderPlace = 1 - folderPlace
            folderAnchorY = drag.boundsOf(target)?.center?.y
            openFolder = target.id
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            drag.enter(
                id = target.id,
                folder = folderDrags[folderPlace],
                section = folder.sections.firstOrNull { section -> section.apps.any { it.key == app.key } }
                    ?.let { DropTarget.Section(it.dividerId) },
                onLeave = {
                    folderPlace = 1 - folderPlace
                    openFolder = folderBehind
                    folderAnchorY = folderBehindAnchorY
                    folderBehind = null
                },
            )
        }
    }

    fun updateWidgetDrop() {
        val id = widgetDragId ?: return
        widgetDrop = nearestWidgetDrop(widgets, id, widgetSlots, itemBounds, widgetPointerY)
    }
    // A lambda, not ::updateWidgetDrop: references to a local function are all equal, so the state
    // would keep the first one, with the widgets there were then.
    val currentUpdateWidgetDrop by rememberUpdatedState { updateWidgetDrop() }
    // A tick each time a dragged widget's landing place changes.
    LaunchedEffect(widgetDrop?.first) {
        if (widgetDragMoved && widgetDrop != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    // While dragging near the top or bottom edge, scroll the list so far-away targets are reachable.
    LaunchedEffect(drag.moved, widgetDragMoved) {
        if (!drag.moved && !widgetDragMoved) return@LaunchedEffect
        val edge = with(density) { AutoScrollEdge.toPx() }
        while (isActive && (drag.moved || widgetDragMoved)) {
            val y = if (widgetDragMoved) widgetPointerY else drag.pointer.y
            // Not while an app is held over the round buttons' slots or the trash, near the edges.
            val overButtons = !widgetDragMoved && (buttonsArea.contains(drag.pointer) || drag.hovered == DropTarget.Trash)
            val speed = when {
                // An open folder scrolls by itself.
                overButtons || (drag.inFolder && !widgetDragMoved) -> 0f
                else -> edgeScrollSpeed(y, edge, screenHeight)
            }
            if (speed != 0f) {
                listState.scrollBy(speed * AutoScrollStep)
                if (widgetDragMoved) {
                    currentUpdateWidgetDrop()
                } else {
                    drag.updateHover()
                }
            }
            // The list is still moving back to its place after the sheet.
            if (newWidget != null && widgetDragMoved) currentUpdateWidgetDrop()
            withFrameNanos { }
        }
    }

    val shelfDrag = remember(density) {
        val moveThreshold = with(density) { 16.dp.toPx() }
        object : ShelfDrag {
            override fun onStart(info: AppWidgetProviderInfo, at: Offset, picture: suspend () -> ImageBitmap) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val held = NewWidgetDrag(info, at)
                newWidget = held
                scope.launch { held.picture = runCatching { picture() }.getOrNull() }
            }

            override fun onMove(to: Offset) {
                val held = newWidget ?: return
                held.pointer = to
                widgetPointerY = to.y
                if (!held.moved && (to - held.start).getDistance() > moveThreshold) {
                    held.moved = true
                    resizingWidget = null
                    widgetDragId = NEW_WIDGET
                    widgetDragMoved = true
                }
                if (held.moved) currentUpdateWidgetDrop()
            }

            override fun onEnd(canceled: Boolean) {
                val held = newWidget ?: return
                val drop = widgetDrop?.first
                newWidget = null
                if (!held.moved) return
                widgetDragId = null
                widgetDragMoved = false
                widgetDrop = null
                // Canceled, the sheet comes back.
                if (canceled || drop == null) return
                sheetWidgetSlot = null
                currentOnAddWidget(held.info, drop.slot, drop.index)
            }
        }
    }

    // Room for the status bar even while it's hidden, so the list doesn't jump when it shows.
    val statusBarPadding = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues()
    val sideInset = ((with(density) { screenWidth.toDp() } - MaxListWidth) / 2).coerceAtLeast(0.dp)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
    // The round buttons are as far from the bottom of the screen as from its side, which clears
    // the gesture bar. Navigation buttons are taller, and can be tapped: they need a gap.
    val navBarHeight = navBarPadding.calculateBottomPadding()
    val hasNavButtons = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding() > 0.dp
    val buttonsBottom = if (hasNavButtons) navBarHeight + NavButtonsGap else navBarHeight.coerceAtLeast(ButtonsMargin)
    val bottomWidgets = shownWidgets.any { (w, _) -> effectiveSlot(w, widgetSlots) == WidgetSlot.BOTTOM }
    // The last app or folder is right above the lowest round button.
    val listBottom by animateDpAsState(
        targetValue = if (bottomWidgets || welcomeText != WelcomeText.None) navBarHeight + TallListBottom
        else buttonsBottom + RoundButtonSize,
        // The list only glides down after the welcome; otherwise its rows animate by themselves.
        animationSpec = if (welcomeShown) tween(ListBottomMillis) else snap(),
        label = "listBottom",
    )

    // A folder (or the hidden apps) is open over the home screen. Not while an app dragged out
    // of it is on its way into the list: the home screen comes back for the drop. Unless it's held
    // over a folder there, which opens.
    val folderShown = openFolder != null && (drag.dragging == null || drag.inFolder)
    val homeFadeWhenOpen by animateFloatAsState(
        targetValue = if (folderShown) 1f else 0f,
        // Away at once when a folder opens; back only once the folder has (almost) gone.
        animationSpec = if (folderShown) tween(FolderFadeOutMillis)
        else tween(FolderFadeInMillis, delayMillis = FolderFadeInDelayMillis),
        label = "homeFade",
    )
    val homeFade = if (homeFadeWhenOpen == 0f) 0f else homeFadeWhenOpen * (1f - FolderBackShare * folderBack.progress)
    // How far the home screen has shrunk away behind the folder.
    val homeShrinkWhenOpen = animateFloatAsState(if (folderShown) 1f else 0f, Motion.Large, label = "homeShrink")
    val homeShrink = { homeShrinkWhenOpen.value * (1f - FolderBackShare * folderBack.progress) }
    // An app or widget is being dragged, not just held.
    val dragging = (drag.dragging != null && drag.moved) || draggingInFolder || widgetDragMoved
    // The status bar goes away while something is dragged (the system animates it), and comes
    // back afterward unless "Status bar" is off, keeping it hidden anyway.
    val view = LocalView.current
    LaunchedEffect(dragging, hideStatusBar) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (dragging) controller.hide(WindowInsetsCompat.Type.statusBars())
        else if (!hideStatusBar) controller.show(WindowInsetsCompat.Type.statusBars())
    }

    // No tint over the wallpaper, unless the user asks for one ("Shadow") to keep the
    // list readable on busy images: see WallpaperScrim. Fades in and out when the setting changes.
    val scrim by animateColorAsState(if (strongOverlay) contrast.scrim else contrast.scrim.copy(alpha = 0f), label = "scrim")
    CompositionLocalProvider(
        LocalAppListStyle provides appListStyle,
        LocalColoredIcons provides (coloredIcons && appListStyle.showsIcons),
        LocalIconShape provides iconShape,
        LocalSectionLineColor provides wallpaperStyle.text,
        LocalListContents provides listContents,
        LocalLanding provides landing,
        LocalLocked provides locked,
        LocalDottedApps provides if (notificationDots) dottedApps else emptySet(),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { screenHeight = it.height; screenWidth = it.width }
                // Behind the sheet, out of reach of screen readers too, as of fingers.
                .then(if (sheetWidgetSlot != null) Modifier.clearAndSetSemantics {} else Modifier)
                // While a widget shows its resize frame, touching anywhere else puts the frame
                // away. The touch itself still does what it would (scroll, open an app...).
                .pointerInput(resizingWidget) {
                    if (resizingWidget == null) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val frame = widgetFrames[resizingWidget] ?: Rect.Zero
                        if (!frame.inflate(with(density) { 32.dp.toPx() }).contains(down.position)) resizingWidget = null
                    }
                }
        ) {
            WallpaperPreviewImage(wallpaperPreview, Modifier.matchParentSize())
            WallpaperScrim(scrim, centered = appListStyle == AppListStyle.Centered, Modifier.matchParentSize())
            // The home screen's list (apps and widgets) and each round button shrink and fade
            // away on their own while a folder is open, and are hidden from screen readers.
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    // A subtler shrink than the round buttons': the list is much bigger.
                    .homeContent(folderShown, homeFade, homeShrink, shrink = 0.04f)
                    .graphicsLayer {
                        val scale = 1f - SheetListShrink * sheetShrink.value
                        scaleX = scale
                        scaleY = scale
                        if (sheetCover.value > 0f) {
                            translationY = -listState.layoutInfo.liftAbove(
                                top = size.height - sheetCover.value - SheetListGap.toPx(),
                                scale = scale,
                            )
                        }
                    }
                    .then(if (swipeDown) Modifier.nestedScroll(openShadeOnSwipe) else Modifier)
                    .longPressOnEmptySpace(
                        areas = occupied,
                        minMillis = sheetPressMillis,
                        onLongPress = {
                            // Still resizing: the press is on the resize frame, whose handles reach
                            // outside the widget. One anywhere else has put the frame away already.
                            if (resizingWidget == null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                sheetWidgetSlot = emptySpaceSlot(it.y, widgetSlots, itemBounds)
                            }
                        },
                        onEnd = {},
                    ),
                // A short list sits at the bottom, within thumb reach. A list too long for the screen
                // starts from the top as usual, and scrolls down.
                verticalArrangement = Arrangement.Bottom,
                // Centering via content padding keeps the whole screen scrollable and swipeable.
                contentPadding = PaddingValues(
                    start = sideInset,
                    end = sideInset,
                    top = statusBarPadding.calculateTopPadding() + ListTopGap,
                    bottom = listBottom,
                ),
            ) {
                /** Dropping an app right above a widget in [slot]. Null where apps can't go: below the folders. */
                fun newSectionAbove(slot: String, widgetId: Int): DropTarget? = when {
                    mainSections.isEmpty() || slot == WidgetSlot.BOTTOM -> null
                    slot == WidgetSlot.TOP -> DropTarget.NewFirstSection(widgetId)
                    slot == WidgetSlot.FOLDERS -> DropTarget.NewSection(null, widgetId)
                    else -> DropTarget.NewSection(WidgetSlot.dividerId(slot), widgetId)
                }

                /**
                 * The widgets in [slot]. With a [gapBelow], the blank row after them is the space below
                 * the last one. Returns whether there are any.
                 */
                fun LazyListScope.widgetItems(slot: String, gapBelow: Boolean = false): Boolean {
                    val inSlot = shownWidgets.filter { (w, _) -> effectiveSlot(w, widgetSlots) == slot }
                    inSlot.forEachIndexed { index, (widget, info) ->
                        // The space above it is where a new section starts, as below the last one.
                        newSectionAbove(slot, widget.id)?.let { target ->
                            item(key = "above-widget:${widget.id}") {
                                EndGapRow(
                                    active = drag.hovered == target,
                                    lineOffset = WidgetVerticalPadding / 2,
                                    modifier = Modifier.animateItem().dropTarget(
                                        drag,
                                        target,
                                        extendAbovePx = with(density) {
                                            when {
                                                index > 0 -> WidgetVerticalPadding + WidgetEdgeDropZone
                                                slot == WidgetSlot.TOP -> EndDropZone
                                                else -> 0.dp
                                            }.toPx()
                                        },
                                        extendBelowPx = with(density) { (WidgetVerticalPadding + WidgetEdgeDropZone).toPx() },
                                    ),
                                )
                            }
                        }
                        item(key = "widget:${widget.id}") {
                            val occupiedKey = "widget:${widget.id}"
                            WidgetRow(
                                widget = widget,
                                info = info,
                                host = widgetHost,
                                onLongPress = if (locked) null else { _, y ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    // Held: the resize frame shows. Moved: the widget follows the finger instead.
                                    resizingWidget = widget.id
                                    widgetDragId = widget.id
                                    widgetDragMoved = false
                                    widgetDragStartY = y
                                    widgetPointerY = y
                                    val top = itemBounds[WidgetBoundsKeys.widget(widget.id)]?.top ?: y
                                    draggedWidgetTop = top
                                    widgetGrabOffset = y - top
                                },
                                onLongPressMove = { _, y ->
                                    widgetPointerY = y
                                    if (!widgetDragMoved && abs(y - widgetDragStartY) > with(density) { 16.dp.toPx() }) {
                                        widgetDragMoved = true
                                        if (resizingWidget == widget.id) resizingWidget = null
                                    }
                                    if (widgetDragMoved) updateWidgetDrop()
                                },
                                onLongPressEnd = { canceled ->
                                    val drop = widgetDrop?.first
                                    if (widgetDragMoved && !canceled && drop != null) {
                                        actions.saveWidgets(applyWidgetDrop(widgets, widget.id, drop, widgetSlots))
                                    }
                                    widgetDragId = null
                                    widgetDragMoved = false
                                    widgetDrop = null
                                },
                                pressed = widgetDragId == widget.id,
                                dragOffset = {
                                    if (widgetDragId == widget.id && widgetDragMoved) {
                                        widgetPointerY - widgetGrabOffset - draggedWidgetTop
                                    } else 0f
                                },
                                resizing = resizingWidget == widget.id,
                                onRemove = {
                                    resizingWidget = null
                                    actions.removeWidget(widget.id)
                                },
                                frameColor = wallpaperStyle.text,
                                onResize = { w, h ->
                                    actions.saveWidgets(widgets.map { if (it.id == widget.id) it.copy(width = w, height = h) else it })
                                },
                                onFrameBounds = { widgetFrames[widget.id] = it },
                                modifier = Modifier
                                    .animateItem()
                                    .entrance(entrance, "widget:${widget.id}")
                                    // Drawn above the rest of the list while dragged.
                                    .zIndex(if (widgetDragId == widget.id) 1f else 0f)
                                    .tracked(itemBounds, WidgetBoundsKeys.widget(widget.id)) {
                                        if (widgetDragId == widget.id) draggedWidgetTop = it.top
                                    },
                                // Only the widget counts as occupied: beside a narrow widget is empty
                                // space, where a long press opens the home screen's sheet.
                                widgetModifier = Modifier.occupies(occupied, occupiedKey).listContent(widget.id),
                                bottomPadding = if (gapBelow && index == inSlot.lastIndex) 0.dp else WidgetVerticalPadding,
                            )
                        }
                    }
                    return inSlot.isNotEmpty()
                }

                /** How far up a gap reaches: a little over the widget right above it, if there is one. */
                fun belowWidgetPx(widgetAbove: Boolean) = with(density) { (if (widgetAbove) WidgetEdgeDropZone else 0.dp).toPx() }
                val topWidgets = shownWidgets.any { (w, _) -> effectiveSlot(w, widgetSlots) == WidgetSlot.TOP }

                widgetItems(WidgetSlot.TOP)

                // The empty space above the first app is where a new first section starts.
                if (mainSections.isNotEmpty()) {
                    item(key = "start-gap") {
                        StartGapRow(
                            active = drag.hovered == DropTarget.NewFirstSection(),
                            lineOffset = FoldersGap / 2,
                            modifier = Modifier.animateItem().tracked(itemBounds, WidgetBoundsKeys.START_GAP).dropTarget(
                                drag,
                                DropTarget.NewFirstSection(),
                                // Below a widget, only the gap between it and the first app.
                                extendAbovePx = with(density) { (if (topWidgets) WidgetVerticalPadding + WidgetEdgeDropZone else EndDropZone).toPx() },
                            ),
                        )
                    }
                }

                mainSections.forEachIndexed { sectionIndex, section ->
                    val sectionTarget = DropTarget.Section(section.dividerId)
                    if (sectionIndex > 0 && section.dividerId != null) {
                        val dividerId: String = section.dividerId
                        val belowWidget = widgetItems(WidgetSlot.beforeDivider(dividerId), gapBelow = true)
                        item(key = "divider:$dividerId") {
                            // Not draggable (sections are in alphabetical order, so moving the
                            // gap would only confuse): a long press opens the home screen's
                            // sheet, where a widget picked goes right here, between the sections.
                            DividerRow(
                                gestures = Modifier.longPress(
                                    key = dividerId,
                                    minMillis = sheetPressMillis,
                                    onLongPress = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        sheetWidgetSlot = WidgetSlot.beforeDivider(dividerId)
                                    },
                                    onEnd = {},
                                ),
                                // An app hovering over it to start a new section here.
                                active = drag.hovered == DropTarget.NewSection(dividerId),
                                // As much space below a widget as above it.
                                height = if (belowWidget) WidgetVerticalPadding else DividerHeight,
                                modifier = Modifier
                                    // For screen readers: a heading starting the next section,
                                    // to jump between sections, with the long press's sheet.
                                    .semantics {
                                        heading()
                                        contentDescription = resources.getString(R.string.a11y_section, sectionIndex + 1)
                                        customActions = listOf(sheetAction(WidgetSlot.beforeDivider(dividerId)))
                                    }
                                    .animateItem()
                                    .dropTarget(drag, DropTarget.NewSection(dividerId), extendAbovePx = belowWidgetPx(belowWidget))
                                    .tracked(itemBounds, WidgetBoundsKeys.divider(dividerId))
                                    .occupies(occupied, "divider:$dividerId"),
                            )
                        }
                    }
                    items(section.apps, key = { app -> "app:" + app.key }) { app ->
                        val isDragged = drag.dragging?.key == app.key
                        // Keep the dragged row composed even if auto-scroll moves it off-screen,
                        // otherwise its gesture would be canceled mid-drag.
                        val pinnable = LocalPinnableContainer.current
                        DisposableEffect(isDragged) {
                            val handle = if (isDragged) pinnable?.pin() else null
                            onDispose { handle?.release() }
                        }
                        val rowKey = "app:" + app.key
                        ListRow(
                            title = app.name,
                            stateDescription = appState(app),
                            dot = hasDot(app),
                            trailing = { AppMark(app, wallpaperStyle) },
                            style = wallpaperStyle,
                            onClick = { launchApp(context, app) },
                            gestures = Modifier.longPressDrag(
                                key = app.key,
                                enabled = !locked,
                                onLongPress = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    landing.cancel()
                                    drag.start(app, it, sectionTarget)
                                },
                                onDrag = { drag.move(it) },
                                // Dragged: drop it. Held still: nothing happens.
                                onRelease = {
                                    drag.finish()?.let { (dropped, target) ->
                                        land(dropped, drag.pointer, target)
                                        onDrop(dropped, target)
                                    }
                                },
                                onCancel = { cancelDrag(LandingPlace.InList(app.key)) },
                            ),
                            leading = { AppIcon(app) },
                            landingPlace = LandingPlace.InList(app.key),
                            onClickLabel = stringResource(R.string.a11y_open),
                            accessibilityActions = mainAppActions(app, sectionIndex, mainSections),
                            // Highlighted when another app hovers over it; held, it shrinks and fades a little.
                            highlighted = drag.hovered == DropTarget.App(app.key),
                            pressed = isDragged && !drag.moved,
                            dimmed = isDragged && drag.moved,
                            modifier = Modifier
                                .animateItem()
                                .entrance(entrance, rowKey)
                                // All across the screen, so it's easy to hit.
                                .dropTarget(drag, DropTarget.App(app.key), edge = sectionTarget),
                            // Beside the name is empty space, where a long press opens the sheet.
                            contentModifier = Modifier.occupies(occupied, rowKey),
                        )
                    }
                }

                val widgetAboveFolders = widgetItems(WidgetSlot.FOLDERS, gapBelow = sections.main.isNotEmpty())

                // Folders come after all sections, set apart from them.
                if (sections.main.isNotEmpty() && sections.groups.isNotEmpty()) {
                    item(key = WidgetBoundsKeys.FOLDERS_GAP) {
                        GapRow(
                            // Below a widget, as much space as above it: folders' own is less than apps'.
                            height = if (widgetAboveFolders) WidgetVerticalPadding + RowVerticalPadding - FolderRowVerticalPadding else FoldersGap,
                            active = drag.hovered == DropTarget.NewSection(null),
                            modifier = Modifier
                                .animateItem()
                                .dropTarget(drag, DropTarget.NewSection(null), extendAbovePx = belowWidgetPx(widgetAboveFolders))
                                .tracked(itemBounds, WidgetBoundsKeys.FOLDERS_GAP),
                        )
                    }
                }

                // No folders: the empty space below the last app is where a new last section starts.
                if (mainSections.isNotEmpty() && sections.groups.isEmpty()) {
                    item(key = "end-gap") {
                        EndGapRow(
                            active = drag.hovered == DropTarget.NewSection(null),
                            lineOffset = FoldersGap / 2,
                            modifier = Modifier.animateItem().dropTarget(
                                drag,
                                DropTarget.NewSection(null),
                                extendBelowPx = with(density) { (if (bottomWidgets) WidgetVerticalPadding else EndDropZone).toPx() },
                            ),
                        )
                    }
                }

                items(sections.groups, key = { "group:" + it.group.id }) { section ->
                    val group = section.group
                    val rowKey = "group:" + group.id
                    val dot = section.apps.any { hasDot(it) }
                    ListRow(
                        title = group.name,
                        dot = dot,
                        style = wallpaperStyle.forFolder(appListStyle),
                        onClick = {
                            folderAnchorY = drag.boundsOf(DropTarget.Group(group.id))?.center?.y
                            openFolder = group.id
                        },
                        // Only apps have icons.
                        leading = null,
                        landingPlace = LandingPlace.Folder(group.id),
                        verticalPadding = FolderRowVerticalPadding,
                        onClickLabel = stringResource(R.string.a11y_open_folder),
                        accessibilityActions = listOf(sheetAction()),
                        stateDescription = listOfNotNull(
                            pluralStringResource(R.plurals.a11y_folder_state, section.apps.size, section.apps.size),
                            if (dot) stringResource(R.string.a11y_has_notifications) else null,
                        ).joinToString(),
                        highlighted = drag.hovered == DropTarget.Group(group.id),
                        modifier = Modifier.animateItem().entrance(entrance, rowKey).dropTarget(drag, DropTarget.Group(group.id)),
                        contentModifier = Modifier.occupies(occupied, rowKey),
                    )
                }

                // Marks where the apps end: a long press below it adds widgets at the bottom. Folders
                // are closer together than apps, so widgets right below them need more space.
                item(key = WidgetBoundsKeys.CONTENT_END) {
                    val space = if (bottomWidgets && sections.groups.isNotEmpty()) FoldersWidgetGap else 0.dp
                    Box(Modifier.fillMaxWidth().height(space).tracked(itemBounds, WidgetBoundsKeys.CONTENT_END))
                }
                widgetItems(WidgetSlot.BOTTOM)
                // Marks the end of the list, where a widget dropped at the bottom goes.
                item(key = WidgetBoundsKeys.LIST_END) {
                    Box(Modifier.fillMaxWidth().height(0.dp).tracked(itemBounds, WidgetBoundsKeys.LIST_END))
                }
                if (welcomeShown || welcomeText != WelcomeText.None) {
                    item(key = WELCOME_KEY) {
                        WelcomeItem(
                            text = welcomeText,
                            style = wallpaperStyle,
                            buttonFill = buttonColors.fill,
                            buttonContent = buttonColors.content,
                            onDismiss = {
                                // Saved first: the greeting isn't worth repeating.
                                actions.dismissWelcome()
                                welcomeStage = WelcomeText.Greeting
                            },
                            onSetAsHome = onAskForDefaultHome,
                            modifier = Modifier.entrance(entrance, WELCOME_KEY),
                        )
                    }
                }
            }

            // With no status bar, the top of the screen opens the notification shade, a bar says
            // there are notifications, and a text that the battery is low. Android keeps taps on the
            // status bar to itself, so with it there, the space below it doesn't open the shade either.
            if (hideStatusBar) TopTapArea(
                showBar = notificationDots && shadeHasNotifications,
                showLowBattery = batteryLow,
                covered = openFolder != null || dragging,
                // These take the focus too, but leave the top of the screen as it is.
                ownPopupOpen = trashedApp != null || askingNotificationAccess || licensesOpen,
                style = wallpaperStyle,
                buttonColors = buttonColors,
                statusBarHeight = statusBarPadding.calculateTopPadding(),
                iconCenter = sideInset + homeListPadding(appListStyle) + IconSize / 2,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .then(if (folderShown) Modifier.clearAndSetSemantics { } else Modifier),
            )

            // The round buttons, from the bottom up. While an app is dragged, the free slots are
            // there too, showing once the finger nears the corner.
            val appDragged = drag.dragging != null && drag.moved
            // Derived, so that not every move of the finger composes all this again.
            val nearButtons by remember(drag, density) {
                val distance = with(density) { SlotRevealDistance.toPx() }
                derivedStateOf { drag.dragging != null && drag.moved && buttonsArea.inflate(distance).contains(drag.pointer) }
            }
            // Not while a widget is resized, as they could cover its handles. A widget is also held first
            // to move it, so they only come back once it's dropped.
            AnimatedVisibility(
                visible = resizingWidget == null && (widgetDragId == null || widgetDragId == NEW_WIDGET),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(end = ButtonsMargin, bottom = buttonsBottom)
                    // Above the sheet while it's open, like the list: changes to them show there
                    // too. The top one stays on the screen, even if there's no room for them all.
                    .graphicsLayer {
                        if (sheetCover.value > 0f) {
                            val bottom = buttonsBottom.toPx()
                            val room = screenHeight - bottom - size.height - statusBarPadding.calculateTopPadding().toPx() - SheetListGap.toPx()
                            translationY = -(sheetCover.value + SheetListGap.toPx() - bottom).coerceAtMost(room).coerceAtLeast(0f)
                        }
                    }
                    .onGloballyPositioned { buttonsArea = it.boundsInRoot() },
                enter = fadeIn(tween(ButtonsFadeMillis)) + scaleIn(Motion.Small, initialScale = ButtonsHiddenScale),
                exit = fadeOut(tween(ButtonsFadeMillis)) + scaleOut(Motion.Exit, targetScale = ButtonsHiddenScale),
            ) {
            Column(
                // Colored icons are smaller than the round buttons, in the same places: closer
                // together, so they're about as far apart as the buttons look.
                verticalArrangement = Arrangement.spacedBy(if (LocalColoredIcons.current) ColoredButtonGap else RoundButtonGap),
                horizontalAlignment = Alignment.End,
            ) {
                val slots = if (appDragged) BUTTON_SLOTS else sections.buttons.size
                for (slot in slots - 1 downTo 0) {
                    val app = sections.buttons.getOrNull(slot)
                    // Keyed by app, so a button being dragged keeps its gesture when the free
                    // slots appear above it (or the buttons move).
                    key(app?.key ?: "free-slot-$slot") {
                    val target = DropTarget.Slot(slot)
                    val slotModifier = Modifier
                        .homeContent(folderShown, homeFade, homeShrink)
                        .then(if (app == null) Modifier else Modifier.entrance(entrance, "button:" + app.key))
                        .dropTarget(drag, target)
                    if (app == null) {
                        EmptySlot(
                            visible = nearButtons,
                            highlighted = drag.hovered == target,
                            color = wallpaperStyle.text,
                            modifier = slotModifier,
                        )
                    } else {
                            AppButton(
                                app = app,
                                buttonColors = buttonColors,
                                dotColor = contrast.dot,
                                glow = scrim,
                                highlighted = drag.hovered == target && drag.dragging?.key != app.key,
                                dimmed = drag.dragging?.key == app.key && drag.moved,
                                // Hold and drag: onto another slot to move it there, or anywhere
                                // else to take it off (into the list, or the folder it's dropped on).
                                gestures = Modifier.longPressDrag(
                                    key = app.key,
                                    enabled = !locked,
                                    onLongPress = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        landing.cancel()
                                        drag.start(app, it, section = null)
                                    },
                                    onDrag = { drag.move(it) },
                                    onRelease = {
                                        drag.finish()?.let { (dropped, target) ->
                                            land(dropped, drag.pointer, target)
                                            onDropFromButton(dropped, target)
                                        }
                                    },
                                    onCancel = { cancelDrag(LandingPlace.OnButton(app.key)) },
                                ),
                                modifier = slotModifier,
                                accessibilityActions = roundButtonActions(app, slot),
                            ) { launchApp(context, app) }
                    }
                    }
                }
            }
            }

            // Behind an open folder, over the traces of the home screen. Comes and goes with them.
            if (homeFade > 0f) {
                WallpaperScrim(
                    contrast.folderScrim,
                    centered = appListStyle == AppListStyle.Centered,
                    Modifier.matchParentSize().graphicsLayer { alpha = homeFade },
                    fadeY = FolderScrimFadeY,
                )
            }

            // Drawn in this window (not as a dialog), so an app can be dragged out of it
            // straight into the list.
            repeat(2) { place ->
                key(place) {
                    val inFront = place == folderPlace
                    val folder = if (inFront) openFolder else folderBehind
                    fun close() { if (place == folderPlace) openFolder = null else folderBehind = null }
                    FolderPopupHost(
                        sections = sections,
                        openFolder = folder,
                        anchorY = if (inFront) folderAnchorY else folderBehindAnchorY,
                        back = { if (inFront) folderBack.progress else 0f },
                        nameFolder = newFolder,
                        onNaming = { newFolder = null },
                        style = wallpaperStyle,
                        onClose = ::close,
                        onRename = { group, name -> actions.renameGroup(group.id, name) },
                        onSaveSections = { group, next -> actions.saveFolderSections(group.id, next) },
                        locked = locked,
                        onLongPressEmptySpace = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            sheetWidgetSlot = WidgetSlot.BOTTOM
                        },
                        // Not closed before the finger lifts: that would cut the gesture short.
                        onLongPressEnd = ::close,
                        inside = folderDrags[place],
                        droppedSections = settlingFolder?.takeIf { it.first == folder }?.second,
                        drag = drag,
                        onDropOut = { app, groupId, target ->
                            land(app, drag.pointer, target)
                            onDropFromFolder(app, groupId, target)
                        },
                        appActions = { app -> folderAppActions(app, folder.takeIf { it != HIDDEN_APPS }) },
                        onDraggingInside = { draggingInFolder = it },
                    )
                }
            }

            // Where a dragged app can be dropped to hide or uninstall it: above an open folder
            // too, and in line with the round buttons.
            EmptySlot(
                visible = appDragged || draggingInFolder,
                highlighted = drag.hovered == DropTarget.Trash,
                color = wallpaperStyle.text,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = statusBarPadding.calculateTopPadding() + TrashTopGap, end = ButtonsMargin)
                    .dropTarget(drag, DropTarget.Trash),
            ) {
                TrashIcon(open = drag.hovered == DropTarget.Trash, color = wallpaperStyle.text)
            }

            // Where a dragged widget would land: a line in the middle of the gap. It fades from one
            // gap to the next, and out where it last was.
            val lineAt = widgetDrop?.takeIf { widgetDragMoved }
            updateTransition(lineAt, label = "widgetLine").Crossfade(
                modifier = Modifier.matchParentSize(),
                animationSpec = tween(LineFadeMillis),
                contentKey = { it?.first },
            ) { place ->
                val middle = remember { floatArrayOf(Float.NaN) }
                // As big as the screen: what's outside would be cut off while it fades.
                Box(Modifier.fillMaxSize()) {
                    if (place != null) {
                        DropLine(
                            wallpaperStyle.text,
                            Modifier
                                .offset {
                                    if (lineAt?.first == place.first || middle[0].isNaN()) {
                                        middle[0] = listContents.middleAround(place.second, DropLineEdge.toPx(), without = widgetDragId)
                                    }
                                    IntOffset(0, (middle[0] - DropLineHeight.toPx() / 2).roundToInt())
                                }
                                .padding(horizontal = sideInset + homeListPadding(appListStyle)),
                        )
                    }
                }
            }

            // The app (icon or name) following the finger while dragging.
            val dragged = drag.dragging
            if (dragged != null && drag.moved) {
                DragGhost(dragged, pointer = { drag.pointer }, style = wallpaperStyle, iconSize = DragIconSize)
            }
            LandingGhost(landing, wallpaperStyle, DragIconSize)

            // Nothing can be touched until the entrance is over.
            if (!entrance.finished) Box(Modifier.matchParentSize().pointerInput(Unit) {})
        }
    }

    sheetWidgetSlot?.let { slot ->
        key(sheetOpenings) {
        LauncherPreferencesSheet(
            // Someone who pressed that long for it is after the preferences.
            startWithOptions = sheetStartsWithOptions || locked,
            onOpenness = { sheetOpenness = it },
            onHeight = { sheetHeight = it },
            appListStyle = appListStyle,
            onAppListStyleChange = actions::setAppListStyle,
            strongOverlay = strongOverlay,
            onStrongOverlayChange = actions::setStrongOverlay,
            swipeDown = swipeDown,
            onSwipeDownChange = actions::setSwipeDown,
            highContrastText = highContrastText,
            onHighContrastTextChange = actions::setHighContrastText,
            locked = locked,
            onLockedChange = { on ->
                actions.setLocked(on)
                toast = if (on) null else R.string.unlocked
            },
            onLocked = { sheetWidgetSlot = null; toast = R.string.locked },
            hideStatusBar = hideStatusBar,
            onHideStatusBarChange = actions::setHideStatusBar,
            iconShape = iconShape,
            onIconShapeChange = actions::setIconShape,
            notificationDots = notificationDots,
            onNotificationDotsChange = { on ->
                if (on && !NotificationDots.hasAccess(context)) askingNotificationAccess = true
                else actions.setNotificationDots(on)
            },
            currentWallpaper = currentWallpaper,
            previewWallpaper = previewWallpaper,
            onPreviewWallpaper = { previewWallpaper = it },
            onSetWallpaper = { wallpaper ->
                settingWallpaper = wallpaper
                previewWallpaper = null
                actions.setWallpaper(wallpaper)
            },
            onMoreWallpapers = { openWallpaperSettings(context) },
            onChangeFontSize = { openFontSizeSettings(context) },
            widgetHost = widgetHost,
            onPickWidget = { sheetWidgetSlot = null; onAddWidget(it, slot, null) },
            widgetDrag = shelfDrag.takeUnless { locked },
            away = newWidget?.moved == true,
            onShowHiddenApps = if (sections.hidden.isEmpty()) null else {
                { sheetWidgetSlot = null; folderAnchorY = null; openFolder = HIDDEN_APPS }
            },
            version = remember { appVersion(context) },
            onOpenAppInfo = { openOwnAppInfo(context) },
            onOpenAuthorSite = { openAuthorSite(context) },
            onOpenGitHub = { openGitHub(context) },
            onOpenPrivacyPolicy = { openPrivacyPolicy(context) },
            onShowLicenses = { licensesOpen = true },
            onDismiss = { sheetWidgetSlot = null },
        )
        }
    }

    newWidget?.let { held -> if (held.moved) NewWidgetGhost(held) }

    // Above the sheet, which may still be open.
    TopToast(toast, onTimeout = { toast = null })

    if (askingNotificationAccess) {
        NotificationAccessDialog(
            onContinue = {
                askingNotificationAccess = false
                actions.setNotificationDots(true)
                openNotificationAccessSettings(context)
            },
            onDismiss = { askingNotificationAccess = false },
        )
    }

    if (licensesOpen) LicensesDialog(onDismiss = { licensesOpen = false })

    trashedApp?.let { app ->
        TrashDialog(
            app = app,
            hidden = sections.hidden.any { it.key == app.key },
            onToggleHidden = { trashedApp = null; toggleHidden(app) },
            onUninstall = { trashedApp = null; uninstallApp(context, app) },
            onAppInfo = { trashedApp = null; openAppInfo(context, app) },
            onDismiss = { trashedApp = null },
        )
    }
}

/**
 * A short [message] (a string resource; null for none) at the top of the screen, which goes away
 * by itself: [onTimeout] is when to stop showing it. Android's own toasts are always at the bottom, where the sheet is. Touches go through
 * it, and screen readers read it out.
 */
@Composable
private fun TopToast(message: Int?, onTimeout: () -> Unit) {
    // Still the last one while it goes away.
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    val currentOnTimeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        delay(ToastTime)
        currentOnTimeout()
    }
    // In the same place whether or not the status bar shows, and always below a camera at the top.
    val top = WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)
    Box(Modifier.fillMaxSize().windowInsetsPadding(top).padding(top = ToastTopGap), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
        ) {
            Text(
                shown?.let { stringResource(it) }.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** The round buttons, as they go away while a widget is resized. */
private const val ButtonsFadeMillis = 150
private const val ButtonsHiddenScale = 0.8f

private val ToastTopGap = 12.dp
private const val ToastTime = 2_500L

/**
 * How long a press opens the launcher preferences when they're locked.
 * A second less than the 5 that R.string.lock_text promises, on purpose: people tend to start
 * counting from 1 as they press down.
 */
private const val LockedPressMillis = 4_000L

/** At most how long setting a wallpaper takes: until then, its preview stays. */
private const val WallpaperSetMillis = 5_000L

/** A widget held in the sheet, and dragged out of it once it has [moved]. */
@Stable
private class NewWidgetDrag(val info: AppWidgetProviderInfo, val start: Offset) {
    var pointer by mutableStateOf(start)
    var moved by mutableStateOf(false)
    /** The widget as it looks in the sheet. */
    var picture by mutableStateOf<ImageBitmap?>(null)
}

/** What follows the finger while a new widget is dragged: its picture, centered on the finger. */
@Composable
private fun NewWidgetGhost(held: NewWidgetDrag) {
    val picture = held.picture ?: return
    Image(
        picture,
        contentDescription = null,
        modifier = Modifier
            .graphicsLayer {
                translationX = held.pointer.x - size.width / 2
                translationY = held.pointer.y - size.height / 2
                alpha = NewWidgetAlpha
            },
    )
}

/** So the line where the widget lands shows through. */
private const val NewWidgetAlpha = 0.85f

/** The least time for a press that opens the launcher preferences: 0 is a usual long press. */
private fun sheetPressMillis(locked: Boolean) = if (locked) LockedPressMillis else 0L

/**
 * Shows the open group (or the hidden apps) as a popup; closes itself if the folder disappears
 * (e.g. emptied). An app dragged out of it goes to [onDropOut] with its group (null: hidden).
 * Dragged inside it, an app moves between the folder's sections, or starts a new one, as in the
 * main list; but not onto another app, as there are no folders in folders.
 */
@Composable
private fun FolderPopupHost(
    sections: AppSections,
    openFolder: String?,
    anchorY: Float?,
    // How far the user has swiped back to close it, from 0 to 1.
    back: () -> Float,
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
    // The app being held in the folder, until it leaves the panel: from then on it's [drag]'s. Also
    // one that [drag] brought in, when the folder opened under it: then [drag] has the gesture.
    inside: DragState,
    // The folder's sections right after such an app was dropped in it, until they're saved.
    droppedSections: List<MainSection>?,
    drag: DragState,
    onDropOut: (app: AppEntry, groupId: String?, target: DropTarget?) -> Unit,
    // Screen-reader actions for an app in the folder (see folderAppActions).
    appActions: (AppEntry) -> List<CustomAccessibilityAction>,
    // Whether an app is being dragged and is still inside the folder.
    onDraggingInside: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    // The folder shown: the open one, or, while it animates away, the one just closed.
    var shownFolder by remember { mutableStateOf(openFolder) }
    if (openFolder != null) shownFolder = openFolder
    val isHidden = shownFolder == HIDDEN_APPS
    val group = shownFolder?.takeUnless { isHidden }?.let(sections::group)
    val apps = if (isHidden) sections.hidden else group?.apps.orEmpty()

    LaunchedEffect(openFolder, apps.isEmpty()) {
        if (openFolder != null && apps.isEmpty()) onClose()
    }
    val folderId = shownFolder ?: return
    val landing = LocalLanding.current
    if (apps.isEmpty()) return

    val occupied = remember(folderId) { OccupiedAreas() }
    var panel by remember { mutableStateOf(Rect.Zero) }
    // Where the held app was pressed, and whether it has been dragged out of the panel.
    var pressedAt by remember { mutableStateOf(Offset.Zero) }
    var draggedOut by remember(folderId) { mutableStateOf(false) }
    val heldApp = inside.dragging
    val draggingInside = heldApp != null && inside.moved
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
    LaunchedEffect(draggingInside) { onDraggingInside(draggingInside) }
    DisposableEffect(Unit) { onDispose { onDraggingInside(false) } }
    val outMargin = with(density) { DragOutMargin.toPx() }
    val endZone = with(density) { FolderEndDropZone.toPx() }
    SideEffect {
        inside.area = panel.inflate(outMargin).let { area -> if (group == null) area else area.copy(bottom = panel.bottom + endZone) }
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
    val flight = remember(landing) { landing?.let(::TitleFlight) }
    LaunchedEffect(flight, folderId, openFolder != null) {
        if (renaming || draggedOut) flight?.stop() else flight?.fly(folderId, open = openFolder != null)
    }
    DisposableEffect(flight) { onDispose { flight?.stop() } }
    // Grows out of the folder's row as the home screen shrinks away behind it, and the reverse on
    // closing.
    val screenHeight = LocalWindowInfo.current.containerSize.height.toFloat()
    val screenWidth = LocalWindowInfo.current.containerSize.width.toFloat()
    val originX = remember(landing, folderId, anchorY) {
        landing?.boundsOf(LandingPlace.Folder(folderId))?.takeIf { screenWidth > 0f }?.let { (it.center.x / screenWidth).coerceIn(0f, 1f) } ?: 0.5f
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
            scaleX = 1f - FolderBackShrink * progress
            scaleY = scaleX
            alpha = 1f - FolderBackShare * progress
            transformOrigin = origin
        },
        // In only once the home screen has (almost) gone; away at once on closing.
        enter = fadeIn(tween(FolderFadeInMillis, delayMillis = FolderFadeInDelayMillis)) +
            scaleIn(Motion.Large, initialScale = FolderStartScale, transformOrigin = origin),
        exit = fadeOut(tween(FolderFadeOutMillis)) +
            scaleOut(Motion.Exit, targetScale = FolderEndScale, transformOrigin = origin),
    ) {
    DisposableEffect(Unit) { onDispose { draggedOut = false } }
    val listState = rememberLazyListState()
    // As in the main list: near the top or bottom of the screen, a folder that's too long scrolls.
    LaunchedEffect(draggingInside) {
        val edge = with(density) { AutoScrollEdge.toPx() }
        while (isActive && inside.moved) {
            val speed = edgeScrollSpeed(inside.pointer.y, edge, screenHeight.roundToInt())
            if (speed != 0f && listState.scrollBy(speed * AutoScrollStep) != 0f) inside.updateHover()
            withFrameNanos { }
        }
    }
    val contents = remember(folderId) { ListContents() }
    CompositionLocalProvider(LocalListContents provides contents) {
    FolderPopup(
        title = title,
        anchorY = anchorY,
        sections = shownSections,
        listState = listState,
        onDismiss = onClose,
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
            if (group != null) EndGapRow(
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
                onClick = { onClose(); launchApp(context, app) },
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
                        },
                        onDrag = {
                            if (!draggedOut) {
                                inside.move(it)
                                val overTrash = inside.moved && drag.boundsOf(DropTarget.Trash)?.contains(it) == true
                                if (overTrash || !inside.area.contains(it)) {
                                    inside.cancel()
                                    draggedOut = true
                                    haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                    drag.start(app, pressedAt, section = null)
                                }
                            }
                            if (draggedOut) drag.move(it)
                        },
                        onRelease = {
                            if (!draggedOut) {
                                inside.finish()?.let { (dropped, target) ->
                                    landing?.landOn(dropped, inside.pointer, LandingPlace.InFolder(folderId, dropped.key))
                                    onDropInside(dropped, target)
                                }
                            } else {
                                // Stays [draggedOut], so unseen, until it has closed.
                                val dropped = drag.finish()
                                onClose()
                                dropped?.let { (dropped, target) -> onDropOut(dropped, group?.group?.id, target) }
                            }
                        },
                        onCancel = {
                            if (draggingInside && !draggedOut) landing?.landOn(app, inside.pointer, LandingPlace.InFolder(folderId, app.key))
                            inside.cancel()
                            if (draggedOut) drag.cancel()
                            draggedOut = false
                        },
                    )
                },
                leading = { AppIcon(app) },
                landingPlace = LandingPlace.InFolder(folderId, app.key),
                onClickLabel = stringResource(R.string.a11y_open),
                accessibilityActions = appActions(app),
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

    if (flight != null) FlyingTitle(flight, title, style.forFolder(LocalAppListStyle.current))

    // The held app follows the finger inside the folder too. Once it's dragged out, the main
    // list's drag takes over drawing it.
    if (heldApp != null && draggingInside && drag.dragging == null) {
        DragGhost(heldApp, pointer = { inside.pointer }, style = style, iconSize = DragIconSize)
    }
}

/**
 * An app's round button over the wallpaper: the chosen icon shape, filled in [buttonColors] (Quick
 * Settings' colors, flipped on light wallpapers) around the app's icon (in its own colors, with "Color
 * icons"). With "Shadow" on, a soft [glow] of the overlay's tint sits behind it (clear when the
 * setting is off). [gestures] (a long press to drag it) go after the tap, so a drag doesn't
 * also open the app. [highlighted] while another app is held over it; [dimmed] while it's the
 * one being dragged.
 */
@Composable
private fun AppButton(
    app: AppEntry,
    buttonColors: RoundButtonColors,
    dotColor: Color,
    glow: Color,
    highlighted: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
    gestures: Modifier,
    // For screen readers, standing in for dragging the button (see roundButtonActions).
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(if (highlighted) SlotHoverScale else 1f, label = "buttonScale")
    val alpha by animateFloatAsState(if (dimmed) 0.4f else 1f, label = "buttonAlpha")
    val (fill, content) = buttonColors
    val shape = LocalIconShape.current
    // With "Color icons" the app's whole icon, background and all, is the button: smaller,
    // centered in the button's place so the slots still line up. Otherwise, its glyph sits on
    // a filled button. Both are in the chosen shape.
    val colored = app.coloredIcon?.takeIf { LocalColoredIcons.current }
    // Not marked as a work or paused app to see, but screen readers say so.
    val state = appState(app)
    Box(
        // [modifier] first, so a scale in it (see homeContent) shrinks the button and its glow
        // together, towards the button's own center.
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
            .size(RoundButtonSize),
        contentAlignment = Alignment.Center,
    ) {
        val size = if (colored != null) ColoredButtonSize else RoundButtonSize
        Box(
            Modifier
                .wallpaperGlow(glow, size * 0.85f)
                .size(size)
                .clip(shape.toShape())
                .then(if (colored != null) Modifier else Modifier.background(fill))
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.a11y_open), onClick = onClick)
                .semantics {
                    if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
                    state?.let { stateDescription = it }
                }
                .then(gestures),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = colored ?: app.icon,
                contentDescription = app.name,
                modifier = Modifier.landingPlace(LandingPlace.OnButton(app.key)).size(if (colored != null) ColoredButtonSize else RoundButtonIconSize),
                colorFilter = if (colored != null) null else ColorFilter.tint(content),
            )
        }
        // A notification dot on the button's edge, at the top end, with a rim
        // in the icon's color so it stands out from the button and the wallpaper alike.
        val dotGrowth by dotGrowth(hasDot(app))
        Canvas(Modifier.size(size)) {
            // A spring can go a little past nothing.
            if (dotGrowth <= 0f) return@Canvas
            val out = this.size.width / 2 * shape.diagonalEdge
            val at = center + Offset(if (layoutDirection == LayoutDirection.Ltr) out else -out, -out)
            drawCircle(content, (ButtonDotRadius + ButtonDotRim).toPx() * dotGrowth, at)
            drawCircle(dotColor, ButtonDotRadius.toPx() * dotGrowth, at)
        }
    }
}

/** A round button's fill, and the color of what's on it. */
private data class RoundButtonColors(val fill: Color, val content: Color)

/**
 * The round buttons' colors, going with the list's text: light or dark like it, and with
 * [highContrast] (the "High contrast" preference) filled in the very same color.
 */
@Composable
private fun roundButtonColors(contrast: WallpaperContrast, highContrast: Boolean): RoundButtonColors {
    val dark = colorResource(android.R.color.system_accent1_900)
    val light = colorResource(android.R.color.system_accent1_100)
    val (fill, content) = if (contrast.darkText) dark to light else light to dark
    return RoundButtonColors(if (highContrast) contrast.strongestText else fill, content)
}

/**
 * The top of the screen while the status bar is hidden: tapping it opens the notification shade, as
 * does swiping down from there (which the list under it would otherwise see to).
 *
 * With [showBar], there's a small rounded bar where the status bar has its clock and notification
 * icons, in the color of the app list and centered over its icons ([iconCenter] from the screen's
 * edge, whether or not the list style shows them). With [showLowBattery], it says so on a pill
 * in the round buttons' colors, where the status bar has its battery icon, a little lower than
 * the bar. Both go away while something is over the home screen: see [uncovered], for
 * [covered] and [ownPopupOpen] too.
 */
@Composable
private fun TopTapArea(
    showBar: Boolean,
    showLowBattery: Boolean,
    covered: Boolean,
    ownPopupOpen: Boolean,
    style: RowStyle,
    buttonColors: RoundButtonColors,
    statusBarHeight: Dp,
    iconCenter: Dp,
    modifier: Modifier = Modifier,
) {
    val barAlpha by animateFloatAsState(if (showBar) 1f else 0f, tween(200), label = "notificationBar")
    val lowBatteryAlpha by animateFloatAsState(if (showLowBattery) 1f else 0f, tween(200), label = "lowBattery")
    val uncovered = uncovered(covered, ownPopupOpen)
    fun GraphicsLayerScope.show(shown: Float) {
        alpha = shown * uncovered.value
        scaleX = CoveredScale + (1f - CoveredScale) * uncovered.value
        scaleY = scaleX
    }
    val label = stringResource(R.string.notification_dots)
    val hasNotifications = stringResource(R.string.a11y_has_notifications)
    val lowBattery = stringResource(R.string.low_battery)
    val aligned = iconCenter - NotificationBarWidth / 2
    // A camera in that corner: start after it, as the clock does.
    val cutout = LocalView.current.rootWindowInsets?.displayCutout?.boundingRectTop
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val screen = LocalWindowInfo.current.containerSize.width
    val from = cutout?.let { if (rtl) screen - it.right else it.left } ?: 0
    val to = cutout?.let { if (rtl) screen - it.left else it.right } ?: 0
    val start = with(LocalDensity.current) {
        val overlaps = to > from && from.toDp() < aligned + NotificationBarWidth && to.toDp() > aligned
        if (overlaps) to.toDp() + 8.dp else aligned
    }
    // Likewise in the other corner, where the text ends in line with the round buttons, which are
    // smaller with "Color icons".
    val buttonInset = if (LocalColoredIcons.current) (RoundButtonSize - ColoredButtonSize) / 2 else 0.dp
    val end = with(LocalDensity.current) {
        val inCorner = to > from && from > screen * 3 / 4
        if (inCorner) (screen - from).toDp() + 8.dp else ButtonsMargin + buttonInset
    }
    val context = LocalContext.current
    Box(
        modifier
            .fillMaxWidth()
            .height(maxOf(statusBarHeight, MinTouchHeight))
            .clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = stringResource(R.string.a11y_open),
                role = Role.Button,
            ) { expandNotificationShade(context) }
            .pointerInput(Unit) {
                var opened = false
                detectVerticalDragGestures(onDragStart = { opened = false }) { _, down ->
                    if (down > 0 && !opened) {
                        opened = true
                        expandNotificationShade(context)
                    }
                }
            }
            .semantics {
                contentDescription = label
                val states = listOfNotNull(hasNotifications.takeIf { showBar }, lowBattery.takeIf { showLowBattery })
                if (states.isNotEmpty()) stateDescription = states.joinToString()
            },
    ) {
        Box(
            Modifier
                .padding(start = start, top = ((statusBarHeight - NotificationBarHeight) / 2).coerceAtLeast(0.dp))
                .size(NotificationBarWidth, NotificationBarHeight)
                .graphicsLayer { show(barAlpha) }
                .background(style.text, CircleShape),
        )
        if (lowBatteryAlpha > 0f) {
            val (fill, content) = buttonColors
            Text(
                lowBattery,
                color = content,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = end, top = LowBatteryDrop)
                    .height(statusBarHeight)
                    .wrapContentHeight(unbounded = true)
                    .graphicsLayer { show(lowBatteryAlpha) }
                    .background(fill, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    // Said by the area as a whole.
                    .clearAndSetSemantics { },
            )
        }
    }
}

/**
 * From 1 to 0 as something covers the home screen, and back a little after it's gone: an open
 * folder or a dragged app or widget ([covered]), or anything that isn't part of the home screen. Android
 * doesn't tell apps that the notification shade is open, but the shade does take the focus from
 * the home screen, as do other apps and the power menu. Sonet's own menus and dialogs
 * ([ownPopupOpen]) do so too, but don't count.
 */
@Composable
private fun uncovered(covered: Boolean, ownPopupOpen: Boolean): State<Float> {
    val focused = LocalWindowInfo.current.isWindowFocused
    var focusTaken by remember { mutableStateOf(!focused) }
    // Decided when the focus goes, not while it's away: a menu has closed slightly before the
    // focus is back.
    LaunchedEffect(focused) { focusTaken = !focused && !ownPopupOpen }
    val away = covered || focusTaken
    return animateFloatAsState(
        targetValue = if (away) 0f else 1f,
        animationSpec = if (away) tween(CoverMillis) else tween(UncoverMillis, delayMillis = UncoverDelayMillis),
        label = "uncovered",
    )
}

private const val CoverMillis = 120
private const val UncoverMillis = 350
private const val UncoverDelayMillis = 450
/** How small the bar and the pill get as they go away. */
private const val CoveredScale = 0.9f

/** How far below the status bar's middle the text sits, to clear the display's round corner. */
private val LowBatteryDrop = 10.dp
private val NotificationBarWidth = 40.dp
private val NotificationBarHeight = 6.dp
// The least height for comfortable tapping (it stays within the empty space above the list).
private val MinTouchHeight = 48.dp

/**
 * A place to drop an app, in the round buttons' shape, shown while one is dragged ([visible]): a
 * free slot for such a button, or the trash. An outline in the list's text color, filled in faintly while the app is
 * over it ([highlighted]), with [content] inside.
 */
@Composable
private fun EmptySlot(
    visible: Boolean,
    highlighted: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "slotAlpha")
    val scale by animateFloatAsState(if (highlighted) SlotHoverScale else 1f, label = "slotScale")
    val shape = LocalIconShape.current.toShape()
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }
            .size(RoundButtonSize)
            .clip(shape)
            .background(if (highlighted) color.copy(alpha = 0.25f) else Color.Transparent)
            .border(1.5.dp, color.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A trash can, whose lid lifts on the left while it's [open]. */
@Composable
private fun TrashIcon(open: Boolean, color: Color) {
    val lid by animateFloatAsState(if (open) 1f else 0f, if (open) Motion.Release else Motion.Small, label = "trashLid")
    val tint = ColorFilter.tint(color)
    Box {
        Image(painterResource(R.drawable.ic_trash_can), contentDescription = null, Modifier.size(RoundButtonIconSize), colorFilter = tint)
        Image(
            painterResource(R.drawable.ic_trash_lid),
            contentDescription = null,
            Modifier.size(RoundButtonIconSize).graphicsLayer {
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
private val RoundButtonIconSize = 30.dp
// A colored icon on its own, as a button (still a comfortable touch target).
private val ColoredButtonSize = AppRepository.COLORED_ICON_SIZE_DP.dp

private val ButtonDotRadius = 5.5.dp
private val ButtonDotRim = 1.5.dp
/** How far along each axis the shape's edge is at 45 degrees, as a share of half its size. */
private val IconShape.diagonalEdge: Float
    get() = when (this) {
        IconShape.Circle -> 0.707f
        IconShape.Square -> 0.824f
        IconShape.FourSided -> 0.85f
        IconShape.SevenSided -> 0.7f
    }

// A little larger than a standard 56dp floating button.
private val RoundButtonSize = 60.dp
private val RoundButtonGap = 16.dp
private val ColoredButtonGap = 8.dp
