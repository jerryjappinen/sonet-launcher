package com.lateralnord.sonetlauncher.data

import android.content.pm.ApplicationInfo
import androidx.annotation.StringRes
import com.lateralnord.sonetlauncher.R
import kotlin.math.roundToInt

/**
 * The folders new users start with. Each is only made if at least [minApps] apps belong in it.
 * After that they're ordinary folders: nothing is sorted into them again.
 */
enum class DefaultFolder(@param:StringRes val title: Int, val minApps: Int) {
    Google(R.string.folder_google, GroupStore.MIN_MEMBERS),
    Samsung(R.string.folder_samsung, MIN_APPS),
    Games(R.string.folder_games, MIN_APPS),
    Media(R.string.folder_media, MIN_APPS),
    Social(R.string.folder_social, MIN_APPS),
    News(R.string.folder_news, MIN_APPS),
    Productivity(R.string.folder_productivity, MIN_APPS),
    Utility(R.string.folder_utility, MIN_APPS),
    /** Everything that doesn't belong anywhere else, to keep the main list short. */
    Other(R.string.folder_other, GroupStore.MIN_MEMBERS),
}

/** A folder of two saves little space, and costs an extra tap. */
private const val MIN_APPS = 3

/** What the phone says about its apps, by package name; see [defaultFolderOf]. */
data class AppRoles(
    /** The main browser, gallery and calendar. */
    val mainApps: Set<String> = emptySet(),
    /** Clock and weather apps. */
    val everyday: Set<String> = emptySet(),
    /** Calculators, which start in the Utility folder. */
    val calculators: Set<String> = emptySet(),
    val musicPlayers: Set<String> = emptySet(),
)

/**
 * The folder an app starts in, or null for the main list: that's only for the main browser,
 * gallery and calendar, messaging apps, and clock and weather apps. Otherwise the
 * lists of known apps in [DefaultApps] come first, and other apps go by the [category] they
 * report, if any.
 */
fun defaultFolderOf(packageName: String, category: Int, roles: AppRoles): DefaultFolder? = when (packageName) {
    in roles.mainApps, in DefaultApps.EVERYDAY_PACKAGES, in DefaultApps.MESSAGING_PACKAGES -> null
    in DefaultApps.GOOGLE_GROUP_PACKAGES -> DefaultFolder.Google
    in roles.everyday -> null
    in roles.calculators -> DefaultFolder.Utility
    in DefaultApps.GAMES_PACKAGES -> DefaultFolder.Games
    in DefaultApps.MEDIA_PACKAGES -> DefaultFolder.Media
    in DefaultApps.SOCIAL_PACKAGES -> DefaultFolder.Social
    in DefaultApps.UTILITY_PACKAGES -> DefaultFolder.Utility
    else -> when {
        DefaultApps.isGoogle(packageName) -> DefaultFolder.Google
        DefaultApps.SAMSUNG_PREFIXES.any(packageName::startsWith) -> DefaultFolder.Samsung
        category == ApplicationInfo.CATEGORY_GAME -> DefaultFolder.Games
        category == ApplicationInfo.CATEGORY_AUDIO || category == ApplicationInfo.CATEGORY_VIDEO -> DefaultFolder.Media
        category == ApplicationInfo.CATEGORY_SOCIAL -> DefaultFolder.Social
        category == ApplicationInfo.CATEGORY_NEWS -> DefaultFolder.News
        category == ApplicationInfo.CATEGORY_PRODUCTIVITY -> DefaultFolder.Productivity
        packageName in roles.musicPlayers -> DefaultFolder.Media
        else -> DefaultFolder.Other
    }
}

/**
 * Where an app goes when there are too few for the folder it would start in: the YouTube apps go
 * with Google's when there's no Media folder, and the rest in [DefaultFolder.Other].
 */
fun defaultFallbackOf(packageName: String): DefaultFolder =
    if (packageName in DefaultApps.YOUTUBE_PACKAGES) DefaultFolder.Google else DefaultFolder.Other

/**
 * Sorts [apps] into the folders [folderOf] gives. Apps of a folder with too few of them go in the
 * folder [fallbackOf] gives instead, if that has enough with them, and else in [DefaultFolder.Other];
 * if even that has too few, they're left out.
 */
fun <T> sortIntoFolders(
    apps: List<T>,
    fallbackOf: (T) -> DefaultFolder = { DefaultFolder.Other },
    folderOf: (T) -> DefaultFolder?,
): Map<DefaultFolder, List<T>> {
    val wanted = apps.map { it to folderOf(it) }
    val tooFew = wanted.groupingBy { it.second }.eachCount()
        .filter { (folder, count) -> folder != null && count < folder.minApps }.keys
    // Those that have a fallback of their own move there first, so that they're counted in it.
    val moved = wanted.map { (app, folder) ->
        val fallback = if (folder in tooFew) fallbackOf(app).takeIf { it != DefaultFolder.Other } else null
        app to (fallback ?: folder)
    }
    val sizes = moved.groupingBy { it.second }.eachCount()
    return moved
        .groupBy({ (_, folder) -> folder?.let { if (sizes.getValue(it) >= it.minApps) it else DefaultFolder.Other } }, { it.first })
        .mapNotNull { (folder, members) -> folder?.takeIf { members.size >= it.minApps }?.let { it to members } }
        .toMap()
}

/**
 * Splits the [apps] a folder starts with into sections of about [SECTION_SIZE], as even as they can be, in
 * the same order. A short folder stays in one. The dividers show new users that there can be
 * sections, and are places to drop an app to make another, which are far apart in a long folder.
 */
fun <T> evenSections(apps: List<T>): List<List<T>> {
    val count = (apps.size / SECTION_SIZE).roundToInt().coerceAtLeast(1)
    val size = apps.size / count
    // The first ones have one more each, until none are left over.
    val longer = apps.size % count
    return List(count) { i ->
        val start = i * size + minOf(i, longer)
        apps.subList(start, start + size + if (i < longer) 1 else 0)
    }
}

private const val SECTION_SIZE = 5f
