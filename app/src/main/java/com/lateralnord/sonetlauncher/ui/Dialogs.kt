package com.lateralnord.sonetlauncher.ui

import androidx.compose.runtime.State
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawWithContent
import kotlin.math.abs
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import com.lateralnord.sonetlauncher.data.Wallpaper
import com.lateralnord.sonetlauncher.data.WallpaperColor
import com.lateralnord.sonetlauncher.data.WallpaperPicture
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.getValue
import android.appwidget.AppWidgetProviderInfo
import android.graphics.ImageDecoder
import com.lateralnord.sonetlauncher.system.WidgetHost
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import com.lateralnord.sonetlauncher.data.AppListStyle
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.lateralnord.sonetlauncher.data.IconShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.draw.scale
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.ui.theme.popupContainer
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.MainSection

/**
 * A group (or the hidden apps) opened over the home screen. Not a panel: the apps sit straight
 * on the wallpaper, in a column narrower than the home screen's list. The home screen's own
 * content fades away behind it (see LauncherScreen). [row] draws each app, and [header] what's
 * above them. Between its [sections] is [divider], and [startGap] and [endGap] (which take no space)
 * are above the first app and below the last.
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
 * anywhere else closes it. [modifier] is for all of the screen.
 */
@Composable
fun FolderPopup(
    title: String,
    anchorY: Float?,
    sections: List<MainSection>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hidden: Boolean = false,
    atTop: Boolean = false,
    onBounds: (Rect) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    header: @Composable () -> Unit,
    startGap: @Composable () -> Unit,
    divider: @Composable LazyItemScope.(MainSection, sectionIndex: Int) -> Unit,
    endGap: @Composable () -> Unit,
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
    LaunchedEffect(atTop) { if (atTop) listState.animateScrollToItem(0) }
    val statusBar = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = visible }
            // The rows take their own taps; anywhere else closes it.
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .then(modifier)
            .semantics { paneTitle = title },
        contentAlignment = Alignment.Center,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                // As tall as its apps (up to the whole screen), placed around the anchor.
                .layout { measurable, constraints ->
                    val list = measurable.measure(constraints.copy(minHeight = 0))
                    val space = constraints.maxHeight
                    // Less room below for a list that's almost as tall as the screen.
                    val lowest = (space - list.height - FolderBottomGap.roundToPx()).coerceAtLeast(0)
                    val y = when {
                        list.height >= space -> 0
                        place.space == space -> place.top.coerceAtMost(lowest)
                        anchorY == null -> (space - list.height) / 2
                        else -> (anchorY - list.height / 2f).roundToInt().coerceIn(0, lowest)
                    }
                    if (place.space != space) {
                        place.space = space
                        place.top = y
                    }
                    layout(list.width, space) { list.place(0, (y * (1 - toTop)).roundToInt()) }
                }
                .padding(horizontal = FolderSideMargin)
                .widthIn(max = FolderMaxWidth)
                .fillMaxWidth(),
            // Room for the system bars: a short list never goes under them, and a long one
            // scrolls under them but starts and ends clear of them.
            contentPadding = PaddingValues(top = statusBar + 24.dp, bottom = navigationBar + 24.dp),
        ) {
            item(key = HEADER_KEY) {
                Box(Modifier.onGloballyPositioned { rowBounds[HEADER_KEY] = it.boundsInRoot() }) { header() }
                DisposableEffect(Unit) { onDispose { rowBounds.remove(HEADER_KEY) } }
            }
            item(key = START_GAP_KEY) { startGap() }
            sections.forEachIndexed { index, section ->
                if (index > 0) item(key = DIVIDER_KEY_PREFIX + section.dividerId) { divider(section, index) }
                items(section.apps, key = { it.key }) { app ->
                    Box(Modifier.animateItem().onGloballyPositioned { rowBounds[app.key] = it.boundsInRoot() }) { row(app, section) }
                    DisposableEffect(app.key) { onDispose { rowBounds.remove(app.key) } }
                }
            }
            item(key = END_GAP_KEY) { endGap() }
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
/** How far an open folder stays from the bottom of the screen, on top of the list's own padding. */
private val FolderBottomGap = 72.dp

/**
 * What to do with [app], just dropped on the trash: hide it (or, if it's [hidden], bring it back)
 * or uninstall it. If it can't be uninstalled, a note at the bottom says so, and the system's App
 * info, which may have more to offer, such as disabling it, takes the place of uninstalling.
 */
@Composable
fun TrashDialog(
    app: AppEntry,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    onUninstall: () -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = AlertDialogDefaults.shape, color = MaterialTheme.colorScheme.popupContainer) {
            Column(Modifier.padding(top = 24.dp, bottom = 12.dp)) {
                Text(
                    app.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp).semantics { heading() },
                )
                DialogOption(if (hidden) R.string.unhide_app else R.string.hide_app, onToggleHidden)
                if (app.canUninstall) {
                    DialogOption(R.string.uninstall, onUninstall)
                } else {
                    DialogOption(R.string.app_info, onAppInfo)
                    Text(
                        stringResource(R.string.cannot_uninstall),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
                    )
                }
            }
        }
    }
}

/**
 * Why Sonet asks for access to notifications, before Android's settings open to give it: those
 * only say what any app with access could do. Google Play expects this too.
 */
@Composable
fun NotificationAccessDialog(onContinue: () -> Unit, onDismiss: () -> Unit) {
    InfoDialog(
        title = stringResource(R.string.notification_access_title),
        text = stringResource(R.string.notification_access_reason),
        onDismiss = onDismiss,
    ) {
        DialogOption(R.string.notification_access_continue, onContinue)
        DialogOption(R.string.notification_access_not_now, onDismiss)
    }
}

/**
 * About Sonet itself: its icon, name and [version] (which open Android's page about it), and links to its author's website, its page on
 * GitHub and the privacy policy (which Google Play requires), and the licenses of the libraries in it. Takes the place
 * of everything else in the launcher preferences, until [onClose] (the button at the top right).
 */
@Composable
private fun AboutPanel(
    version: String,
    onOpenAppInfo: () -> Unit,
    onOpenAuthorSite: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onShowLicenses: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetPanel(stringResource(R.string.about), onClose, modifier) {
        Column(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.app_info), onClick = onOpenAppInfo)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(Modifier.padding(bottom = 12.dp).size(AboutIconSize))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = AlertDialogDefaults.titleContentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.version, version),
                style = MaterialTheme.typography.bodyLarge,
                color = AlertDialogDefaults.textContentColor,
                textAlign = TextAlign.Center,
            )
        }
        AboutLink(R.string.author, onOpenAuthorSite)
        Spacer(Modifier.height(24.dp))
        AboutLink(R.string.github, onOpenGitHub)
        AboutLink(R.string.privacy_policy, onOpenPrivacyPolicy)
        AboutLink(R.string.licenses, onShowLicenses)
    }
}

/** A link in [AboutPanel], with text as large as the version above them. */
@Composable
private fun AboutLink(label: Int, onClick: () -> Unit) = Text(
    stringResource(label),
    style = MaterialTheme.typography.bodyLarge,
    color = MaterialTheme.colorScheme.primary,
    textAlign = TextAlign.Center,
    modifier = Modifier
        .clip(CircleShape)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 4.dp),
)

/**
 * Asks before making the launcher preferences harder to open, in the same place as [AboutPanel]
 * and explaining how to open them after that.
 */
@Composable
private fun LockPanel(onLock: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    // Open until the button is pressed; then it snaps shut, and the sheet closes after that.
    val open = remember { Animatable(1f) }
    val nudge = remember { Animatable(0f) }
    var locking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun lock() {
        if (locking) return
        locking = true
        scope.launch {
            open.animateTo(0f, tween(LockShutMillis, easing = FastOutLinearInEasing))
            launch {
                nudge.animateTo(1f, tween(LockNudgeMillis))
                nudge.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
            }
            delay(LockedPauseMillis)
            onLock()
        }
    }
    SheetPanel(stringResource(R.string.lock), onClose, modifier) {
        Padlock(
            open = open.value,
            nudge = nudge.value,
            color = AlertDialogDefaults.iconContentColor,
            size = 36.dp,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Text(
            stringResource(R.string.lock_title),
            style = MaterialTheme.typography.headlineSmall,
            color = AlertDialogDefaults.titleContentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.lock_text),
            style = MaterialTheme.typography.bodyLarge,
            color = AlertDialogDefaults.textContentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = LockTextWidth).padding(top = 12.dp, bottom = 24.dp),
        )
        BigButton(stringResource(R.string.lock_down), onClick = ::lock)
    }
}

private val LockTextWidth = 320.dp

/** How long the padlock in [LockPanel] takes to shut, then to be pressed down. */
private const val LockShutMillis = 120
private const val LockNudgeMillis = 80

/** From when it's shut until the sheet starts to close: long enough to see it pressed down. */
private const val LockedPauseMillis = 260L

/**
 * A big button, with text as large as the choices in dialogs: in the accent color for the one
 * choice that matters most, or plain, as the pills, if not [accented].
 */
@Composable
private fun BigButton(label: String, modifier: Modifier = Modifier, accented: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(CircleShape)
            .background(if (accented) colors.primary else colors.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = DialogOptionSize, lineHeight = 26.sp, fontWeight = ButtonWeight),
            color = if (accented) colors.onPrimary else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Takes the place of everything else in the launcher preferences, with [content] in the middle,
 * until [onClose] (the button at the top right). [name] is for screen readers.
 */
@Composable
private fun SheetPanel(
    name: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // On a small screen the sheet may have been scrolled down to reach the button for this.
    val top = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { top.bringIntoView() }
    // What's behind can't be touched.
    Box(modifier.pointerInput(Unit) {}.semantics { paneTitle = name }) {
        Column(
            Modifier
                .align(Alignment.Center)
                // Only if it doesn't fit, with large text.
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SheetMargin, vertical = CloseButtonSize + CloseButtonMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .bringIntoViewRequester(top)
                .padding(CloseButtonMargin)
                .size(CloseButtonSize)
                .clip(CircleShape)
                // Like the pills.
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val CloseButtonSize = 48.dp
private val CloseButtonMargin = 16.dp

/** The open-source libraries in Sonet, and their license. Closing it goes back to [AboutPanel]. */
@Composable
fun LicensesDialog(onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val libraries = stringArrayResource(R.array.licensed_libraries)
    val license = remember(resources) {
        reflow(resources.openRawResource(R.raw.apache_license_2_0).bufferedReader().use { it.readText() })
    }
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = MaterialTheme.colorScheme.popupContainer,
            // Room above and below to tap outside it.
            modifier = Modifier.heightIn(max = LocalWindowInfo.current.containerDpSize.height * 0.75f),
        ) {
            LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(
                        stringResource(R.string.licenses),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                item { LicenseText(stringResource(R.string.licenses_intro), MaterialTheme.typography.bodyLarge) }
                items(libraries) { LicenseText(it, MaterialTheme.typography.bodyMedium) }
                item { Spacer(Modifier.height(12.dp)) }
                items(license) { LicenseText(it, MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun LicenseText(text: String, style: TextStyle) = Text(text, style = style, color = AlertDialogDefaults.textContentColor)

/** The paragraphs of a [text] with lines of a fixed length, each as one line, to wrap to the screen. */
internal fun reflow(text: String): List<String> =
    text.trim().split(Regex("\\n\\s*\\n")).map { paragraph -> paragraph.lines().joinToString(" ") { it.trim() } }

private val AboutIconSize = 56.dp

/** Sonet's own icon, in the system's icon shape. */
@Composable
internal fun AppIcon(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val size = with(LocalDensity.current) { AboutIconSize.roundToPx() }
    val icon = remember(context, size) {
        context.applicationInfo.loadIcon(context.packageManager).toBitmap(size, size).asImageBitmap()
    }
    Image(icon, contentDescription = null, modifier = modifier)
}

/**
 * A dialog with a [title] and some [text], and [options] (each a [DialogOption]) below them.
 */
@Composable
private fun InfoDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    options: @Composable () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = AlertDialogDefaults.shape, color = MaterialTheme.colorScheme.popupContainer) {
            Column(Modifier.padding(top = 24.dp, bottom = 12.dp)) {
                // Scrolls if it's too tall, with very large text, so the options stay in reach.
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(text, style = MaterialTheme.typography.bodyLarge, color = AlertDialogDefaults.textContentColor)
                }
                options()
            }
        }
    }
}

private val DialogOptionSize = 20.sp

/** One of the choices in a dialog, across its whole width. */
@Composable
private fun DialogOption(label: Int, onClick: () -> Unit) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = DialogOptionSize, lineHeight = 26.sp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 13.dp),
    )
}

/**
 * The home screen's sheet, from a long press on empty space, in two pages side by side: widgets to
 * add, then the launcher preferences. A bottom sheet half the screen tall, the same for both pages.
 * No dimming behind it, so each
 * choice shows on the home screen right away. Choices apply (and are saved) as soon as they're
 * picked. Picking a widget, or Hidden apps, slides the sheet away first. Swiping the sheet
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
) {
    var openPanel by rememberSaveable { mutableStateOf<PreferencesPanel?>(null) }
    // The preferences fade out, then the panel in.
    val panel by animateFloatAsState(if (openPanel != null) 1f else 0f, tween(PanelFadeMillis), label = "panel")
    var openPopover by rememberSaveable { mutableStateOf<PreferencesPopover?>(null) }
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
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
    ) {
        val panelBack = rememberBackGesture(enabled = openPanel != null) { openPanel = null }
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
            // Still laid out while a panel is there, so the sheet stays as tall.
            Column(
                Modifier
                    // Dimmed behind the popover, which has the pills' color.
                    .graphicsLayer { alpha = (1f - 2f * panel).coerceAtLeast(0f) * (1f - PopoverDimming * popover) }
                    .then(if (openPanel != null || openPopover != null) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                // Two pages, side by side: the widgets, then the preferences. As tall as each other, so
                // the sheet doesn't change height between them.
                val pages = rememberPagerState(initialPage = if (startWithOptions) OptionsPage else WidgetsPage) { PageCount }
                Box(Modifier.height(sheetPageHeight())) {
                    HorizontalPager(pages, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
                        when (page) {
                            WidgetsPage -> WidgetShelf(
                                host = widgetHost,
                                onPick = { info -> closeThen { onPickWidget(info) } },
                                drag = widgetDrag,
                                contentPadding = PaddingValues(
                                    start = WidgetShelfGap,
                                    end = WidgetShelfGap,
                                    top = WidgetShelfGap,
                                    bottom = PageDotsRoom,
                                ),
                                // Building previews takes long enough to make the sheet stutter as it slides up.
                                showWidgets = settled,
                                modifier = Modifier.fillMaxSize().fadingBottom(PageDotsRoom),
                            )
                            else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                                // Everything a little bigger than it would be in less room.
                                val density = LocalDensity.current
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
                                            LocalDensity provides Density(density.density * OptionsScale, density.fontScale),
                                            LocalPillText provides panelText.copy(
                                                fontSize = panelText.fontSize / OptionsScale,
                                                lineHeight = panelText.lineHeight / OptionsScale,
                                            ),
                                        ) {
                                            Column(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = SheetMargin)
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
                                                        val off by animateFloatAsState(
                                                            if (notificationDots) 0f else 1f,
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
                                                    SymbolPill(stringResource(R.string.about), onClick = { open(PreferencesPanel.About) }) { color ->
                                                        PillIcon(R.drawable.ic_info, color)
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
                                        if (previewWallpaper != null || setButtons > 0f) {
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
                    PageDots(pages, Modifier.align(Alignment.BottomCenter).padding(bottom = PageDotsGap))
                }
            }
            if (openPopover != null || popover > 0f) {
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
                        modifier = Modifier.matchParentSize(),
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
                                MenuToggle(
                                    label = stringResource(R.string.swipe_down),
                                    checked = swipeDown,
                                    onCheckedChange = onSwipeDownChange,
                                )
                                // On (the default) shows the status bar; saved the other way round, as "hide".
                                MenuToggle(
                                    label = stringResource(R.string.status_bar),
                                    checked = !hideStatusBar,
                                    onCheckedChange = { onHideStatusBarChange(!it) },
                                )
                                // Below the settings, what opens elsewhere.
                                Spacer(Modifier.height(MenuGroupGap))
                                MenuButton(stringResource(R.string.change_font_size)) { openPopover = null; onChangeFontSize() }
                                onShowHiddenApps?.let { show ->
                                    MenuButton(stringResource(R.string.hidden_apps)) { closeThen(show) }
                                }
                            }
                        }
                    }
                }
            }
            if (openPanel != null || panel > 0f) {
                val panelModifier = Modifier.matchParentSize().graphicsLayer {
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

/**
 * A dot for each of the [pages], the one shown in the accent color. Not for screen readers, which
 * read out where they are as they swipe.
 */
@Composable
private fun PageDots(pages: PagerState, modifier: Modifier = Modifier) {
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(PageDotSize)) {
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
private const val BackShrink = 0.1f
private const val BackFade = 0.4f
/** How much of the preferences fades away behind a popover. */
private const val PopoverDimming = 0.6f
private val SheetMargin = 24.dp
internal val SheetCornerRadius = 44.dp
/** Space between the sheet's option buttons and pills, side by side and from row to row. */
private val OptionGap = 8.dp
/** Space between pills side by side: a little tighter, as they're smaller. */
private val PillGap = 6.dp
/**
 * The wallpapers and then the preferences (its two children), with as much room above, between and
 * below them (up to the page dots) as there is: at least [EvenGapMin] each, scrolling if need be,
 * in a page [pageHeight] tall. The rings and rows have some room of their own, taken off each.
 */
@Composable
private fun EvenlySpaced(pageHeight: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier.fillMaxWidth()) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val (wallpapers, options) = measurables.map { it.measure(loose) }
        // Room already inside: above the colors (for the ring), and under the pictures and above
        // the round buttons (which are scaled up, and a little smaller than their room). And at the
        // bottom, the dots and the room under them.
        val top = 4.dp.roundToPx()
        val between = (8.dp + (OptionGap + 2.dp) * OptionsScale).roundToPx()
        val dots = (PageDotsGap + PageDotSize).roundToPx()
        val gap = maxOf(EvenGapMin.roundToPx(), (pageHeight - wallpapers.height - options.height + top + between - dots) / 3)
        val height = maxOf(pageHeight, wallpapers.height + options.height + 3 * gap - top - between + dots)
        layout(constraints.maxWidth, height) {
            wallpapers.place(0, gap - top)
            options.place((constraints.maxWidth - options.width) / 2, gap - top + wallpapers.height + gap - between)
        }
    }
}

private val EvenGapMin = 12.dp
private val PillHeight = 36.dp

/** How much bigger Set wallpaper and Cancel get when the sheet can't close, and how quickly. */
private const val ChoicesPulse = 1.12f
private const val ChoicesPulseMillis = 110

private val AppListStyle.icon: Int
    get() = when (this) {
        AppListStyle.LeftWithIcons -> R.drawable.ic_list_left_with_icons
        AppListStyle.LeftWithColoredIcons -> R.drawable.ic_list_left_with_colored_icons
        AppListStyle.Left -> R.drawable.ic_list_left
        AppListStyle.Centered -> R.drawable.ic_list_centered
    }

/**
 * One choice of several, as a round button with an icon (and [label] for screen readers): filled in
 * the accent color when [selected] (like a [PillToggle] that's on), plain otherwise.
 */
@Composable
private fun StyleButton(icon: Int, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHighest, label = "styleButton")
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, label = "styleButtonIcon")
    Box(
        modifier
            .size(StyleButtonSize)
            .clip(CircleShape)
            .background(container)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val pop = rememberPop(selected, StyleIconPop)
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = content,
            modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        )
    }
}

/**
 * How big something is, normally 1: [pop] times as big for a moment once it's [chosen]. Not when it's
 * already chosen as it first shows, as when the sheet opens.
 */
@Composable
private fun rememberPop(chosen: Boolean, pop: Float): State<Float> {
    val scale = remember { Animatable(1f) }
    var wasChosen by remember { mutableStateOf(chosen) }
    LaunchedEffect(chosen) {
        if (chosen && !wasChosen) {
            scale.animateTo(pop, tween(PopMillis, easing = FastOutSlowInEasing))
            scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
        wasChosen = chosen
    }
    return scale.asState()
}

private val StyleButtonSize = 52.dp

/** How much bigger the chosen shape in [IconShapeButton], or a [StyleButton]'s icon, gets for a moment, and how quickly. */
private const val ShapePop = 1.45f
private const val StyleIconPop = 1.25f
private const val PopMillis = 110

/**
 * The shape of colored icons and the round buttons: all of them, small, in a square, with the
 * [current] one in the accent color. A tap goes on to the next.
 */
@Composable
private fun IconShapeButton(current: IconShape, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.icon_shape)
    val state = stringResource(current.label)
    Column(
        Modifier
            .size(StyleButtonSize)
            // Less round than the buttons beside it, which leaves more room in the corners.
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; stateDescription = state },
        verticalArrangement = Arrangement.spacedBy(ShapeSampleGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconShape.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(ShapeSampleGap)) {
                pair.forEach { shape ->
                    val color by animateColorAsState(
                        if (shape == current) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.4f),
                        label = "shapeSample",
                    )
                    val pop = rememberPop(shape == current, ShapePop)
                    Box(
                        Modifier
                            .size(ShapeSampleSize)
                            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                            .background(color, shape.toShape()),
                    )
                }
            }
        }
    }
}

private val ShapeSampleSize = 14.dp
private val ShapeSampleGap = 5.dp

private val IconShape.label: Int
    get() = when (this) {
        IconShape.Circle -> R.string.icon_shape_circle
        IconShape.Square -> R.string.icon_shape_square
        IconShape.FourSided -> R.string.icon_shape_four_sided
        IconShape.SevenSided -> R.string.icon_shape_seven_sided
    }

private val AppListStyle.label: Int
    get() = when (this) {
        AppListStyle.LeftWithIcons -> R.string.app_list_style_left_with_icons
        AppListStyle.LeftWithColoredIcons -> R.string.colored_icons
        AppListStyle.Left -> R.string.app_list_style_left
        AppListStyle.Centered -> R.string.app_list_style_centered
    }

/** Does something: a plain pill, or in the accent color if it's [accented], for what matters most. */
@Composable
private fun PillButton(label: String, accented: Boolean = false, onClick: () -> Unit) = Pill(
    label = label,
    on = accented,
    modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
)

/**
 * A pill with its [label]: in the accent color when [on], plain otherwise. [modifier] (its tap
 * handling) goes inside the pill's shape, so the ripple is clipped to it.
 */
@Composable
private fun Pill(label: String, on: Boolean, modifier: Modifier) = Pill(on = on, modifier = modifier) { color ->
    Text(label, style = (LocalPillText.current ?: MaterialTheme.typography.labelLarge).copy(fontWeight = ButtonWeight), color = color, maxLines = 1)
}

/** Buttons' text: a little heavier than other text, but not bold. */
internal val ButtonWeight = FontWeight.Medium

/** The text of [Pill]s, if not the usual. */
private val LocalPillText = compositionLocalOf<TextStyle?> { null }

/**
 * A pill with any [content], given the color to draw it in. [modifier] goes inside the pill's
 * shape (for tap handling, so the ripple is clipped to it).
 */
@Composable
private fun Pill(
    on: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (on) colors.primary else colors.surfaceContainerHighest, label = "pill")
    val contentColor by animateColorAsState(if (on) colors.onPrimary else colors.onSurfaceVariant, label = "pillLabel")
    Box(
        modifier = Modifier
            .heightIn(min = PillHeight)
            .clip(CircleShape)
            .background(container)
            .then(modifier)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        content(contentColor)
    }
}

/**
 * A popover in the sheet, called [name], just above [anchor] (the pill that opens it, within the
 * area [modifier] gives it all of), which it grows out of. [shown] and [growth] are how far it has faded in and grown, from 0
 * to 1, and [back] how far the user has swiped back, which makes it smaller. It stays open while settings in it are changed.
 */
@Composable
private fun PillPopover(
    name: String,
    anchor: () -> Rect,
    shown: () -> Float,
    growth: () -> Float,
    back: () -> Float,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The sheet scrolls on a small screen, where the popover may start above what's in view.
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { view.bringIntoView() }
    // The middle of its pill.
    var origin by remember { mutableStateOf(TransformOrigin(0.5f, 1f)) }
    Box(
        modifier.layout { measurable, constraints ->
            val margin = SheetMargin.roundToPx()
            val popover = measurable.measure(Constraints(maxWidth = (constraints.maxWidth - 2 * margin).coerceAtLeast(0)))
            layout(constraints.maxWidth, constraints.maxHeight) {
                val pill = anchor()
                val rightmost = (constraints.maxWidth - margin - popover.width).coerceAtLeast(margin)
                val x = (pill.center.x - popover.width / 2f).roundToInt().coerceIn(margin, rightmost)
                val y = (pill.top - OptionGap.toPx() - popover.height).roundToInt().coerceAtLeast(0)
                popover.place(x, y)
                if (popover.width > 0 && popover.height > 0) {
                    origin = TransformOrigin((pill.center.x - x) / popover.width, (pill.center.y - y) / popover.height)
                }
            }
        },
    ) {
        Column(
            Modifier
                .bringIntoViewRequester(view)
                .graphicsLayer {
                    alpha = shown()
                    scaleX = (PopoverStartScale + (1f - PopoverStartScale) * growth()) * (1f - BackShrink * back())
                    scaleY = scaleX
                    transformOrigin = origin
                }
                .clip(RoundedCornerShape(PopoverCornerRadius))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                // Between its choices, a tap doesn't close it.
                .pointerInput(Unit) { detectTapGestures {} }
                .semantics { paneTitle = name; dismiss { onClose(); true } }
                .width(IntrinsicSize.Max)
                .padding(vertical = 12.dp),
            content = content,
        )
    }
}

private val PopoverCornerRadius = 24.dp
private const val PopoverStartScale = 0.3f
private val MenuGroupGap = 14.dp

/**
 * Sonet's own pictures, in a row across the sheet, which scrolls sideways, and at its end a button
 * with a plus for Android's own wallpapers ([onMore]). The [current] wallpaper has a ring around it,
 * and the row starts scrolled to it.
 */
@Composable
private fun WallpaperPictures(current: Wallpaper?, onPick: (WallpaperPicture) -> Unit, onMore: () -> Unit) {
    val index = WallpaperPicture.entries.indexOf(current as? WallpaperPicture)
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState(centeredScroll(index, WallpaperSize.width)))
            .selectableGroup()
            // Room above for the ring, which the scrolling would cut off.
            .padding(start = WallpaperMargin, end = WallpaperMargin, top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(WallpaperGap),
    ) {
        WallpaperPicture.entries.forEach { WallpaperButton(it, selected = it == current, onClick = { onPick(it) }) }
        MoreWallpapersButton(onMore)
    }
}

/**
 * Plain colors, as circles in a row across the sheet, which scrolls sideways.
 * If one is the [current] wallpaper, it has a ring around it, and the row starts scrolled to it.
 */
@Composable
private fun WallpaperColors(current: Wallpaper?, onPick: (WallpaperColor) -> Unit) {
    val index = WallpaperColor.entries.indexOf(current as? WallpaperColor)
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState(centeredScroll(index, WallpaperColorSize)))
            .selectableGroup()
            .padding(start = WallpaperMargin, end = WallpaperMargin, top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(WallpaperGap),
    ) {
        // Each outline is its own color, lighter on a dark sheet and darker on a light one, so it
        // stands out from the sheet without a color of its own.
        val towards = if (isSystemInDarkTheme()) Color.White else Color.Black
        WallpaperColor.entries.forEach { wallpaper ->
            val label = stringResource(wallpaper.label)
            val fill = Color(wallpaper.color)
            Box(
                Modifier
                    .size(WallpaperColorSize)
                    .currentRing(wallpaper == current, cornerRadius = WallpaperColorSize / 2)
                    .clip(CircleShape)
                    .background(fill)
                    // Some are close to the sheet's own color.
                    .border(1.dp, lerp(fill, towards, ColorOutlineShift), CircleShape)
                    .selectable(selected = wallpaper == current, role = Role.RadioButton) { onPick(wallpaper) }
                    .semantics { contentDescription = label },
            )
        }
    }
}

/** For Android's own wallpapers: as big as a picture, with a plus in the middle. */
@Composable
private fun MoreWallpapersButton(onClick: () -> Unit) {
    val label = stringResource(R.string.more_wallpapers)
    val plus = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .size(WallpaperSize)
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
private const val ColorOutlineShift = 0.25f
private val PlusStroke = 2.dp

@Composable
private fun WallpaperButton(wallpaper: WallpaperPicture, selected: Boolean, onClick: () -> Unit) {
    val label = stringResource(wallpaper.label)
    val resources = LocalResources.current
    val width = with(LocalDensity.current) { WallpaperSize.width.roundToPx() }
    // Read at about the size it's shown: in full, all of them would take a lot of memory.
    val picture by produceState<ImageBitmap?>(null, wallpaper, width) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resources, wallpaper.image)) { decoder, info, _ ->
                    decoder.setTargetSize(width, width * info.size.height / info.size.width)
                }.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        Modifier
            .size(WallpaperSize)
            .currentRing(selected, WallpaperCornerRadius)
            .clip(RoundedCornerShape(WallpaperCornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        picture?.let { Image(it, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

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
/** As tall for its width as the pictures are. */
private val WallpaperSize = DpSize(72.dp, 90.dp)
private val WallpaperGap = 8.dp
private val WallpaperMargin = 28.dp
private val WallpaperColorSize = 32.dp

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

private val WallpaperPicture.label: Int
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

private val WallpaperColor.label: Int
    get() = when (this) {
        WallpaperColor.Black -> R.string.color_black
        WallpaperColor.Graphite -> R.string.color_graphite
        WallpaperColor.Navy -> R.string.color_navy
        WallpaperColor.Forest -> R.string.color_forest
        WallpaperColor.Aubergine -> R.string.color_aubergine
        WallpaperColor.Burgundy -> R.string.color_burgundy
        WallpaperColor.Terracotta -> R.string.color_terracotta
        WallpaperColor.Sand -> R.string.color_sand
        WallpaperColor.Blush -> R.string.color_blush
        WallpaperColor.Sage -> R.string.color_sage
        WallpaperColor.Sky -> R.string.color_sky
        WallpaperColor.White -> R.string.color_white
    }

/** An on/off setting in a [PillPopover], with a small switch: a tap anywhere on the row flips it. */
@Composable
private fun MenuToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) = MenuRow(
    label = label,
    modifier = Modifier.toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch),
) {
    // Scaling only changes how it's drawn, so the box gives it the size it looks to have.
    Box(Modifier.size(SwitchDefaultSize * MenuSwitchScale), contentAlignment = Alignment.Center) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.requiredSize(SwitchDefaultSize).scale(MenuSwitchScale),
        )
    }
}

private val SwitchDefaultSize = DpSize(52.dp, 32.dp)
private const val MenuSwitchScale = 0.5f

@Composable
private fun MenuButton(label: String, centered: Boolean = false, onClick: () -> Unit) =
    MenuRow(label, Modifier.clickable(role = Role.Button, onClick = onClick), centered)

/** A choice in a [PillPopover], with [end] after its [label]. */
@Composable
private fun MenuRow(label: String, modifier: Modifier, centered: Boolean = false, end: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().then(modifier).heightIn(min = 38.dp).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = if (centered) TextAlign.Center else null,
            modifier = Modifier.weight(1f),
        )
        end()
    }
}

/** A pill showing an ellipsis, as three dots, for more options. */
@Composable
private fun MorePill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    SymbolPill(label, onClick, modifier) { color ->
        Row(horizontalArrangement = Arrangement.spacedBy(MoreDotGap)) {
            repeat(3) { Box(Modifier.size(MoreDotSize).background(color, CircleShape)) }
        }
    }

/** An icon in a pill. */
@Composable
private fun PillIcon(icon: Int, color: Color) =
    Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))

/** How long the stroke across the bell takes to be drawn, or to go. */
private const val BellStrokeMillis = 200

/** A pill with a symbol instead of text, in the accent color when [on]; [label] is for screen readers. */
@Composable
private fun SymbolPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    on: Boolean = false,
    // An on/off setting, read out as a switch, rather than a button.
    toggle: Boolean = false,
    symbol: @Composable (Color) -> Unit,
) {
    Box(modifier) {
        Pill(
            on = on,
            modifier = Modifier
                .then(
                    if (toggle) Modifier.toggleable(value = on, role = Role.Switch, onValueChange = { onClick() })
                    else Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
                )
                .semantics { contentDescription = label },
        ) { color ->
            Box(Modifier.width(PillSymbolWidth), contentAlignment = Alignment.Center) { symbol(color) }
        }
    }
}

/** The same for every symbol, so their pills are as wide as each other. */
private val PillSymbolWidth = 24.dp

private val MoreDotSize = 5.dp
private val MoreDotGap = 4.dp
