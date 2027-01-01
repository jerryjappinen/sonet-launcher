package com.lateralnord.sonetlauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How the main app list is laid out. Listed in the order the preferences sheet shows them,
 * left to right. Saved by name, so reordering is safe.
 */
enum class AppListStyle {
    /** Left-aligned, with app icons in their own colors, not as glyphs. What new users start with. */
    LeftWithColoredIcons,
    /** Left-aligned, with app icons. The original look, and what it is if nothing is saved. */
    LeftWithIcons,
    /** Left-aligned, names only. */
    Left,
    /** Centered names only. */
    Centered;

    /** Whether app icons are shown, in either way. */
    val hasIcons: Boolean get() = this == LeftWithIcons || this == LeftWithColoredIcons
}

/**
 * The shape of colored app icons and of the round buttons. Listed in the order a tap goes through
 * them. Saved by name, so reordering is safe.
 */
enum class IconShape {
    /** What it is if nothing is saved. */
    Circle,
    /** A squircle, as on Samsung's phones. What new users start with. */
    Square,
    /** A soft square with its sides curving in. */
    FourSided,
    /** Like a flower, with seven soft bumps. */
    SevenSided;

    val next: IconShape get() = entries[(ordinal + 1) % entries.size]
}

/**
 * The user's launcher preferences, from the "Launcher preferences" sheet.
 *
 * What a [newUser] (Sonet has never run before) starts with is saved right away. It's not what a
 * preference is when nothing is saved: that stays the same, or Sonet would look different after an
 * update for those who never changed it.
 */
class LauncherPreferencesStore(context: Context, newUser: Boolean = false) {
    private val prefs = context.getSharedPreferences("launcher_preferences", Context.MODE_PRIVATE)

    init {
        // Sonet may have been closed before it was done starting the first time, but after a change.
        if (newUser) prefs.edit {
            if (!prefs.contains(KEY_APP_LIST_STYLE)) {
                putString(KEY_APP_LIST_STYLE, AppListStyle.LeftWithColoredIcons.name)
                putBoolean(KEY_COLORED_ICONS, true)
            }
            if (!prefs.contains(KEY_ICON_SHAPE)) putString(KEY_ICON_SHAPE, IconShape.Square.name)
            if (!prefs.contains(KEY_STRONG_OVERLAY)) putBoolean(KEY_STRONG_OVERLAY, true)
        }
    }

    // Colored icons were a setting of their own before they were a style: with it on, "Left with
    // icons" is now "Left with colored icons". It's still saved, for a version from before.
    private val _appListStyle = MutableStateFlow(
        (prefs.getString(KEY_APP_LIST_STYLE, null)
            ?.let { saved -> AppListStyle.entries.firstOrNull { it.name == saved } }
            ?: AppListStyle.LeftWithIcons)
            .let { if (it == AppListStyle.LeftWithIcons && prefs.getBoolean(KEY_COLORED_ICONS, false)) AppListStyle.LeftWithColoredIcons else it }
    )
    val appListStyle: StateFlow<AppListStyle> = _appListStyle.asStateFlow()

    /** Whether app icons are drawn in their own colors, not as glyphs: "Left with colored icons". */
    private val _coloredIcons = MutableStateFlow(_appListStyle.value == AppListStyle.LeftWithColoredIcons)
    val coloredIcons: StateFlow<Boolean> = _coloredIcons.asStateFlow()

    fun setAppListStyle(style: AppListStyle) {
        val colored = style == AppListStyle.LeftWithColoredIcons
        prefs.edit {
            putString(KEY_APP_LIST_STYLE, style.name)
            // Only changed by a style with icons, as before: one without them kept it.
            if (style.hasIcons) putBoolean(KEY_COLORED_ICONS, colored)
        }
        _appListStyle.value = style
        _coloredIcons.value = colored
    }

    /** Whether the tint over the wallpaper is stronger than usual, for busy or bright wallpapers. */
    private val _strongOverlay = MutableStateFlow(prefs.getBoolean(KEY_STRONG_OVERLAY, false))
    val strongOverlay: StateFlow<Boolean> = _strongOverlay.asStateFlow()

    fun setStrongOverlay(strong: Boolean) {
        prefs.edit { putBoolean(KEY_STRONG_OVERLAY, strong) }
        _strongOverlay.value = strong
    }

    /** Whether the status bar is hidden on the home screen (a swipe from the top edge still shows it). */
    private val _hideStatusBar = MutableStateFlow(prefs.getBoolean(KEY_HIDE_STATUS_BAR, false))
    val hideStatusBar: StateFlow<Boolean> = _hideStatusBar.asStateFlow()

    fun setHideStatusBar(hide: Boolean) {
        prefs.edit { putBoolean(KEY_HIDE_STATUS_BAR, hide) }
        _hideStatusBar.value = hide
    }

    private val _iconShape = MutableStateFlow(
        prefs.getString(KEY_ICON_SHAPE, null)
            ?.let { saved -> IconShape.entries.firstOrNull { it.name == saved } }
            ?: IconShape.Circle
    )
    val iconShape: StateFlow<IconShape> = _iconShape.asStateFlow()

    fun setIconShape(shape: IconShape) {
        prefs.edit { putString(KEY_ICON_SHAPE, shape.name) }
        _iconShape.value = shape
    }

    /** As it was picked. Another may be used: see [AppFont.usedFor]. */
    private val _font = MutableStateFlow(
        prefs.getString(KEY_FONT, null)
            ?.let { saved -> AppFont.entries.firstOrNull { it.name == saved } }
            ?: AppFont.System
    )
    val font: StateFlow<AppFont> = _font.asStateFlow()

    fun setFont(font: AppFont) {
        prefs.edit { putString(KEY_FONT, font.name) }
        _font.value = font
    }

    /** Kept also while another font is picked. */
    private val _googleSansLook = MutableStateFlow(
        GoogleSansLook().let { usual ->
            GoogleSansLook(
                roundness = prefs.getInt(KEY_GOOGLE_SANS_ROUNDNESS, usual.roundness).coerceIn(GoogleSansLook.ROUNDNESS),
                width = prefs.getInt(KEY_GOOGLE_SANS_WIDTH, usual.width).coerceIn(GoogleSansLook.WIDTH),
            )
        }
    )
    val googleSansLook: StateFlow<GoogleSansLook> = _googleSansLook.asStateFlow()

    fun setGoogleSansLook(look: GoogleSansLook) {
        prefs.edit {
            putInt(KEY_GOOGLE_SANS_ROUNDNESS, look.roundness)
            putInt(KEY_GOOGLE_SANS_WIDTH, look.width)
        }
        _googleSansLook.value = look
    }

    /**
     * Whether notifications are shown, such as how many there are in the clock. Also needs the user's
     * notification access. Up to 0.18.0, this was for dots on the apps, hence the key.
     */
    private val _notificationDots = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATION_DOTS, false))
    val notificationDots: StateFlow<Boolean> = _notificationDots.asStateFlow()

    fun setNotificationDots(on: Boolean) {
        prefs.edit {
            putBoolean(KEY_NOTIFICATION_DOTS, on)
            // From now on it's not known from the other: see below.
            putBoolean(KEY_NOTIFICATIONS_PER_APP, _notificationsPerApp.value)
        }
        _notificationDots.value = on
    }

    /**
     * Whether apps with notifications get a dot, while [notificationDots] is on too. Those who had that on
     * before this was a setting of its own had the dots, and keep them. For everyone else it's off.
     */
    private val _notificationsPerApp = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATIONS_PER_APP, _notificationDots.value))
    val notificationsPerApp: StateFlow<Boolean> = _notificationsPerApp.asStateFlow()

    fun setNotificationsPerApp(on: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIFICATIONS_PER_APP, on) }
        _notificationsPerApp.value = on
    }

    /** Whether swiping down anywhere on the home screen opens the notification shade. */
    private val _swipeDown = MutableStateFlow(prefs.getBoolean(KEY_SWIPE_DOWN, true))
    val swipeDown: StateFlow<Boolean> = _swipeDown.asStateFlow()

    fun setSwipeDown(on: Boolean) {
        prefs.edit { putBoolean(KEY_SWIPE_DOWN, on) }
        _swipeDown.value = on
    }

    /**
     * Whether swiping up at the bottom of the home screen's list opens its last folder (when
     * there are no widgets below the folders). Only works while [folderSwipe] is on.
     */
    private val _lastFolderSwipe = MutableStateFlow(prefs.getBoolean(KEY_LAST_FOLDER_SWIPE, false))
    val lastFolderSwipe: StateFlow<Boolean> = _lastFolderSwipe.asStateFlow()

    fun setLastFolderSwipe(on: Boolean) {
        prefs.edit { putBoolean(KEY_LAST_FOLDER_SWIPE, on) }
        _lastFolderSwipe.value = on
    }

    /**
     * Whether swiping up from a folder's name on the home screen opens it, and swiping down on an open
     * folder, with its apps at the top, closes it.
     */
    private val _folderSwipe = MutableStateFlow(prefs.getBoolean(KEY_FOLDER_SWIPE, true))
    val folderSwipe: StateFlow<Boolean> = _folderSwipe.asStateFlow()

    fun setFolderSwipe(on: Boolean) {
        prefs.edit { putBoolean(KEY_FOLDER_SWIPE, on) }
        _folderSwipe.value = on
    }

    /** Whether there's a search button above the round buttons. Off until it's asked for. */
    private val _search = MutableStateFlow(prefs.getBoolean(KEY_SEARCH, false))
    val search: StateFlow<Boolean> = _search.asStateFlow()

    fun setSearch(on: Boolean) {
        if (on) _searchTurnedOnBefore.value = true
        prefs.edit {
            putBoolean(KEY_SEARCH, on)
            // Also when it's turned off, for those who turned it on before this was saved.
            if (_searchTurnedOnBefore.value) putBoolean(KEY_SEARCH_TURNED_ON_BEFORE, true)
        }
        _search.value = on
    }

    /**
     * Whether search has ever been turned on. Until then, turning it on with only a few apps says that they're
     * better off in folders. 0.17.0 only saved that this had been said, in "search_tip_seen", which doesn't
     * tell what the answer was: with search off, it's said again.
     */
    private val _searchTurnedOnBefore = MutableStateFlow(prefs.getBoolean(KEY_SEARCH_TURNED_ON_BEFORE, false) || _search.value)
    val searchTurnedOnBefore: StateFlow<Boolean> = _searchTurnedOnBefore.asStateFlow()

    /** Whether they've said not now to setting up the media controls. Then it's no longer offered as something plays. */
    private val _mediaSetUpDeclined = MutableStateFlow(prefs.getBoolean(KEY_MEDIA_SET_UP_DECLINED, false))
    val mediaSetUpDeclined: StateFlow<Boolean> = _mediaSetUpDeclined.asStateFlow()

    fun declineMediaSetUp() {
        prefs.edit { putBoolean(KEY_MEDIA_SET_UP_DECLINED, true) }
        _mediaSetUpDeclined.value = true
    }

    /** Whether holding an app shows what it offers to do: see [QuickAction]. */
    private val _quickActions = MutableStateFlow(prefs.getBoolean(KEY_QUICK_ACTIONS, false))
    val quickActions: StateFlow<Boolean> = _quickActions.asStateFlow()

    fun setQuickActions(on: Boolean) {
        prefs.edit { putBoolean(KEY_QUICK_ACTIONS, on) }
        _quickActions.value = on
    }

    /** Whether the list's text and one-color icons are in the palette's most extreme tones. */
    private val _highContrastText = MutableStateFlow(prefs.getBoolean(KEY_HIGH_CONTRAST_TEXT, false))
    val highContrastText: StateFlow<Boolean> = _highContrastText.asStateFlow()

    fun setHighContrastText(on: Boolean) {
        prefs.edit { putBoolean(KEY_HIGH_CONTRAST_TEXT, on) }
        _highContrastText.value = on
    }

    /**
     * Whether opening the launcher preferences takes a much longer press than usual, and apps and
     * widgets can't be moved.
     */
    private val _locked = MutableStateFlow(prefs.getBoolean(KEY_LOCKED, false))
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    fun setLocked(on: Boolean) {
        prefs.edit { putBoolean(KEY_LOCKED, on) }
        _locked.value = on
    }

    private companion object {
        const val KEY_LOCKED = "locked"
        const val KEY_MEDIA_SET_UP_DECLINED = "media_set_up_declined"
        const val KEY_ICON_SHAPE = "icon_shape"
        const val KEY_FONT = "font"
        const val KEY_GOOGLE_SANS_ROUNDNESS = "google_sans_roundness"
        const val KEY_GOOGLE_SANS_WIDTH = "google_sans_width"
        const val KEY_HIGH_CONTRAST_TEXT = "high_contrast_text"
        const val KEY_SWIPE_DOWN = "swipe_down"
        const val KEY_LAST_FOLDER_SWIPE = "last_folder_swipe"
        // From when it was only for closing.
        const val KEY_FOLDER_SWIPE = "close_folder_swipe"
        const val KEY_QUICK_ACTIONS = "quick_actions"
        const val KEY_SEARCH = "search"
        const val KEY_SEARCH_TURNED_ON_BEFORE = "search_turned_on_before"
        const val KEY_NOTIFICATIONS_PER_APP = "notifications_per_app"
        const val KEY_NOTIFICATION_DOTS = "notification_dots"
        const val KEY_COLORED_ICONS = "colored_icons"
        const val KEY_HIDE_STATUS_BAR = "hide_status_bar"
        const val KEY_APP_LIST_STYLE = "app_list_style"
        const val KEY_STRONG_OVERLAY = "strong_overlay"
    }
}
