package com.lateralnord.sonetlauncher.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.os.SystemClock
import android.os.UserManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.RemoteViews
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lateralnord.sonetlauncher.data.OwnWidget
import com.lateralnord.sonetlauncher.data.PlacedWidget
import kotlin.math.hypot

/**
 * Sonet's connection to the system's widgets: hands out widget ids and creates the views
 * that show them. Widget views are [WidgetView]s, which add a long press on top of whatever
 * the widget itself does with touches.
 */
class WidgetHost(
    private val context: Context,
    /** Told of each widget that's gone for good, as its app was uninstalled. */
    private val onRemoved: (id: Int) -> Unit = {},
) {
    val manager: AppWidgetManager = AppWidgetManager.getInstance(context)

    val host: AppWidgetHost = object : AppWidgetHost(context.applicationContext, HOST_ID) {
        override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
            newView(context, appWidget)

        override fun onAppWidgetRemoved(appWidgetId: Int) = onRemoved(appWidgetId)
    }

    /** For Sonet's media controls. */
    val media = MediaPlayback(context)

    /** Whether the wallpaper is light, for the widgets created from then on. Only Sonet's own goes by it. */
    var onLightBackground = false

    /** Whether there were any [availableWidgets] the last time; assumed so until then. */
    var hasWidgets by mutableStateOf(true)
        private set

    /**
     * Every widget that can be added, of personal and work apps, with the app it belongs to
     * (null if that can't be read). Android itself leaves out work
     * apps' widgets unless the employer allows them on the home screen; those of apps the
     * employer suspended, or of a work profile that's switched off, are left out here.
     */
    fun availableWidgets(): List<Pair<AppWidgetProviderInfo, ApplicationInfo?>> {
        val users = context.getSystemService(UserManager::class.java)
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        return launcherApps.profiles.flatMap { user ->
            // A profile can go away at any moment; then it has no widgets.
            runCatching {
                if (users.isQuietModeEnabled(user)) emptyList() else manager.getInstalledProvidersForProfile(user)
            }.getOrDefault(emptyList())
        }.map { info ->
            info to runCatching { launcherApps.getApplicationInfo(info.provider.packageName, 0, info.profile) }.getOrNull()
        }.filterNot { (_, app) -> app != null && app.flags and ApplicationInfo.FLAG_SUSPENDED != 0 }
            .also { hasWidgets = it.isNotEmpty() }
    }

    private val token = Any()

    /** Widgets update from then on, until [stopListening]. */
    fun startListening() {
        listening = token
        host.startListening()
    }

    /**
     * Not if another home screen has started since, as when Sonet was opened like any other app and then
     * with Home. To Android they're the same, so its widgets would stop too.
     */
    fun stopListening() {
        if (listening !== token) return
        listening = null
        host.stopListening()
    }

    /** The details of Sonet's own widgets. */
    private val ownInfo: Map<OwnWidget, AppWidgetProviderInfo> by lazy {
        manager.getInstalledProvidersForPackage(context.packageName, null)
            .mapNotNull { info -> ownWidget(info)?.let { it to info } }.toMap()
    }

    /** Which of Sonet's own widgets it is, or null for those of other apps. */
    fun ownWidget(info: AppWidgetProviderInfo): OwnWidget? = when (info.provider) {
        ClockWidget.component(context) -> OwnWidget.Clock
        ClockMediaWidget.component(context) -> OwnWidget.ClockMedia
        else -> null
    }

    /** The widget's details, or null if its app is gone. */
    fun info(widget: PlacedWidget): AppWidgetProviderInfo? = if (widget.isOwn) ownInfo[widget.own] else info(widget.id)

    /** Of a widget the system knows. */
    fun info(id: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(id)

    /**
     * A new view of the [widget]. Nobody updates Sonet's own but who has it. The home screen
     * adds the media controls: see [WidgetView.setMedia]. [context] is the activity.
     */
    fun createView(context: Context, widget: PlacedWidget, info: AppWidgetProviderInfo): WidgetView = when {
        !widget.isOwn -> host.createView(context, widget.id, info) as WidgetView
        else -> newView(context, info).apply {
            setAppWidget(widget.id, info)
            updateAppWidget(ClockWidget.homeViews(context))
        }
    }

    private fun newView(context: Context, info: AppWidgetProviderInfo?) = WidgetView(context).apply {
        if (info != null && ownWidget(info) != null) setOnLightBackground(onLightBackground)
    }

    /** Whether the widget asks to be set up before it's placed (e.g. "which city?"). */
    fun needsConfiguration(info: AppWidgetProviderInfo): Boolean =
        info.configure != null &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL == 0

    /** Releases ids the system holds for this launcher that aren't in [keep], e.g. left over from an interrupted add. */
    fun deleteAllExcept(keep: Set<Int>) {
        host.appWidgetIds.filterNot { it in keep }.forEach(host::deleteAppWidgetId)
    }

    private companion object {
        const val HOST_ID = 1024

        /** The [token] of the one that is. */
        var listening: Any? = null
    }
}

/**
 * A widget's view, with a long press (and drag) for the launcher. The widget keeps its own
 * taps and scrolling; once the long press fires, the widget gets a cancel and the rest of the
 * touch goes to the launcher, so the widget doesn't also see a tap. Positions are in window
 * coordinates, which are also the home screen's root coordinates.
 */
class WidgetView(context: Context) : AppWidgetHostView(context) {
    /** For Sonet's own widget only. Null for the others. */
    var clockLook: ClockLook? = null
        set(value) {
            if (value == field) return
            field = value
            value?.let { ClockWidget.applyLook(this, it) }
        }

    private var media: View? = null

    /** Puts the media controls at the bottom, that [height] in pixels: 0 for none. The rest stays above them by its [clockLook]. */
    fun setMedia(view: View, height: Int) {
        if (media !== view) {
            media?.let(::removeView)
            media = view
            addView(view, LayoutParams(LayoutParams.MATCH_PARENT, height, Gravity.BOTTOM))
        }
        view.visibility = if (height > 0) VISIBLE else GONE
        if (height > 0 && view.layoutParams.height != height) view.layoutParams = view.layoutParams.apply { this.height = height }
    }

    // Its content is made again when a size needs another layout.
    override fun onViewAdded(child: View) {
        super.onViewAdded(child)
        clockLook?.let { ClockWidget.applyLook(this, it) }
    }

    // Which sets everything in it as it is in its layout.
    override fun updateAppWidget(remoteViews: RemoteViews?) {
        super.updateAppWidget(remoteViews)
        clockLook?.let { ClockWidget.applyLook(this, it) }
    }

    /** Null: no long press for the launcher, so the whole touch is the widget's. */
    var onLongPress: ((x: Float, y: Float) -> Unit)? = null
    var onLongPressMove: ((x: Float, y: Float) -> Unit)? = null
    /** The finger lifted (`canceled` false), or the system took the touch away (true). */
    var onLongPressEnd: ((canceled: Boolean) -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var longPressed = false
    // The finger's last position on the screen. Screen positions stay right even while the
    // launcher moves this view around under the finger.
    private var lastRawX = 0f
    private var lastRawY = 0f
    private val windowOnScreen = IntArray(2)

    private fun inWindow(rawX: Float, rawY: Float, report: (Float, Float) -> Unit) {
        rootView.getLocationOnScreen(windowOnScreen)
        report(rawX - windowOnScreen[0], rawY - windowOnScreen[1])
    }

    private val longPressCheck = Runnable {
        longPressed = true
        // From here on the touch is the launcher's: don't let the list scroll (or open the
        // notification shade) as the finger drags the widget.
        parent?.requestDisallowInterceptTouchEvent(true)
        val now = SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
        onLongPress?.let { inWindow(lastRawX, lastRawY, it) }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        lastRawX = event.rawX
        lastRawY = event.rawY
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longPressed = false
                downX = event.x
                downY = event.y
                if (onLongPress != null) postDelayed(longPressCheck, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> when {
                longPressed -> onLongPressMove?.let { inWindow(event.rawX, event.rawY, it) }
                hypot(event.x - downX, event.y - downY) > touchSlop -> removeCallbacks(longPressCheck)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressCheck)
                if (longPressed) {
                    longPressed = false
                    onLongPressEnd?.invoke(event.actionMasked == MotionEvent.ACTION_CANCEL)
                    return true
                }
            }
        }
        if (longPressed) return true
        super.dispatchTouchEvent(event)
        // Keep receiving the touch even where the widget has nothing to tap, so the long press works there too.
        return true
    }
}
