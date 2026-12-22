package com.lateralnord.sonetlauncher.system

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.Wallpaper
import com.lateralnord.sonetlauncher.data.WallpaperColor
import com.lateralnord.sonetlauncher.data.WallpaperPicture
import com.lateralnord.sonetlauncher.data.AppEntry
import com.lateralnord.sonetlauncher.data.QuickAction

private const val TAG = "SonetSystemActions"

/**
 * Runs [start], which opens another app or a system screen. That can fail in many ways (the app
 * was just uninstalled or disabled, a phone maker removed or locked a screen), and none of them
 * may crash the home screen: the user sees [failure] instead.
 */
private inline fun startOrExplain(context: Context, failure: String, start: () -> Unit) {
    try {
        start()
    } catch (e: RuntimeException) { // ActivityNotFoundException, SecurityException, ...
        Log.w(TAG, failure, e)
        Toast.makeText(context, failure, Toast.LENGTH_SHORT).show()
    }
}

private fun couldNotOpen(context: Context, app: AppEntry) =
    context.getString(R.string.could_not_open_app, app.name)

/** Opens [app], or what a pinned shortcut leads to (see [AppEntry.shortcutId]). */
fun launchApp(context: Context, app: AppEntry, sourceBounds: Rect? = null) {
    startOrExplain(context, couldNotOpen(context, app)) {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val shortcut = app.shortcutId
        if (shortcut != null) launcherApps.startShortcut(app.packageName, shortcut, sourceBounds, null, app.user)
        else launcherApps.startMainActivity(app.component, app.user, sourceBounds, null)
    }
}

/** Does what [app] offers: see [QuickAction]. */
fun launchQuickAction(context: Context, app: AppEntry, action: QuickAction) {
    startOrExplain(context, couldNotOpen(context, app)) {
        context.getSystemService(LauncherApps::class.java).startShortcut(app.packageName, action.id, null, null, app.user)
    }
}

fun openAppInfo(context: Context, app: AppEntry) {
    startOrExplain(context, couldNotOpen(context, app)) {
        context.getSystemService(LauncherApps::class.java)
            .startAppDetailsActivity(app.component, app.user, null, null)
    }
}

fun uninstallApp(context: Context, app: AppEntry) {
    val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
        .putExtra(Intent.EXTRA_USER, app.user)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startOrExplain(context, couldNotOpen(context, app)) { context.startActivity(intent) }
}

/**
 * Pulls down the notification shade (notifications + quick settings row).
 * There's no public API for this; launchers use StatusBarManager's hidden
 * `expandNotificationsPanel`, guarded by the EXPAND_STATUS_BAR permission.
 */
@SuppressLint("WrongConstant")
fun expandNotificationShade(context: Context) {
    runCatching {
        val statusBar = context.getSystemService("statusbar") ?: return
        statusBar.javaClass.getMethod("expandNotificationsPanel").invoke(statusBar)
    }.onFailure { Log.w(TAG, "Could not expand notification shade", it) }
}

/**
 * Whether Android shows the middle of a whole picture by itself, whichever way the screen is turned, as its
 * preview does. That's sharper than a crop for one way, which is stretched when it's turned. Seen on a tablet with
 * Android 16. Phones show the left of it instead, and a foldable's outer screen is a phone's.
 */
private fun showsMiddle(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
        context.resources.configuration.smallestScreenWidthDp >= 600 &&
        !context.packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)

/**
 * The middle of [picture], as wide or as tall as the screen's shape allows: what its preview in the
 * launcher preferences shows. Without it, Android may show another part of it: see [showsMiddle].
 */
private fun centeredCrop(context: Context, picture: WallpaperPicture): Rect? {
    val screen = context.getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.resources.openRawResource(picture.image).use { BitmapFactory.decodeStream(it, null, size) }
    val (width, height) = size.outWidth to size.outHeight
    if (width <= 0 || height <= 0 || screen.isEmpty) return null
    // Whichever way the picture is wider than the screen, it's cut on both sides of that.
    return if (width.toLong() * screen.height() > height.toLong() * screen.width()) {
        val cropWidth = (height.toLong() * screen.width() / screen.height()).toInt()
        val left = (width - cropWidth) / 2
        Rect(left, 0, left + cropWidth, height)
    } else {
        val cropHeight = (width.toLong() * screen.height() / screen.width()).toInt()
        val top = (height - cropHeight) / 2
        Rect(0, top, width, top + cropHeight)
    }
}

/**
 * Makes [wallpaper] the wallpaper of both the home and the lock screen, and returns the ID
 * Android gave it (see [currentWallpaperId]), or null if that didn't work. Android then picks its theme colors from it, unless the user chose a color of their own.
 * Takes a moment: not for the main thread.
 */
fun setWallpaper(context: Context, wallpaper: Wallpaper): Int? = runCatching {
    val manager = WallpaperManager.getInstance(context)
    // Not on every device, and an organization may not allow it.
    if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return null
    val screens = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
    when (wallpaper) {
        is WallpaperPicture -> context.resources.openRawResource(wallpaper.image).use { image ->
            manager.setStream(image, if (showsMiddle(context)) null else centeredCrop(context, wallpaper), true, screens)
        }
        // Android stretches it to fill the screen.
        is WallpaperColor -> {
            val image = createBitmap(PLAIN_WALLPAPER_SIZE, PLAIN_WALLPAPER_SIZE).apply { eraseColor(wallpaper.color) }
            manager.setBitmap(image, null, true, screens)
        }
    }
}.onFailure { Log.w(TAG, "Could not set the wallpaper", it) }.getOrNull()?.takeIf { it > 0 }

/** The home screen's wallpaper: each gets a new ID when it's set, by any app. */
fun currentWallpaperId(context: Context): Int =
    WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM)

private const val PLAIN_WALLPAPER_SIZE = 256

/**
 * The system's wallpaper picker ("Wallpaper & style" on Pixels). Other apps, such as Photos,
 * also handle this intent, so to skip the chooser we pick the handler ourselves: the user's
 * default if they set one, else a known system picker, else any preinstalled one.
 */
fun openWallpaperSettings(context: Context) {
    val intent = Intent(Intent.ACTION_SET_WALLPAPER)
    val pm = context.packageManager
    val default = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        ?.activityInfo?.takeIf { it.packageName != "android" } // "android" is the chooser
    val handlers = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).map { it.activityInfo }
    val target = default
        ?: SYSTEM_WALLPAPER_PICKERS.firstNotNullOfOrNull { pkg -> handlers.firstOrNull { it.packageName == pkg } }
        ?: handlers.firstOrNull {
            it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 && !it.packageName.endsWith(".livepicker")
        }
    if (target != null) intent.setClassName(target.packageName, target.name)
    startFirstAvailable(context, intent)
}

private val SYSTEM_WALLPAPER_PICKERS = listOf(
    "com.google.android.apps.wallpaper", // Pixel
    "com.android.wallpaper", // AOSP
)

/** Settings > Display > "Display size and text", or the Display page where that's missing. */
fun openFontSizeSettings(context: Context) {
    startFirstAvailable(
        context,
        Intent(ACTION_TEXT_READING_SETTINGS),
        Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS),
    )
}

/** Android's page about Sonet itself, such as its permissions and storage. */
fun openOwnAppInfo(context: Context) {
    startFirstAvailable(
        context,
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            // Not a page further on that was left open there.
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
}

/** Whether Sonet is the phone's default home app: what pressing Home opens. */
fun isDefaultHome(context: Context): Boolean =
    context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)

/** Android's own dialog asking to make Sonet the default home app. To start for a result. */
fun defaultHomeRequest(context: Context): Intent =
    context.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_HOME)

/** Where the user picks the default home app in Android's settings. */
fun openDefaultHomeSettings(context: Context) {
    startFirstAvailable(
        context,
        Intent(android.provider.Settings.ACTION_HOME_SETTINGS),
        Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
    )
}

/**
 * Where the user gives Sonet notification access: its own page, or the list of apps. Closes any
 * Settings screens left open from before, so Back comes straight back to the home screen.
 */
fun openNotificationAccessSettings(context: Context) {
    startFirstAvailable(
        context,
        Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            android.provider.Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            NotificationDots.component(context).flattenToString(),
        ).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK),
        Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
}

/** Sonet's own version, such as "1.2.3" ("dev" for local builds). */
fun appVersion(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

/** Sonet's page on GitHub. */
fun openGitHub(context: Context) = openLink(context, GITHUB_URL)

/** The website of Sonet's author. */
fun openAuthorSite(context: Context) = openLink(context, AUTHOR_URL)

fun openPrivacyPolicy(context: Context) = openLink(context, PRIVACY_POLICY_URL)

/** Opens in the browser (or the link's own app): Sonet can't go online itself. */
private fun openLink(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startOrExplain(context, context.getString(R.string.could_not_open_link)) { context.startActivity(intent) }
}

private const val GITHUB_URL = "https://github.com/jerryjappinen/sonet-launcher"
private const val AUTHOR_URL = "https://jerryjappinen.com"
private const val PRIVACY_POLICY_URL = "https://jerryjappinen.github.io/sonet-launcher/privacy/"

// Not in the public SDK, but exported by Settings since Android 13.
private const val ACTION_TEXT_READING_SETTINGS = "android.settings.TEXT_READING_SETTINGS"

/** Opens the first of [intents] that works; if none does, says so. */
private fun startFirstAvailable(context: Context, vararg intents: Intent) {
    for (intent in intents) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (e: RuntimeException) { // missing, or not open to other apps on this phone
            Log.w(TAG, "Could not open ${intent.action}", e)
        }
    }
    Toast.makeText(context, R.string.could_not_open_settings, Toast.LENGTH_SHORT).show()
}
