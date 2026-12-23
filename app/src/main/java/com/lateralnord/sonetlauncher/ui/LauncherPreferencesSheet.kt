package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppListStyle
import com.lateralnord.sonetlauncher.data.IconShape
import com.lateralnord.sonetlauncher.data.Wallpaper
import com.lateralnord.sonetlauncher.system.WidgetHost
import com.lateralnord.sonetlauncher.ui.theme.popupContainer
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * The home screen's sheet, from a long press on empty space, in two pages side by side: widgets to
 * add, then the launcher preferences. A bottom sheet half the screen tall, the same for both pages.
 * On a phone without any widgets to add, only the preferences, without page dots.
 * No dimming behind it, so each
 * choice shows on the home screen right away. Choices apply (and are saved) as soon as they're
 * picked. Picking a widget, or Hidden apps (under the widgets), slides the sheet away first. Swiping the sheet
 * down, tapping the home screen above it, or Back closes it. The less common preferences are in a
 * popover, from a pill with an ellipsis. About, or the question whether to lock the preferences,
 * takes the place of all this until it's closed, with the sheet as tall as it was. Only with one of
 * those, or a popover, is the home screen dimmed, and a tap on it goes back.
 */
@Composable
fun LauncherPreferencesSheet(
    appListStyle: AppListStyle,
    onAppListStyleChange: (AppListStyle) -> Unit,
    strongOverlay: Boolean,
    onStrongOverlayChange: (Boolean) -> Unit,
    swipeDown: Boolean,
    onSwipeDownChange: (Boolean) -> Unit,
    lastFolderSwipe: Boolean,
    onLastFolderSwipeChange: (Boolean) -> Unit,
    folderSwipe: Boolean,
    onFolderSwipeChange: (Boolean) -> Unit,
    quickActions: Boolean,
    onQuickActionsChange: (Boolean) -> Unit,
    search: Boolean,
    onSearchChange: (Boolean) -> Unit,
    /** The menu with more settings, also when the whole sheet closes with it. */
    onMenuClosed: () -> Unit,
    highContrastText: Boolean,
    onHighContrastTextChange: (Boolean) -> Unit,
    // Whether it takes a longer press to open this sheet, and apps and widgets can't be moved.
    locked: Boolean,
    onLockedChange: (Boolean) -> Unit,
    // Locked, and the sheet has slid away.
    onLocked: () -> Unit,
    hideStatusBar: Boolean,
    onHideStatusBarChange: (Boolean) -> Unit,
    // Only shown with "Left with icons", the one style that shows icons.
    iconShape: IconShape,
    onIconShapeChange: (IconShape) -> Unit,
    notificationDots: Boolean,
    // Without access, the bell isn't struck through: the dots aren't turned off, only not set up.
    notificationAccess: Boolean,
    onNotificationDotsChange: (Boolean) -> Unit,
    // Which of Sonet's own wallpapers is in use, if any.
    currentWallpaper: Wallpaper?,
    // One picked to try it out, shown in place of the real one: see [onSetWallpaper].
    previewWallpaper: Wallpaper?,
    onPreviewWallpaper: (Wallpaper?) -> Unit,
    onSetWallpaper: (Wallpaper) -> Unit,
    // Opens the system's own wallpaper picker.
    onMoreWallpapers: () -> Unit,
    // Opens the system's own settings for it.
    onChangeFontSize: () -> Unit,
    widgetHost: WidgetHost,
    onPickWidget: (AppWidgetProviderInfo) -> Unit,
    // Holding a widget, to drag it to its place. Null: they can't be dragged.
    widgetDrag: ShelfDrag?,
    // A widget is being dragged out of the sheet, which is out of the way meanwhile.
    away: Boolean,
    // Null when no apps are hidden: then they're not in the popover.
    onShowHiddenApps: (() -> Unit)?,
    version: String,
    onOpenAppInfo: () -> Unit,
    onOpenAuthorSite: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onShowLicenses: () -> Unit,
    onDismiss: () -> Unit,
    // Opens on the preferences, rather than the widgets.
    startWithOptions: Boolean = false,
    // See [PeekingSheet].
    onOpenness: (Float) -> Unit = {},
    onHeight: (Float) -> Unit = {},
    onOpenHeight: (Float) -> Unit = {},
    onSettling: (Boolean) -> Unit = {},
) {
    var openPanel by rememberSaveable { mutableStateOf<PreferencesPanel?>(null) }
    // The preferences fade out, then the panel in.
    val panel by animateFloatAsState(if (openPanel != null) 1f else 0f, tween(PanelFadeMillis), label = "panel")
    var openPopover by rememberSaveable { mutableStateOf<PreferencesPopover?>(null) }
    val currentOnMenuClosed by rememberUpdatedState(onMenuClosed)
    if (openPopover != null) DisposableEffect(Unit) { onDispose { currentOnMenuClosed() } }
    val popover by animateFloatAsState(if (openPopover != null) 1f else 0f, tween(PopoverFadeMillis), label = "popover")
    val popoverGrowth = animateFloatAsState(if (openPopover != null) 1f else 0f, if (openPopover != null) Motion.Grow else Motion.Small, label = "popoverGrowth")
    // While a wallpaper is tried out, the sheet stays open: trying to close it shows the two
    // choices for it instead, a little bigger for a moment.
    val wallpaperChoices = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    PeekingSheet(
        onDismiss = onDismiss,
        held = previewWallpaper != null,
        onHeld = {
            scope.launch {
                wallpaperChoices.animateTo(ChoicesPulse, tween(ChoicesPulseMillis, easing = FastOutSlowInEasing))
                wallpaperChoices.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
            }
        },
        // Never part way: the pages are as tall as each other.
        startExpanded = true,
        away = away,
        overlay = { maxOf(panel, popover) },
        onTapAbove = when {
            openPanel != null -> ({ openPanel = null })
            openPopover != null -> ({ openPopover = null })
            else -> null
        },
        onOpenness = onOpenness,
        onHeight = onHeight,
        onOpenHeight = onOpenHeight,
        onSettling = onSettling,
        // The widgets scroll and fade out all the way down to the bottom of the screen.
        behindNavigationBar = true,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
    ) {
        val panelBack = rememberBackGesture(enabled = openPanel != null) { openPanel = null }
        // What has to stay clear of the navigation bar, which the sheet goes on behind.
        val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val withWidgets = widgetHost.hasWidgets
        // Still the one that was open while it fades out.
        var shownPanel by remember { mutableStateOf(openPanel) }
        fun open(panel: PreferencesPanel) { shownPanel = panel; openPanel = panel }
        val popoverBack = rememberBackGesture(enabled = openPopover != null) { openPopover = null }
        // Still the one that was open while it fades out.
        var shownPopover by remember { mutableStateOf(openPopover) }
        fun open(popover: PreferencesPopover) { shownPopover = popover; openPopover = popover }
        // Where each popover's pill is, within all of the content.
        var contentCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val popoverPills = remember { mutableStateMapOf<PreferencesPopover, Rect>() }
        fun Modifier.opens(popover: PreferencesPopover) = onGloballyPositioned { pill ->
            contentCoords?.takeIf { it.isAttached }?.let { popoverPills[popover] = it.localBoundingBoxOf(pill) }
        }
        Box(Modifier.onGloballyPositioned { contentCoords = it }) {
            CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(openPanel == null && openPopover == null)) {
            // Still laid out while a panel is there, so the sheet stays as tall.
            Column(
                Modifier
                    // Dimmed behind the popover, which has the pills' color.
                    .graphicsLayer { alpha = (1f - 2f * panel).coerceAtLeast(0f) * (1f - PopoverDimming * popover) }
                    .then(if (openPanel != null || openPopover != null) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                // Two pages, side by side: the widgets, then the preferences. As tall as each other, so
                // the sheet doesn't change height between them.
                // Only the preferences on a phone without any widgets to add.
                val pages = rememberPagerState(initialPage = if (startWithOptions && withWidgets) OptionsPage else WidgetsPage) {
                    if (withWidgets) PageCount else 1
                }
                Box(
                    Modifier
                        .height(sheetPageHeight() + navigationBar)
                        // Behind the navigation bar, the widgets can be seen but not touched: a touch
                        // there is most likely meant for the bar. Caught before anything in the pages
                        // sees it.
                        .pointerInput(navigationBar) {
                            val bar = navigationBar.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                if (down.position.y < size.height - bar) return@awaitEachGesture
                                down.consume()
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                ) {
                    HorizontalPager(pages, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
                        when (if (withWidgets) page else OptionsPage) {
                            // Sonet's own widget looks as it would on the home screen, which goes by this.
                            WidgetsPage -> CompositionLocalProvider(LocalAppListStyle provides appListStyle) {
                                WidgetShelf(
                                    host = widgetHost,
                                    onPick = { info -> closeThen { onPickWidget(info) } },
                                    drag = widgetDrag,
                                    contentPadding = PaddingValues(
                                        start = WidgetShelfGap,
                                        end = WidgetShelfGap,
                                        top = WidgetShelfGap,
                                        bottom = PageDotsRoom + navigationBar,
                                    ),
                                    // Building previews takes long enough to make the sheet stutter as it slides up.
                                    showWidgets = settled,
                                    modifier = Modifier.fillMaxSize().fadingBottom(PageDotsRoom + navigationBar),
                                    // Below the widgets, as far from them as they are from each other, and with
                                    // room under it to be clear of the dots. Not there without any hidden apps.
                                    footer = onShowHiddenApps?.let { show ->
                                        {
                                            Box(
                                                Modifier.fillMaxWidth().padding(bottom = HiddenAppsGap),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                BigButton(stringResource(R.string.hidden_apps), accented = false, background = false) { closeThen(show) }
                                            }
                                        }
                                    },
                                )
                            }
                            else -> BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = navigationBar)) {
                                // Everything a little bigger than it would be in less room, as far as the
                                // widest row, the round buttons, fits.
                                val density = LocalDensity.current
                                val optionsScale = ((maxWidth - SheetMargin * 2) / StyleButtonsWidth).coerceAtMost(OptionsScale)
                                EvenlySpaced(constraints.maxHeight, Modifier.verticalScroll(rememberScrollState())) {
                                  Column {
                                    // Wallpapers first, in rows that scroll sideways to the sheet's edges. Each
                                    // is only shown until "Set wallpaper": the one before can't always be put
                                    // back, as an app can't read a photo of the user's own.
                                    val shownWallpaper = previewWallpaper ?: currentWallpaper
                                    val pick = { wallpaper: Wallpaper -> onPreviewWallpaper(wallpaper.takeUnless { it == currentWallpaper }) }
                                    WallpaperColors(shownWallpaper, onPick = pick)
                                    WallpaperPictures(
                                        shownWallpaper,
                                        onPick = pick,
                                        onMore = {
                                            onPreviewWallpaper(null)
                                            onMoreWallpapers()
                                        },
                                    )
                                  }
                                    // While a wallpaper is tried out, the choices for it take the preferences' place.
                                    val setButtons by animateFloatAsState(if (previewWallpaper != null) 1f else 0f, label = "setWallpaper")
                                    Box(contentAlignment = Alignment.Center) {
                                        // The pills' text as large as the panels' (About, Lock), which aren't scaled.
                                        val panelText = MaterialTheme.typography.bodyLarge
                                        CompositionLocalProvider(
                                            LocalDensity provides Density(density.density * optionsScale, density.fontScale),
                                            // Out of reach too, while there's a wallpaper to choose about.
                                            LocalFocusLayer provides if (previewWallpaper == null) LocalFocusLayer.current else remember { FocusLayer().apply { setOnTop(false) } },
                                            LocalPillText provides panelText.copy(
                                                fontSize = panelText.fontSize / optionsScale,
                                                lineHeight = panelText.lineHeight / optionsScale,
                                            ),
                                        ) {
                                            Column(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .graphicsLayer { alpha = 1f - setButtons }
                                                    // Still there, so nothing moves, but out of reach.
                                                    .then(if (previewWallpaper != null) Modifier.clearAndSetSemantics {}.pointerInput(Unit) {} else Modifier),
                                            ) {
                                                // App list style: one round button per style, side by side and centered, each
                                                // showing its layout, then a single button that goes through the icon shapes.
                                                // The pills below are as far from them as they are apart.
                                                Row(
                                                    Modifier.fillMaxWidth().padding(vertical = OptionGap),
                                                    horizontalArrangement = Arrangement.spacedBy(OptionGap, Alignment.CenterHorizontally),
                                                ) {
                                                    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(OptionGap)) {
                                                        AppListStyle.entries.forEach { style ->
                                                            StyleButton(
                                                                icon = style.icon,
                                                                label = stringResource(style.label),
                                                                selected = style == appListStyle,
                                                                onClick = { onAppListStyleChange(style) },
                                                                iconShape = iconShape.takeIf { style == AppListStyle.LeftWithColoredIcons },
                                                            )
                                                        }
                                                    }
                                                    IconShapeButton(iconShape, onClick = { onIconShapeChange(iconShape.next) })
                                                }
                                                // The rest as symbols, side by side. Locking asks first; unlocking doesn't.
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(PillGap, Alignment.CenterHorizontally),
                                                ) {
                                                    // If Sonet has no access to notifications, turning it on explains why it's
                                                    // needed, then opens Android's settings; it shows as on once it has access.
                                                    SymbolPill(
                                                        label = stringResource(R.string.notification_dots),
                                                        onClick = { onNotificationDotsChange(!notificationDots) },
                                                        on = notificationDots,
                                                        toggle = true,
                                                    ) { color ->
                                                        // Struck through when off, the stroke drawn across as it turns off.
                                                        // Not before Sonet has access: until then, they're not set up yet.
                                                        val off by animateFloatAsState(
                                                            if (notificationDots || !notificationAccess) 0f else 1f,
                                                            tween(BellStrokeMillis, easing = FastOutSlowInEasing),
                                                            label = "bell",
                                                        )
                                                        Bell(off, color, size = 22.dp)
                                                    }
                                                    SymbolPill(
                                                        label = stringResource(if (locked) R.string.unlock else R.string.lock),
                                                        onClick = { if (locked) onLockedChange(false) else open(PreferencesPanel.Lock) },
                                                        on = locked,
                                                    ) { color ->
                                                        // Open when unlocked, and it springs open when unlocking.
                                                        val open by animateFloatAsState(
                                                            if (locked) 0f else 1f,
                                                            spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
                                                            label = "padlock",
                                                        )
                                                        Padlock(open, color, size = 22.dp)
                                                    }
                                                    SymbolPill(stringResource(R.string.change_font_size), onClick = onChangeFontSize) { color ->
                                                        PillIcon(R.drawable.ic_font_size, color)
                                                    }
                                                    MorePill(
                                                        label = stringResource(R.string.more_settings),
                                                        onClick = { open(PreferencesPopover.More) },
                                                        modifier = Modifier.opens(PreferencesPopover.More),
                                                    )
                                                }
                                            }
                                        }
                                        // As big as "Lock down", and as wide as each other: as the longer one needs.
                                        // Never taller than the preferences, so nothing moves.
                                        if (previewWallpaper != null || setButtons > 0f) ShrinkToFit(Modifier.matchParentSize().padding(horizontal = SheetMargin)) {
                                            Column(
                                                Modifier.width(IntrinsicSize.Max).graphicsLayer {
                                                    alpha = setButtons
                                                    scaleX = wallpaperChoices.value
                                                    scaleY = scaleX
                                                },
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(OptionGap * OptionsScale),
                                            ) {
                                                BigButton(stringResource(R.string.set_wallpaper), Modifier.fillMaxWidth()) {
                                                    previewWallpaper?.let(onSetWallpaper)
                                                }
                                                BigButton(stringResource(R.string.cancel), Modifier.fillMaxWidth(), accented = false) {
                                                    onPreviewWallpaper(null)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // The dots, and About Sonet in the corner, apart from the settings. About is only on
                    // the settings' page, fading as it's swiped away, as the widgets would be under it.
                    // It goes while a wallpaper is being tried, as the settings do.
                    val aboutShown by animateFloatAsState(if (previewWallpaper == null) 1f else 0f, label = "about")
                    val onSettingsPage = {
                        if (!withWidgets) 1f
                        else (1f - abs(pages.currentPage + pages.currentPageOffsetFraction - OptionsPage)).coerceIn(0f, 1f)
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = SheetMargin, end = SheetMargin, bottom = PageDotsGap + navigationBar)
                            // As tall without About, so that the dots stay where they are.
                            .heightIn(min = PillHeight),
                    ) {
                        if (withWidgets) PageDots(pages, Modifier.align(Alignment.Center))
                        if (aboutShown > 0f && onSettingsPage() > 0f) SymbolPill(
                            stringResource(R.string.about),
                            onClick = { if (previewWallpaper == null) open(PreferencesPanel.About) },
                            modifier = Modifier.align(Alignment.CenterEnd).graphicsLayer { alpha = aboutShown * onSettingsPage() },
                            plain = true,
                        ) { color ->
                            // A little bigger, without a background.
                            PillIcon(R.drawable.ic_info, color, size = 26.dp)
                        }
                    }
                }
            }
            }
            if (openPopover != null || popover > 0f) CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(openPopover != null)) {
                // A tap beside the popover only closes the popover.
                Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { openPopover = null } })
                shownPopover?.let { shown ->
                    PillPopover(
                        name = stringResource(
                            when (shown) {
                                PreferencesPopover.More -> R.string.more_settings
                            }
                        ),
                        anchor = { popoverPills[shown] ?: Rect.Zero },
                        shown = { popover },
                        growth = { popoverGrowth.value },
                        back = { popoverBack.progress },
                        onClose = { openPopover = null },
                        modifier = Modifier.matchParentSize().padding(bottom = navigationBar),
                    ) {
                        when (shown) {
                            PreferencesPopover.More -> {
                                MenuToggle(
                                    label = stringResource(R.string.high_contrast_text),
                                    checked = highContrastText,
                                    onCheckedChange = onHighContrastTextChange,
                                )
                                MenuToggle(
                                    label = stringResource(R.string.strong_overlay),
                                    checked = strongOverlay,
                                    onCheckedChange = onStrongOverlayChange,
                                )
                                // On (the default) shows the status bar; saved the other way round, as "hide".
                                MenuToggle(
                                    label = stringResource(R.string.status_bar),
                                    checked = !hideStatusBar,
                                    onCheckedChange = { onHideStatusBarChange(!it) },
                                )
                                // The swipes, apart from how things look.
                                Spacer(Modifier.height(MenuGroupGap))
                                MenuToggle(
                                    label = stringResource(R.string.folder_swipe),
                                    checked = folderSwipe,
                                    onCheckedChange = onFolderSwipeChange,
                                )
                                // Only works with the one above, so it's only there with it.
                                AnimatedVisibility(
                                    visible = folderSwipe,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut(),
                                ) {
                                    MenuToggle(
                                        label = stringResource(R.string.last_folder_swipe),
                                        checked = lastFolderSwipe,
                                        onCheckedChange = onLastFolderSwipeChange,
                                    )
                                }
                                MenuToggle(
                                    label = stringResource(R.string.swipe_down),
                                    checked = swipeDown,
                                    onCheckedChange = onSwipeDownChange,
                                )
                                // Ways to get to apps, and to what they offer.
                                Spacer(Modifier.height(MenuGroupGap))
                                MenuToggle(label = stringResource(R.string.search_button), checked = search, onCheckedChange = onSearchChange)
                                MenuToggle(
                                    label = stringResource(R.string.long_press_actions),
                                    checked = quickActions,
                                    onCheckedChange = onQuickActionsChange,
                                )
                                // Below the settings, what opens elsewhere. With widgets, it's under them instead.
                                if (!withWidgets) onShowHiddenApps?.let { show ->
                                    Spacer(Modifier.height(MenuGroupGap))
                                    MenuButton(stringResource(R.string.hidden_apps)) { closeThen(show) }
                                }
                            }
                        }
                    }
                }
            }
            if (openPanel != null || panel > 0f) CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(openPanel != null)) {
                val panelModifier = Modifier.matchParentSize().padding(bottom = navigationBar).graphicsLayer {
                    alpha = (2f * panel - 1f).coerceAtLeast(0f) * (1f - BackFade * panelBack.progress)
                    scaleX = 1f - BackShrink * panelBack.progress
                    scaleY = scaleX
                }
                when (shownPanel) {
                    PreferencesPanel.About -> AboutPanel(
                        version = version,
                        onOpenAppInfo = onOpenAppInfo,
                        onOpenAuthorSite = onOpenAuthorSite,
                        onOpenGitHub = onOpenGitHub,
                        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                        onShowLicenses = onShowLicenses,
                        onClose = { openPanel = null },
                        modifier = panelModifier,
                    )
                    // Locking is the last thing to do here, so it closes the sheet.
                    PreferencesPanel.Lock -> LockPanel(
                        onLock = { onLockedChange(true); closeThen(onLocked) },
                        onClose = { openPanel = null },
                        modifier = panelModifier,
                    )
                    null -> {}
                }
            }
        }
    }
}

/** What can open over the launcher preferences, from a pill. */
private enum class PreferencesPopover { More }

/** What can take the place of the launcher preferences in their sheet. */
private enum class PreferencesPanel { About, Lock }

/** The sheet's pages, from left to right. */
private const val WidgetsPage = 0
private const val OptionsPage = 1
private const val PageCount = 2

/** How tall the sheet's pages are: half the screen, so there's room for both the list above it and them. */
@Composable
private fun sheetPageHeight(): Dp = LocalWindowInfo.current.containerDpSize.height * SheetPageShare

private const val SheetPageShare = 0.5f

/** How much bigger the options are on their own page than they'd be in less room. */
private const val OptionsScale = 1.15f

/** Room at the bottom of each page for [PageDots]. */
private val PageDotsRoom = 40.dp
private val PageDotsGap = 12.dp

/** Under Hidden apps, at the bottom of the widgets, besides [PageDotsRoom]. */
private val HiddenAppsGap = 12.dp

/**
 * A dot for each of the [pages], the one shown in the accent color, on a pill of their own. A tap
 * on it goes to the next page, and from the last back to the first. Not for screen readers, which
 * read out where they are as they swipe.
 */
@Composable
private fun PageDots(pages: PagerState, modifier: Modifier = Modifier) {
    // On a pill of the sheet's own neutral color, a little towards its text: solid, and apart from
    // the sheet and the widgets alike, which scroll by behind it. The current page's dot in the
    // accent color, the other the text color, part way into the pill.
    val colors = MaterialTheme.colorScheme
    val background = lerp(colors.popupContainer, colors.onSurface, PageDotsTint)
    val on = colors.primary
    val off = lerp(background, colors.onSurface, PageDotOffShade)
    val scope = rememberCoroutineScope()
    Row(
        modifier
            .clearAndSetSemantics {}
            .focusItem(first = false, over = ListEdge.Bottom)
            .clip(CircleShape)
            .background(background)
            .clickable {
                // Where it's going, if it's on its way somewhere already.
                val next = (pages.targetPage + 1) % pages.pageCount
                scope.launch { pages.animateScrollToPage(next) }
            }
            // As much room around the dots on every side.
            .padding(PageDotsPadding),
        horizontalArrangement = Arrangement.spacedBy(PageDotSize),
    ) {
        repeat(pages.pageCount) { page ->
            Box(
                Modifier
                    .size(PageDotSize)
                    .drawBehind {
                        // Between the two colors as the pages slide.
                        val shown = (1f - abs(pages.currentPage + pages.currentPageOffsetFraction - page)).coerceIn(0f, 1f)
                        drawCircle(lerp(off, on, shown))
                    },
            )
        }
    }
}

private val PageDotSize = 8.dp
private val PageDotsPadding = 10.dp
private const val PageDotOffShade = 0.35f
/** How far the pill is from the sheet's color towards its text. */
private const val PageDotsTint = 0.08f

/** Fades out what's in the bottom [height] of this, where it scrolls out of sight behind [PageDots]. */
private fun Modifier.fadingBottom(height: Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fade = height.toPx()
        drawRect(
            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height - fade, endY = size.height),
            blendMode = BlendMode.DstIn,
        )
    }

private const val PanelFadeMillis = 300
private const val PopoverFadeMillis = 150
/** How much smaller and fainter what's open in the sheet gets as the user swipes back. */
internal const val BackShrink = 0.1f
private const val BackFade = 0.4f
/** How much of the preferences fades away behind a popover. */
private const val PopoverDimming = 0.6f
internal val SheetMargin = 20.dp
internal val SheetCornerRadius = 44.dp
/** Space between the sheet's option buttons and pills, side by side and from row to row. */
internal val OptionGap = 8.dp
/** The row of round buttons, one per [AppListStyle] and one for the icon shape, before it's scaled. */
private val StyleButtonsWidth = (StyleButtonSize + OptionGap) * (AppListStyle.entries.size + 1) - OptionGap
/** Space between pills side by side: a little tighter, as they're smaller. */
private val PillGap = 6.dp
/**
 * The wallpapers and then the preferences (its two children), with as much room above, between and
 * below them (up to the page dots and About Sonet) as there is: at least [EvenGapMin] each,
 * scrolling if need be, in a page [pageHeight] tall. The rings and rows have some room of their own,
 * taken off each.
 */
@Composable
private fun EvenlySpaced(pageHeight: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier.fillMaxWidth()) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val (wallpapers, options) = measurables.map { it.measure(loose) }
        // Room already inside: above the colors (for the ring), and under the pictures and above
        // the round buttons (which are scaled up, and a little smaller than their room). And at the
        // bottom, the dots and About Sonet, and the room under them.
        val top = 4.dp.roundToPx()
        val between = (8.dp + (OptionGap + 2.dp) * OptionsScale).roundToPx()
        // With or without the dots, About Sonet is there, which is a little taller.
        val dots = (PageDotsGap + maxOf(PageDotSize + PageDotsPadding * 2, PillHeight)).roundToPx()
        val gap = maxOf(EvenGapMin.roundToPx(), (pageHeight - wallpapers.height - options.height + top + between - dots) / 3)
        val height = maxOf(pageHeight, wallpapers.height + options.height + 3 * gap - top - between + dots)
        layout(constraints.maxWidth, height) {
            wallpapers.place(0, gap - top)
            options.place((constraints.maxWidth - options.width) / 2, gap - top + wallpapers.height + gap - between)
        }
    }
}

private val EvenGapMin = 12.dp
/** How much bigger Set wallpaper and Cancel get when the sheet can't close, and how quickly. */
private const val ChoicesPulse = 1.12f
private const val ChoicesPulseMillis = 110

private val MenuGroupGap = 14.dp

/** How long the stroke across the bell takes to be drawn, or to go. */
private const val BellStrokeMillis = 200
