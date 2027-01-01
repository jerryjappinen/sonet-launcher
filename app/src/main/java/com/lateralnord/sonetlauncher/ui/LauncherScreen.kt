package com.lateralnord.sonetlauncher.ui

import android.os.SystemClock
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.Crossfade
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.toComposeRect
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.layout.onGloballyPositioned
import com.lateralnord.sonetlauncher.data.BUTTON_SLOTS
import com.lateralnord.sonetlauncher.data.RoundButton
import com.lateralnord.sonetlauncher.data.IconShape
import com.lateralnord.sonetlauncher.data.Wallpaper
import androidx.compose.runtime.key
import androidx.compose.ui.layout.boundsInRoot
import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalResources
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
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.fillMaxWidth
import com.lateralnord.sonetlauncher.system.ClockText
import com.lateralnord.sonetlauncher.system.ClockWidget
import com.lateralnord.sonetlauncher.system.dotKey
import kotlin.math.abs
import androidx.compose.ui.zIndex
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.AppGroup
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.AppSections
import com.lateralnord.sonetlauncher.data.MainSection
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.coerceAtMost
import com.lateralnord.sonetlauncher.data.widgetRows
import com.lateralnord.sonetlauncher.data.OwnWidget
import com.lateralnord.sonetlauncher.data.PlacedWidget
import com.lateralnord.sonetlauncher.data.ProfileKind
import com.lateralnord.sonetlauncher.data.TutorialTask
import com.lateralnord.sonetlauncher.data.WelcomeStep
import com.lateralnord.sonetlauncher.data.WidgetSlot
import com.lateralnord.sonetlauncher.system.DottedApp
import com.lateralnord.sonetlauncher.system.NotificationDots
import com.lateralnord.sonetlauncher.system.WidgetHost
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.lazy.LazyListScope
import com.lateralnord.sonetlauncher.data.withAppIn
import com.lateralnord.sonetlauncher.system.appVersion
import com.lateralnord.sonetlauncher.system.expandNotificationShade
import com.lateralnord.sonetlauncher.system.launchApp
import com.lateralnord.sonetlauncher.system.launchQuickAction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.lateralnord.sonetlauncher.system.openAppInfo
import com.lateralnord.sonetlauncher.system.openOwnAppInfo
import com.lateralnord.sonetlauncher.system.openAuthorSite
import com.lateralnord.sonetlauncher.system.openGitHub
import com.lateralnord.sonetlauncher.system.openNotificationAccessSettings
import com.lateralnord.sonetlauncher.system.openPrivacyPolicy
import com.lateralnord.sonetlauncher.system.openWallpaperSettings
import com.lateralnord.sonetlauncher.system.uninstallApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.scale

// Space below the list when it ends with a widget, which has to clear the round buttons. Otherwise
// there's less: see listBottom.
private val WidgetListBottom = 88.dp
/** How far the last app or folder reaches down beside the lowest round button. */
private val LastRowOverlap = 16.dp
// The round buttons' free slots show while a dragged app is this near them. (Never while a
// folder is open: an app dragged in a folder only becomes a drag once it leaves the folder,
// which then fades away.)
private val SlotRevealDistance = 200.dp
/** At least this far below the status bar, on a small screen. */
private val AboveButtonsMinTop = 16.dp
// How long an app is held over a folder before it opens.
private val FolderOpenDelay = 800.milliseconds
internal val FoldersGap = 26.dp
// Between the last folder and a widget below it, besides the space around every widget.
private val FoldersWidgetGap = 12.dp
// How far above the first app, or below the last one when there are no folders, a drop still
// starts a new section.
internal val EndDropZone = 80.dp
// How far over a widget, from its top or bottom, an app still goes in the gap next to it.
private val WidgetEdgeDropZone = 20.dp
// The least space kept above the first app (below the status bar). Small, so a list that
// fits on the screen doesn't become scrollable just because of padding; a short list sits at
// the bottom anyway, so this only shows when the list fills the screen.
private val ListTopGap = 16.dp
// On wide screens (tablets, landscape, foldables) the list stays this wide, centered.
private val MaxListWidth = 600.dp
// How soft the shadow behind the list's titles is, with "Shadow" on.
private val TextShadowBlur = 6.dp
// Between the round buttons and the edges of the screen: the same at the side and the bottom.
internal val ButtonsMargin = 24.dp
private val TutorialTopGap = 12.dp
// And above the system's navigation buttons, on phones that use them instead of gestures.
private val NavButtonsGap = 16.dp

/** As many as fit below the clock on a phone. */
private const val MaxNotifyingApps = 8
/** The tutorial, in the entrance. */
private const val TUTORIAL_KEY = "tutorial"
/** A folder's row in the list: this and its ID. */
private const val GROUP_KEY_PREFIX = "group:"
/** List items that are part of the entrance, by the start of their keys. */
private val EntranceRowPrefixes = listOf("app:", GROUP_KEY_PREFIX, "widget:")
/** How long the app list must stay the same before the entrance starts. */
private val EntranceSettleTime = 300.milliseconds

/** `openFolder` value for the list of hidden apps; group ids are UUIDs, so it can't clash. */
internal const val HIDDEN_APPS = "hidden-apps"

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
    // Chosen in Launcher preferences: swiping up at the bottom of the list opens the last folder,
    // unless there are widgets below the folders, or [folderSwipe] is off.
    lastFolderSwipe: Boolean,
    // Chosen in Launcher preferences: swiping up from a folder's name opens it, and down on an open one closes it.
    folderSwipe: Boolean,
    // Chosen in Launcher preferences: holding an app shows what it offers to do, above it.
    quickActions: Boolean,
    // Chosen in Launcher preferences: a search button above the round buttons.
    search: Boolean,
    searchTurnedOnBefore: Boolean,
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
    // Chosen in Launcher preferences: showing notifications, and a dot on the apps that have them.
    notificationDots: Boolean,
    notificationsPerApp: Boolean,
    // Whether Sonet has access to notifications, which both need.
    notificationAccess: Boolean,
    // Whether they've said not now to setting up the media controls.
    mediaSetUpDeclined: Boolean,
    // Those that have them.
    dottedApps: Set<DottedApp>,
    // Whether there's anything in the notification shade.
    shadeHasNotifications: Boolean,
    // Whether the battery is low, as far as Android is concerned.
    batteryLow: Boolean,
    widgets: List<PlacedWidget>,
    widgetHost: WidgetHost,
    // Binds and places a widget picked in the home screen's sheet; the activity runs that flow.
    onAddWidget: (info: AppWidgetProviderInfo, slot: String, drop: WidgetDrop?) -> Unit,
    homePressed: Flow<Unit>,
    // On a keyboard, while nothing takes it.
    typed: Flow<Typed>,
    // For new users: the home screen's entrance, then the tutorial, and what they've done of it.
    welcomeStep: WelcomeStep,
    tasksDone: Set<TutorialTask>,
    // Whether the apps are loaded and in their places, so the entrance can start.
    setUp: Boolean,
    // Opened from Android's settings: show the preferences, then call [onPreferencesOpened].
    preferencesRequested: Boolean,
    onPreferencesOpened: () -> Unit,
    // Whether Sonet is the default home app; if not, the top corner has a button that asks for it.
    defaultHome: Boolean,
    onAskForDefaultHome: () -> Unit,
    actions: LauncherActions,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    // Until the apps are loaded, there's only the list's end. It would stay in view as the rest comes in above it, so
    // a list too long for the screen would open at its end.
    val openedEmpty = remember { !sections.loaded }
    if (openedEmpty && sections.loaded) DisposableEffect(listState) {
        listState.requestScrollToItem(0)
        onDispose {}
    }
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

    val folders = rememberOpenFolders()
    // Id of the group open as a popup, or HIDDEN_APPS for the hidden apps list. One inside it can be open too.
    var openFolder by folders::open
    var folderAnchorY by folders.top::anchorY
    // An app just dropped in a folder that wasn't in it before: the folder and its new sections,
    // until they're saved.
    var settlingFolder by remember { mutableStateOf<Pair<String, List<MainSection>>?>(null) }
    LaunchedEffect(settlingFolder, sections) {
        val (id, next) = settlingFolder ?: return@LaunchedEffect
        val saved = sections.group(id)?.apps?.mapTo(HashSet()) { it.key }
        if (saved == null || next.all { section -> section.apps.all { it.key in saved } }) settlingFolder = null
    }
    // Explaining why showing notifications needs access to them, and if it was for those of each app.
    var tutorialOpen by rememberSaveable { mutableStateOf(false) }
    var askingNotificationAccess by rememberSaveable { mutableStateOf(false) }
    var askingForMedia by rememberSaveable { mutableStateOf(false) }
    val addWidget = { info: AppWidgetProviderInfo, slot: String, drop: WidgetDrop? ->
        onAddWidget(info, slot, drop)
        // The media controls can't do without.
        if (widgetHost.ownWidget(info) == OwnWidget.ClockMedia && !notificationAccess) {
            askingForMedia = true
            askingNotificationAccess = true
        }
    }
    val currentAddWidget by rememberUpdatedState(addWidget)
    var askingForEachApp by rememberSaveable { mutableStateOf(false) }
    var licensesOpen by rememberSaveable { mutableStateOf(false) }
    // Search was turned on, but with only a few apps: [SearchTipDialog] asks if it should be.
    var askingAboutSearch by rememberSaveable { mutableStateOf(false) }
    fun answerAboutSearch(on: Boolean) {
        askingAboutSearch = false
        if (on) actions.setSearch(true)
    }
    // A dropped app on its way to its place, where it lands with a tick.
    val landing = remember(scope, haptics, density) {
        Landing(scope, with(density) { NudgeVelocity.toPx() }) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }
    }
    val resources = LocalResources.current
    // What the app being held offers to do, if that's on: stays after the finger lifts, unless the app is dragged.
    val currentActions by rememberUpdatedState(actions)
    val quickMenu = remember(scope, context) {
        QuickMenu(scope) { app ->
            currentActions.quickActions(app).map {
                MenuItem(it.label, it.icon, it.inColor) { openFolder = null; launchQuickAction(context, app, it) }
            }
        }
    }
    fun openQuickMenu(app: AppEntry, place: LandingPlace) { if (quickActions && !app.isShortcut) quickMenu.open(app, place) }
    /** The same for Sonet's clock: what the clock app offers, or which apps the notifications are from, to open them. */
    fun openClockMenu(on: ClockText, onNone: () -> Unit) {
        val (picture, at) = on.picture()
        val held = HeldText(
            text = on.text,
            bounds = on.bounds.toComposeRect(),
            picture = picture.asImageBitmap(),
            pictureAt = Offset(at.x, at.y),
            show = on::show,
            onOpen = { if (on.isTime) ClockWidget.openClockApp(context) else expandNotificationShade(context) },
        )
        quickMenu.openForText(held, onNone) {
            val apps = searchable(currentSections).map { it.app }.filterNot { it.isShortcut }
            if (on.isTime) {
                // Hidden or not, as a tap opens it either way.
                val clock = ClockWidget.clockPackage(context)
                (apps + currentSections.hidden).find { it.packageName == clock && it.profile.kind == ProfileKind.Personal }?.let { app ->
                    currentActions.quickActions(app).map { MenuItem(it.label, it.icon, it.inColor) { launchQuickAction(context, app, it) } }
                }.orEmpty()
            } else NotificationDots.countedApps.mapNotNull { from -> apps.find { it.dotKey == from } }.take(MaxNotifyingApps).map { app ->
                val colored = app.coloredIcon?.takeIf { coloredIcons }
                MenuItem(app.name, colored ?: app.icon, inColor = colored != null) { launchApp(context, app) }
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { quickMenu.close() }
    // An app or a folder is being dragged inside the open folder; outside it, [drag] takes over.
    val dragInFolder = (folders.top.drags + folders.nested.drags).firstOrNull { it.active && it.moved && !it.visiting }
    val draggingInFolder = dragInFolder?.dragging != null
    var searchOpen by remember { mutableStateOf(false) }
    val searchQuery = rememberTextFieldState()
    // The folder just made by dropping an app on another, until it's open and being named.
    var newFolder by remember { mutableStateOf<String?>(null) }
    val newFolderName = stringResource(R.string.new_folder)
    var screenHeight by remember { mutableIntStateOf(0) }
    var screenWidth by remember { mutableIntStateOf(0) }
    // The menu is placed for the screen as it was.
    LaunchedEffect(screenWidth, screenHeight) { quickMenu.close() }
    // The home screen's sheet (widgets and preferences), from a long press on empty space or a
    // divider; open while this is set: where a widget picked in it goes (a WidgetSlot).
    var sheetWidgetSlot by rememberSaveable { mutableStateOf<String?>(null) }
    // How far that sheet is open (0 to 1): the list shrinks a little with it. Smoothed, for when
    // the sheet goes away at once.
    var sheetOpenness by remember { mutableFloatStateOf(0f) }
    // Whether it's sliding to a stop by itself: then the values above are where it's going.
    var sheetSettling by remember { mutableStateOf(false) }
    // Not animateFloatAsState: reading sheetOpenness here would recompose the whole home screen on
    // every frame of the sheet's slide.
    val sheetShrink = remember { Animatable(0f) }
    // A widget held in that sheet, and then dragged to its place in the list. The sheet is out of the
    // way meanwhile: for the list, it's as if it's closed.
    var newWidget by remember { mutableStateOf<NewWidgetDrag?>(null) }
    LaunchedEffect(sheetShrink) {
        snapshotFlow { (if (newWidget?.moved == true) 0f else sheetOpenness) to sheetSettling }.collect { (openness, settling) ->
            this@LaunchedEffect.launch { sheetShrink.animateTo(openness, sheetFollowSpring(openness > sheetShrink.value, settling)) }
        }
    }
    // How much of the screen the sheet covers, in pixels: the list and the round buttons move up
    // to stay in view above it. Smoothed in the same way.
    var sheetHeight by remember { mutableFloatStateOf(0f) }
    // How much it covers where it first opens to. Until it's there, the list and the round buttons
    // move towards where they'll be then, in step with the list's shrink. Smoothed too, if it
    // changes while open.
    var sheetOpenHeight by remember { mutableFloatStateOf(0f) }
    val sheetOpenCover = remember { Animatable(0f) }
    LaunchedEffect(sheetOpenCover) {
        snapshotFlow { sheetOpenHeight }.collect { height ->
            this@LaunchedEffect.launch {
                if (sheetOpenCover.value <= 0f || sheetShrink.value <= 0f) sheetOpenCover.snapTo(height)
                else sheetOpenCover.animateTo(height, sheetFollowSpring(opening = false, settling = false))
            }
        }
    }
    val sheetCover = remember { Animatable(0f) }
    LaunchedEffect(sheetCover) {
        snapshotFlow { (if (newWidget?.moved == true) 0f else sheetHeight) to sheetSettling }.collect { (height, settling) ->
            this@LaunchedEffect.launch { sheetCover.animateTo(height, sheetFollowSpring(height > sheetCover.value, settling)) }
        }
    }
    // How long a press that opens the sheet takes, if longer than usual.
    val sheetPressMillis = sheetPressMillis(locked)
    val pressRipples = rememberPressRipples()
    // A message at the top of the screen (a string resource), while there is one.
    var toast by remember { mutableStateOf<Int?>(null) }
    // The page the sheet opens on.
    var sheetStartPage by rememberSaveable { mutableStateOf(SheetPage.Options) }
    // The one it was on when it last closed, and when that was.
    var lastSheetPage by rememberSaveable { mutableStateOf(SheetPage.Options) }
    var sheetClosedAt by rememberSaveable { mutableStateOf<Long?>(null) }
    /**
     * For a long press: the page the user was just on, as when the sheet was only closed to see the whole
     * list. After a while, the first one.
     */
    fun pageForLongPress(): SheetPage {
        val justClosed = sheetClosedAt?.let { SystemClock.elapsedRealtime() - it in 0..SheetPageKeptMillis } ?: false
        return if (justClosed) lastSheetPage else SheetPage.Options
    }
    // Changes to open the sheet afresh if it's already open.
    var sheetOpenings by rememberSaveable { mutableIntStateOf(0) }
    // The widget showing its resize frame, if any, and where that frame is on screen.
    var resizingWidget by remember { mutableStateOf<Int?>(null) }
    // Where each widget is on screen, for telling touches on its resize frame from touches elsewhere.
    val widgetFrames = remember { HashMap<Int, Rect>() }
    // Dragging a widget to another place: which one, where the finger is, and where it would land.
    var widgetDragId by remember { mutableStateOf<Int?>(null) }
    var widgetDragMoved by remember { mutableStateOf(false) }
    var widgetDragStart by remember { mutableStateOf(Offset.Zero) }
    var widgetPointer by remember { mutableStateOf(Offset.Zero) }
    // Where on the widget the finger is (from its top), and where the widget's place is now.
    var widgetGrabOffset by remember { mutableFloatStateOf(0f) }
    var draggedWidgetTop by remember { mutableFloatStateOf(0f) }
    var widgetDrop by remember { mutableStateOf<Pair<WidgetDrop, Float>?>(null) }
    val widgetViews = remember { WidgetViews() }
    LaunchedEffect(widgets) { widgetViews.keepOnly(widgets.mapTo(HashSet()) { it.id }) }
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
    val shownWidgets = if (!sections.loaded) emptyList() else placedWidgets.mapNotNull { w -> widgetHost.info(w)?.let { w to it } }
    val media = remember(widgetHost, notificationAccess, mediaSetUpDeclined, sections) {
        MediaSource(
            playback = widgetHost.media,
            access = notificationAccess,
            offerSetUp = !mediaSetUpDeclined,
            onAskForAccess = { askingForMedia = true; askingNotificationAccess = true },
            // Android only tells of personal apps' players. Not hidden apps, which shouldn't show up here either.
            findApp = { name -> searchable(sections).map { it.app }.find { it.packageName == name && !it.isShortcut && it.profile.kind == ProfileKind.Personal } },
        )
    }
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
        SwipePastEnd(
            listState = listState,
            thresholdPx = with(density) { 48.dp.toPx() },
            onThresholdReached = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
            onTrigger = { expandNotificationShade(context) },
        )
    }
    // How far an open folder is from closed, while a swipe closes or opens it.
    val folderPull = remember(scope, density) { FolderPull(scope, with(density) { FolderPullDistance.toPx() }) }
    // Read when the swipe starts, so the remembered hook doesn't need remaking.
    val currentLastFolder by rememberUpdatedState(sections.groups.lastOrNull()?.group?.id)
    fun openFolderFromRow(id: String) {
        folderAnchorY = drag.boundsOf(DropTarget.Group(id))?.center?.y
        openFolder = id
    }
    // The same for a folder inside the open one.
    val nestedPull = remember(scope, density) { FolderPull(scope, with(density) { FolderPullDistance.toPx() }) }
    fun openNestedFolder(id: String) {
        folders.nested.anchorY = folders.top.drag.boundsOf(DropTarget.Group(id))?.center?.y
        folders.nested.open = id
    }
    val nestedOpening = remember(nestedPull, density) {
        FolderOpening(
            pull = nestedPull,
            density = density,
            isOpen = { folders.nested.open != null },
            onFarEnough = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
            onCancel = { folders.nested.open = null },
        )
    }
    val folderOpening = remember(folderPull, density) {
        FolderOpening(
            pull = folderPull,
            density = density,
            isOpen = { openFolder != null },
            onFarEnough = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
            onCancel = { openFolder = null },
        )
    }
    val openLastFolderOnSwipe = remember(listState, folderOpening) {
        SwipeToOpenFolder(
            listState = listState,
            folder = folderOpening,
            onOpen = {
                val id = currentLastFolder?.takeIf { openFolder == null }
                id?.let(::openFolderFromRow)
                id != null
            },
        )
    }

    fun resetToTop() {
        tutorialOpen = false
        // First, as it may bring back the folder the app came from.
        drag.cancel()
        quickMenu.close()
        searchOpen = false
        openFolder = null
        folders.top.forgetBehind()
        folders.nested.forgetBehind()
        askingNotificationAccess = false
        licensesOpen = false
        if (askingAboutSearch) answerAboutSearch(false)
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

    /** Puts [app] and the app it was dropped [onto] in a folder, inside [parent] if that's given, which then opens to be named. */
    fun createFolder(app: AppEntry, onto: AppEntry, parent: String? = null) {
        val target = DropTarget.App(onto.key)
        if (parent == null) folderAnchorY = drag.boundsOf(target)?.center?.y
        else folders.nested.anchorY = folders.top.drag.boundsOf(target)?.center?.y
        newFolder = actions.createGroup(newFolderName, listOf(app, onto), parent)
    }
    // Once the folder is there: an open folder without apps closes.
    val newFolderReady = newFolder?.let(sections::group) != null
    LaunchedEffect(newFolder, newFolderReady) {
        val id = newFolder
        // Made of the only apps in a folder, it's in place of that one.
        if (id != null && newFolderReady) if (sections.parentOf(id) != null) folders.nested.open = id else openFolder = id
    }

    /** Puts [app] in an open folder, or on an app or a folder in it. */
    fun dropInFolder(app: AppEntry, target: DropTarget.InGroup) {
        when (val on = target.place) {
            is DropTarget.App -> {
                sections.group(target.id)?.apps?.firstOrNull { it.key == on.key }?.let { createFolder(app, it, parent = target.id) }
                return
            }
            is DropTarget.Group -> return actions.addToGroup(on.id, app)
            else -> Unit
        }
        val saved = sections.group(target.id)?.sections ?: return
        val next = target.place?.let { saved.afterDrop(app, it) }?.takeIf { it != saved }
        if (next != null) settlingFolder = target.id to next
        actions.addToGroup(target.id, app, next)
    }

    fun isOnButton(key: String) = sections.buttons.any { it.key == key }
    fun placeOfApp(key: String) = if (isOnButton(key)) LandingPlace.OnButton(key) else LandingPlace.InList(key)
    fun placeOfFolder(id: String) = if (isOnButton(id)) LandingPlace.OnButton(id) else LandingPlace.Folder(id)
    /** An app that another can be dropped on to make a folder, in the list or on a round button. */
    fun appOutsideFolders(key: String) = sections.mainApps.firstOrNull { it.key == key } ?: sections.buttons.firstNotNullOfOrNull { button -> button.app?.takeIf { it.key == key } }

    /**
     * [app], let go of at [from], flies to where it goes when it's dropped on [target]. On nothing in
     * particular, that's [otherwise].
     */
    fun land(app: AppEntry, from: Offset, target: DropTarget?, otherwise: LandingPlace = LandingPlace.InList(app.key)) {
        when (target) {
            is DropTarget.Slot, DropTarget.Nowhere -> landing.landOn(app, from, LandingPlace.OnButton(app.key))
            is DropTarget.App -> landing.landIn(app, from, landing.boundsOf(placeOfApp(target.key)))
            is DropTarget.Group -> landing.landIn(app, from, placeOfFolder(target.id))
            is DropTarget.InGroup -> when (val on = target.place) {
                is DropTarget.App -> landing.landIn(app, from, landing.boundsOf(LandingPlace.InFolder(target.id, on.key)))
                is DropTarget.Group -> landing.landIn(app, from, LandingPlace.Folder(on.id))
                else -> landing.landOn(app, from, LandingPlace.InFolder(target.id, app.key))
            }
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

    /** Hides [app], wherever it is, or brings it back if it's hidden. */
    fun toggleHidden(app: AppEntry) {
        val hide = sections.hidden.none { it.key == app.key }
        // An app on a round button shows there even if it's hidden.
        if (hide && isOnButton(app.key)) actions.removeFromButtons(app)
        actions.setHidden(app, hide)
    }

    /** What dropping [app] on the trash offers, the nearest first. */
    fun trashItems(app: AppEntry): List<MenuItem> {
        val hidden = sections.hidden.any { it.key == app.key }
        fun item(label: Int, icon: Int, onPick: () -> Unit) = MenuItem(resources.getString(label), iconId = icon, onPick = onPick)
        return listOf(
            item(hideLabel(app, hidden), if (hidden) R.drawable.ic_unhide else R.drawable.ic_hide) { toggleHidden(app) },
            when {
                app.isShortcut -> item(R.string.delete_shortcut, R.drawable.ic_uninstall) { actions.deleteShortcut(app) }
                app.canUninstall -> item(R.string.uninstall, R.drawable.ic_uninstall) { uninstallApp(context, app) }
                // It may have more to offer, such as disabling the app.
                else -> item(R.string.app_info, R.drawable.ic_info) { openAppInfo(context, app) }
            },
        )
    }
    fun openTrashMenu(app: AppEntry) {
        drag.boundsOf(DropTarget.Trash)?.let { quickMenu.openOnTrash(app, it, trashItems(app), inFolder = openFolder != null) }
    }

    fun onDrop(app: AppEntry, target: DropTarget?) {
        when (target) {
            is DropTarget.Slot -> actions.placeOnButtons(app, target.index)
            is DropTarget.App -> appOutsideFolders(target.key)?.let { createFolder(app, it) }
            is DropTarget.Group -> actions.addToGroup(target.id, app)
            is DropTarget.InGroup -> dropInFolder(app, target)
            is DropTarget.Section, is DropTarget.NewSection, is DropTarget.NewFirstSection ->
                dropInSections(app, target)
            DropTarget.Trash -> openTrashMenu(app)
            DropTarget.Nowhere, null -> Unit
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
            is DropTarget.Slot -> actions.placeOnButtons(app, target.index)
            is DropTarget.App -> appOutsideFolders(target.key)?.let { createFolder(app, it) }
            is DropTarget.Group -> if (target.id != groupId) actions.addToGroup(target.id, app)
            is DropTarget.InGroup -> dropInFolder(app, target)
            is DropTarget.Section, is DropTarget.NewSection, is DropTarget.NewFirstSection -> {
                dropInSections(app, target)
                leave()
            }
            // It stays in the folder unless hiding it then takes it out.
            DropTarget.Trash -> openTrashMenu(app)
            DropTarget.Nowhere -> Unit
            null -> leave()
        }
    }

    /**
     * An app dragged off its round button and dropped: between others, it moves there. Anywhere else
     * it leaves the buttons: dropped on nothing in particular, back to where it was before (its folder,
     * if that still exists); on a place in the list, a folder or another button, there, as if dragged
     * out of a folder.
     */
    fun onDropFromButton(app: AppEntry, target: DropTarget?) {
        when (target) {
            is DropTarget.Slot -> actions.placeOnButtons(app, target.index)
            // It stays on its button unless hiding it then takes it off.
            DropTarget.Trash -> openTrashMenu(app)
            DropTarget.Nowhere -> Unit
            null -> actions.removeFromButtons(app)
            else -> {
                actions.removeFromButtons(app)
                onDropFromFolder(app, groupId = null, target)
            }
        }
    }

    /** A folder dropped at [from]: into another one, on a round button, or in the list. [parent]: the one it was in, if any. */
    fun onFolderDrop(folder: AppGroup, from: Offset, target: DropTarget?, parent: String? = null) {
        if (target is DropTarget.Slot) {
            landing.landOn(folder, from, LandingPlace.OnButton(folder.id))
            return actions.placeOnButtons(folder, target.index)
        }
        if (target == DropTarget.Nowhere) return landing.landOn(folder, from, placeOfFolder(folder.id))
        val into = (target as? DropTarget.Group)?.id
        if (into != null) landing.landIn(folder, from, placeOfFolder(into))
        else landing.landOn(folder, from, LandingPlace.Folder(folder.id))
        if (into == null && isOnButton(folder.id)) return actions.removeFromButtons(folder)
        // Dropped on nothing, it only goes somewhere if it was in a folder.
        if (into != parent) actions.moveGroup(folder.id, into)
    }

    // Screen-reader actions: what a sighted user does by dragging, for people who can't. They
    // go through the same drop handling, so they behave just like the drags. None shows on
    // screen; screen readers list them in their actions menu.
    val announcer = LocalView.current
    /** Says [text] through the screen reader, confirming an action taken with it. */
    fun announce(text: String) = announcer.announceForAccessibility(text)
    fun a11yAction(label: String, run: () -> Unit) = CustomAccessibilityAction(label) { run(); true }
    /**
     * Open the home screen's sheet, on either page: a widget picked in it goes to [widgetSlot]. Also
     * while locked, as that's only for touch. An open folder closes first.
     */
    fun sheetActions(widgetSlot: String = WidgetSlot.BOTTOM) = buildList {
        fun open(label: Int, options: Boolean) = add(a11yAction(resources.getString(label)) {
            openFolder = null
            sheetStartPage = if (options) SheetPage.Options else SheetPage.Widgets
            sheetWidgetSlot = widgetSlot
        })
        if (widgetHost.hasWidgets) open(R.string.a11y_widgets, options = false)
        open(R.string.a11y_settings, options = true)
    }
    /**
     * Putting [app] on a round button: on the next free one, or, when all are taken, in place of
     * one of them. [place] puts it in a slot (as a drop there would).
     */
    fun buttonActions(app: AppEntry, place: (slot: Int) -> Unit): List<CustomAccessibilityAction> {
        val buttons = sections.buttons
        if (isOnButton(app.key)) return emptyList()
        fun placeAt(slot: Int) {
            place(slot)
            announce(resources.getString(R.string.a11y_added_to_buttons, app.name))
        }
        return if (buttons.size < BUTTON_SLOTS) {
            listOf(a11yAction(resources.getString(R.string.a11y_add_to_buttons)) { placeAt(buttons.size) })
        } else {
            buttons.mapIndexed { slot, other ->
                val name = other.app?.name ?: other.folder?.group?.name
                a11yAction(resources.getString(R.string.a11y_replace_button, name)) {
                    actions.removeFromButtons(other.item)
                    placeAt(slot)
                }
            }
        }
    }
    /** For a folder's row: there's no other way to move it than dragging. */
    fun folderRowActions(folder: AppGroup) = buildList {
        if (sections.buttons.size < BUTTON_SLOTS) add(a11yAction(resources.getString(R.string.a11y_add_to_buttons)) {
            actions.placeOnButtons(folder, sections.buttons.size)
            announce(resources.getString(R.string.a11y_added_to_buttons, folder.name))
        })
        addAll(sheetActions())
    }
    /** Putting [app] in a folder; [drop] does it (as a drop there would). */
    fun addToFolderActions(app: AppEntry, drop: (DropTarget) -> Unit) = sections.allGroups.map { section ->
        val group = section.group
        a11yAction(resources.getString(R.string.a11y_add_to_folder, group.name)) {
            drop(DropTarget.Group(group.id))
            announce(resources.getString(R.string.a11y_added_to_folder, app.name, group.name))
        }
    }
    /**
     * Opens the menu that holding [app] does, also when that's off: the setting is only for touch, as
     * locking is. For keys and screen readers, which then have only the menu to go through.
     */
    fun showQuickActions(app: AppEntry, place: LandingPlace) {
        if (app.isShortcut) return
        quickMenu.open(app, place, onNone = { announce(resources.getString(R.string.a11y_no_quick_actions)) })
    }
    fun quickMenuActions(app: AppEntry, place: LandingPlace) = if (app.isShortcut) emptyList() else listOf(
        a11yAction(resources.getString(R.string.a11y_quick_actions)) { showQuickActions(app, place) },
    )
    /** What dropping [app] on the trash offers. */
    fun trashActions(app: AppEntry) = trashItems(app).map { a11yAction(it.label, it.onPick) }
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
        addAll(quickMenuActions(app, LandingPlace.InList(app.key)))
        addAll(sectionActions(app, sectionIndex, mainSections) { onDrop(app, it) })
        addAll(addToFolderActions(app) { onDrop(app, it) })
        addAll(buttonActions(app) { onDrop(app, DropTarget.Slot(it)) })
        addAll(trashActions(app))
        addAll(sheetActions())
    }
    /** For an app in the open folder [groupId] (null: the hidden apps). */
    fun folderAppActions(app: AppEntry, groupId: String?) = buildList {
        addAll(quickMenuActions(app, LandingPlace.InFolder(groupId ?: HIDDEN_APPS, app.key)))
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
        addAll(sheetActions())
    }
    /** For the round [button] in [slot] (0 is the bottom). */
    fun roundButtonActions(button: RoundButton, slot: Int) = buildList {
        val app = button.app
        val name = app?.name ?: button.folder?.group?.name
        if (app != null) addAll(quickMenuActions(app, LandingPlace.OnButton(app.key)))
        add(a11yAction(resources.getString(R.string.a11y_remove_from_buttons)) {
            actions.removeFromButtons(button.item)
            announce(resources.getString(R.string.a11y_removed_from_buttons, name))
        })
        fun moveTo(label: Int, to: Int) = add(a11yAction(resources.getString(label)) {
            actions.placeOnButtons(button.item, to)
            announce(resources.getString(R.string.a11y_moved, name))
        })
        if (slot < sections.buttons.lastIndex) moveTo(R.string.a11y_move_button_up, slot + 1)
        if (slot > 0) moveTo(R.string.a11y_move_button_down, slot - 1)
        if (app != null) {
            addAll(addToFolderActions(app) { onDropFromButton(app, it) })
            addAll(trashActions(app))
        }
        addAll(sheetActions())
    }

    // Home while already home, or Back: close everything and return to the top.
    LaunchedEffect(homePressed) { homePressed.collect { resetToTop() } }
    BackHandler { resetToTop() }
    // An open folder already starts to make way for the home screen during a swipe.
    val folderBack = rememberBackGesture(enabled = openFolder != null) { resetToTop() }
    // One inside another goes back to that first.
    val nestedBack = rememberBackGesture(enabled = folders.nested.open != null) {
        if (drag.active) resetToTop() else folders.nested.open = null
    }
    LaunchedEffect(nestedPull, folders.nested.open != null) { if (folders.nested.open != null) nestedPull.onOpened() else nestedPull.onClosed() }
    // A swipe down goes all the way. It stays where it was let go of as the folder closes.
    LaunchedEffect(folderPull, openFolder != null) { if (openFolder != null) folderPull.onOpened() else folderPull.onClosed() }
    LaunchedEffect(preferencesRequested) {
        if (!preferencesRequested) return@LaunchedEffect
        resetToTop()
        sheetOpenings++
        sheetStartPage = SheetPage.Options
        sheetWidgetSlot = WidgetSlot.BOTTOM
        onPreferencesOpened()
    }
    LaunchedEffect(sheetWidgetSlot) {
        if (sheetWidgetSlot != null) return@LaunchedEffect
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
        // The apps arrived after the end of the list, which stayed in view: a list longer than the
        // screen would start scrolled down. Still unseen, it goes to the top, and is laid out there.
        listState.scrollToItem(0)
        withFrameNanos {}
        val rows = listState.layoutInfo.visibleItemsInfo.map { it.key }.filter { key ->
            EntranceRowPrefixes.any { (key as? String)?.startsWith(it) == true }
        }
        val buttons = entranceReady.second.buttons.asReversed().map { "button:" + it.key }
        entrance.play(rows + buttons + TUTORIAL_KEY)
        actions.finishEntrance()
        tutorialOpen = true
    }

    // The tutorial: there until it's all done or dismissed, and then the greeting for a little while. For
    // others whose home app isn't Sonet, a way to make it that. Not right after the tutorial, which had it too.
    val newUser = remember { welcomeStep != WelcomeStep.Done }
    var tutorialStage by remember { mutableStateOf(if (newUser) TutorialPart.Steps else TutorialPart.None) }
    val tutorialPart = if (!newUser && !defaultHome) TutorialPart.SetAsHome else tutorialStage
    val stepsDone = remember(defaultHome, notificationDots, tasksDone) {
        buildSet {
            if (defaultHome) add(TutorialStep.SetAsHome)
            if (TutorialTask.Drag in tasksDone) add(TutorialStep.Drag)
            if (TutorialTask.Customize in tasksDone) add(TutorialStep.Customize)
            if (notificationDots) add(TutorialStep.Notifications)
        }
    }
    // The last step is only shown as done once the menu is there to see it: see below.
    var stepsShown by remember { mutableStateOf(stepsDone) }
    if (stepsDone.size < TutorialStep.entries.size) stepsShown = stepsDone
    /** Notifications, on or off. Asks for access first, if that's needed. */
    fun turnNotifications(on: Boolean) {
        if (on && !NotificationDots.hasAccess(context)) {
            askingForMedia = false
            askingForEachApp = false
            askingNotificationAccess = true
        } else actions.setNotificationDots(on)
    }
    fun completeTutorial() {
        // Saved first: the greeting isn't worth repeating.
        actions.dismissWelcome()
        tutorialOpen = false
        tutorialStage = TutorialPart.Greeting
    }
    LaunchedEffect(tutorialStage) {
        if (tutorialStage != TutorialPart.Greeting) return@LaunchedEffect
        delay(GreetingTime)
        tutorialStage = TutorialPart.None
    }
    if (tutorialStage == TutorialPart.Steps) {
        val grabbed = drag.dragging != null || draggingInFolder
        // Nothing can be dragged while it's locked, which whoever locked it knows.
        LaunchedEffect(grabbed, locked) { if (grabbed || locked) actions.finishTask(TutorialTask.Drag) }
        val customizing = sheetWidgetSlot != null
        LaunchedEffect(customizing) { if (customizing) actions.finishTask(TutorialTask.Customize) }
    }

    // A tick each time the dragged app moves over a new target.
    LaunchedEffect(drag) {
        snapshotFlow { drag.hovered }.collect {
            if (it != null && it != DropTarget.Nowhere) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
    // ...and each time the list rearranges under a drag.
    LaunchedEffect(drag.targetSection) {
        if (drag.moved) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    // Held over a folder for long enough, the app can be put in its place there: the folder opens.
    // Not for a folder, which can't have a place there: they're in order of their names.
    suspend fun openHovered(from: DragState, level: FolderLevel) = snapshotFlow { from.hovered }.collectLatest { target ->
        if (target !is DropTarget.Group) return@collectLatest
        delay(FolderOpenDelay)
        val app = from.dragging ?: return@collectLatest
        val folder = currentSections.group(target.id) ?: return@collectLatest
        level.openOver(target.id, from.boundsOf(target)?.center?.y)
        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        from.enter(
            id = target.id,
            folder = level.drag,
            section = folder.sections.firstOrNull { section -> section.apps.any { it.key == app.key } }
                ?.let { DropTarget.Section(it.dividerId) },
            onLeave = level::goBack,
        )
    }
    LaunchedEffect(drag) { openHovered(drag, folders.top) }
    folders.top.drags.forEach { inFolder -> LaunchedEffect(inFolder) { openHovered(inFolder, folders.nested) } }

    val widgetsRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The room there is for the widgets in a row.
    val widgetRoom = widgetRoom(LocalWindowInfo.current.containerDpSize.width.coerceAtMost(MaxListWidth))
    fun widthsOf(info: AppWidgetProviderInfo) = widgetWidths(info, widgetRoom, density)

    fun updateWidgetDrop() {
        val id = widgetDragId ?: return
        val info = if (id == NEW_WIDGET) newWidget?.info else shownWidgets.find { (w, _) -> w.id == id }?.second
        val side = info?.let {
            sideDrop(
                widgets, id, { itemBounds[WidgetBoundsKeys.frame(it)] },
                widgetPointer.x, widgetPointer.y, edge = with(density) { WidgetEdgeDropZone.toPx() }, widgetsRtl,
            ) { other ->
                shownWidgets.find { (w, _) -> w.id == other.id }?.let { (_, otherInfo) ->
                    shareFor(widthsOf(otherInfo), other.width?.dp, widthsOf(info), widgetRoom)
                }
            }
        }
        widgetDrop = when (side) {
            is SideDrop.Fits -> {
                val other = widgets.first { it.id == side.beside.widgetId }
                // Its y tells nothing here: the line is where the widget is.
                WidgetDrop(effectiveSlot(other, widgetSlots), 0, side.beside) to 0f
            }
            is SideDrop.Below -> widgetDropBelow(widgets, id, side.widgetId, widgetSlots, itemBounds)
            null -> null
        } ?: nearestWidgetDrop(widgets, id, widgetSlots, itemBounds, widgetPointer.y)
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
            val y = if (widgetDragMoved) widgetPointer.y else drag.pointer.y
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
                widgetPointer = to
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
                currentAddWidget(held.info, drop.slot, drop)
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
    val buttonStep = RoundButtonSize + if (appListStyle.showsIcons && coloredIcons) ColoredButtonGap else RoundButtonGap
    // Where search is, and the trash in its place while dragging.
    val aboveButtons = placeAboveButtons(
        buttons = sections.buttons.size,
        step = buttonStep,
        buttonsBottom = buttonsBottom,
        highest = if (screenHeight == 0) Dp.Infinity
        else with(density) { screenHeight.toDp() } - statusBarPadding.calculateTopPadding() - AboveButtonsMinTop - RoundButtonSize,
    )
    val bottomWidgets = shownWidgets.any { (w, _) -> effectiveSlot(w, widgetSlots) == WidgetSlot.BOTTOM }
    // The last app or folder is a little above the middle of the lowest round button.
    val listBottom = if (bottomWidgets) navBarHeight + WidgetListBottom else buttonsBottom + RoundButtonSize - LastRowOverlap

    // A folder (or the hidden apps) is open over the home screen. Not while an app dragged out
    // of it is on its way into the list: the home screen comes back for the drop. Unless it's held
    // over a folder there, which opens.
    val folderShown = openFolder != null && (!drag.active || drag.inFolder)
    val homeFadeWhenOpen by animateFloatAsState(
        targetValue = if (folderShown) 1f else 0f,
        // Away at once when a folder opens; back only once the folder has (almost) gone.
        // With a swipe, as far as that has gone instead: see [FolderPull].
        animationSpec = if (folderShown && folderPull.opening) snap()
        else if (folderShown) tween(FolderFadeOutMillis)
        else tween(FolderCloseFadeInMillis, delayMillis = FolderCloseFadeInDelayMillis),
        label = "homeFade",
    )
    val homeFade = if (homeFadeWhenOpen == 0f) 0f else homeFadeWhenOpen * (1f - FolderBackShare * folderBack.progress) * (1f - folderPull.homeBack)
    // How far the home screen has shrunk away behind the folder.
    val homeShrinkWhenOpen = animateFloatAsState(
        targetValue = if (folderShown) 1f else 0f,
        animationSpec = if (folderShown && folderPull.opening) snap() else if (folderShown) Motion.Large else Motion.LargeBack,
        label = "homeShrink",
    )
    val homeShrink = { homeShrinkWhenOpen.value * (1f - FolderBackShare * folderBack.progress) * (1f - folderPull.progress) }
    // The same for a folder, behind one inside it. It doesn't come back if both close.
    val nestedShown = folders.nested.open != null && (!drag.active || drag.depth == 2)
    val folderCovered = nestedShown || folders.closedTogether
    LaunchedEffect(folders.closedTogether) {
        if (!folders.closedTogether) return@LaunchedEffect
        delay(ClosedTogetherTime)
        folders.closedTogether = false
    }
    val folderFadeWhenCovered = animateFloatAsState(
        targetValue = if (folderCovered) 1f else 0f,
        animationSpec = if (folderCovered && nestedPull.opening) snap()
        else if (folderCovered) tween(FolderFadeOutMillis)
        else tween(FolderCloseFadeInMillis, delayMillis = FolderCloseFadeInDelayMillis),
        label = "folderFade",
    )
    val folderShrinkWhenCovered = animateFloatAsState(
        targetValue = if (folderCovered) 1f else 0f,
        animationSpec = if (folderCovered && nestedPull.opening) snap() else if (folderCovered) Motion.Large else Motion.LargeBack,
        label = "folderShrink",
    )
    // With a quick swipe, the one inside may be all there in its first frame. The animations only start after that, even to snap.
    fun coveredBy(animated: Float) = if (folderCovered && nestedPull.opening) 1f else animated
    val folderFade = { coveredBy(folderFadeWhenCovered.value) * (1f - FolderBackShare * nestedBack.progress) * (1f - nestedPull.homeBack) }
    val folderShrink = { coveredBy(folderShrinkWhenCovered.value) * (1f - FolderBackShare * nestedBack.progress) * (1f - nestedPull.progress) }
    // Search is open over all of it, an open folder too. 0 to 1, with a little overshoot cut off.
    val searchOpening = remember(scope, density) { SearchOpening(scope, density) }
    LaunchedEffect(searchOpening, searchOpen) { searchOpening.animateTo(searchOpen) }
    // So does the greeting after the tutorial.
    val greeting = tutorialStage == TutorialPart.Greeting
    val greetingFade = animateFloatAsState(if (greeting) 1f else 0f, tween(GreetingFadeMillis), label = "greetingFade")
    val backdropFade = { maxOf(searchOpening.progress, greetingFade.value) }
    // Typing opens search, over an open folder too, whether or not there's a button for it. Dialogs, and a
    // folder's name, get the keys themselves.
    val onTyped by rememberUpdatedState { it: Typed ->
        val free = sections.loaded && entrance.finished && !greeting && sheetWidgetSlot == null && !quickMenu.isOpen &&
            !drag.active && dragInFolder == null && widgetDragId == null
        if (!searchOpen && free && it.opensSearch) {
            resizingWidget = null
            searchQuery.clearText()
            searchOpen = true
        }
        // Also the next letters, until the field gets them.
        if (searchOpen && !it.composed) searchQuery.setTextAndPlaceCursorAtEnd(searchQuery.text.toString() + it.text)
    }
    LaunchedEffect(typed) { typed.collect { onTyped(it) } }
    // An app or widget is being dragged, not just held.
    val dragging = (drag.active && drag.moved) || dragInFolder != null || widgetDragMoved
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
        LocalQuickMenu provides quickMenu,
        LocalLocked provides locked,
        LocalDottedApps provides if (notificationsPerApp) dottedApps else emptySet(),
        LocalPressRipples provides pressRipples,
        LocalFocusLayer provides rememberFocusLayer(openFolder == null && !quickMenu.isOpen && sheetWidgetSlot == null && !searchOpen),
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
            // How far in from the list's end a widget would be beside the round buttons.
            val buttonsReach = if (sections.buttons.isEmpty() && !search) 0.dp
            else ButtonsMargin + (if (search) aboveButtons.fromButtons else 0.dp) + (RoundButtonSize + roundButtonLook) / 2 - sideInset
            // The home screen's list (apps and widgets) and each round button shrink and fade
            // away on their own while a folder is open, and are hidden from screen readers.
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    // First, so it goes before the other swipes here.
                    .then(
                        if (folderSwipe) Modifier.pointerInput(folderOpening, occupied) {
                            detectSwipeUpFromFolder(
                                folderOpening,
                                folderAt = { at -> (occupied.at(at) as? String)?.takeIf { openFolder == null && it.startsWith(GROUP_KEY_PREFIX) }?.removePrefix(GROUP_KEY_PREFIX) },
                                onOpen = ::openFolderFromRow,
                            )
                        } else Modifier
                    )
                    // A subtler shrink than the round buttons': the list is much bigger.
                    .homeContent(folderShown, homeFade, homeShrink, shrink = HomeListShrink)
                    .behindQuickMenu(inFolder = false, shrink = HomeListShrink)
                    .behindSearch(searchOpen || greeting, backdropFade)
                    .graphicsLayer {
                        val scale = 1f - SheetListShrink * sheetShrink.value
                        // Towards the top: a scrolled list would look cut off if it came away from the
                        // screen's edge there. At the bottom, the sheet covers that.
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        scaleX = scale
                        scaleY = scale
                        translationY = -sheetLift(sheetCover.value, sheetOpenCover.value, sheetShrink.value) { cover ->
                            listState.layoutInfo.liftAbove(
                                top = size.height - cover - SheetListGap.toPx(),
                                scale = 1f - SheetListShrink,
                            )
                        }
                    }
                    .then(if (swipeDown) Modifier.nestedScroll(openShadeOnSwipe) else Modifier)
                    .then(
                        if (folderSwipe && lastFolderSwipe && !bottomWidgets && sections.groups.isNotEmpty()) {
                            Modifier.nestedScroll(openLastFolderOnSwipe)
                        } else Modifier
                    )
                    .longPressOnEmptySpace(
                        areas = occupied,
                        minMillis = sheetPressMillis,
                        onLongPress = {
                            // Still resizing: the press is on the resize frame, whose handles reach
                            // outside the widget. One anywhere else has put the frame away already.
                            if (resizingWidget == null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                sheetStartPage = pageForLongPress()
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
                    // The ones whose app is there. Two that don't fit on this screen are below each other.
                    val rows = placedWidgets.inSlot(slot, widgetSlots).widgetRows().flatMap { row ->
                        val shown = row.mapNotNull { w -> shownWidgets.find { it.first.id == w.id } }
                        val together = shown.size == 2 && fitSideBySide(widthsOf(shown[0].second), widthsOf(shown[1].second), widgetRoom)
                        // Dropped above it, an app goes above both.
                        (if (together) listOf(shown) else shown.map { listOf(it) }).map { row.first().id to it }
                    }
                    rows.forEachIndexed { index, (firstId, row) ->
                        val rowId = row.first().first.id
                        // The space above it is where a new section starts, as below the last one.
                        newSectionAbove(slot, firstId)?.takeIf { index == 0 || rows[index - 1].first != firstId }?.let { target ->
                            item(key = "above-widget:$rowId") {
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
                        item(key = "widget:$rowId") {
                            var rowModifier = Modifier
                                .animateItem()
                                .entrance(entrance, "widget:$rowId")
                                // Drawn above the rest of the list while dragged.
                                .zIndex(if (row.any { (w, _) -> w.id == widgetDragId }) 1f else 0f)
                            row.forEach { (w, _) ->
                                rowModifier = rowModifier.tracked(itemBounds, WidgetBoundsKeys.widget(w.id)) {
                                    if (widgetDragId == w.id) draggedWidgetTop = it.top
                                }
                            }
                            WidgetRow(
                                infos = row.map { it.second },
                                split = if (row.size == 2) row[1].first.split else null,
                                onSplit = { split -> actions.saveWidgets(widgets.map { if (it.id == row[1].first.id) it.copy(split = split) else it }) },
                                modifier = rowModifier,
                                bottomPadding = when {
                                    index < rows.lastIndex -> WidgetVerticalPadding
                                    gapBelow -> 0.dp
                                    // As between two sections.
                                    slot == WidgetSlot.TOP && mainSections.isNotEmpty() -> DividerHeight
                                    else -> WidgetVerticalPadding
                                },
                            ) { place, available, pair ->
                                val (widget, info) = row[place]
                                key(widget.id) {
                                    HomeWidget(
                                        widget = widget,
                                        info = info,
                                        host = widgetHost,
                                        views = widgetViews,
                                        available = available,
                                        pair = pair,
                                        onLongPress = if (locked) null else { x, y, on ->
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            // Held: the resize frame shows, or the menu for a part of Sonet's clock. Moved: the
                                            // widget follows the finger instead.
                                            if (on != null && quickActions) {
                                                resizingWidget = null
                                                openClockMenu(on, onNone = { if (!widgetDragMoved) resizingWidget = widget.id })
                                            } else resizingWidget = widget.id
                                            widgetDragId = widget.id
                                            widgetDragMoved = false
                                            widgetDragStart = Offset(x, y)
                                            widgetPointer = widgetDragStart
                                            val top = itemBounds[WidgetBoundsKeys.widget(widget.id)]?.top ?: y
                                            draggedWidgetTop = top
                                            widgetGrabOffset = y - top
                                        },
                                        onLongPressMove = { x, y ->
                                            widgetPointer = Offset(x, y)
                                            if (!widgetDragMoved && (widgetPointer - widgetDragStart).getDistance() > with(density) { 16.dp.toPx() }) {
                                                widgetDragMoved = true
                                                if (resizingWidget == widget.id) resizingWidget = null
                                                quickMenu.close(dragged = true)
                                            }
                                            if (widgetDragMoved) updateWidgetDrop()
                                        },
                                        onLongPressEnd = { canceled ->
                                            if (canceled) quickMenu.close()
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
                                                Offset(widgetPointer.x - widgetDragStart.x, widgetPointer.y - widgetGrabOffset - draggedWidgetTop)
                                            } else Offset.Zero
                                        },
                                        resizing = resizingWidget == widget.id,
                                        onRemove = {
                                            resizingWidget = null
                                            actions.removeWidget(widget.id)
                                        },
                                        style = wallpaperStyle,
                                        media = media,
                                        onResize = { resized ->
                                            actions.saveWidgets(widgets.map { if (it.id == resized.id) resized else it })
                                        },
                                        onFrameBounds = { widgetFrames[widget.id] = it },
                                        buttonsReach = buttonsReach,
                                        // Only the widget counts as occupied: beside a narrow widget is empty
                                        // space, where a long press opens the home screen's sheet.
                                        modifier = Modifier
                                            // Above the one beside it, with its frame and handles.
                                            .zIndex(if (widgetDragId == widget.id || resizingWidget == widget.id) 1f else 0f)
                                            .tracked(itemBounds, WidgetBoundsKeys.frame(widget.id))
                                            .occupies(occupied, "widget:${widget.id}")
                                            .listContent(widget.id),
                                    )
                                }
                            }
                        }
                    }
                    return rows.isNotEmpty()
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
                                extendAbovePx = with(density) { (if (topWidgets) DividerHeight + WidgetEdgeDropZone else EndDropZone).toPx() },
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
                                        sheetStartPage = pageForLongPress()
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
                                        customActions = sheetActions(WidgetSlot.beforeDivider(dividerId))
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
                                    openQuickMenu(app, LandingPlace.InList(app.key))
                                },
                                onDrag = {
                                    drag.move(it)
                                    if (drag.moved) quickMenu.close(dragged = true)
                                },
                                // Dragged: drop it. Held still: nothing happens, and its quick actions stay.
                                onRelease = {
                                    drag.finish()?.let { (dropped, target) ->
                                        land(dropped, drag.pointer, target)
                                        onDrop(dropped, target)
                                    }
                                },
                                onCancel = { quickMenu.close(); cancelDrag(LandingPlace.InList(app.key)) },
                            ),
                            leading = { AppIcon(app) },
                            landingPlace = LandingPlace.InList(app.key),
                            onClickLabel = stringResource(R.string.a11y_open),
                            accessibilityActions = mainAppActions(app, sectionIndex, mainSections),
                            onMenuKey = { showQuickActions(app, LandingPlace.InList(app.key)) },
                            // Highlighted when another app hovers over it; held, it shrinks and fades a little.
                            highlighted = drag.hovered == DropTarget.App(app.key),
                            pressed = isDragged && !drag.moved,
                            dimmed = isDragged && drag.moved,
                            modifier = Modifier
                                .animateItem()
                                // All across the screen, so it's easy to hit.
                                .dropTarget(drag, DropTarget.App(app.key), edge = sectionTarget),
                            // Beside the name is empty space, where a long press opens the sheet.
                            contentModifier = Modifier.occupies(occupied, rowKey),
                            visibleModifier = Modifier.entrance(entrance, rowKey),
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

                items(sections.groups, key = { GROUP_KEY_PREFIX + it.group.id }) { section ->
                    val group = section.group
                    val rowKey = GROUP_KEY_PREFIX + group.id
                    val isDragged = drag.folder?.id == group.id
                    // As for apps: it stays composed while it's dragged.
                    val pinnable = LocalPinnableContainer.current
                    DisposableEffect(isDragged) {
                        val handle = if (isDragged) pinnable?.pin() else null
                        onDispose { handle?.release() }
                    }
                    FolderRow(
                        section = section,
                        style = wallpaperStyle,
                        onOpen = { openFolderFromRow(group.id) },
                        // Hold, then drag into another folder.
                        gestures = Modifier.longPressDrag(
                            key = group.id,
                            enabled = !locked,
                            onLongPress = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                landing.cancel()
                                drag.start(group, it)
                            },
                            onDrag = drag::move,
                            onRelease = {
                                val dropped = drag.finishFolder()
                                // Only held, it's a tap that took long.
                                if (dropped == null) openFolderFromRow(group.id)
                                else onFolderDrop(dropped.first, drag.pointer, dropped.second)
                            },
                            onCancel = {
                                if (drag.moved) landing.landOn(group, drag.pointer, LandingPlace.Folder(group.id))
                                drag.cancel()
                            },
                        ),
                        accessibilityActions = folderRowActions(group),
                        highlighted = drag.hovered == DropTarget.Group(group.id),
                        pressed = isDragged && !drag.moved,
                        dimmed = isDragged && drag.moved,
                        modifier = Modifier.animateItem().dropTarget(drag, DropTarget.Group(group.id)),
                        contentModifier = Modifier.occupies(occupied, rowKey),
                        visibleModifier = Modifier.entrance(entrance, rowKey),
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
            }

            // With no status bar, the top of the screen opens the notification shade, a bar says
            // there are notifications, and a text that the battery is low. Android keeps taps on the
            // status bar to itself, so with it there, the space below it doesn't open the shade either.
            if (hideStatusBar) TopTapArea(
                showBar = notificationDots && shadeHasNotifications,
                showLowBattery = batteryLow,
                covered = openFolder != null || dragging,
                // These take the focus too, but leave the top of the screen as it is.
                ownPopupOpen = askingNotificationAccess || licensesOpen || askingAboutSearch || tutorialOpen,
                style = wallpaperStyle,
                buttonColors = buttonColors,
                statusBarHeight = statusBarPadding.calculateTopPadding(),
                iconCenter = sideInset + homeListPadding(appListStyle) + IconSize / 2,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .then(if (folderShown) Modifier.clearAndSetSemantics { } else Modifier),
            )

            // The round buttons, from the bottom up. While an app or a folder is dragged, there's a free
            // place for it too, showing once the finger nears the corner. They move apart for it.
            val appDragged = drag.dragging != null && drag.moved
            // Derived, so that not every move of the finger composes all this again.
            val nearButtons by remember(drag, density) {
                val distance = with(density) { SlotRevealDistance.toPx() }
                derivedStateOf { drag.active && drag.moved && buttonsArea.inflate(distance).contains(drag.pointer) }
            }
            // Not while a widget is resized, as they could cover its handles. A widget is also held first
            // to move it, so they only come back once it's dropped. Search above them does the same.
            val clearOfWidget = resizingWidget == null && (widgetDragId == null || widgetDragId == NEW_WIDGET)
            AnimatedVisibility(
                visible = clearOfWidget,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(end = ButtonsMargin, bottom = buttonsBottom)
                    // Above the sheet while it's open, like the list: changes to them show there
                    // too. The top one stays on the screen, even if there's no room for them all.
                    .graphicsLayer {
                        val bottom = buttonsBottom.toPx()
                        val room = screenHeight - bottom - size.height - statusBarPadding.calculateTopPadding().toPx() - SheetListGap.toPx()
                        translationY = -sheetLift(sheetCover.value, sheetOpenCover.value, sheetShrink.value) { cover ->
                            (cover + SheetListGap.toPx() - bottom).coerceAtMost(room).coerceAtLeast(0f)
                        }
                    }
                    .onGloballyPositioned { buttonsArea = it.boundsInRoot() }
                    .then(
                        if (folderSwipe) Modifier.pointerInput(folderOpening) {
                            detectSwipeUpFromFolder(
                                folderOpening,
                                folderAt = { at ->
                                    currentSections.buttons.mapNotNull { it.folder?.group?.id }.takeIf { openFolder == null }
                                        ?.firstOrNull { drag.boundsOf(DropTarget.Group(it))?.contains(buttonsArea.topLeft + at) == true }
                                },
                                onOpen = ::openFolderFromRow,
                            )
                        } else Modifier
                    )
                    .behindSearch(searchOpen || greeting, backdropFade),
                enter = fadeIn(tween(ButtonsFadeMillis)) + scaleIn(Motion.Small, initialScale = ButtonsHiddenScale),
                exit = fadeOut(tween(ButtonsFadeMillis)) + scaleOut(Motion.Exit, targetScale = ButtonsHiddenScale),
            ) {
            // Colored icons are smaller than the round buttons, in the same places: closer
            // together, so they're about as far apart as the buttons look.
            val gap = if (LocalColoredIcons.current) ColoredButtonGap else RoundButtonGap
            val step = RoundButtonSize + gap
            val targets = sections.buttons.map { if (it.folder != null) DropTarget.Group(it.key) else DropTarget.App(it.key) }
            SideEffect {
                with(density) { drag.setButtons(targets, ButtonStack(buttonsArea.left, buttonsArea.bottom, RoundButtonSize.toPx(), gap.toPx())) }
            }
            // Derived, as above.
            val places by remember(drag) { derivedStateOf(structuralEqualityPolicy()) { drag.buttonPlaces } }
            // Each at its own height, rather than in a column, so that they can move to another place.
            Box(Modifier.size(RoundButtonSize, (step * (targets.size + if (places.showsFree) 1 else 0) - gap).coerceAtLeast(0.dp))) {
                @Composable
                fun Modifier.inPlace(place: Int): Modifier {
                    val at = animateFloatAsState(place.toFloat(), Motion.Small, label = "buttonPlace")
                    return align(Alignment.BottomEnd).offset { IntOffset(0, -(at.value * step.toPx()).roundToInt()) }
                }
                @Composable
                fun Modifier.button(key: String) = this
                    .homeContent(folderShown, homeFade, homeShrink)
                    .behindQuickMenu(inFolder = false, shrink = HomeButtonShrink)
                    .quickMenuPlace(LandingPlace.OnButton(key))
                // One free place is enough, as there are no gaps between them. The trash is above it.
                places.free?.takeIf { places.showsFree }?.let { free ->
                    EmptySlot(
                        visible = nearButtons,
                        highlighted = drag.hovered is DropTarget.Slot,
                        color = wallpaperStyle.text,
                        modifier = Modifier.inPlace(free).homeContent(folderShown, homeFade, homeShrink),
                    )
                }
                for (slot in sections.buttons.indices.reversed()) {
                    val button = sections.buttons[slot]
                    val target = targets[slot]
                    // Keyed by what's on it, so a button being dragged keeps its gesture when the buttons change.
                    key(button.key) {
                    val highlighted = drag.hovered == target
                    val buttonModifier = Modifier
                        .inPlace(places.placeOf(target).takeIf { it >= 0 } ?: slot)
                        .button(button.key)
                        .entrance(entrance, "button:" + button.key)
                        .dropTarget(drag, target)
                    val app = button.app
                    val folder = button.folder
                    if (app != null) {
                            AppButton(
                                app = app,
                                buttonColors = buttonColors,
                                dotColor = contrast.dot,
                                glow = scrim,
                                highlighted = highlighted,
                                dimmed = drag.dragging?.key == app.key && drag.moved,
                                // Hold and drag: between others to move it there, onto another for a
                                // folder, or anywhere else to take it off (into the list, or the folder it's dropped on).
                                gestures = Modifier.longPressDrag(
                                    key = app.key,
                                    enabled = !locked,
                                    onLongPress = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        landing.cancel()
                                        drag.start(app, it, section = null)
                                        openQuickMenu(app, LandingPlace.OnButton(app.key))
                                    },
                                    onDrag = {
                                        drag.move(it)
                                        if (drag.moved) quickMenu.close(dragged = true)
                                    },
                                    onRelease = {
                                        drag.finish()?.let { (dropped, target) ->
                                            land(dropped, drag.pointer, target)
                                            onDropFromButton(dropped, target)
                                        }
                                    },
                                    onCancel = { quickMenu.close(); cancelDrag(LandingPlace.OnButton(app.key)) },
                                ),
                                modifier = buttonModifier,
                                accessibilityActions = roundButtonActions(button, slot),
                                onMenuKey = { showQuickActions(app, LandingPlace.OnButton(app.key)) },
                            ) { launchApp(context, app) }
                    } else if (folder != null) {
                        val group = folder.group
                        FolderButton(
                            section = folder,
                            buttonColors = buttonColors,
                            dotColor = contrast.dot,
                            glow = scrim,
                            highlighted = highlighted,
                            dimmed = drag.folder?.id == group.id && drag.moved,
                            // As for its row in the list.
                            gestures = Modifier.longPressDrag(
                                key = group.id,
                                enabled = !locked,
                                onLongPress = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    landing.cancel()
                                    drag.start(group, it)
                                },
                                onDrag = drag::move,
                                onRelease = {
                                    val dropped = drag.finishFolder()
                                    if (dropped == null) openFolderFromRow(group.id)
                                    else onFolderDrop(dropped.first, drag.pointer, dropped.second)
                                },
                                onCancel = {
                                    if (drag.moved) landing.landOn(group, drag.pointer, LandingPlace.OnButton(group.id))
                                    drag.cancel()
                                },
                            ),
                            modifier = buttonModifier,
                            accessibilityActions = roundButtonActions(button, slot),
                        ) { openFolderFromRow(group.id) }
                    }
                    }
                }
            }
            }

            // Behind an open folder, over the traces of the home screen. Comes and goes with them.
            val folderAtButtons = remember { booleanArrayOf(false) }
            // Until it has gone again, where the last one was.
            openFolder?.let { folderAtButtons[0] = sections.isAtButtons(it) }
            if (homeFade > 0f) {
                val mirrored = sideOf(folderAtButtons[0]) == LayoutDirection.Rtl
                WallpaperScrim(
                    contrast.folderScrim,
                    centered = appListStyle == AppListStyle.Centered,
                    // It reaches further on the side the apps are on.
                    Modifier.matchParentSize().graphicsLayer { alpha = homeFade; if (mirrored) scaleX = -1f },
                    fadeY = FolderScrimFadeY,
                )
            }

            // Drawn in this window (not as a dialog), so an app can be dragged out of it
            // straight into the list.
            Box(Modifier.matchParentSize().behindSearch(searchOpen || greeting, backdropFade)) {
            listOf(folders.top, folders.nested).forEach { level ->
            repeat(2) { place ->
                key(level, place) {
                    val isNested = level === folders.nested
                    val inFront = place == level.place
                    val folder = level.idAt(place)
                    val parent = if (isNested) folder?.let(sections::parentOf)?.group?.id else null
                    val covered = !isNested && inFront && folderCovered
                    val focusLayer = rememberFocusLayer(
                        inFront && folder != null && !covered && !quickMenu.isOpen && sheetWidgetSlot == null && !searchOpen
                    )
                    CompositionLocalProvider(LocalFocusLayer provides focusLayer) {
                    FolderPopupHost(
                        sections = sections,
                        openFolder = folder,
                        anchorY = level.anchorAt(place),
                        back = { if (!inFront) 0f else if (isNested) nestedBack.progress else folderBack.progress },
                        pull = (if (isNested) nestedPull else folderPull).takeIf { inFront },
                        closeOnSwipe = folderSwipe,
                        isNested = isNested,
                        covered = covered,
                        cover = { if (!isNested && inFront) folderFade() else 0f },
                        coverShrink = { if (!isNested && inFront) folderShrink() else 0f },
                        nameFlies = !folders.closedTogether,
                        nameFolder = newFolder,
                        onNaming = { newFolder = null },
                        style = wallpaperStyle,
                        onClose = { level.close(place, folder) },
                        onRename = { group, name -> actions.renameGroup(group.id, name) },
                        onSaveSections = { group, next -> actions.saveFolderSections(group.id, next) },
                        locked = locked,
                        // The sheet opens, and the folder closes as it does. On its way out, the folder
                        // still takes the rest of the touch, so lifting the finger doesn't tap the sheet.
                        onLongPressEmptySpace = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            sheetStartPage = pageForLongPress()
                            sheetWidgetSlot = WidgetSlot.BOTTOM
                            openFolder = null
                        },
                        onLongPressEnd = { openFolder = null },
                        onOpenApp = { app -> openFolder = null; launchApp(context, app) },
                        onOpenFolder = ::openNestedFolder,
                        folderOpening = nestedOpening.takeUnless { isNested },
                        lastFolderSwipe = lastFolderSwipe,
                        onFolderDropOut = { group, target -> onFolderDrop(group, drag.pointer, target, parent = folder) },
                        inside = level.drags[place],
                        droppedSections = settlingFolder?.takeIf { it.first == folder }?.second,
                        onHold = ::openQuickMenu,
                        drag = drag,
                        onDragOut = { app, pressedAt, at ->
                            // Out of a folder inside another, that one is the next stop.
                            drag.start(app, if (parent == null) pressedAt else at, section = null)
                            if (parent != null) drag.enter(
                                id = parent,
                                folder = folders.top.drag,
                                section = null,
                                returned = true,
                                // Not [openFolder]: the one inside has to stay, unseen, for the rest of the drag.
                                onLeave = { folders.top.open = null },
                            )
                        },
                        onDragCanceled = {
                            if (parent != null && folders.nested.open == folder && folders.top.open == null) folders.top.open = parent
                        },
                        onDropInFolder = { app, from, target ->
                            land(app, from, target)
                            dropInFolder(app, target)
                        },
                        onDropOut = { app, groupId, target ->
                            land(app, drag.pointer, target)
                            onDropFromFolder(app, groupId, target)
                        },
                        appActions = { app -> folderAppActions(app, folder.takeIf { it != HIDDEN_APPS }) },
                        onAppMenuKey = { app -> showQuickActions(app, LandingPlace.InFolder(folder ?: HIDDEN_APPS, app.key)) },
                    )
                    }
                }
            }
            }
            }

            // What's behind it is as behind a folder, which has its own already.
            if (quickMenu.inFolder == false) WallpaperScrim(
                contrast.folderScrim,
                centered = appListStyle == AppListStyle.Centered,
                Modifier.matchParentSize().graphicsLayer { alpha = quickMenu.fade.value },
                fadeY = FolderScrimFadeY,
            )
            val heldInFolder = (quickMenu.shown?.place as? LandingPlace.InFolder)?.folder
            CompositionLocalProvider(
                LocalFocusLayer provides rememberFocusLayer(quickMenu.isOpen),
                LocalLayoutDirection provides sideOf(atButtons = heldInFolder?.let(sections::isAtButtons) ?: false),
            ) {
            QuickMenuLayer(
                menu = quickMenu,
                style = wallpaperStyle,
                topInset = statusBarPadding.calculateTopPadding(),
                button = { app ->
                    AppButton(
                        app = app,
                        buttonColors = buttonColors,
                        dotColor = contrast.dot,
                        glow = scrim,
                        highlighted = false,
                        dimmed = false,
                        gestures = Modifier,
                    ) { quickMenu.close(); launchApp(context, app) }
                },
                onOpenApp = { app -> quickMenu.close(); openFolder = null; launchApp(context, app) },
            )
            }

            val aboveButtonsFill = quietButtonFill(contrast)

            // Also over an open folder.
            val trashShown = appDragged || draggingInFolder || quickMenu.isOnTrash
            // Open for an app over it, and then for as long as it asks what to do with that.
            val trashOpen = drag.hovered == DropTarget.Trash || quickMenu.isOnTrash
            val searchShown = search && clearOfWidget && sections.loaded && entrance.finished && !greeting && sheetWidgetSlot == null && (trashShown || !dragging)
            // The search button turns over to become the trash, and back.
            val trashTurn = animateFloatAsState(if (trashShown) 1f else 0f, Motion.Turn, label = "trashTurn")
            val searchShows by remember { derivedStateOf { searchOpen || searchOpening.progress > 0f } }
            if (search || searchShows) SearchLayer(
                button = search,
                // Not before the round buttons, which it's above.
                shown = searchShown,
                trash = trashShown,
                turn = { trashTurn.value },
                open = searchOpen,
                opening = searchOpening,
                onOpenChange = { searchOpen = it },
                query = searchQuery,
                apps = remember(sections) { searchable(sections) },
                color = wallpaperStyle.text,
                fill = aboveButtonsFill,
                scrim = contrast.folderScrim,
                topInset = statusBarPadding.calculateTopPadding(),
                buttonBottom = aboveButtons.bottom,
                buttonEnd = ButtonsMargin + aboveButtons.fromButtons,
                onLaunch = { app -> openFolder = null; launchApp(context, app) },
            )

            // Where a dragged app can be dropped to hide or uninstall it: above an open folder
            // too, and in line with the round buttons (or beside them, on a low screen).
            EmptySlot(
                // With search, which side shows is up to the turn.
                visible = trashShown || search,
                highlighted = trashOpen,
                color = wallpaperStyle.text,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = aboveButtons.bottom, end = ButtonsMargin + aboveButtons.fromButtons)
                    .dropTarget(drag, DropTarget.Trash)
                    .then(if (search) Modifier.coinSide(back = true) { trashTurn.value } else Modifier),
                size = roundButtonLook,
                fill = aboveButtonsFill,
            ) {
                TrashIcon(open = trashOpen, color = wallpaperStyle.text)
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
                    val beside = place?.first?.beside
                    if (beside != null) {
                        // Along the side of the widget, in the middle of the gap there would be.
                        DropLine(
                            wallpaperStyle.text,
                            Modifier.fromTopLeft().layout { measurable, _ ->
                                val frame = itemBounds[WidgetBoundsKeys.frame(beside.widgetId)] ?: Rect.Zero
                                // Follows it as the list scrolls.
                                val (top, bottom) = listContents[beside.widgetId] ?: Extent(0f, 0f)
                                val line = measurable.measure(Constraints.fixed(DropLineHeight.roundToPx(), (bottom - top).roundToInt()))
                                val gap = WidgetPairGap.toPx() / 2
                                val x = if (beside.after != widgetsRtl) frame.right + gap else frame.left - gap
                                layout(line.width, line.height) { line.place((x - line.width / 2f).roundToInt(), top.roundToInt()) }
                            },
                            vertical = true,
                        )
                    } else if (place != null) {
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

            // The app (icon or name) or folder following the finger while dragging, also inside a folder.
            val held = drag.takeIf { it.active && it.moved } ?: dragInFolder
            held?.let { it.dragging ?: it.folder }?.let { dragged ->
                DragGhost(dragged, pointer = { held.pointer }, style = wallpaperStyle, iconSize = DragIconSize)
            }
            LandingGhost(landing, wallpaperStyle, DragIconSize)
            // While a locked long press goes on, so it's clear it does something.
            PressRippleLayer(pressRipples, wallpaperStyle.text, Modifier.matchParentSize())

            // Over everything on the home screen, such as widgets, but out of the way of what's done there.
            val tutorialShown = !dragging && !folderShown && !quickMenu.isOpen && !searchOpen && clearOfWidget
            // In line with how the round buttons look, and below the status bar, or a camera, even while it's hidden.
            val tutorialPlace = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top))
                .padding(top = TutorialTopGap, end = ButtonsMargin + (RoundButtonSize - roundButtonLook) / 2)
            Tutorial(
                part = tutorialPart,
                visible = tutorialShown,
                done = stepsShown,
                open = tutorialOpen,
                onOpenChange = { tutorialOpen = it },
                colors = buttonColors,
                onStep = { step ->
                    when (step) {
                        // Stays open, to see it checked afterward.
                        TutorialStep.SetAsHome -> onAskForDefaultHome()
                        // As in the preferences, so also off again.
                        TutorialStep.Notifications -> turnNotifications(!notificationDots)
                        // Out of the way, to try it.
                        TutorialStep.Drag, TutorialStep.Customize -> tutorialOpen = false
                    }
                },
                onComplete = ::completeTutorial,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .then(tutorialPlace)
                    .entrance(entrance, TUTORIAL_KEY),
            )
            Greeting(
                visible = greeting,
                color = wallpaperStyle.text,
                scrim = contrast.folderScrim,
                centered = appListStyle == AppListStyle.Centered,
                onDismiss = { tutorialStage = TutorialPart.None },
                place = tutorialPlace,
                modifier = Modifier.matchParentSize(),
            )
            // It's over once everything is done, and has been seen to be: the menu opens for the last step.
            val allDone = tutorialStage == TutorialPart.Steps && entrance.finished && stepsDone.size == TutorialStep.entries.size &&
                tutorialShown && sheetWidgetSlot == null
            LaunchedEffect(allDone) {
                if (!allDone) return@LaunchedEffect
                lifecycle.withResumed {}
                if (!tutorialOpen) {
                    tutorialOpen = true
                    delay(BeforeLastStepTime)
                }
                stepsShown = stepsDone
                delay(LastStepTime)
                completeTutorial()
            }

            // Nothing can be touched until the entrance is over.
            if (!entrance.finished) Box(Modifier.matchParentSize().pointerInput(Unit) {})
        }
    }

    sheetWidgetSlot?.let { slot ->
        key(sheetOpenings) {
        LauncherPreferencesSheet(
            startPage = sheetStartPage,
            onClosed = { page ->
                lastSheetPage = page
                sheetClosedAt = SystemClock.elapsedRealtime()
            },
            onOpenness = { sheetOpenness = it },
            onHeight = { sheetHeight = it },
            onOpenHeight = { sheetOpenHeight = it },
            onSettling = { sheetSettling = it },
            appListStyle = appListStyle,
            onAppListStyleChange = actions::setAppListStyle,
            strongOverlay = strongOverlay,
            onStrongOverlayChange = actions::setStrongOverlay,
            swipeDown = swipeDown,
            onSwipeDownChange = actions::setSwipeDown,
            lastFolderSwipe = lastFolderSwipe,
            onLastFolderSwipeChange = actions::setLastFolderSwipe,
            folderSwipe = folderSwipe,
            onFolderSwipeChange = actions::setFolderSwipe,
            quickActions = quickActions,
            onQuickActionsChange = actions::setQuickActions,
            search = search || askingAboutSearch,
            onSearchChange = { on ->
                askingAboutSearch = on && !searchTurnedOnBefore && hasFewApps(sections)
                if (!askingAboutSearch) actions.setSearch(on)
            },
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
            notificationAccess = notificationAccess,
            onNotificationDotsChange = ::turnNotifications,
            notificationsPerApp = notificationsPerApp,
            onNotificationsPerAppChange = { on ->
                if (on && !NotificationDots.hasAccess(context)) {
                    askingForMedia = false
                    askingForEachApp = true
                    askingNotificationAccess = true
                } else {
                    if (on && !notificationDots) actions.setNotificationDots(true)
                    actions.setNotificationsPerApp(on)
                }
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
            onFontChange = actions::setFont,
            onGoogleSansLookChange = actions::setGoogleSansLook,
            widgetHost = widgetHost,
            onPickWidget = { sheetWidgetSlot = null; addWidget(it, slot, null) },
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
            covered = licensesOpen,
            onDismiss = { sheetWidgetSlot = null },
        )
        }
    }

    newWidget?.let { held -> if (held.moved) NewWidgetGhost(held) }

    // Above the sheet, which may still be open.
    TopToast(toast, onTimeout = { toast = null })

    if (askingNotificationAccess) {
        NotificationAccessDialog(
            forMedia = askingForMedia,
            onContinue = {
                askingNotificationAccess = false
                // The media controls only need the access.
                if (!askingForMedia) {
                    actions.setNotificationDots(true)
                    if (askingForEachApp) actions.setNotificationsPerApp(true)
                }
                openNotificationAccessSettings(context)
            },
            onDismiss = {
                askingNotificationAccess = false
                if (askingForMedia) actions.declineMediaSetUp()
            },
        )
    }

    if (askingAboutSearch) SearchTipDialog(onTurnOn = { answerAboutSearch(true) }, onKeepOff = { answerAboutSearch(false) })

    if (licensesOpen) LicensesSheet(onDismiss = { licensesOpen = false })
}

/** The round buttons, as they go away while a widget is resized. */
private const val ButtonsFadeMillis = 150
private const val ButtonsHiddenScale = 0.8f

/**
 * How long a press opens the launcher preferences when they're locked.
 * A second less than the 5 that R.string.lock_text promises, on purpose: people tend to start
 * counting from 1 as they press down.
 */
private const val LockedPressMillis = 4_000L

/** Longer than it takes two folders to close at once. */
private val ClosedTogetherTime = 400.milliseconds

/** How long the sheet opens on the page it was closed on. */
private const val SheetPageKeptMillis = 10_000L

/** At most how long setting a wallpaper takes: until then, its preview stays. */
private const val WallpaperSetMillis = 5_000L

/** The least time for a press that opens the launcher preferences: 0 is a usual long press. */
internal fun sheetPressMillis(locked: Boolean) = if (locked) LockedPressMillis else 0L

private val RoundButtonGap = 16.dp
private val ColoredButtonGap = 8.dp
