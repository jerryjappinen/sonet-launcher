package com.lateralnord.sonetlauncher

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import com.lateralnord.sonetlauncher.ui.Typed
import com.lateralnord.sonetlauncher.ui.typedText
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lateralnord.sonetlauncher.data.WidgetSlot
import com.lateralnord.sonetlauncher.ui.Beside
import com.lateralnord.sonetlauncher.ui.WidgetDrop
import com.lateralnord.sonetlauncher.system.ClockWidget
import com.lateralnord.sonetlauncher.system.NotificationDots
import com.lateralnord.sonetlauncher.system.batteryLow
import com.lateralnord.sonetlauncher.system.defaultHomeRequest
import com.lateralnord.sonetlauncher.system.openDefaultHomeSettings
import com.lateralnord.sonetlauncher.ui.LauncherScreen
import com.lateralnord.sonetlauncher.ui.theme.SonetTheme
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    /** Fires when Home is pressed while the launcher is already showing. */
    private val homePressed = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    /** What's typed on a keyboard while nothing takes it: opens search. */
    private val typed = MutableSharedFlow<Typed>(extraBufferCapacity = 32)
    private var isVisible = false

    /** The widget being added: bound, or waiting for permission or for its setup screen. */
    private var pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    /** Where in the list the widget being added will go. */
    private var pendingWidgetSlot = WidgetSlot.TOP
    /** And where exactly, if it was dragged to its place. */
    private var pendingWidgetDrop: WidgetDrop? = null

    /** The system's "Allow Sonet to create widgets?" dialog, when Sonet can't bind on its own. */
    private val bindWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) configureOrPlaceWidget() else cancelPendingWidget()
    }

    private var homeRequestedAt = 0L

    /** Android's dialog asking to make Sonet the default home app. */
    private val requestDefaultHome = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        viewModel.checkDefaultHome()
        // After "Don't ask again", Android says no without showing it. Nobody answers it this
        // fast, so then Android's settings open instead.
        val unseen = SystemClock.elapsedRealtime() - homeRequestedAt < UNSEEN_DIALOG_MILLIS
        if (result.resultCode != RESULT_OK && unseen) openDefaultHomeSettings(this)
    }

    private fun askForDefaultHome() {
        homeRequestedAt = SystemClock.elapsedRealtime()
        runCatching { requestDefaultHome.launch(defaultHomeRequest(this)) }.onFailure {
            Log.w("SonetHome", "Could not ask to be the default home app", it)
            openDefaultHomeSettings(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingWidgetId = savedInstanceState?.getInt(PENDING_WIDGET, pendingWidgetId) ?: pendingWidgetId
        pendingWidgetSlot = savedInstanceState?.getString(PENDING_WIDGET_SLOT) ?: pendingWidgetSlot
        pendingWidgetDrop = savedInstanceState?.getInt(PENDING_WIDGET_INDEX, -1)?.takeIf { it >= 0 }?.let { index ->
            val beside = savedInstanceState.getBundle(PENDING_WIDGET_BESIDE)
            WidgetDrop(pendingWidgetSlot, index, beside?.let { Beside(it.getInt("id"), it.getBoolean("after"), it.getFloat("split")) })
        }
        // Transparent bars. Their icon colors follow the home screen's text (the wallpaper),
        // not the system light/dark setting: see rememberWallpaperContrast.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        // The language may have changed, which starts this over.
        ClockWidget.update(this)
        setContent {
            val font by viewModel.font.collectAsStateWithLifecycle()
            val googleSansLook by viewModel.googleSansLook.collectAsStateWithLifecycle()
            SonetTheme(font, googleSansLook) {
                val sections by viewModel.sections.collectAsStateWithLifecycle()
                val appListStyle by viewModel.appListStyle.collectAsStateWithLifecycle()
                val strongOverlay by viewModel.strongOverlay.collectAsStateWithLifecycle()
                val swipeDown by viewModel.swipeDown.collectAsStateWithLifecycle()
                val lastFolderSwipe by viewModel.lastFolderSwipe.collectAsStateWithLifecycle()
                val folderSwipe by viewModel.folderSwipe.collectAsStateWithLifecycle()
                val quickActions by viewModel.quickActions.collectAsStateWithLifecycle()
                val search by viewModel.search.collectAsStateWithLifecycle()
                val mediaSetUpDeclined by viewModel.mediaSetUpDeclined.collectAsStateWithLifecycle()
                val searchTurnedOnBefore by viewModel.searchTurnedOnBefore.collectAsStateWithLifecycle()
                val highContrastText by viewModel.highContrastText.collectAsStateWithLifecycle()
                val currentWallpaper by viewModel.currentWallpaper.collectAsStateWithLifecycle()
                val locked by viewModel.locked.collectAsStateWithLifecycle()
                val hideStatusBar by viewModel.hideStatusBar.collectAsStateWithLifecycle()
                val coloredIcons by viewModel.coloredIcons.collectAsStateWithLifecycle()
                val iconShape by viewModel.iconShape.collectAsStateWithLifecycle()
                val notificationDots by viewModel.notificationDots.collectAsStateWithLifecycle()
                val notificationsPerApp by viewModel.notificationsPerApp.collectAsStateWithLifecycle()
                val notificationAccess by viewModel.hasNotificationAccess.collectAsStateWithLifecycle()
                val dottedApps by NotificationDots.apps.collectAsStateWithLifecycle()
                val shadeHasNotifications by NotificationDots.shadeHasNotifications.collectAsStateWithLifecycle()
                val batteryLow by remember { batteryLow(applicationContext) }.collectAsStateWithLifecycle(false)
                val preferencesRequested by PreferencesActivity.requested.collectAsStateWithLifecycle()
                val welcomeStep by viewModel.welcomeStep.collectAsStateWithLifecycle()
                val tasksDone by viewModel.tasksDone.collectAsStateWithLifecycle()
                val organizing by viewModel.organizing.collectAsStateWithLifecycle()
                val canUndoOrganizing by viewModel.canUndoOrganizing.collectAsStateWithLifecycle()
                val setUp by viewModel.setUp.collectAsStateWithLifecycle()
                LaunchedEffect(hideStatusBar) { applyStatusBarVisibility() }
                val widgets by viewModel.widgets.collectAsStateWithLifecycle()
                val defaultHome by viewModel.defaultHome.collectAsStateWithLifecycle()
                LauncherScreen(
                    sections = sections,
                    appListStyle = appListStyle,
                    strongOverlay = strongOverlay,
                    swipeDown = swipeDown,
                    lastFolderSwipe = lastFolderSwipe,
                    folderSwipe = folderSwipe,
                    quickActions = quickActions,
                    search = search,
                    mediaSetUpDeclined = mediaSetUpDeclined,
                    searchTurnedOnBefore = searchTurnedOnBefore,
                    highContrastText = highContrastText,
                    currentWallpaper = currentWallpaper,
                    locked = locked,
                    hideStatusBar = hideStatusBar,
                    coloredIcons = coloredIcons,
                    iconShape = iconShape,
                    notificationDots = notificationDots,
                    notificationsPerApp = notificationsPerApp,
                    notificationAccess = notificationAccess,
                    dottedApps = dottedApps,
                    shadeHasNotifications = shadeHasNotifications,
                    batteryLow = batteryLow,
                    widgets = widgets,
                    widgetHost = viewModel.widgetHost,
                    onAddWidget = ::addWidget,
                    homePressed = homePressed,
                    typed = typed,
                    welcomeStep = welcomeStep,
                    tasksDone = tasksDone,
                    setUp = setUp,
                    organizing = organizing,
                    canUndoOrganizing = canUndoOrganizing,
                    preferencesRequested = preferencesRequested,
                    onPreferencesOpened = PreferencesActivity::handled,
                    defaultHome = defaultHome,
                    onAskForDefaultHome = ::askForDefaultHome,
                    actions = viewModel,
                )
            }
        }
    }

    /**
     * Adds a widget picked in the home screen's sheet: gets an id for it, binds it (asking the user
     * for permission the first time, if needed), runs its setup screen if it has one, then
     * places it in [slot] (see [WidgetSlot]), at [drop] if given. Sonet's own
     * go to the top instead, unless there's a [drop].
     */
    private fun addWidget(info: AppWidgetProviderInfo, slot: String, drop: WidgetDrop?) {
        cancelPendingWidget()
        viewModel.widgetHost.ownWidget(info)?.let { return viewModel.placeOwnWidget(it, drop) }
        val id = viewModel.widgetHost.host.allocateAppWidgetId()
        pendingWidgetId = id
        pendingWidgetSlot = slot
        pendingWidgetDrop = drop
        // The widget's app may have been removed or disabled since the sheet listed it.
        runCatching {
            if (viewModel.widgetHost.manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)) {
                configureOrPlaceWidget()
            } else {
                bindWidget.launch(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
                )
            }
        }.onFailure {
            Log.w("SonetWidgets", "Could not add ${info.provider}", it)
            cancelPendingWidget()
        }
    }

    private fun configureOrPlaceWidget() {
        val id = pendingWidgetId
        val info = viewModel.widgetHost.info(id) ?: return cancelPendingWidget()
        if (!viewModel.widgetHost.needsConfiguration(info)) return placePendingWidget()
        // The setup screen may not be exported, so it has to be started through the widget host,
        // which reports back through onActivityResult.
        runCatching {
            viewModel.widgetHost.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQUEST_CONFIGURE_WIDGET, null)
        }.onFailure { cancelPendingWidget() }
    }

    @Deprecated("Needed for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CONFIGURE_WIDGET) return
        if (resultCode == RESULT_OK) placePendingWidget() else cancelPendingWidget()
    }

    private fun placePendingWidget() {
        if (pendingWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        viewModel.placeWidget(pendingWidgetId, pendingWidgetSlot, pendingWidgetDrop)
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun cancelPendingWidget() {
        if (pendingWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        viewModel.discardWidget(pendingWidgetId)
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(PENDING_WIDGET, pendingWidgetId)
        outState.putString(PENDING_WIDGET_SLOT, pendingWidgetSlot)
        outState.putInt(PENDING_WIDGET_INDEX, pendingWidgetDrop?.index ?: -1)
        outState.putBundle(PENDING_WIDGET_BESIDE, pendingWidgetDrop?.beside?.let {
            Bundle().apply { putInt("id", it.widgetId); putBoolean("after", it.after); putFloat("split", it.split) }
        })
    }

    /**
     * Hides the status bar on the home screen if the user chose to ("Status bar" off). A
     * swipe from the top edge still shows it for a moment, and the shade still opens as usual.
     */
    private fun applyStatusBarVisibility() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (viewModel.hideStatusBar.value) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onResume() {
        super.onResume()
        // Coming back from an app, the bar may have been shown again.
        applyStatusBarVisibility()
        // Coming back from Android's settings, notification access may have been given or taken, or
        // another home app chosen.
        viewModel.checkNotificationAccess()
        viewModel.checkWallpaper()
        viewModel.checkDefaultHome()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val text = event.typedText() ?: return super.onKeyDown(keyCode, event)
        typed.tryEmit(Typed(text, composed = typesInParts()))
        return true
    }

    /**
     * Whether letters are first put together into words by the keyboard app, as in Japanese. It only gets
     * them once there's a field to type in, so the first one can't be part of a word.
     */
    private fun typesInParts(): Boolean {
        val language = getSystemService(InputMethodManager::class.java).currentInputMethodSubtype
            ?.let { it.languageTag.ifEmpty { @Suppress("DEPRECATION") it.locale } }
        return language?.take(2) in setOf("ja", "zh", "ko")
    }

    /** Escape closes what's open, as Back does. Android only does that for Back itself, and a gamepad's B. */
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode != KeyEvent.KEYCODE_ESCAPE || !event.hasNoModifiers() || event.isCanceled) return super.onKeyUp(keyCode, event)
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    override fun onStart() {
        super.onStart()
        isVisible = true
        // Widgets only update while the home screen can be seen.
        viewModel.widgetHost.startListening()
    }

    override fun onStop() {
        super.onStop()
        isVisible = false
        viewModel.widgetHost.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Going home to open the preferences isn't a press of Home, which would close them.
        if (PreferencesActivity.requested.value) return
        if (isVisible && intent.hasCategory(Intent.CATEGORY_HOME)) homePressed.tryEmit(Unit)
    }

    private companion object {
        const val REQUEST_CONFIGURE_WIDGET = 1
        const val UNSEEN_DIALOG_MILLIS = 1_000L
        const val PENDING_WIDGET = "pending-widget"
        const val PENDING_WIDGET_SLOT = "pending-widget-slot"
        const val PENDING_WIDGET_INDEX = "pending-widget-index"
        const val PENDING_WIDGET_BESIDE = "pending-widget-beside"
    }
}
