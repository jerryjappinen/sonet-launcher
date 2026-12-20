package com.lateralnord.sonetlauncher.data

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Telephony
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/**
 * The installed apps, in every profile Sonet shows (see [profiles]). [onUninstalled] is told of
 * each package uninstalled from a profile (not of one that's only being updated), on the main
 * thread; its profile is given by serial number, null for the personal one (see [appKey]).
 */
class AppRepository(
    private val context: Context,
    private val onUninstalled: (packageName: String, profileSerial: Long?) -> Unit = { _, _ -> },
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val pm = context.packageManager
    private val ownUser = Process.myUserHandle()

    /**
     * Icons already drawn, by app, by the size and light/dark mode they were drawn for, and by
     * whether they're colored, so a reload only draws the icons of apps that changed. An app's entries are dropped when its
     * package changes (see [changes]).
     */
    private val iconCache = ConcurrentHashMap<IconKey, ImageBitmap>()

    private data class IconKey(val component: ComponentName, val user: UserHandle, val px: Int, val uiMode: Int, val colored: Boolean = false)

    /** The same icons, for the next time Sonet starts. */
    private val iconFiles by lazy { IconFiles(File(context.cacheDir, "icons")) }
    /** Drawn since [saveIcons] was last called, by file name. */
    private val unsavedIcons = ConcurrentHashMap<String, ImageBitmap>()
    /** Every app in the last load. */
    @Volatile private var listed: List<Pair<LauncherActivityInfo, Profile>>? = null

    private fun forgetIcons(packageName: String, user: UserHandle) {
        iconCache.keys.removeAll { it.component.packageName == packageName && it.user == user }
    }

    /** Emits once immediately, then whenever installed apps, profiles or the locale change. */
    fun changes(): Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            private fun changed(user: UserHandle, vararg packages: String) {
                packages.forEach { forgetIcons(it, user) }
                trySend(Unit)
            }
            // Called only for a real uninstall: an app being updated gets onPackageChanged.
            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                onUninstalled(packageName, if (user == ownUser) null else userManager.getSerialNumberForUser(user))
                changed(user, packageName)
            }
            override fun onPackageAdded(packageName: String, user: UserHandle) = changed(user, packageName)
            override fun onPackageChanged(packageName: String, user: UserHandle) = changed(user, packageName)
            override fun onPackagesAvailable(names: Array<out String>, user: UserHandle, replacing: Boolean) = changed(user, *names)
            override fun onPackagesUnavailable(names: Array<out String>, user: UserHandle, replacing: Boolean) = changed(user, *names)
            // A pinned shortcut was added, changed or removed.
            override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) { trySend(Unit) }
            // Paused or resumed by an admin (or Digital Wellbeing). The icons stay the same.
            override fun onPackagesSuspended(names: Array<out String>, user: UserHandle) { trySend(Unit) }
            override fun onPackagesUnsuspended(names: Array<out String>, user: UserHandle) { trySend(Unit) }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { trySend(Unit) }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter(Intent.ACTION_LOCALE_CHANGED).apply { PROFILE_CHANGES.forEach(::addAction) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        trySend(Unit)
        awaitClose {
            launcherApps.unregisterCallback(callback)
            context.unregisterReceiver(receiver)
        }
    }

    /**
     * Saves the icons drawn since the last time, and removes saved ones that are out of date.
     * Separate from [loadApps], so the apps needn't wait for it.
     */
    suspend fun saveIcons() = withContext(Dispatchers.IO) {
        unsavedIcons.keys.toList().forEach { name -> unsavedIcons.remove(name)?.let { iconFiles.save(name, it.asAndroidBitmap()) } }
        val apps = listed ?: return@withContext
        val density = context.resources.displayMetrics.density
        val current = HashSet<String>()
        // Both for light and dark mode, colored or not: those not in use now may be later.
        for ((info, profile) in apps) for (mode in listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES)) {
            current += iconFile(info, profile, iconPx(density), mode, colored = false)
            current += iconFile(info, profile, coloredIconPx(density), mode, colored = true)
        }
        iconFiles.keepOnly(current)
    }

    /**
     * What an app's icon is saved as. Besides what it was drawn for, that depends on where the app
     * is installed, which changes with each update of it (or of Android, for the apps that came
     * with it), and in the same way on Sonet itself, which may draw icons differently after an
     * update. Colored icons may have the system's theme colors in them.
     */
    private fun iconFile(info: LauncherActivityInfo, profile: Profile, px: Int, uiMode: Int, colored: Boolean): String = iconFileName(
        info.componentName.flattenToString(), profile.serial, px, uiMode, colored,
        info.applicationInfo.sourceDir.orEmpty(), Build.FINGERPRINT, context.applicationInfo.sourceDir.orEmpty(),
        if (colored) context.getColor(android.R.color.system_accent1_500) else 0,
    )

    /**
     * All launchable apps in every profile, sorted alphabetically for the current locale.
     * Icons are only drawn for apps that changed since they were last drawn (see [saveIcons]). One
     * app that can't be read is left out (or, if only its icon fails, gets a blank one) rather than
     * failing the whole list. (Drawing icons in parallel was measured to be slower: they share locks.)
     */
    suspend fun loadApps(coloredIcons: Boolean = false): InstalledApps = withContext(Dispatchers.IO) {
        val density = context.resources.displayMetrics
        val iconPx = iconPx(density.density)
        val coloredIconPx = coloredIconPx(density.density)
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val profiles = profiles()
        val listed = ArrayList<Pair<LauncherActivityInfo, Profile>>()

        val apps = profiles.flatMap { profile ->
            val mayUninstall = mayUninstall(profile.user)
            // A profile can go away at any moment; then it has no apps.
            runCatching { launcherApps.getActivityList(null, profile.user) }
                .onFailure { Log.w(TAG, "Could not list the apps of $profile", it) }
                .getOrDefault(emptyList())
                .filter { it.componentName.packageName != context.packageName }
                .onEach { listed += it to profile }
                .mapNotNull { info ->
                    runCatching { entryFor(info, profile, mayUninstall, iconPx, coloredIconPx, density.densityDpi, uiMode, coloredIcons) }
                        .onFailure { Log.w(TAG, "Skipped ${info.componentName}", it) }
                        .getOrNull()
                } + pinnedShortcuts(profile, coloredIconPx, density.densityDpi)
        }.sortedWith(appOrder())
        this@AppRepository.listed = listed

        val installed = apps.filter { it.profile.kind == ProfileKind.Personal }.mapTo(HashSet()) { it.packageName }
        val walletPackage = DefaultApps.WALLET_PACKAGES.firstOrNull { it in installed }
        val cameraPackage = resolvePackage(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            ?.takeIf { it in installed }
        InstalledApps(
            apps = apps,
            buttons = ButtonApps(
                cameraPackage = cameraPackage,
                walletPackage = walletPackage,
            ),
            profiles = profiles,
        )
    }

    private fun iconPx(density: Float) = (ICON_SIZE_DP * density).roundToInt()
    private fun coloredIconPx(density: Float) = (COLORED_ICON_SIZE_DP * density).roundToInt()

    private fun entryFor(
        info: LauncherActivityInfo,
        profile: Profile,
        mayUninstall: Boolean,
        iconPx: Int,
        coloredIconPx: Int,
        densityDpi: Int,
        uiMode: Int,
        colored: Boolean,
    ): AppEntry {
        val flags = info.applicationInfo.flags
        val isSystem = flags and ApplicationInfo.FLAG_SYSTEM != 0
        val icon = iconCache.getOrPut(IconKey(info.componentName, profile.user, iconPx, uiMode)) {
            // Some apps ship icons that fail to load or draw: they get a blank icon instead.
            savedOrDrawn(iconFile(info, profile, iconPx, uiMode, colored = false), iconPx) {
                IconRenderer.render(info.getIcon(densityDpi), iconPx)
            }
                .onFailure { Log.w(TAG, "Could not draw the icon of ${info.componentName}", it) }
                .getOrElse { createBitmap(iconPx, iconPx).asImageBitmap() }
        }
        // Only drawn while "Color icons" is on ([colored]); a failure leaves the glyph in its place.
        val coloredIcon = if (!colored) null else iconCache.getOrPut(IconKey(info.componentName, profile.user, coloredIconPx, uiMode, colored = true)) {
            savedOrDrawn(iconFile(info, profile, coloredIconPx, uiMode, colored = true), coloredIconPx) {
                IconRenderer.renderColored(info.getIcon(densityDpi), coloredIconPx)
            }
                .onFailure { Log.w(TAG, "Could not draw the colored icon of ${info.componentName}", it) }
                .getOrDefault(icon)
        }
        return AppEntry(
            key = appKey(info.componentName.flattenToShortString(), profile.serial.takeIf { profile.kind != ProfileKind.Personal }),
            component = info.componentName,
            profile = profile,
            label = info.label.toString().trim(),
            icon = icon,
            coloredIcon = coloredIcon,
            category = categoryOf(info.applicationInfo),
            // A system app stays on the phone: at most its updates can be uninstalled.
            canUninstall = !isSystem && mayUninstall && !uninstallBlocked(info.componentName.packageName, profile.user),
            paused = profile.paused || flags and ApplicationInfo.FLAG_SUSPENDED != 0,
        )
    }

    /**
     * The shortcuts other apps pinned to the home screen in [profile], listed like apps. Only the
     * default home app can see them: until Sonet is, there are none. Their icons are drawn in
     * color each time, as they're few and can change (a contact's photo), and never saved.
     */
    private fun pinnedShortcuts(profile: Profile, px: Int, densityDpi: Int): List<AppEntry> {
        val query = LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        val shortcuts = runCatching {
            if (launcherApps.hasShortcutHostPermission()) launcherApps.getShortcuts(query, profile.user) else null
        }
            .onFailure { Log.w(TAG, "Could not list the shortcuts of $profile", it) }
            .getOrNull().orEmpty()
        return shortcuts.mapNotNull { info ->
            val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim()
            if (label.isNullOrEmpty()) return@mapNotNull null
            val icon = runCatching { IconRenderer.renderShortcut(launcherApps.getShortcutIconDrawable(info, densityDpi)!!, px).asImageBitmap() }
                .onFailure { Log.w(TAG, "Could not draw the icon of the shortcut ${info.id} of ${info.`package`}", it) }
                .getOrElse { createBitmap(px, px).asImageBitmap() }
            AppEntry(
                key = shortcutKey(info.`package`, info.id, profile.serial.takeIf { profile.kind != ProfileKind.Personal }),
                component = info.activity ?: ComponentName(info.`package`, ""),
                profile = profile,
                label = label,
                icon = icon,
                coloredIcon = icon,
                category = ApplicationInfo.CATEGORY_UNDEFINED,
                canUninstall = false,
                paused = profile.paused || !info.isEnabled,
                shortcutId = info.id,
            )
        }
    }

    /**
     * What [app] offers to do, the most important first: see [chooseQuickActions]. Only the default home
     * app may know: until Sonet is, and for pinned shortcuts, there's nothing. Icons are glyphs, as
     * apps' are, unless [colored].
     */
    suspend fun quickActions(app: AppEntry, colored: Boolean): List<QuickAction> = withContext(Dispatchers.IO) {
        if (app.isShortcut) return@withContext emptyList()
        val query = LauncherApps.ShortcutQuery()
            // An app can have several entries in the list, with actions of their own.
            .setActivity(app.component)
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC)
        val found = runCatching {
            if (launcherApps.hasShortcutHostPermission()) launcherApps.getShortcuts(query, app.user) else null
        }
            .onFailure { Log.w(TAG, "Could not list the actions of ${app.component}", it) }
            .getOrNull().orEmpty()
            .filter { it.isEnabled && quickActionLabel(it.shortLabel, it.longLabel) != null }
            .sortedBy { it.rank }
        val (fixed, changing) = found.partition { it.isDeclaredInManifest }
        val density = context.resources.displayMetrics
        val px = iconPx(density.density)
        chooseQuickActions(fixed, changing).map { info ->
            val icon = runCatching { launcherApps.getShortcutIconDrawable(info, density.densityDpi) }.getOrNull()
            val inColor = icon != null && (colored || IconRenderer.isPicture(icon))
            QuickAction(
                id = info.id,
                label = quickActionLabel(info.shortLabel, info.longLabel).orEmpty(),
                icon = icon?.let {
                    runCatching { (if (inColor) IconRenderer.renderShortcut(it, px) else IconRenderer.render(it, px)).asImageBitmap() }
                        .onFailure { e -> Log.w(TAG, "Could not draw the icon of the action ${info.id} of ${app.component}", e) }
                        .getOrNull()
                },
                inColor = inColor,
            )
        }
    }

    /** Takes the pinned shortcut [app] off the home screen. */
    suspend fun unpinShortcut(app: AppEntry) = withContext(Dispatchers.IO) {
        val id = app.shortcutId ?: return@withContext
        runCatching {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(app.packageName)
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            val others = launcherApps.getShortcuts(query, app.user).orEmpty().map { it.id } - id
            launcherApps.pinShortcuts(app.packageName, others, app.user)
        }.onFailure { Log.w(TAG, "Could not unpin the shortcut $id of ${app.packageName}", it) }
    }

    /** The icon saved as [file], or else as [draw] makes it, to be saved by [saveIcons]. */
    private fun savedOrDrawn(file: String, px: Int, draw: () -> Bitmap): Result<ImageBitmap> = runCatching {
        iconFiles.read(file, px)?.asImageBitmap() ?: draw().asImageBitmap().also { unsavedIcons[file] = it }
    }

    /**
     * The personal profile and the work and clone profiles that go with it. Other kinds (the
     * private space) are left out.
     */
    private fun profiles(): List<Profile> = launcherApps.profiles.mapNotNull { user ->
        val kind = (if (user == ownUser) ProfileKind.Personal else kindOf(user)) ?: return@mapNotNull null
        Profile(
            user = user,
            serial = userManager.getSerialNumberForUser(user),
            kind = kind,
            paused = kind != ProfileKind.Personal && runCatching { userManager.isQuietModeEnabled(user) }.getOrDefault(false),
        )
    }

    private fun kindOf(user: UserHandle): ProfileKind? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return when (launcherApps.getLauncherUserInfo(user)?.userType) {
                UserManager.USER_TYPE_PROFILE_MANAGED -> ProfileKind.Work
                UserManager.USER_TYPE_PROFILE_CLONE -> ProfileKind.Clone
                else -> null
            }
        }
        // Android 13 and 14 don't say, but only have these two kinds, and name a clone's apps
        // with a text of their own ("Clone ...").
        @SuppressLint("DiscouragedApi")
        val cloneLabel = Resources.getSystem().getIdentifier("clone_profile_label_badge", "string", "android")
        val isClone = cloneLabel != 0 &&
            pm.getUserBadgedLabel("x", user).toString() == Resources.getSystem().getString(cloneLabel, "x")
        return if (isClone) ProfileKind.Clone else ProfileKind.Work
    }

    /** Whether apps can be uninstalled from [user]'s profile at all: an admin may not allow it. */
    private fun mayUninstall(user: UserHandle): Boolean {
        val restrictions = runCatching { userManager.getUserRestrictions(user) }.getOrNull() ?: return true
        return !restrictions.getBoolean(UserManager.DISALLOW_UNINSTALL_APPS) &&
            !restrictions.getBoolean(UserManager.DISALLOW_APPS_CONTROL)
    }

    /**
     * Whether an admin keeps this one app from being uninstalled. Android only tells about
     * Sonet's own profile; for an app in another, its uninstall screen says so instead.
     */
    private fun uninstallBlocked(packageName: String, user: UserHandle): Boolean = user == ownUser && runCatching {
        context.getSystemService(DevicePolicyManager::class.java).isUninstallBlocked(null, packageName)
    }.getOrDefault(false)

    /** Whether the app with [key] is installed in its profile at all (it may still be disabled). */
    fun isInstalled(key: String): Boolean {
        val serial = profileSerialOf(key)
        val user = if (serial == null) ownUser else userManager.getUserForSerialNumber(serial) ?: return false
        return runCatching { launcherApps.getApplicationInfo(packageOf(key), 0, user) }
            .fold(onSuccess = { true }, onFailure = { it !is PackageManager.NameNotFoundException })
    }

    /** Whether every profile is running and unlocked, so that what belongs to it can be seen. */
    fun allProfilesUnlocked(): Boolean = launcherApps.profiles.all {
        runCatching { userManager.isUserUnlocked(it) }.getOrDefault(false)
    }

    /**
     * The phone, messaging and contacts apps (Phone, Messages and Contacts on a Pixel), found
     * by what they do rather than by name, so other phone makers' own apps count too.
     */
    fun communicationPackages(): Set<String> = buildSet {
        resolvePackage(Intent(Intent.ACTION_DIAL))?.let(::add)
        Telephony.Sms.getDefaultSmsPackage(context)?.let(::add)
        resolvePackage(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS))?.let(::add)
    }

    private fun resolvePackage(intent: Intent): String? =
        pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            ?.takeIf { it != "android" } // the chooser, when no default is set

    /** Older games only have the flag that came before categories. */
    @Suppress("DEPRECATION")
    private fun categoryOf(app: ApplicationInfo): Int = when {
        app.category != ApplicationInfo.CATEGORY_UNDEFINED -> app.category
        app.flags and ApplicationInfo.FLAG_IS_GAME != 0 -> ApplicationInfo.CATEGORY_GAME
        else -> ApplicationInfo.CATEGORY_UNDEFINED
    }

    /** What the phone's apps are for, where that decides which folder they start in. */
    fun appRoles() = AppRoles(
        mainApps = setOfNotNull(
            mainPackageFor(Intent(Intent.ACTION_VIEW, "https://example.com".toUri()).addCategory(Intent.CATEGORY_BROWSABLE)),
            mainPackageFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY)),
            mainPackageFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)),
        ),
        everyday = everydayPackages(),
        calculators = packagesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)),
        musicPlayers = packagesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)),
    )

    /**
     * The default app for [intent] or, if none is chosen, one that came with the phone: the phone
     * maker's own, rather than Google's, if it has both.
     */
    private fun mainPackageFor(intent: Intent): String? {
        val apps = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).map { it.activityInfo }
        return resolvePackage(intent)?.takeIf { default -> apps.any { it.packageName == default } }
            ?: apps.filter { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 }
                .map { it.packageName }
                .minByOrNull(DefaultApps::isGoogle)
    }

    /** Clock and weather apps, by what they say they do. */
    private fun everydayPackages(): Set<String> =
        packagesFor(Intent(AlarmClock.ACTION_SHOW_ALARMS)) +
            packagesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_WEATHER))

    private fun packagesFor(intent: Intent): Set<String> =
        pm.queryIntentActivities(intent, 0).mapTo(HashSet()) { it.activityInfo.packageName }

    companion object {
        const val ICON_SIZE_DP = 36
        /** The largest that colored icons are shown: on their own, as round buttons. */
        const val COLORED_ICON_SIZE_DP = 52
        private const val TAG = "SonetApps"
        /** Profiles added, removed, switched on or off, and unlocked. */
        private val PROFILE_CHANGES = listOf(
            Intent.ACTION_MANAGED_PROFILE_ADDED,
            Intent.ACTION_MANAGED_PROFILE_REMOVED,
            Intent.ACTION_MANAGED_PROFILE_AVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNLOCKED,
            Intent.ACTION_PROFILE_ACCESSIBLE,
            Intent.ACTION_PROFILE_INACCESSIBLE,
            // Intent.ACTION_PROFILE_ADDED and ACTION_PROFILE_REMOVED, from Android 14 on.
            "android.intent.action.PROFILE_ADDED",
            "android.intent.action.PROFILE_REMOVED",
        )
    }
}
